from __future__ import annotations

from conftest import create_space, dish_payload, register
from fastapi.testclient import TestClient


def test_register_session_profile_and_logout(client: TestClient) -> None:
    response = client.post(
        "/api/v1/auth/register",
        json={"email": "Cook@Example.com", "password": "dessert-pass-123", "nickname": "小半"},
    )
    assert response.status_code == 201
    assert response.json()["user"]["email"] == "cook@example.com"
    cookie = response.headers["set-cookie"].lower()
    assert "httponly" in cookie and "samesite=lax" in cookie
    assert client.get("/api/v1/auth/me").json()["spaces"] == []

    duplicate = client.post(
        "/api/v1/auth/register",
        json={"email": "cook@example.com", "password": "another-pass-123", "nickname": "重复"},
    )
    assert duplicate.status_code == 409
    assert duplicate.json()["code"] == "EMAIL_TAKEN"

    renamed = client.patch("/api/v1/auth/me", json={"nickname": "半勺"})
    assert renamed.status_code == 200
    assert renamed.json()["user"]["nickname"] == "半勺"

    assert client.post("/api/v1/auth/logout").status_code == 204
    unauth = client.get("/api/v1/auth/me")
    assert unauth.status_code == 401
    assert unauth.headers["content-type"].startswith("application/problem+json")
    assert unauth.json()["code"] == "UNAUTHENTICATED"

    wrong = client.post(
        "/api/v1/auth/login",
        json={"email": "cook@example.com", "password": "wrong-password"},
    )
    assert wrong.status_code == 401
    assert wrong.json()["code"] == "INVALID_CREDENTIALS"

    login = client.post(
        "/api/v1/auth/login",
        json={"email": "cook@example.com", "password": "dessert-pass-123"},
    )
    assert login.status_code == 200
    assert client.get("/api/v1/auth/me").status_code == 200


def test_invite_lifecycle_member_limit_and_isolation(client: TestClient) -> None:
    register(client, "a@example.com", "小半")
    space = create_space(client)
    space_id = space["id"]
    old_token = client.post(f"/api/v1/spaces/{space_id}/invites").json()["token"]
    invite = client.post(f"/api/v1/spaces/{space_id}/invites")
    assert invite.status_code == 201
    new_token = invite.json()["token"]
    assert invite.json()["invite_url"].endswith(f"/invite/{new_token}")

    assert client.post("/api/v1/auth/logout").status_code == 204
    register(client, "b@example.com", "阿勺")
    old = client.post("/api/v1/invites/accept", json={"token": old_token})
    assert old.status_code == 400
    assert old.json()["code"] == "INVITE_INVALID"
    joined = client.post("/api/v1/invites/accept", json={"token": new_token})
    assert joined.status_code == 200
    assert joined.json()["member_count"] == 2
    assert client.post("/api/v1/invites/accept", json={"token": new_token}).status_code == 200
    assert client.post(f"/api/v1/spaces/{space_id}/invites").status_code == 403

    assert client.post("/api/v1/auth/logout").status_code == 204
    register(client, "c@example.com", "第三人")
    third = client.post(f"/api/v1/spaces/{space_id}/invites")
    assert third.status_code == 404
    assert client.get(f"/api/v1/spaces/{space_id}/overview").status_code == 404
    assert client.post("/api/v1/auth/logout").status_code == 204

    client.post(
        "/api/v1/auth/login",
        json={"email": "a@example.com", "password": "dessert-pass-123"},
    )
    full = client.post(f"/api/v1/spaces/{space_id}/invites")
    assert full.status_code == 409
    assert full.json()["code"] == "SPACE_FULL"
    duplicate_name = client.request(
        "DELETE",
        f"/api/v1/spaces/{space_id}",
        json={"confirm_name": "不是这个名字"},
    )
    assert duplicate_name.status_code == 422


def test_leaving_deletes_only_own_tastings(client: TestClient) -> None:
    register(client, "a@example.com", "小半")
    space = create_space(client)
    space_id = space["id"]
    token = client.post(f"/api/v1/spaces/{space_id}/invites").json()["token"]
    client.post("/api/v1/auth/logout")
    register(client, "b@example.com", "阿勺")
    client.post("/api/v1/invites/accept", json={"token": token})
    dish = client.post(f"/api/v1/spaces/{space_id}/dishes", json=dish_payload()).json()
    version_id = dish["current_version"]["id"]
    assert (
        client.put(
            f"/api/v1/versions/{version_id}/tastings/me",
            json={"score": 5, "would_repeat": True, "note": "B 评分"},
        ).status_code
        == 200
    )
    assert client.post("/api/v1/auth/logout").status_code == 204
    client.post(
        "/api/v1/auth/login",
        json={"email": "a@example.com", "password": "dessert-pass-123"},
    )
    assert (
        client.put(
            f"/api/v1/versions/{version_id}/tastings/me",
            json={"score": 3, "would_repeat": False, "note": "A 评分"},
        ).status_code
        == 200
    )
    left = client.post("/api/v1/auth/logout")
    assert left.status_code == 204
    client.post(
        "/api/v1/auth/login",
        json={"email": "b@example.com", "password": "dessert-pass-123"},
    )
    assert client.delete(f"/api/v1/spaces/{space_id}/members/me").status_code == 204
    client.post("/api/v1/auth/logout")
    client.post(
        "/api/v1/auth/login",
        json={"email": "a@example.com", "password": "dessert-pass-123"},
    )
    detail = client.get(f"/api/v1/dishes/{dish['id']}").json()
    assert len(detail["selected_version"]["tastings"]) == 1
    assert detail["selected_version"]["tastings"][0]["nickname"] == "小半"
