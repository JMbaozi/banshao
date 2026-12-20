from __future__ import annotations

from collections.abc import Sequence
from datetime import UTC, datetime


def utc_iso(value: datetime) -> str:
    if value.tzinfo is None:
        value = value.replace(tzinfo=UTC)
    return value.astimezone(UTC).isoformat().replace("+00:00", "Z")


def page(items: Sequence[object], total: int, page_no: int, page_size: int) -> dict[str, object]:
    return {"items": list(items), "total": total, "page": page_no, "page_size": page_size}
