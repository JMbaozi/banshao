from __future__ import annotations

import uuid
from dataclasses import dataclass
from datetime import timedelta

from sqlalchemy import delete, func, select
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import (
    hash_password,
    hash_token,
    new_session_token,
    utcnow,
    verify_password,
)
from app.models import SessionRecord, SpaceMember, User
from app.schemas.auth import ChangePasswordRequest, LoginRequest, RegisterRequest
from app.services.serializers import space_summary, user_public

DUMMY_PASSWORD_HASH = hash_password("banshao-timing-equalizer")


@dataclass
class AuthResult:
    token: str
    payload: dict[str, object]


def _user_spaces(db: Session, user_id: str) -> list[dict[str, object]]:
    rows = db.execute(
        select(SpaceMember)
        .where(SpaceMember.user_id == user_id)
        .order_by(SpaceMember.joined_at.desc())
    ).scalars()
    from app.models import Space

    spaces: list[dict[str, object]] = []
    for member in rows:
        space = db.get(Space, member.space_id)
        if space is not None:
            spaces.append(space_summary(db, space, user_id))
    return spaces


def _start_session(db: Session, user: User, ttl_days: int) -> str:
    token = new_session_token()
    now = utcnow()
    db.add(
        SessionRecord(
            id=hash_token(token),
            user_id=user.id,
            expires_at=now + timedelta(days=ttl_days),
            created_at=now,
            last_used_at=now,
        )
    )
    return token


def register(db: Session, payload: RegisterRequest, ttl_days: int) -> AuthResult:
    email = payload.email.strip().lower()
    if db.scalar(select(func.count()).select_from(User).where(User.email == email)):
        raise AppError(409, "EMAIL_TAKEN", "这个邮箱已经注册过了，直接登录吧。")
    now = utcnow()
    user = User(
        id=str(uuid.uuid4()),
        email=email,
        password_hash=hash_password(payload.password),
        nickname=payload.nickname,
        created_at=now,
        updated_at=now,
    )
    db.add(user)
    db.flush()
    token = _start_session(db, user, ttl_days)
    db.commit()
    return AuthResult(token=token, payload={"user": user_public(user), "spaces": []})


def login(db: Session, payload: LoginRequest, ttl_days: int) -> AuthResult:
    email = payload.email.strip().lower()
    user = db.scalar(select(User).where(User.email == email))
    valid = verify_password(payload.password, user.password_hash if user else DUMMY_PASSWORD_HASH)
    if not user or not valid:
        raise AppError(401, "INVALID_CREDENTIALS", "邮箱或密码不正确。")
    token = _start_session(db, user, ttl_days)
    db.commit()
    return AuthResult(
        token=token,
        payload={"user": user_public(user), "spaces": _user_spaces(db, user.id)},
    )


def logout(db: Session, session_id: str) -> None:
    db.execute(delete(SessionRecord).where(SessionRecord.id == session_id))
    db.commit()


def update_profile(db: Session, user: User, nickname: str) -> dict[str, object]:
    user.nickname = nickname
    user.updated_at = utcnow()
    db.commit()
    return {"user": user_public(user)}


def change_password(
    db: Session, user: User, session_id: str, payload: ChangePasswordRequest
) -> None:
    if not verify_password(payload.current_password, user.password_hash):
        raise AppError(401, "INVALID_CREDENTIALS", "当前密码不正确。")
    user.password_hash = hash_password(payload.new_password)
    user.updated_at = utcnow()
    db.execute(
        delete(SessionRecord).where(
            SessionRecord.user_id == user.id, SessionRecord.id != session_id
        )
    )
    db.commit()
