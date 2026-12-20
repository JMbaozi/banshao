from __future__ import annotations

import sqlite3
from pathlib import Path

from alembic.config import Config
from pytest import MonkeyPatch

from alembic import command
from app.core.config import get_settings


def test_initial_migration_creates_and_drops_full_p0_schema(
    tmp_path: Path, monkeypatch: MonkeyPatch
) -> None:
    backend = Path(__file__).resolve().parents[1]
    database = tmp_path / "migration.db"
    monkeypatch.setenv("DATABASE_URL", f"sqlite:///{database.as_posix()}")
    get_settings.cache_clear()
    config = Config(str(backend / "alembic.ini"))
    config.set_main_option("script_location", str(backend / "alembic"))
    try:
        command.upgrade(config, "head")
        with sqlite3.connect(database) as connection:
            tables = {
                row[0]
                for row in connection.execute("SELECT name FROM sqlite_master WHERE type='table'")
            }
        assert {
            "users",
            "sessions",
            "spaces",
            "space_members",
            "invites",
            "dishes",
            "dish_versions",
            "tastings",
            "media",
            "version_media",
            "cook_logs",
            "app_token_families",
            "app_access_tokens",
            "app_refresh_tokens",
            "alembic_version",
        } <= tables

        command.downgrade(config, "base")
        with sqlite3.connect(database) as connection:
            remaining = {
                row[0]
                for row in connection.execute("SELECT name FROM sqlite_master WHERE type='table'")
            }
        assert remaining <= {"alembic_version", "sqlite_sequence"}
    finally:
        get_settings.cache_clear()
