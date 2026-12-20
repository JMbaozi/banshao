from __future__ import annotations

import io
from pathlib import Path

from conftest import create_space, dish_payload, register
from fastapi.testclient import TestClient
from PIL import Image


def _png(color: tuple[int, int, int] = (180, 70, 35)) -> bytes:
    output = io.BytesIO()
    Image.new("RGB", (320, 240), color).save(output, "PNG")
    return output.getvalue()


def test_media_processing_and_authorized_access(client: TestClient, tmp_path: Path) -> None:
    register(client, "a@example.com", "小半")
    space_id = create_space(client)["id"]
    upload = client.post(
        f"/api/v1/spaces/{space_id}/media",
        files={"file": ("cake.png", _png(), "image/png")},
    )
    assert upload.status_code == 201, upload.text
    media = upload.json()
    assert media["mime_type"] == "image/webp"
    full = client.get(media["url"])
    assert full.status_code == 200
    assert full.headers["cache-control"] == "private, no-store"
    with Image.open(io.BytesIO(full.content)) as image:
        assert image.format == "WEBP"
        assert image.size == (320, 240)
    thumb = client.get(media["thumb_url"])
    assert thumb.status_code == 200

    created = client.post(
        f"/api/v1/spaces/{space_id}/dishes",
        json={
            **dish_payload(),
            "first_version": {
                **dish_payload()["first_version"],
                "media_ids": [media["id"]],
            },
        },
    )
    assert created.status_code == 201
    assert created.json()["cover_url"] == media["thumb_url"]
    assert created.json()["selected_version"]["media"][0]["id"] == media["id"]

    invalid = client.post(
        f"/api/v1/spaces/{space_id}/media",
        files={"file": ("fake.png", b"not an image", "image/png")},
    )
    assert invalid.status_code == 422
    assert invalid.json()["code"] == "INVALID_IMAGE"
    svg = client.post(
        f"/api/v1/spaces/{space_id}/media",
        files={"file": ("xss.svg", b"<svg></svg>", "image/svg+xml")},
    )
    assert svg.status_code == 422
    cookies = dict(client.cookies)
    client.cookies.clear()
    assert client.get(media["url"]).status_code == 401
    client.cookies.update(cookies)


def test_tonight_filters_exclusion_and_weights(client: TestClient) -> None:
    register(client, "a@example.com", "小半")
    space_id = create_space(client)["id"]
    for index in range(4):
        response = client.post(
            f"/api/v1/spaces/{space_id}/dishes",
            json=dish_payload(
                f"菜 {index}",
                equipment=["oven"] if index == 3 else ["microwave"],
                time_minutes=45 if index == 2 else 15,
            ),
        )
        assert response.status_code == 201
    broad = client.get(f"/api/v1/spaces/{space_id}/tonight", params={"count": 2}).json()
    assert len(broad["items"]) == 2
    assert len({item["dish"]["id"] for item in broad["items"]}) == 2
    first_ids = {item["dish"]["id"] for item in broad["items"]}
    next_round = client.get(
        f"/api/v1/spaces/{space_id}/tonight",
        params={"count": 2, "exclude": ",".join(first_ids)},
    ).json()
    assert not first_ids & {item["dish"]["id"] for item in next_round["items"]}

    filtered = client.get(
        f"/api/v1/spaces/{space_id}/tonight",
        params={"equipment": "microwave", "max_minutes": 30, "count": 5},
    ).json()
    assert len(filtered["items"]) == 2
    assert all("equipment_match" in item["reason_codes"] for item in filtered["items"])
    assert all("time_match" in item["reason_codes"] for item in filtered["items"])
    strict = client.get(
        f"/api/v1/spaces/{space_id}/tonight",
        params={"equipment": "air_fryer"},
    ).json()
    assert strict["items"] == []
