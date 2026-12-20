from __future__ import annotations

import json
import uuid
from datetime import timedelta
from typing import Any, cast

from sqlalchemy import delete, func, select
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import utcnow
from app.db.session import begin_immediate
from app.models import (
    CookLog,
    Dish,
    DishVersion,
    Media,
    SpaceMember,
    Tasting,
    User,
    VersionMedia,
)
from app.schemas.common import page, utc_iso
from app.schemas.dish import (
    CookLogCreate,
    CurrentVersionRequest,
    DishCreate,
    DishUpdate,
    TastingInput,
    VersionCreate,
    VersionFields,
    VersionUpdate,
)
from app.services.serializers import (
    cook_log_view,
    dish_card,
    dish_detail,
    media_url,
    version_detail,
    version_tastings,
)

EQUIPMENT = {"stove", "microwave", "oven", "air_fryer", "no_cook", "other"}
STATUSES = {"signature", "experiment", "remake", "archived"}


def _new_id() -> str:
    return str(uuid.uuid4())


def _json(value: object) -> str:
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"))


def _member_for_space(db: Session, space_id: str, user_id: str) -> SpaceMember:
    member = db.get(SpaceMember, (space_id, user_id))
    if member is None:
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    return member


def _dish_for_member(db: Session, dish_id: str, user_id: str) -> Dish:
    dish = db.scalar(
        select(Dish)
        .join(SpaceMember, SpaceMember.space_id == Dish.space_id)
        .where(Dish.id == dish_id, SpaceMember.user_id == user_id)
    )
    if dish is None:
        raise AppError(404, "NOT_FOUND", "找不到这道菜。")
    return dish


def _version_context(db: Session, version_id: str, user_id: str) -> tuple[DishVersion, Dish]:
    row = db.execute(
        select(DishVersion, Dish)
        .join(Dish, Dish.id == DishVersion.dish_id)
        .join(SpaceMember, SpaceMember.space_id == Dish.space_id)
        .where(DishVersion.id == version_id, SpaceMember.user_id == user_id)
    ).one_or_none()
    if row is None:
        raise AppError(404, "NOT_FOUND", "找不到这个版本。")
    return row[0], row[1]


def _validate_media(db: Session, space_id: str, media_ids: list[str]) -> None:
    if not media_ids:
        return
    found = set(
        db.scalars(
            select(Media.id).where(Media.space_id == space_id, Media.id.in_(media_ids))
        ).all()
    )
    if found != set(media_ids):
        raise AppError(422, "VALIDATION_ERROR", "有图片不属于当前空间，请重新上传。")


def _version_columns(fields: VersionFields) -> dict[str, Any]:
    data = fields.model_dump(mode="json", exclude={"media_ids", "tasting"})
    return {
        "version_title": data["version_title"],
        "source_type": data["source_type"],
        "source_name": data["source_name"],
        "source_url": data["source_url"],
        "change_summary": data["change_summary"],
        "outcome": data["outcome"],
        "result_note": data["result_note"],
        "next_change": data["next_change"],
        "ingredients_json": _json(data["ingredients"]),
        "steps_json": _json(data["steps"]),
        "equipment_json": _json(data["equipment"]),
        "equipment_params_json": _json(data["equipment_params"]),
        "time_minutes": data["time_minutes"],
        "servings": data["servings"],
    }


def _add_version_media(db: Session, version_id: str, media_ids: list[str], now: object) -> None:
    for index, media_id in enumerate(media_ids):
        db.add(
            VersionMedia(
                version_id=version_id,
                media_id=media_id,
                sort_order=index,
                created_at=now,
            )
        )


def _add_tasting(
    db: Session, version_id: str, user_id: str, payload: TastingInput, now: object
) -> None:
    db.add(
        Tasting(
            id=_new_id(),
            version_id=version_id,
            user_id=user_id,
            score=payload.score,
            would_repeat=None if payload.would_repeat is None else int(payload.would_repeat),
            note=payload.note,
            created_at=now,
            updated_at=now,
        )
    )


def _check_signature_outcome(outcome: str) -> None:
    if outcome not in {"success", "partial"}:
        raise AppError(
            409,
            "CURRENT_VERSION_NOT_STABLE",
            "当前版本还不太稳定，先把它留在实验菜单里吧。",
        )


def create_dish(db: Session, space_id: str, user_id: str, payload: DishCreate) -> dict[str, object]:
    begin_immediate(db)
    try:
        _member_for_space(db, space_id, user_id)
        if payload.first_version is None and payload.status != "remake":
            raise AppError(422, "VALIDATION_ERROR", "还没有版本的菜只能先放进「待复刻」。")
        if payload.status == "archived":
            raise AppError(422, "VALIDATION_ERROR", "新建菜品不能直接归档。")
        first = payload.first_version
        if first and payload.status == "signature":
            _check_signature_outcome(first.outcome)
        if first:
            _validate_media(db, space_id, first.media_ids)
        if payload.cover_media_id:
            _validate_media(db, space_id, [payload.cover_media_id])
        now = utcnow()
        dish_id = _new_id()
        dish = Dish(
            id=dish_id,
            space_id=space_id,
            name=payload.name,
            status=payload.status,
            tags_json=_json(payload.tags),
            cover_media_id=payload.cover_media_id,
            current_version_id=None,
            created_by=user_id,
            created_at=now,
            updated_at=now,
            revision=1,
        )
        db.add(dish)
        db.flush()
        if first:
            version_id = _new_id()
            version = DishVersion(
                id=version_id,
                dish_id=dish_id,
                version_no=1,
                created_by=user_id,
                based_on_version_id=None,
                created_at=now,
                updated_at=now,
                revision=1,
                **_version_columns(first),
            )
            db.add(version)
            db.flush()
            _add_version_media(db, version_id, first.media_ids, now)
            if first.tasting:
                _add_tasting(db, version_id, user_id, first.tasting, now)
            dish.current_version_id = version_id
            if dish.cover_media_id is None and first.media_ids:
                dish.cover_media_id = first.media_ids[0]
        db.commit()
    except Exception:
        if db.in_transaction():
            db.rollback()
        raise
    return dish_detail(db, dish, user_id)


def get_dish(db: Session, dish_id: str, user_id: str, version_id: str | None) -> dict[str, object]:
    dish = _dish_for_member(db, dish_id, user_id)
    return dish_detail(db, dish, user_id, version_id)


def update_dish(db: Session, dish_id: str, user_id: str, payload: DishUpdate) -> dict[str, object]:
    dish = _dish_for_member(db, dish_id, user_id)
    if payload.revision != dish.revision:
        raise AppError(
            409,
            "REVISION_CONFLICT",
            "这道菜刚刚被另一位成员更新，请刷新后再试。",
            {"current_revision": dish.revision},
        )
    fields = payload.model_fields_set
    if "name" in fields and payload.name is not None:
        dish.name = payload.name
    if "tags" in fields and payload.tags is not None:
        dish.tags_json = _json(payload.tags)
    if "cover_media_id" in fields:
        if payload.cover_media_id:
            _validate_media(db, dish.space_id, [payload.cover_media_id])
        dish.cover_media_id = payload.cover_media_id
    target_status = payload.status if "status" in fields and payload.status else dish.status
    if target_status == "archived":
        dish.status = "archived"
        if dish.archived_at is None:
            dish.archived_at = utcnow()
    else:
        current = db.get(DishVersion, dish.current_version_id) if dish.current_version_id else None
        if target_status in {"signature", "experiment"} and current is None:
            raise AppError(409, "VERSION_REQUIRED", "先给这道菜记下第一个版本吧。")
        if target_status == "signature":
            if current is None:
                raise AppError(409, "VERSION_REQUIRED", "先给这道菜记下第一个版本吧。")
            _check_signature_outcome(current.outcome)
        dish.status = target_status
        dish.archived_at = None
    dish.revision += 1
    dish.updated_at = utcnow()
    db.commit()
    return dish_card(db, dish, user_id)


def list_dishes(
    db: Session,
    space_id: str,
    user_id: str,
    *,
    status: str | None,
    equipment: str | None,
    max_minutes: int | None,
    q: str | None,
    sort: str,
    page_no: int,
    page_size: int,
) -> dict[str, object]:
    _member_for_space(db, space_id, user_id)
    if status:
        statuses = [item.strip() for item in status.split(",") if item.strip()]
        if any(item not in STATUSES for item in statuses):
            raise AppError(422, "VALIDATION_ERROR", "菜品状态筛选值无效。")
    else:
        statuses = ["signature", "experiment", "remake"]
    if equipment and equipment not in EQUIPMENT:
        raise AppError(422, "VALIDATION_ERROR", "设备筛选值无效。")
    query = q.strip().lower() if q else None
    rows = db.scalars(
        select(Dish)
        .where(Dish.space_id == space_id, Dish.status.in_(statuses))
        .order_by(Dish.updated_at.desc())
    ).all()
    ranked: list[tuple[float, dict[str, object], Dish]] = []
    for dish in rows:
        current = db.get(DishVersion, dish.current_version_id) if dish.current_version_id else None
        equipment_data = json.loads(current.equipment_json) if current else []
        if equipment and equipment not in equipment_data:
            continue
        if max_minutes is not None and (
            current is None or current.time_minutes is None or current.time_minutes > max_minutes
        ):
            continue
        if query:
            haystack = [dish.name.lower(), *(item.lower() for item in json.loads(dish.tags_json))]
            if current:
                haystack.extend(
                    [
                        (current.source_name or "").lower(),
                        *(
                            str(item.get("name", "")).lower()
                            for item in json.loads(current.ingredients_json)
                        ),
                    ]
                )
            if not any(query in item for item in haystack):
                continue
        card = dish_card(db, dish, user_id)
        if sort == "rating" and current:
            scores = db.scalars(select(Tasting.score).where(Tasting.version_id == current.id)).all()
            rank = sum(scores) / len(scores) if scores else 0.0
        elif sort == "most_cooked":
            rank = float(cast(int, card["cook_count"]))
        else:
            rank = 0.0
        ranked.append((rank, card, dish))
    if sort == "rating" or sort == "most_cooked":
        ranked.sort(key=lambda item: (item[0], item[1]["updated_at"]), reverse=True)
    elif sort == "name":
        ranked.sort(key=lambda item: str(item[1]["name"]))
    start = (page_no - 1) * page_size
    items = [item[1] for item in ranked[start : start + page_size]]
    return page(items, len(ranked), page_no, page_size)


def list_failed_versions(
    db: Session, space_id: str, user_id: str, page_no: int, page_size: int
) -> dict[str, object]:
    _member_for_space(db, space_id, user_id)
    rows = db.execute(
        select(DishVersion, Dish)
        .join(Dish, Dish.id == DishVersion.dish_id)
        .where(Dish.space_id == space_id, DishVersion.outcome == "failed")
        .order_by(DishVersion.updated_at.desc())
    ).all()
    total = len(rows)
    selected = rows[(page_no - 1) * page_size : page_no * page_size]
    items: list[dict[str, object]] = []
    for version, dish in selected:
        creator = db.get(User, version.created_by)
        media_id = db.scalar(
            select(VersionMedia.media_id)
            .where(VersionMedia.version_id == version.id)
            .order_by(VersionMedia.sort_order)
            .limit(1)
        )
        items.append(
            {
                "id": version.id,
                "dish_id": dish.id,
                "dish_name": dish.name,
                "version_no": version.version_no,
                "outcome": version.outcome,
                "change_summary": version.change_summary,
                "result_note": version.result_note,
                "cover_url": media_url(media_id, "thumb") if media_id else None,
                "tastings": version_tastings(db, version.id, user_id),
                "created_at": utc_iso(version.created_at),
                "created_by": {
                    "id": version.created_by,
                    "nickname": creator.nickname if creator else "已离开的成员",
                },
            }
        )
    return page(items, total, page_no, page_size)


def create_version(
    db: Session, dish_id: str, user_id: str, payload: VersionCreate
) -> dict[str, object]:
    begin_immediate(db)
    try:
        dish = _dish_for_member(db, dish_id, user_id)
        if dish.status == "archived":
            raise AppError(409, "ARCHIVED_DISH", "先恢复这道菜，再继续研发新版本。")
        if payload.based_on_version_id:
            base = db.get(DishVersion, payload.based_on_version_id)
            if base is None or base.dish_id != dish.id:
                raise AppError(422, "INVALID_VERSION_BASE", "基底版本不属于这道菜，请刷新页面。")
        _validate_media(db, dish.space_id, payload.media_ids)
        now = utcnow()
        max_no = db.scalar(
            select(func.max(DishVersion.version_no)).where(DishVersion.dish_id == dish.id)
        )
        version_id = _new_id()
        version = DishVersion(
            id=version_id,
            dish_id=dish.id,
            version_no=int(max_no or 0) + 1,
            created_by=user_id,
            based_on_version_id=payload.based_on_version_id,
            created_at=now,
            updated_at=now,
            revision=1,
            **_version_columns(payload),
        )
        db.add(version)
        db.flush()
        _add_version_media(db, version_id, payload.media_ids, now)
        if payload.tasting:
            _add_tasting(db, version_id, user_id, payload.tasting, now)
        if payload.set_as_current:
            dish.current_version_id = version_id
            if dish.status == "signature" and payload.outcome in {"failed", "untested"}:
                dish.status = "experiment"
            dish.revision += 1
        dish.updated_at = now
        db.commit()
    except Exception:
        if db.in_transaction():
            db.rollback()
        raise
    return version_detail(db, version, user_id)


def update_version(
    db: Session, version_id: str, user_id: str, payload: VersionUpdate
) -> dict[str, object]:
    version, dish = _version_context(db, version_id, user_id)
    if dish.status == "archived":
        raise AppError(409, "ARCHIVED_DISH", "先恢复这道菜，再修改版本。")
    if payload.revision != version.revision:
        raise AppError(
            409,
            "REVISION_CONFLICT",
            "这个版本刚刚被另一位成员更新，请刷新后再试。",
            {"current_revision": version.revision},
        )
    fields = payload.model_fields_set - {"revision"}
    non_null = {
        "source_type",
        "change_summary",
        "outcome",
        "ingredients",
        "steps",
        "equipment",
        "equipment_params",
    }
    data = payload.model_dump(mode="json")
    column_for = {
        "version_title": "version_title",
        "source_type": "source_type",
        "source_name": "source_name",
        "source_url": "source_url",
        "change_summary": "change_summary",
        "outcome": "outcome",
        "result_note": "result_note",
        "next_change": "next_change",
        "time_minutes": "time_minutes",
        "servings": "servings",
        "ingredients": "ingredients_json",
        "steps": "steps_json",
        "equipment": "equipment_json",
        "equipment_params": "equipment_params_json",
    }
    for key in fields - {"media_ids"}:
        if key in non_null and data[key] is None:
            raise AppError(422, "VALIDATION_ERROR", f"{key} 不能为空。")
        if key in {"ingredients", "steps", "equipment", "equipment_params"}:
            if key == "equipment_params":
                equipment_keys = [item["equipment"] for item in data[key]]
                if len(equipment_keys) != len(set(equipment_keys)):
                    raise AppError(422, "VALIDATION_ERROR", "每个设备只能填写一条参数。")
            setattr(version, column_for[key], _json(data[key]))
        elif key in column_for:
            setattr(version, column_for[key], data[key])
    now = utcnow()
    if "media_ids" in fields:
        media_ids = data["media_ids"] or []
        _validate_media(db, dish.space_id, media_ids)
        db.execute(delete(VersionMedia).where(VersionMedia.version_id == version.id))
        _add_version_media(db, version.id, media_ids, now)
    version.revision += 1
    version.updated_at = now
    dish.updated_at = now
    if (
        dish.current_version_id == version.id
        and version.outcome in {"failed", "untested"}
        and dish.status == "signature"
    ):
        dish.status = "experiment"
        dish.revision += 1
    db.commit()
    return version_detail(db, version, user_id)


def set_current_version(
    db: Session, dish_id: str, user_id: str, payload: CurrentVersionRequest
) -> dict[str, object]:
    dish = _dish_for_member(db, dish_id, user_id)
    if dish.status == "archived":
        raise AppError(409, "ARCHIVED_DISH", "先恢复这道菜，再切换当前版本。")
    if payload.revision != dish.revision:
        raise AppError(
            409,
            "REVISION_CONFLICT",
            "这道菜刚刚被另一位成员更新，请刷新后再试。",
            {"current_revision": dish.revision},
        )
    target = db.get(DishVersion, payload.version_id)
    if target is None or target.dish_id != dish.id:
        raise AppError(404, "NOT_FOUND", "找不到这个版本。")
    dish.current_version_id = target.id
    if dish.status == "signature" and target.outcome in {"failed", "untested"}:
        dish.status = "experiment"
    dish.revision += 1
    dish.updated_at = utcnow()
    db.commit()
    return dish_card(db, dish, user_id)


def upsert_tasting(
    db: Session, version_id: str, user_id: str, payload: TastingInput
) -> dict[str, object]:
    version, dish = _version_context(db, version_id, user_id)
    if dish.status == "archived":
        raise AppError(409, "ARCHIVED_DISH", "先恢复这道菜，再记录试吃。")
    now = utcnow()
    row = db.scalar(
        select(Tasting).where(Tasting.version_id == version.id, Tasting.user_id == user_id)
    )
    if row is None:
        row = Tasting(
            id=_new_id(),
            version_id=version.id,
            user_id=user_id,
            score=payload.score,
            would_repeat=None if payload.would_repeat is None else int(payload.would_repeat),
            note=payload.note,
            created_at=now,
            updated_at=now,
        )
        db.add(row)
    else:
        row.score = payload.score
        row.would_repeat = None if payload.would_repeat is None else int(payload.would_repeat)
        row.note = payload.note
        row.updated_at = now
    version.updated_at = now
    dish.updated_at = now
    db.commit()
    from app.services.serializers import tasting_view

    return tasting_view(db, row, user_id)


def delete_tasting(db: Session, version_id: str, user_id: str) -> None:
    version, dish = _version_context(db, version_id, user_id)
    row = db.scalar(
        select(Tasting).where(Tasting.version_id == version.id, Tasting.user_id == user_id)
    )
    if row is not None:
        now = utcnow()
        db.delete(row)
        version.updated_at = now
        dish.updated_at = now
        db.commit()


def create_cook_log(
    db: Session, version_id: str, user_id: str, payload: CookLogCreate
) -> dict[str, object]:
    version, dish = _version_context(db, version_id, user_id)
    if dish.status == "archived":
        raise AppError(409, "ARCHIVED_DISH", "先恢复这道菜，再记录烹饪。")
    now = utcnow()
    cooked_at = payload.cooked_at or now
    if cooked_at.tzinfo is None:
        cooked_at = cooked_at.replace(tzinfo=now.tzinfo)
    cooked_at = cooked_at.astimezone(now.tzinfo)
    if cooked_at > now + timedelta(minutes=5):
        raise AppError(422, "VALIDATION_ERROR", "烹饪时间不能晚于现在。")
    row = CookLog(
        id=_new_id(),
        space_id=dish.space_id,
        dish_id=dish.id,
        version_id=version.id,
        cooked_by=user_id,
        cooked_at=cooked_at,
        note=payload.note,
        created_at=now,
    )
    db.add(row)
    dish.updated_at = now
    db.commit()
    return cook_log_view(db, row)
