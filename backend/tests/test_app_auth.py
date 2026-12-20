from __future__ import annotations

from typing import Any

from fastapi.testclient import TestClient

DEVICE = {
    "install_id": "b9de77c3-89d3-4c2e-ae0e-8b2e7257de48",
    "name": "Pixel 9",
    "platform": "android",
    "app_version": "0.1.0",
}


def _register_app(client: TestClient, email: str = "android@example.com") -> dict[str, Any]:
    response = client.post(
        "/api/v1/auth/app/register",
        json={
            "email": email,
            "password": "dessert-pass-123",
            "nickname": "小半",
            "device": DEVICE,
        },
    )
    assert response.status_code == 201, response.text
    return response.json()


def _bearer(token: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {token}"}


def test_app_register_login_and_me_do_not_require_cookies(client: TestClient) -> None:
    registered = _register_app(client)
    assert registered["token_type"] == "Bearer"
    assert registered["user"]["email"] == "android@example.com"
    assert registered["spaces"] == []
    assert len(client.cookies) == 0

    headers = _bearer(registered["access_token"])
    me = client.get("/api/v1/auth/me", headers=headers)
    assert me.status_code == 200
    assert me.json()["user"]["nickname"] == "小半"

    created = client.post("/api/v1/spaces", json={"name": "安卓联调厨房"}, headers=headers)
    assert created.status_code == 201
    assert created.json()["name"] == "安卓联调厨房"
    assert client.get("/api/v1/auth/me").status_code == 401

    duplicate = client.post(
        "/api/v1/auth/app/register",
        json={
            "email": "android@example.com",
            "password": "dessert-pass-123",
            "nickname": "重复",
            "device": DEVICE,
        },
    )
    assert duplicate.status_code == 409
    assert duplicate.json()["code"] == "EMAIL_TAKEN"

    wrong = client.post(
        "/api/v1/auth/app/login",
        json={
            "email": "android@example.com",
            "password": "wrong-password",
            "device": DEVICE,
        },
    )
    assert wrong.status_code == 401
    assert wrong.json()["code"] == "INVALID_CREDENTIALS"

    logged_in = client.post(
        "/api/v1/auth/app/login",
        json={
            "email": "android@example.com",
            "password": "dessert-pass-123",
            "device": {**DEVICE, "name": "第二台设备"},
        },
    )
    assert logged_in.status_code == 200
    assert len(logged_in.json()["spaces"]) == 1
    assert client.get("/api/v1/auth/me", headers=headers).status_code == 200


def test_refresh_rotates_tokens_and_reuse_revokes_family(client: TestClient) -> None:
    registered = _register_app(client)
    old_access = registered["access_token"]
    old_refresh = registered["refresh_token"]

    refreshed = client.post("/api/v1/auth/app/refresh", json={"refresh_token": old_refresh})
    assert refreshed.status_code == 200, refreshed.text
    new_pair = refreshed.json()
    assert new_pair["access_token"] != old_access
    assert new_pair["refresh_token"] != old_refresh
    assert client.get("/api/v1/auth/me", headers=_bearer(old_access)).status_code == 401
    assert (
        client.get("/api/v1/auth/me", headers=_bearer(new_pair["access_token"])).status_code == 200
    )

    reused = client.post("/api/v1/auth/app/refresh", json={"refresh_token": old_refresh})
    assert reused.status_code == 401
    assert reused.json()["code"] == "REFRESH_REUSED"
    revoked = client.get("/api/v1/auth/me", headers=_bearer(new_pair["access_token"]))
    assert revoked.status_code == 401
    assert revoked.json()["code"] == "TOKEN_INVALID"


def test_app_logout_and_logout_all(client: TestClient) -> None:
    first = _register_app(client, "sessions@example.com")
    second = client.post(
        "/api/v1/auth/app/login",
        json={
            "email": "sessions@example.com",
            "password": "dessert-pass-123",
            "device": {**DEVICE, "install_id": "c6f34aca-12e9-4f66-b1cb-0f70d2b6db4b"},
        },
    ).json()

    assert (
        client.post("/api/v1/auth/app/logout", headers=_bearer(first["access_token"])).status_code
        == 204
    )
    assert client.get("/api/v1/auth/me", headers=_bearer(first["access_token"])).status_code == 401
    assert client.get("/api/v1/auth/me", headers=_bearer(second["access_token"])).status_code == 200

    third = client.post(
        "/api/v1/auth/app/login",
        json={
            "email": "sessions@example.com",
            "password": "dessert-pass-123",
            "device": {**DEVICE, "install_id": "35848ed6-85ef-4669-8065-1077b378ef9f"},
        },
    ).json()
    logout_all = client.post(
        "/api/v1/auth/app/logout-all",
        json={"keep_current": True},
        headers=_bearer(third["access_token"]),
    )
    assert logout_all.status_code == 204
    assert client.get("/api/v1/auth/me", headers=_bearer(second["access_token"])).status_code == 401
    assert client.get("/api/v1/auth/me", headers=_bearer(third["access_token"])).status_code == 200


def test_password_change_preserves_current_app_device_only(client: TestClient) -> None:
    current = _register_app(client, "password@example.com")
    other = client.post(
        "/api/v1/auth/app/login",
        json={
            "email": "password@example.com",
            "password": "dessert-pass-123",
            "device": {**DEVICE, "install_id": "36fb3633-4698-4b0c-86df-aa88f9793743"},
        },
    ).json()
    web = client.post(
        "/api/v1/auth/login",
        json={"email": "password@example.com", "password": "dessert-pass-123"},
    )
    assert web.status_code == 200

    changed = client.post(
        "/api/v1/auth/change-password",
        json={
            "current_password": "dessert-pass-123",
            "new_password": "new-dessert-pass-456",
        },
        headers=_bearer(current["access_token"]),
    )
    assert changed.status_code == 204
    assert client.get("/api/v1/auth/me").status_code == 401
    assert client.get("/api/v1/auth/me", headers=_bearer(other["access_token"])).status_code == 401
    assert (
        client.get("/api/v1/auth/me", headers=_bearer(current["access_token"])).status_code == 200
    )


def test_malformed_bearer_never_falls_back_to_cookie(client: TestClient) -> None:
    client.post(
        "/api/v1/auth/register",
        json={
            "email": "cookie@example.com",
            "password": "dessert-pass-123",
            "nickname": "网页用户",
        },
    )
    assert client.get("/api/v1/auth/me").status_code == 200
    invalid = client.get("/api/v1/auth/me", headers={"Authorization": "Bearer not-a-token"})
    assert invalid.status_code == 401
    assert invalid.json()["code"] == "TOKEN_INVALID"
    malformed = client.get("/api/v1/auth/me", headers={"Authorization": "Basic abc"})
    assert malformed.status_code == 401
    assert malformed.json()["code"] == "TOKEN_INVALID"
