from __future__ import annotations

from datetime import datetime

from sqlalchemy import (
    CheckConstraint,
    DateTime,
    ForeignKey,
    Index,
    Integer,
    String,
    Text,
    UniqueConstraint,
)
from sqlalchemy.orm import Mapped, mapped_column

from app.core.security import utcnow
from app.db.base import Base


class Dish(Base):
    __tablename__ = "dishes"
    __table_args__ = (
        CheckConstraint(
            "status IN ('signature','experiment','remake','archived')",
            name="ck_dishes_status",
        ),
        Index("ix_dishes_space_status_updated", "space_id", "status", "updated_at"),
        Index("ix_dishes_space_updated", "space_id", "updated_at"),
        Index("ix_dishes_space_current", "space_id", "current_version_id"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    space_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("spaces.id", ondelete="CASCADE"), nullable=False
    )
    name: Mapped[str] = mapped_column(String(60), nullable=False)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="experiment")
    tags_json: Mapped[str] = mapped_column(Text, nullable=False, default="[]")
    cover_media_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("media.id", ondelete="SET NULL")
    )
    current_version_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("dish_versions.id", ondelete="SET NULL")
    )
    created_by: Mapped[str] = mapped_column(String(36), ForeignKey("users.id"), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
    updated_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
    archived_at: Mapped[datetime | None] = mapped_column(DateTime)
    revision: Mapped[int] = mapped_column(Integer, nullable=False, default=1)


class DishVersion(Base):
    __tablename__ = "dish_versions"
    __table_args__ = (
        CheckConstraint("version_no >= 1", name="ck_dish_versions_no"),
        CheckConstraint("source_type IN ('original','adapted')", name="ck_dish_versions_source"),
        CheckConstraint(
            "outcome IN ('untested','success','partial','failed')",
            name="ck_dish_versions_outcome",
        ),
        CheckConstraint(
            "time_minutes IS NULL OR (time_minutes BETWEEN 1 AND 1440)",
            name="ck_dish_versions_time",
        ),
        CheckConstraint(
            "servings IS NULL OR (servings BETWEEN 1 AND 20)", name="ck_versions_servings"
        ),
        UniqueConstraint("dish_id", "version_no", name="uq_dish_versions_number"),
        Index("ix_versions_dish_no", "dish_id", "version_no"),
        Index("ix_versions_dish_outcome", "dish_id", "outcome"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    dish_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("dishes.id", ondelete="CASCADE"), nullable=False
    )
    version_no: Mapped[int] = mapped_column(Integer, nullable=False)
    version_title: Mapped[str | None] = mapped_column(String(60))
    source_type: Mapped[str] = mapped_column(String(16), nullable=False)
    source_name: Mapped[str | None] = mapped_column(String(80))
    source_url: Mapped[str | None] = mapped_column(String(500))
    change_summary: Mapped[str] = mapped_column(String(300), nullable=False)
    outcome: Mapped[str] = mapped_column(String(16), nullable=False)
    result_note: Mapped[str | None] = mapped_column(Text)
    next_change: Mapped[str | None] = mapped_column(String(500))
    ingredients_json: Mapped[str] = mapped_column(Text, nullable=False, default="[]")
    steps_json: Mapped[str] = mapped_column(Text, nullable=False, default="[]")
    equipment_json: Mapped[str] = mapped_column(Text, nullable=False, default="[]")
    equipment_params_json: Mapped[str] = mapped_column(Text, nullable=False, default="[]")
    time_minutes: Mapped[int | None] = mapped_column(Integer)
    servings: Mapped[int | None] = mapped_column(Integer)
    created_by: Mapped[str] = mapped_column(String(36), ForeignKey("users.id"), nullable=False)
    based_on_version_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("dish_versions.id", ondelete="SET NULL")
    )
    created_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
    updated_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
    revision: Mapped[int] = mapped_column(Integer, nullable=False, default=1)


class Tasting(Base):
    __tablename__ = "tastings"
    __table_args__ = (
        CheckConstraint("score BETWEEN 1 AND 5", name="ck_tastings_score"),
        CheckConstraint("would_repeat IS NULL OR would_repeat IN (0,1)", name="ck_tastings_repeat"),
        UniqueConstraint("version_id", "user_id", name="uq_tastings_version_user"),
        Index("ix_tastings_version_id", "version_id"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    version_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("dish_versions.id", ondelete="CASCADE"), nullable=False
    )
    user_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("users.id", ondelete="CASCADE"), nullable=False
    )
    score: Mapped[int] = mapped_column(Integer, nullable=False)
    would_repeat: Mapped[int | None] = mapped_column(Integer)
    note: Mapped[str | None] = mapped_column(Text)
    created_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
    updated_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)


class VersionMedia(Base):
    __tablename__ = "version_media"
    __table_args__ = (Index("ix_version_media_media_id", "media_id"),)

    version_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("dish_versions.id", ondelete="CASCADE"), primary_key=True
    )
    media_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("media.id", ondelete="CASCADE"), primary_key=True
    )
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    created_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
