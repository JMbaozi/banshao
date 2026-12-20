from __future__ import annotations

import secrets
import uuid
from dataclasses import dataclass
from datetime import UTC, datetime, timedelta

from sqlalchemy import delete, func, select
from sqlalchemy.orm import Session

from app.core.config import Settings
from app.core.errors import AppError
from app.core.security import hash_password, hash_token, utcnow, verify_password
from app.db.session import begin_immediate
from app.models import AppAccessToken, AppRefreshToken, AppTokenFamily, User
from app.schemas.app_auth import (
    AppLoginRequest,
    AppLogoutAllRequest,
    AppRefreshRequest,
    AppRegisterRequest,
    DeviceInfo,
)
from app.services.auth_service import DUMMY_PASSWORD_HASH, user_spaces
from app.services.serializers import user_public


@dataclass(frozen=True)
class IssuedTokens:
    payload: dict[str, object]


def _utc(value: datetime) -> datetime:
    return value.replace(tzinfo=UTC) if value.tzinfo is None else value.astimezone(UTC)


def _iso(value: datetime) -> str:
    return value.astimezone(UTC).isoformat().replace("+00:00", "Z")


def _issue_tokens(
    db: Session,
    user: User,
    family: AppTokenFamily,
    settings: Settings,
    *,
    include_session: bool,
) -> IssuedTokens:
    now = utcnow()
    access_token = secrets.token_urlsafe(32)
    refresh_token = secrets.token_urlsafe(48)
    access_expires = now + timedelta(minutes=settings.app_access_ttl_minutes)
    refresh_expires = now + timedelta(days=settings.app_refresh_ttl_days)
    db.add(
        AppAccessToken(
            token_hash=hash_token(access_token),
            family_id=family.id,
            expires_at=access_expires,
            created_at=now,
        )
    )
    db.add(
        AppRefreshToken(
            id=str(uuid.uuid4()),
            family_id=family.id,
            token_hash=hash_token(refresh_token),
            expires_at=refresh_expires,
            created_at=now,
        )
    )
    payload: dict[str, object] = {
        "access_token": access_token,
        "access_expires_at": _iso(access_expires),
        "refresh_token": refresh_token,
        "refresh_expires_at": _iso(refresh_expires),
        "token_type": "Bearer",
    }
    if include_session:
        payload.update({"user": user_public(user), "spaces": user_spaces(db, user.id)})
    return IssuedTokens(payload=payload)


def _new_family(user: User, device: DeviceInfo, now: datetime) -> AppTokenFamily:
    return AppTokenFamily(
        id=str(uuid.uuid4()),
        user_id=user.id,
        install_id_hash=hash_token(device.install_id),
        device_name=device.name,
        platform=device.platform,
        app_version=device.app_version,
        created_at=now,
        last_used_at=now,
    )


def register(db: Session, payload: AppRegisterRequest, settings: Settings) -> IssuedTokens:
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
    family = _new_family(user, payload.device, now)
    db.add(user)
    db.flush()
    db.add(family)
    db.flush()
    issued = _issue_tokens(db, user, family, settings, include_session=True)
    db.commit()
    return issued


def login(db: Session, payload: AppLoginRequest, settings: Settings) -> IssuedTokens:
    email = payload.email.strip().lower()
    user = db.scalar(select(User).where(User.email == email))
    valid = verify_password(payload.password, user.password_hash if user else DUMMY_PASSWORD_HASH)
    if not user or not valid:
        raise AppError(401, "INVALID_CREDENTIALS", "邮箱或密码不正确。")
    now = utcnow()
    family = _new_family(user, payload.device, now)
    db.add(family)
    db.flush()
    issued = _issue_tokens(db, user, family, settings, include_session=True)
    db.commit()
    return issued


def refresh(db: Session, payload: AppRefreshRequest, settings: Settings) -> IssuedTokens:
    begin_immediate(db)
    try:
        row = db.scalar(
            select(AppRefreshToken).where(
                AppRefreshToken.token_hash == hash_token(payload.refresh_token)
            )
        )
        now = utcnow()
        if row is None:
            raise AppError(401, "REFRESH_INVALID", "登录已失效，请重新登录。")
        family = db.get(AppTokenFamily, row.family_id)
        if family is None or family.revoked_at is not None:
            raise AppError(401, "REFRESH_INVALID", "登录已失效，请重新登录。")
        if row.used_at is not None:
            family.revoked_at = now
            family.revoke_reason = "refresh_reuse"
            db.execute(delete(AppAccessToken).where(AppAccessToken.family_id == family.id))
            db.commit()
            raise AppError(401, "REFRESH_REUSED", "检测到登录凭证被重复使用，请重新登录。")
        if _utc(row.expires_at) <= now:
            raise AppError(401, "REFRESH_INVALID", "登录已过期，请重新登录。")
        user = db.get(User, family.user_id)
        if user is None:
            raise AppError(401, "REFRESH_INVALID", "登录已失效，请重新登录。")
        row.used_at = now
        family.last_used_at = now
        db.execute(delete(AppAccessToken).where(AppAccessToken.family_id == family.id))
        issued = _issue_tokens(db, user, family, settings, include_session=False)
        db.commit()
        return issued
    except Exception:
        if db.in_transaction():
            db.rollback()
        raise


def authenticate_bearer(db: Session, token: str) -> tuple[User, AppTokenFamily]:
    access = db.get(AppAccessToken, hash_token(token))
    now = utcnow()
    if access is None:
        raise AppError(401, "TOKEN_INVALID", "登录凭证无效，请重新登录。")
    if _utc(access.expires_at) <= now:
        raise AppError(401, "TOKEN_EXPIRED", "登录凭证已过期。")
    family = db.get(AppTokenFamily, access.family_id)
    if family is None or family.revoked_at is not None:
        raise AppError(401, "TOKEN_INVALID", "登录凭证已撤销，请重新登录。")
    user = db.get(User, family.user_id)
    if user is None:
        raise AppError(401, "TOKEN_INVALID", "登录凭证无效，请重新登录。")
    last_used = _utc(family.last_used_at)
    if now - last_used > timedelta(minutes=5):
        family.last_used_at = now
        db.commit()
    return user, family


def logout(db: Session, family: AppTokenFamily) -> None:
    if family.revoked_at is None:
        family.revoked_at = utcnow()
        family.revoke_reason = "logout"
        db.execute(delete(AppAccessToken).where(AppAccessToken.family_id == family.id))
        db.commit()


def logout_all(
    db: Session,
    user_id: str,
    current_family_id: str,
    payload: AppLogoutAllRequest,
) -> None:
    now = utcnow()
    families = db.scalars(
        select(AppTokenFamily).where(
            AppTokenFamily.user_id == user_id,
            AppTokenFamily.revoked_at.is_(None),
        )
    ).all()
    for family in families:
        if payload.keep_current and family.id == current_family_id:
            continue
        family.revoked_at = now
        family.revoke_reason = "logout_all"
        db.execute(delete(AppAccessToken).where(AppAccessToken.family_id == family.id))
    db.commit()
