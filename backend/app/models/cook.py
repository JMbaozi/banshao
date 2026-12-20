from __future__ import annotations

from datetime import datetime

from sqlalchemy import DateTime, ForeignKey, Index, String, Text
from sqlalchemy.orm import Mapped, mapped_column

from app.core.security import utcnow
from app.db.base import Base


class CookLog(Base):
    __tablename__ = "cook_logs"
    __table_args__ = (
        Index("ix_cook_logs_space_cooked", "space_id", "cooked_at"),
        Index("ix_cook_logs_dish_cooked", "dish_id", "cooked_at"),
        Index("ix_cook_logs_version_id", "version_id"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    space_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("spaces.id", ondelete="CASCADE"), nullable=False
    )
    dish_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("dishes.id", ondelete="CASCADE"), nullable=False
    )
    version_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("dish_versions.id", ondelete="CASCADE"), nullable=False
    )
    cooked_by: Mapped[str] = mapped_column(String(36), ForeignKey("users.id"), nullable=False)
    cooked_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
    note: Mapped[str | None] = mapped_column(Text)
    created_at: Mapped[datetime] = mapped_column(DateTime, default=utcnow, nullable=False)
