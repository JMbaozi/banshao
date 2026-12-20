from __future__ import annotations

from collections.abc import Generator
from pathlib import Path
from typing import Any

import pytest
from fastapi.testclient import TestClient

from app.core.config import Settings
from app.main import create_app


@pytest.fixture
def client(tmp_path: Path) -> Generator[TestClient, None, None]:
    settings = Settings(
        app_env="test",
        app_base_url="http://testserver",
        database_url=f"sqlite:///{(tmp_path / 'test.db').as_posix()}",
        upload_dir=tmp_path / "uploads",
        cookie_secure=False,
        allowed_origins="http://testserver",
    )
    with TestClient(create_app(settings)) as test_client:
        yield test_client


def register(
    client: TestClient, email: str, nickname: str, password: str = "dessert-pass-123"
) -> dict[str, Any]:
    response = client.post(
        "/api/v1/auth/register",
        json={"email": email, "nickname": nickname, "password": password},
    )
    assert response.status_code == 201, response.text
    return response.json()


def create_space(client: TestClient, name: str = "我们的厨房") -> dict[str, Any]:
    response = client.post("/api/v1/spaces", json={"name": name})
    assert response.status_code == 201, response.text
    return response.json()


def dish_payload(
    name: str = "微波炉巧克力蛋糕",
    *,
    outcome: str = "partial",
    equipment: list[str] | None = None,
    time_minutes: int = 15,
) -> dict[str, Any]:
    return {
        "name": name,
        "status": "experiment",
        "tags": ["微波炉", "甜品", "甜品"],
        "first_version": {
            "source_type": "adapted",
            "source_name": "某个微波炉蛋糕教程",
            "source_url": "https://example.com/recipe",
            "change_summary": "糖减到 30g，微波炉 700W 3 分钟。",
            "outcome": outcome,
            "result_note": "中间有点湿。",
            "next_change": "多转 20 秒。",
            "ingredients": [
                {"name": "鸡蛋", "amount": "2", "unit": "个", "note": None},
                {"name": "可可粉", "amount": "20", "unit": "g", "note": "过筛"},
            ],
            "steps": [
                {"text": "搅匀。", "duration_min": 2, "tip": None},
                {"text": "微波加热。", "duration_min": 3, "tip": "中途搅拌。"},
            ],
            "equipment": equipment or ["microwave"],
            "equipment_params": [{"equipment": "microwave", "setting": "700W，3 分钟"}],
            "time_minutes": time_minutes,
            "servings": 2,
            "media_ids": [],
            "tasting": {"score": 4, "would_repeat": True, "note": "偏湿润，但味道不错。"},
        },
    }
