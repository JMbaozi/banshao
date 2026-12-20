from __future__ import annotations

import json
import random
from datetime import UTC, datetime
from typing import Any

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.security import utcnow
from app.models import CookLog, Dish, DishVersion, Space, SpaceMember, Tasting, VersionMedia
from app.services.dish_service import _member_for_space
from app.services.serializers import cook_log_view, dish_card, media_url

EQUIPMENT_LABELS = {
    "stove": "灶台",
    "microwave": "微波炉",
    "oven": "烤箱",
    "air_fryer": "空气炸锅",
    "no_cook": "免开火",
    "other": "其他",
}


def _utc(value: datetime) -> datetime:
    return value.replace(tzinfo=UTC) if value.tzinfo is None else value.astimezone(UTC)


def overview(db: Session, space_id: str, user_id: str) -> dict[str, object]:
    _member_for_space(db, space_id, user_id)
    space = db.get(Space, space_id)
    assert space is not None
    dishes = db.scalars(select(Dish).where(Dish.space_id == space_id)).all()
    active_ids = [item.id for item in dishes if item.status != "archived"]
    versions_count = 0
    failed_count = 0
    if active_ids:
        versions_count = int(
            db.scalar(
                select(func.count())
                .select_from(DishVersion)
                .where(DishVersion.dish_id.in_(active_ids))
            )
            or 0
        )
        failed_count = int(
            db.scalar(
                select(func.count())
                .select_from(DishVersion)
                .where(
                    DishVersion.dish_id.in_(active_ids),
                    DishVersion.outcome == "failed",
                )
            )
            or 0
        )
    now = utcnow()
    month_start = now.replace(day=1, hour=0, minute=0, second=0, microsecond=0)
    cooked_this_month = int(
        db.scalar(
            select(func.count())
            .select_from(CookLog)
            .where(CookLog.space_id == space_id, CookLog.cooked_at >= month_start)
        )
        or 0
    )
    active = [item for item in dishes if item.status != "archived"]
    experiments = sorted(
        [item for item in active if item.status == "experiment"],
        key=lambda item: item.updated_at,
        reverse=True,
    )[:5]
    remakes = sorted(
        [item for item in active if item.status == "remake"],
        key=lambda item: item.updated_at,
        reverse=True,
    )[:5]
    recent_updates = sorted(active, key=lambda item: item.updated_at, reverse=True)[:5]
    logs = db.scalars(
        select(CookLog)
        .where(CookLog.space_id == space_id)
        .order_by(CookLog.cooked_at.desc())
        .limit(5)
    ).all()
    return {
        "space": {
            "id": space.id,
            "name": space.name,
            "member_count": int(
                db.scalar(
                    select(func.count())
                    .select_from(SpaceMember)
                    .where(SpaceMember.space_id == space_id)
                )
                or 0
            ),
        },
        "counts": {
            "dishes": len(active),
            "versions": versions_count,
            "failed_versions": failed_count,
            "cooked_this_month": cooked_this_month,
        },
        "recent_experiments": [dish_card(db, item, user_id) for item in experiments],
        "want_to_remake": [dish_card(db, item, user_id) for item in remakes],
        "recent_cook_logs": [cook_log_view(db, item) for item in logs],
        "recent_updates": [dish_card(db, item, user_id) for item in recent_updates],
    }


def _weight(
    db: Session, dish: Dish, version: DishVersion, now: datetime
) -> tuple[float, list[str], dict[str, Any]]:
    scores = db.scalars(select(Tasting.score).where(Tasting.version_id == version.id)).all()
    avg = sum(scores) / len(scores) if scores else 0.0
    last_cooked = db.scalar(select(func.max(CookLog.cooked_at)).where(CookLog.dish_id == dish.id))
    base = 3.0 if version.outcome in {"success", "partial"} else 2.0
    rating_bonus = avg * 0.8 if scores else 0.0
    status_bonus = 1.2 if dish.status == "signature" else 0.3
    reason_codes: list[str] = []
    if not scores:
        freshness = 0.8
        reason_codes.append("never_cooked")
    else:
        reason_codes.append("rated")
    if last_cooked is None:
        freshness = 0.8
        if "never_cooked" not in reason_codes:
            reason_codes.append("never_cooked")
    else:
        days = (now - _utc(last_cooked)).total_seconds() / 86400
        if days <= 3:
            freshness = -1.2
        elif days <= 7:
            freshness = -0.5
        elif days <= 14:
            freshness = 0.0
        else:
            freshness = 0.6
    weight = max(0.2, base + rating_bonus + status_bonus + freshness)
    info = {"scores": scores, "average": avg, "last_cooked": last_cooked}
    return weight, reason_codes, info


def _weighted_order(
    candidates: list[tuple[Dish, DishVersion]],
    db: Session,
    now: datetime,
    rng: random.Random,
) -> list[tuple[Dish, DishVersion, list[str], dict[str, Any]]]:
    scored = []
    for dish, version in candidates:
        weight, reasons, info = _weight(db, dish, version, now)
        key = rng.random() ** (1.0 / weight)
        scored.append((key, dish, version, reasons, info))
    scored.sort(key=lambda item: item[0], reverse=True)
    return [(dish, version, reasons, info) for _, dish, version, reasons, info in scored]


def tonight(
    db: Session,
    space_id: str,
    user_id: str,
    *,
    count: int,
    equipment: str | None,
    max_minutes: int | None,
    include_experiment: bool,
    exclude: list[str],
    rng: random.Random | None = None,
) -> dict[str, object]:
    _member_for_space(db, space_id, user_id)
    now = utcnow()
    allowed_status = {"signature", "experiment"} if include_experiment else {"signature"}
    rows = db.execute(
        select(Dish, DishVersion)
        .join(DishVersion, DishVersion.id == Dish.current_version_id)
        .where(
            Dish.space_id == space_id,
            Dish.status.in_(allowed_status),
            DishVersion.outcome.in_(["success", "partial", "untested"]),
        )
    ).all()
    candidates: list[tuple[Dish, DishVersion]] = []
    for dish, version in rows:
        equipment_data = json.loads(version.equipment_json)
        if equipment and equipment not in equipment_data:
            continue
        if max_minutes is not None and (
            version.time_minutes is None or version.time_minutes > max_minutes
        ):
            continue
        candidates.append((dish, version))
    shuffled = _weighted_order(candidates, db, now, rng or random.SystemRandom())
    excluded_set = set(exclude)
    fresh = [item for item in shuffled if item[0].id not in excluded_set]
    repeats = [item for item in shuffled if item[0].id in excluded_set]
    chosen = (fresh + repeats)[:count]
    items: list[dict[str, object]] = []
    for dish, version, _reason_codes, info in chosen:
        version_equipment = json.loads(version.equipment_json)
        reason_parts: list[str] = []
        codes: list[str] = []
        if equipment and equipment in version_equipment:
            reason_parts.append(EQUIPMENT_LABELS.get(equipment, equipment))
            codes.append("equipment_match")
        elif version_equipment:
            reason_parts.append(
                "、".join(EQUIPMENT_LABELS.get(item, item) for item in version_equipment)
            )
        if version.time_minutes:
            reason_parts.append(f"{version.time_minutes} 分钟")
            if max_minutes is not None:
                codes.append("time_match")
        scores = info["scores"]
        if len(scores) >= 2 and min(scores) >= 4:
            reason_parts.append(f"你们上次一个给 {scores[0]} 分、一个给 {scores[1]} 分")
            codes.append("both_liked")
        elif scores and info["average"] >= 4:
            reason_parts.append(f"上次试吃 {info['average']:.1f} 分")
            codes.append("rated")
        elif not scores:
            reason_parts.append("还没试过，今晚开个盲盒")
            codes.append("never_cooked")
        if dish.status == "signature":
            codes.append("signature")
        first_media_id = db.scalar(
            select(VersionMedia.media_id)
            .where(VersionMedia.version_id == version.id)
            .order_by(VersionMedia.sort_order)
            .limit(1)
        )
        if dish.cover_media_id:
            cover_url = media_url(dish.cover_media_id, "thumb")
        elif first_media_id:
            cover_url = media_url(first_media_id, "thumb")
        else:
            cover_url = None
        items.append(
            {
                "dish": {
                    "id": dish.id,
                    "name": dish.name,
                    "status": dish.status,
                    "cover_url": cover_url,
                    "current_version_id": version.id,
                },
                "version_id": version.id,
                "version_no": version.version_no,
                "outcome": version.outcome,
                "reason": " · ".join(reason_parts),
                "reason_codes": codes,
                "tags": json.loads(dish.tags_json),
            }
        )
    return {
        "items": items,
        "applied_filters": {
            "equipment": equipment,
            "max_minutes": max_minutes,
            "include_experiment": include_experiment,
            "exclude_count": len(excluded_set),
        },
    }
