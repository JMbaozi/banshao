from __future__ import annotations

from functools import lru_cache
from pathlib import Path

from pydantic import Field, field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

ROOT_DIR = Path(__file__).resolve().parents[3]


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=(ROOT_DIR / ".env", ROOT_DIR / "backend" / ".env"),
        env_file_encoding="utf-8",
        extra="ignore",
    )

    app_env: str = "development"
    app_base_url: str = "http://localhost:5173"
    database_url: str = f"sqlite:///{(ROOT_DIR / 'data' / 'banshao.db').as_posix()}"
    upload_dir: Path = ROOT_DIR / "data" / "uploads"
    backup_dir: Path = ROOT_DIR / "backups"
    session_ttl_days: int = Field(default=30, ge=1, le=365)
    app_access_ttl_minutes: int = Field(default=15, ge=1, le=120)
    app_refresh_ttl_days: int = Field(default=30, ge=1, le=180)
    session_cookie_name: str = "banshao_session"
    cookie_secure: bool = False
    max_upload_mb: int = Field(default=10, ge=1, le=100)
    max_image_pixels: int = Field(default=40_000_000, ge=1_000_000)
    allowed_origins: str = "http://localhost:5173,http://127.0.0.1:5173"

    @field_validator("app_env")
    @classmethod
    def validate_app_env(cls, value: str) -> str:
        normalized = value.strip().lower()
        if normalized not in {"development", "test", "production"}:
            raise ValueError("APP_ENV must be development, test, or production")
        return normalized

    @property
    def is_production(self) -> bool:
        return self.app_env == "production"

    @property
    def origins(self) -> list[str]:
        return [
            item.strip().rstrip("/") for item in self.allowed_origins.split(",") if item.strip()
        ]


@lru_cache
def get_settings() -> Settings:
    return Settings()
