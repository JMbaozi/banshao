"""create P0 schema

Revision ID: 20261220_0001
Revises:
Create Date: 2026-12-20
"""

from __future__ import annotations

from collections.abc import Sequence

from alembic import op
from app import models as _models  # noqa: F401
from app.db.base import Base

P0_TABLES = (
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
)

revision: str = "20261220_0001"
down_revision: str | None = None
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    Base.metadata.create_all(
        bind=op.get_bind(),
        tables=[Base.metadata.tables[name] for name in P0_TABLES],
    )


def downgrade() -> None:
    Base.metadata.drop_all(
        bind=op.get_bind(),
        tables=[Base.metadata.tables[name] for name in reversed(P0_TABLES)],
    )
