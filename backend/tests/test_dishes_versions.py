from __future__ import annotations

from conftest import create_space, dish_payload, register
from fastapi.testclient import TestClient


def _setup(client: TestClient) -> tuple[str, dict[str, object]]:
    register(client, "a@example.com", "小半")
    space_id = create_space(client)["id"]
    response = client.post(f"/api/v1/spaces/{space_id}/dishes", json=dish_payload())
    assert response.status_code == 201, response.text
    return space_id, response.json()


def test_create_dish_search_and_placeholder_rules(client: TestClient) -> None:
    space_id, dish = _setup(client)
    assert dish["current_version"]["version_no"] == 1
    assert dish["tags"] == ["微波炉", "甜品"]
    assert len(dish["selected_version"]["ingredients"]) == 2
    assert dish["selected_version"]["tastings"][0]["score"] == 4
    assert (
        client.get(f"/api/v1/spaces/{space_id}/dishes", params={"q": "可可粉"}).json()["total"] == 1
    )
    assert (
        client.get(f"/api/v1/spaces/{space_id}/dishes", params={"equipment": "oven"}).json()[
            "total"
        ]
        == 0
    )
    assert (
        client.get(
            f"/api/v1/spaces/{space_id}/dishes",
            params={"equipment": "microwave", "max_minutes": 30},
        ).json()["total"]
        == 1
    )

    bad_placeholder = client.post(
        f"/api/v1/spaces/{space_id}/dishes", json={"name": "空气", "status": "experiment"}
    )
    assert bad_placeholder.status_code == 422
    placeholder = client.post(
        f"/api/v1/spaces/{space_id}/dishes", json={"name": "想复刻的舒芙蕾", "status": "remake"}
    )
    assert placeholder.status_code == 201
    assert placeholder.json()["current_version"] is None

    unstable = client.post(
        f"/api/v1/spaces/{space_id}/dishes",
        json={
            "name": "招牌失败菜",
            "status": "signature",
            "first_version": {
                "change_summary": "第一次做",
                "outcome": "failed",
            },
        },
    )
    assert unstable.status_code == 409
    assert unstable.json()["code"] == "CURRENT_VERSION_NOT_STABLE"


def test_version_timeline_current_optimistic_lock_and_failed_museum(
    client: TestClient,
) -> None:
    space_id, dish = _setup(client)
    dish_id = str(dish["id"])
    v1_id = str(dish["current_version"]["id"])
    stable = client.patch(f"/api/v1/dishes/{dish_id}", json={"status": "signature", "revision": 1})
    assert stable.status_code == 200
    assert stable.json()["status"] == "signature"
    revision = stable.json()["revision"]

    failed = client.post(
        f"/api/v1/dishes/{dish_id}/versions",
        json={
            "based_on_version_id": v1_id,
            "change_summary": "多转了 90 秒",
            "outcome": "failed",
            "result_note": "太干，边缘焦了。",
            "set_as_current": False,
        },
    )
    assert failed.status_code == 201
    assert failed.json()["version_no"] == 2
    assert failed.json()["outcome"] == "failed"
    current = client.get(f"/api/v1/dishes/{dish_id}").json()
    assert current["current_version"]["id"] == v1_id
    assert current["revision"] == revision
    museum = client.get(f"/api/v1/spaces/{space_id}/failed-versions").json()
    assert museum["total"] == 1
    assert museum["items"][0]["version_no"] == 2
    tonight = client.get(f"/api/v1/spaces/{space_id}/tonight").json()
    assert [item["version_id"] for item in tonight["items"]] == [v1_id]

    stale = client.post(
        f"/api/v1/dishes/{dish_id}/current-version",
        json={"version_id": failed.json()["id"], "revision": revision - 1},
    )
    assert stale.status_code == 409
    assert stale.json()["code"] == "REVISION_CONFLICT"

    moved = client.post(
        f"/api/v1/dishes/{dish_id}/current-version",
        json={"version_id": failed.json()["id"], "revision": revision},
    )
    assert moved.status_code == 200
    assert moved.json()["status"] == "experiment"
    assert moved.json()["current_version"]["version_no"] == 2
    assert client.get(f"/api/v1/spaces/{space_id}/tonight").json()["items"] == []
    archived = client.patch(
        f"/api/v1/dishes/{dish_id}",
        json={"status": "archived", "revision": moved.json()["revision"]},
    )
    assert archived.json()["status"] == "archived"
    assert client.get(f"/api/v1/spaces/{space_id}/dishes").json()["total"] == 0
    assert client.get(f"/api/v1/spaces/{space_id}/failed-versions").json()["total"] == 1


def test_edit_current_version_downgrades_signature_and_cook_log(
    client: TestClient,
) -> None:
    space_id, dish = _setup(client)
    dish_id = str(dish["id"])
    version_id = dish["current_version"]["id"]
    signed = client.patch(
        f"/api/v1/dishes/{dish_id}", json={"status": "signature", "revision": 1}
    ).json()
    edited = client.patch(
        f"/api/v1/versions/{version_id}",
        json={"outcome": "failed", "result_note": "这次火大了", "revision": 1},
    )
    assert edited.status_code == 200
    assert edited.json()["revision"] == 2
    after = client.get(f"/api/v1/dishes/{dish_id}").json()
    assert after["status"] == "experiment"
    assert after["revision"] == signed["revision"] + 1

    cooked = client.post(f"/api/v1/versions/{version_id}/cook-logs", json={"note": "还是烤过头了"})
    assert cooked.status_code == 201
    assert cooked.json()["dish_name"] == "微波炉巧克力蛋糕"
    overview = client.get(f"/api/v1/spaces/{space_id}/overview").json()
    assert overview["counts"]["cooked_this_month"] == 1
    assert overview["recent_cook_logs"][0]["note"] == "还是烤过头了"


def test_two_tastings_stay_independent(client: TestClient) -> None:
    space_id, dish = _setup(client)
    token = client.post(f"/api/v1/spaces/{space_id}/invites").json()["token"]
    client.post("/api/v1/auth/logout")
    register(client, "b@example.com", "阿勺")
    client.post("/api/v1/invites/accept", json={"token": token})
    version_id = dish["current_version"]["id"]
    response = client.put(
        f"/api/v1/versions/{version_id}/tastings/me",
        json={"score": 3, "would_repeat": False, "note": "我觉得偏甜"},
    )
    assert response.status_code == 200
    detail = client.get(f"/api/v1/dishes/{dish['id']}").json()
    scores = {item["nickname"]: item["score"] for item in detail["selected_version"]["tastings"]}
    assert scores == {"小半": 4, "阿勺": 3}
