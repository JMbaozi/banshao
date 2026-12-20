from __future__ import annotations

from datetime import timedelta

from fastapi import Depends, Request
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import hash_token, utcnow
from app.db.session import get_db
from app.models import SessionRecord, SpaceMember, User


def get_current_session(
    request: Request, db: Session = Depends(get_db)
) -> tuple[User, SessionRecord]:
    token = request.cookies.get(request.app.state.settings.session_cookie_name)
    if not token:
        raise AppError(401, "UNAUTHENTICATED", "请先登录。")
    record = db.get(SessionRecord, hash_token(token))
    now = utcnow()
    if record is None:
        raise AppError(401, "UNAUTHENTICATED", "登录已失效，请重新登录。")
    expires = record.expires_at
    if expires.tzinfo is None:
        expires = expires.replace(tzinfo=now.tzinfo)
    if expires <= now:
        db.delete(record)
        db.commit()
        raise AppError(401, "UNAUTHENTICATED", "登录已过期，请重新登录。")
    user = db.get(User, record.user_id)
    if user is None:
        raise AppError(401, "UNAUTHENTICATED", "请先登录。")
    last_used = record.last_used_at
    if last_used.tzinfo is None:
        last_used = last_used.replace(tzinfo=now.tzinfo)
    if now - last_used > timedelta(minutes=5):
        record.last_used_at = now
        db.commit()
    return user, record


def get_current_user(
    auth: tuple[User, SessionRecord] = Depends(get_current_session),
) -> User:
    return auth[0]


def require_member(db: Session, space_id: str, user_id: str) -> SpaceMember:
    member = db.get(SpaceMember, (space_id, user_id))
    if member is None:
        raise AppError(404, "NOT_FOUND", "找不到这个空间。")
    return member


def require_owner(db: Session, space_id: str, user_id: str) -> SpaceMember:
    member = require_member(db, space_id, user_id)
    if member.role != "owner":
        raise AppError(403, "FORBIDDEN", "只有空间创建者可以进行这项操作。")
    return member
