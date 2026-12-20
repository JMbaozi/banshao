"""add native app token authentication

Revision ID: 20261220_0002
Revises: 20261220_0001
Create Date: 2026-12-20
"""

from __future__ import annotations

from collections.abc import Sequence

import sqlalchemy as sa

from alembic import op

revision: str = "20261220_0002"
down_revision: str | None = "20261220_0001"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    op.create_table(
        "app_token_families",
        sa.Column("id", sa.String(length=36), nullable=False),
        sa.Column("user_id", sa.String(length=36), nullable=False),
        sa.Column("install_id_hash", sa.String(length=64), nullable=False),
        sa.Column("device_name", sa.String(length=80), nullable=False),
        sa.Column("platform", sa.String(length=16), nullable=False),
        sa.Column("app_version", sa.String(length=32), nullable=False),
        sa.Column("created_at", sa.DateTime(), nullable=False),
        sa.Column("last_used_at", sa.DateTime(), nullable=False),
        sa.Column("revoked_at", sa.DateTime(), nullable=True),
        sa.Column("revoke_reason", sa.String(length=32), nullable=True),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index("ix_app_token_families_user_id", "app_token_families", ["user_id"])
    op.create_index("ix_app_token_families_last_used_at", "app_token_families", ["last_used_at"])
    op.create_table(
        "app_access_tokens",
        sa.Column("token_hash", sa.String(length=64), nullable=False),
        sa.Column("family_id", sa.String(length=36), nullable=False),
        sa.Column("expires_at", sa.DateTime(), nullable=False),
        sa.Column("created_at", sa.DateTime(), nullable=False),
        sa.ForeignKeyConstraint(["family_id"], ["app_token_families.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("token_hash"),
    )
    op.create_index("ix_app_access_tokens_family_id", "app_access_tokens", ["family_id"])
    op.create_index("ix_app_access_tokens_expires_at", "app_access_tokens", ["expires_at"])
    op.create_table(
        "app_refresh_tokens",
        sa.Column("id", sa.String(length=36), nullable=False),
        sa.Column("family_id", sa.String(length=36), nullable=False),
        sa.Column("token_hash", sa.String(length=64), nullable=False),
        sa.Column("expires_at", sa.DateTime(), nullable=False),
        sa.Column("used_at", sa.DateTime(), nullable=True),
        sa.Column("created_at", sa.DateTime(), nullable=False),
        sa.ForeignKeyConstraint(["family_id"], ["app_token_families.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("token_hash"),
    )
    op.create_index("ix_app_refresh_tokens_family_id", "app_refresh_tokens", ["family_id"])
    op.create_index("ix_app_refresh_tokens_expires_at", "app_refresh_tokens", ["expires_at"])


def downgrade() -> None:
    op.drop_index("ix_app_refresh_tokens_expires_at", table_name="app_refresh_tokens")
    op.drop_index("ix_app_refresh_tokens_family_id", table_name="app_refresh_tokens")
    op.drop_table("app_refresh_tokens")
    op.drop_index("ix_app_access_tokens_expires_at", table_name="app_access_tokens")
    op.drop_index("ix_app_access_tokens_family_id", table_name="app_access_tokens")
    op.drop_table("app_access_tokens")
    op.drop_index("ix_app_token_families_last_used_at", table_name="app_token_families")
    op.drop_index("ix_app_token_families_user_id", table_name="app_token_families")
    op.drop_table("app_token_families")
