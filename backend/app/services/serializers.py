from __future__ import annotations

import json
from datetime import datetime

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models import (
    CookLog,
    Dish,
    DishVersion,
    Media,
    Space,
    SpaceMember,
    Tasting,
    User,
    VersionMedia,
)
from app.schemas.common import utc_iso


def media_url(media_id: str, variant: str = "full") -> str:
    return f"/api/v1/media/{media_id}?variant={variant}"


def media_asset(row: Media) -> dict[str, object]:
    return {
        "id": row.id,
        "url": media_url(row.id, "full"),
        "thumb_url": media_url(row.id, "thumb"),
        "width": row.width,
        "height": row.height,
        "mime_type": row.mime_type,
        "byte_size": row.byte_size,
        "created_at": utc_iso(row.created_at),
    }


def user_brief(row: User) -> dict[str, object]:
    return {"id": row.id, "nickname": row.nickname}


def user_public(row: User) -> dict[str, object]:
    return {"id": row.id, "nickname": row.nickname, "email": row.email}


def tasting_view(db: Session, row: Tasting, current_user_id: str) -> dict[str, object]:
    user = db.get(User, row.user_id)
    return {
        "id": row.id,
        "version_id": row.version_id,
        "user_id": row.user_id,
        "nickname": user.nickname if user else "已离开的成员",
        "score": row.score,
        "would_repeat": None if row.would_repeat is None else bool(row.would_repeat),
        "note": row.note,
        "is_me": row.user_id == current_user_id,
        "updated_at": utc_iso(row.updated_at),
    }


def version_tastings(db: Session, version_id: str, current_user_id: str) -> list[dict[str, object]]:
    rows = db.scalars(
        select(Tasting).where(Tasting.version_id == version_id).order_by(Tasting.created_at)
    ).all()
    return [tasting_view(db, row, current_user_id) for row in rows]


def _first_media_id(db: Session, version_id: str) -> str | None:
    return db.scalar(
        select(VersionMedia.media_id)
        .where(VersionMedia.version_id == version_id)
        .order_by(VersionMedia.sort_order)
        .limit(1)
    )


def version_summary(db: Session, row: DishVersion, current_user_id: str) -> dict[str, object]:
    creator = db.get(User, row.created_by)
    media_id = _first_media_id(db, row.id)
    return {
        "id": row.id,
        "dish_id": row.dish_id,
        "version_no": row.version_no,
        "version_title": row.version_title,
        "source_type": row.source_type,
        "source_name": row.source_name,
        "change_summary": row.change_summary,
        "outcome": row.outcome,
        "equipment": json.loads(row.equipment_json),
        "time_minutes": row.time_minutes,
        "servings": row.servings,
        "cover_url": media_url(media_id, "thumb") if media_id else None,
        "created_by": user_brief(creator)
        if creator
        else {"id": row.created_by, "nickname": "已离开的成员"},
        "based_on_version_id": row.based_on_version_id,
        "tastings": version_tastings(db, row.id, current_user_id),
        "created_at": utc_iso(row.created_at),
        "updated_at": utc_iso(row.updated_at),
        "revision": row.revision,
    }


def version_detail(db: Session, row: DishVersion, current_user_id: str) -> dict[str, object]:
    result = version_summary(db, row, current_user_id)
    media_rows = db.execute(
        select(Media)
        .join(VersionMedia, VersionMedia.media_id == Media.id)
        .where(VersionMedia.version_id == row.id)
        .order_by(VersionMedia.sort_order)
    ).scalars()
    result.update(
        {
            "source_url": row.source_url,
            "result_note": row.result_note,
            "next_change": row.next_change,
            "ingredients": json.loads(row.ingredients_json),
            "steps": json.loads(row.steps_json),
            "equipment_params": json.loads(row.equipment_params_json),
            "media": [media_asset(item) for item in media_rows],
        }
    )
    return result


def _cook_stats(db: Session, dish_id: str) -> tuple[datetime | None, int]:
    last_cooked, count = db.execute(
        select(func.max(CookLog.cooked_at), func.count(CookLog.id)).where(
            CookLog.dish_id == dish_id
        )
    ).one()
    return last_cooked, int(count)


def dish_card(db: Session, row: Dish, current_user_id: str) -> dict[str, object]:
    current = db.get(DishVersion, row.current_version_id) if row.current_version_id else None
    last_cooked, cook_count = _cook_stats(db, row.id)
    cover_url: str | None
    if row.cover_media_id:
        cover_url = media_url(row.cover_media_id, "thumb")
    elif current:
        first_media_id = _first_media_id(db, current.id)
        cover_url = media_url(first_media_id, "thumb") if first_media_id else None
    else:
        cover_url = None
    current_data: dict[str, object] | None = None
    if current:
        current_data = {
            "id": current.id,
            "version_no": current.version_no,
            "outcome": current.outcome,
            "change_summary": current.change_summary,
            "time_minutes": current.time_minutes,
            "equipment": json.loads(current.equipment_json),
            "tastings": version_tastings(db, current.id, current_user_id),
        }
    return {
        "id": row.id,
        "name": row.name,
        "status": row.status,
        "tags": json.loads(row.tags_json),
        "cover_url": cover_url,
        "current_version": current_data,
        "last_cooked_at": utc_iso(last_cooked) if last_cooked else None,
        "cook_count": cook_count,
        "created_at": utc_iso(row.created_at),
        "updated_at": utc_iso(row.updated_at),
        "revision": row.revision,
    }


def cook_log_view(db: Session, row: CookLog) -> dict[str, object]:
    dish = db.get(Dish, row.dish_id)
    version = db.get(DishVersion, row.version_id)
    cook = db.get(User, row.cooked_by)
    return {
        "id": row.id,
        "dish_id": row.dish_id,
        "dish_name": dish.name if dish else "已删除的菜",
        "version_id": row.version_id,
        "version_no": version.version_no if version else 0,
        "cooked_by": user_brief(cook)
        if cook
        else {"id": row.cooked_by, "nickname": "已离开的成员"},
        "cooked_at": utc_iso(row.cooked_at),
        "note": row.note,
        "created_at": utc_iso(row.created_at),
    }


def dish_detail(
    db: Session,
    row: Dish,
    current_user_id: str,
    selected_version_id: str | None = None,
) -> dict[str, object]:
    result = dish_card(db, row, current_user_id)
    versions = db.scalars(
        select(DishVersion)
        .where(DishVersion.dish_id == row.id)
        .order_by(DishVersion.version_no.desc())
    ).all()
    selected: DishVersion | None = None
    if selected_version_id:
        selected = next((item for item in versions if item.id == selected_version_id), None)
        if selected is None:
            from app.core.errors import AppError

            raise AppError(404, "NOT_FOUND", "找不到这个版本。")
    elif row.current_version_id:
        selected = next((item for item in versions if item.id == row.current_version_id), None)
    if selected is None and versions:
        selected = versions[0]
    logs = db.scalars(
        select(CookLog)
        .where(CookLog.dish_id == row.id)
        .order_by(CookLog.cooked_at.desc())
        .limit(10)
    ).all()
    result.update(
        {
            "archived_at": utc_iso(row.archived_at) if row.archived_at else None,
            "versions": [version_summary(db, item, current_user_id) for item in versions],
            "selected_version": (
                version_detail(db, selected, current_user_id) if selected is not None else None
            ),
            "cook_logs": [cook_log_view(db, item) for item in logs],
        }
    )
    return result


def space_summary(db: Session, row: Space, user_id: str) -> dict[str, object]:
    membership = db.get(SpaceMember, (row.id, user_id))
    count = db.scalar(
        select(func.count()).select_from(SpaceMember).where(SpaceMember.space_id == row.id)
    )
    return {
        "id": row.id,
        "name": row.name,
        "role": membership.role if membership else "member",
        "joined_at": utc_iso(membership.joined_at) if membership else utc_iso(row.created_at),
        "member_count": int(count or 0),
        "updated_at": utc_iso(row.updated_at),
    }


def space_detail(db: Session, row: Space) -> dict[str, object]:
    members = db.execute(
        select(SpaceMember, User)
        .join(User, User.id == SpaceMember.user_id)
        .where(SpaceMember.space_id == row.id)
        .order_by(SpaceMember.joined_at)
    ).all()
    return {
        "id": row.id,
        "name": row.name,
        "owner_id": row.owner_id,
        "members": [
            {
                "user_id": member.user_id,
                "nickname": user.nickname,
                "email": user.email,
                "role": member.role,
                "joined_at": utc_iso(member.joined_at),
            }
            for member, user in members
        ],
        "member_count": len(members),
        "created_at": utc_iso(row.created_at),
        "updated_at": utc_iso(row.updated_at),
    }
