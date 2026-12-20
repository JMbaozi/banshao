from __future__ import annotations

import uuid
from datetime import timedelta
from pathlib import Path

from sqlalchemy import delete, func, select
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import hash_token, new_session_token, utcnow
from app.db.session import begin_immediate
from app.models import Dish, DishVersion, Invite, Media, Space, SpaceMember, Tasting
from app.schemas.common import utc_iso
from app.schemas.space import InviteAcceptRequest, SpaceCreateRequest, SpaceUpdateRequest
from app.services.serializers import space_detail, space_summary


def list_spaces(db: Session, user_id: str) -> list[dict[str, object]]:
    memberships = db.scalars(
        select(SpaceMember)
        .where(SpaceMember.user_id == user_id)
        .order_by(SpaceMember.joined_at.desc())
    ).all()
    spaces: list[dict[str, object]] = []
    for membership in memberships:
        space = db.get(Space, membership.space_id)
        if space:
            spaces.append(space_summary(db, space, user_id))
    return spaces


def get_space_detail(db: Session, space_id: str, user_id: str) -> dict[str, object]:
    from app.api.deps import require_member

    require_member(db, space_id, user_id)
    space = db.get(Space, space_id)
    if space is None:
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    return space_detail(db, space)


def create_space(db: Session, user_id: str, payload: SpaceCreateRequest) -> dict[str, object]:
    begin_immediate(db)
    count = db.scalar(
        select(func.count()).select_from(SpaceMember).where(SpaceMember.user_id == user_id)
    )
    if int(count or 0) >= 10:
        db.rollback()
        raise AppError(409, "SPACE_LIMIT_REACHED", "最多加入 10 个空间，先退出不用的空间吧。")
    now = utcnow()
    space = Space(
        id=str(uuid.uuid4()),
        name=payload.name,
        owner_id=user_id,
        created_at=now,
        updated_at=now,
    )
    db.add(space)
    db.flush()
    db.add(SpaceMember(space_id=space.id, user_id=user_id, role="owner", joined_at=now))
    db.commit()
    return space_detail(db, space)


def rename_space(
    db: Session, space_id: str, user_id: str, payload: SpaceUpdateRequest
) -> dict[str, object]:
    from app.api.deps import require_owner

    require_owner(db, space_id, user_id)
    space = db.get(Space, space_id)
    if space is None:
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    space.name = payload.name
    space.updated_at = utcnow()
    db.commit()
    return space_detail(db, space)


def create_invite(db: Session, space_id: str, user_id: str, app_base_url: str) -> dict[str, object]:
    begin_immediate(db)
    member = db.get(SpaceMember, (space_id, user_id))
    if member is None:
        db.rollback()
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    if member.role != "owner":
        db.rollback()
        raise AppError(403, "FORBIDDEN", "只有空间创建者可以邀请成员。")
    count = db.scalar(
        select(func.count()).select_from(SpaceMember).where(SpaceMember.space_id == space_id)
    )
    if int(count or 0) >= 2:
        db.rollback()
        raise AppError(409, "SPACE_FULL", "这个空间已经有两位成员了。")
    db.execute(delete(Invite).where(Invite.space_id == space_id, Invite.used_at.is_(None)))
    token = new_session_token()
    now = utcnow()
    expires_at = now + timedelta(days=7)
    db.add(
        Invite(
            id=str(uuid.uuid4()),
            space_id=space_id,
            token_hash=hash_token(token),
            created_by=user_id,
            expires_at=expires_at,
            created_at=now,
        )
    )
    db.commit()
    return {
        "token": token,
        "invite_url": f"{app_base_url.rstrip('/')}/invite/{token}",
        "expires_at": utc_iso(expires_at),
    }


def accept_invite(db: Session, user_id: str, payload: InviteAcceptRequest) -> dict[str, object]:
    begin_immediate(db)
    invite = db.scalar(select(Invite).where(Invite.token_hash == hash_token(payload.token)))
    if invite is None:
        db.rollback()
        raise AppError(400, "INVITE_INVALID", "这枚邀请码无效，请向对方要一个新的。")
    existing = db.get(SpaceMember, (invite.space_id, user_id))
    if existing is not None:
        space = db.get(Space, invite.space_id)
        db.rollback()
        if space is None:
            raise AppError(404, "NOT_FOUND", "找不到这个空间。")
        return space_detail(db, space)
    if invite.used_at is not None:
        db.rollback()
        raise AppError(409, "INVITE_USED", "这枚邀请已经被使用过了。")
    now = utcnow()
    expires = (
        invite.expires_at.replace(tzinfo=now.tzinfo)
        if invite.expires_at.tzinfo is None
        else invite.expires_at
    )
    if expires <= now:
        db.rollback()
        raise AppError(410, "INVITE_EXPIRED", "邀请已过期，请让对方重新生成。")
    count = db.scalar(
        select(func.count()).select_from(SpaceMember).where(SpaceMember.space_id == invite.space_id)
    )
    if int(count or 0) >= 2:
        db.rollback()
        raise AppError(409, "SPACE_FULL", "这个空间已经有两位成员了。")
    membership_count = db.scalar(
        select(func.count()).select_from(SpaceMember).where(SpaceMember.user_id == user_id)
    )
    if int(membership_count or 0) >= 10:
        db.rollback()
        raise AppError(409, "SPACE_LIMIT_REACHED", "最多加入 10 个空间，先退出不用的空间吧。")
    db.add(
        SpaceMember(
            space_id=invite.space_id,
            user_id=user_id,
            role="member",
            joined_at=now,
        )
    )
    invite.used_at = now
    invite.used_by = user_id
    space = db.get(Space, invite.space_id)
    if space is None:
        db.rollback()
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    db.commit()
    return space_detail(db, space)


def leave_space(db: Session, space_id: str, user_id: str) -> None:
    from app.api.deps import require_member

    member = require_member(db, space_id, user_id)
    if member.role == "owner":
        raise AppError(409, "OWNER_CANNOT_LEAVE", "空间创建者不能直接离开，可以删除这个空间。")
    version_ids = (
        select(DishVersion.id)
        .join(Dish, Dish.id == DishVersion.dish_id)
        .where(Dish.space_id == space_id)
    )
    db.execute(
        delete(Tasting).where(Tasting.user_id == user_id, Tasting.version_id.in_(version_ids))
    )
    db.delete(member)
    db.commit()


def delete_space(
    db: Session, space_id: str, user_id: str, confirm_name: str, upload_dir: Path
) -> None:
    from app.api.deps import require_owner

    require_owner(db, space_id, user_id)
    space = db.get(Space, space_id)
    if space is None:
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    if confirm_name != space.name:
        raise AppError(422, "VALIDATION_ERROR", "输入的空间名不一致。")
    media_rows = db.scalars(select(Media).where(Media.space_id == space_id)).all()
    keys = [key for row in media_rows for key in (row.storage_key, row.thumbnail_key)]
    db.delete(space)
    db.commit()
    root = upload_dir.resolve()
    for key in keys:
        target = (root / key).resolve()
        if target.is_relative_to(root):
            target.unlink(missing_ok=True)
