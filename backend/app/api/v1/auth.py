from __future__ import annotations

from fastapi import APIRouter, Depends, Request, Response, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.api.deps import (
    AuthPrincipal,
    get_auth_principal,
    get_current_session,
    get_current_user,
)
from app.core.errors import AppError
from app.db.session import get_db
from app.models import AppTokenFamily, SessionRecord, Space, SpaceMember, User
from app.schemas.app_auth import (
    AppLoginRequest,
    AppLogoutAllRequest,
    AppRefreshRequest,
    AppRegisterRequest,
)
from app.schemas.auth import (
    ChangePasswordRequest,
    LoginRequest,
    ProfileUpdateRequest,
    RegisterRequest,
)
from app.services import app_auth_service, auth_service
from app.services.serializers import space_summary, user_public

router = APIRouter(prefix="/auth", tags=["auth"])


def _set_cookie(response: Response, request: Request, token: str) -> None:
    settings = request.app.state.settings
    response.set_cookie(
        key=settings.session_cookie_name,
        value=token,
        max_age=settings.session_ttl_days * 86400,
        httponly=True,
        secure=settings.cookie_secure,
        samesite="lax",
        path="/",
    )


@router.post("/register", status_code=status.HTTP_201_CREATED)
def register(
    payload: RegisterRequest,
    request: Request,
    response: Response,
    db: Session = Depends(get_db),
) -> dict[str, object]:
    result = auth_service.register(db, payload, request.app.state.settings.session_ttl_days)
    _set_cookie(response, request, result.token)
    return result.payload


@router.post("/login")
def login(
    payload: LoginRequest,
    request: Request,
    response: Response,
    db: Session = Depends(get_db),
) -> dict[str, object]:
    result = auth_service.login(db, payload, request.app.state.settings.session_ttl_days)
    _set_cookie(response, request, result.token)
    return result.payload


@router.post("/logout", status_code=status.HTTP_204_NO_CONTENT)
def logout(
    request: Request,
    response: Response,
    auth: tuple[User, SessionRecord] = Depends(get_current_session),
    db: Session = Depends(get_db),
) -> Response:
    auth_service.logout(db, auth[1].id)
    response.delete_cookie(request.app.state.settings.session_cookie_name, path="/")
    response.status_code = status.HTTP_204_NO_CONTENT
    return response


@router.get("/me")
def me(
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    memberships = db.scalars(
        select(SpaceMember)
        .where(SpaceMember.user_id == user.id)
        .order_by(SpaceMember.joined_at.desc())
    ).all()
    spaces = []
    for membership in memberships:
        space = db.get(Space, membership.space_id)
        if space:
            spaces.append(space_summary(db, space, user.id))
    return {"user": user_public(user), "spaces": spaces}


@router.patch("/me")
def update_me(
    payload: ProfileUpdateRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return auth_service.update_profile(db, user, payload.nickname)


@router.post("/change-password", status_code=status.HTTP_204_NO_CONTENT)
def change_password(
    payload: ChangePasswordRequest,
    principal: AuthPrincipal = Depends(get_auth_principal),
    db: Session = Depends(get_db),
) -> Response:
    auth_service.change_password(
        db,
        principal.user,
        payload,
        current_cookie_session_id=principal.cookie_session_id,
        current_family_id=principal.family_id,
    )
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/app/register", status_code=status.HTTP_201_CREATED)
def app_register(
    payload: AppRegisterRequest,
    request: Request,
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return app_auth_service.register(db, payload, request.app.state.settings).payload


@router.post("/app/login")
def app_login(
    payload: AppLoginRequest,
    request: Request,
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return app_auth_service.login(db, payload, request.app.state.settings).payload


@router.post("/app/refresh")
def app_refresh(
    payload: AppRefreshRequest,
    request: Request,
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return app_auth_service.refresh(db, payload, request.app.state.settings).payload


@router.post("/app/logout", status_code=status.HTTP_204_NO_CONTENT)
def app_logout(
    principal: AuthPrincipal = Depends(get_auth_principal),
    db: Session = Depends(get_db),
) -> Response:
    if principal.kind != "bearer":
        raise AppError(401, "TOKEN_INVALID", "请使用 App 登录凭证。")
    family = db.get(AppTokenFamily, principal.family_id)
    if family is not None:
        app_auth_service.logout(db, family)
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/app/logout-all", status_code=status.HTTP_204_NO_CONTENT)
def app_logout_all(
    payload: AppLogoutAllRequest,
    principal: AuthPrincipal = Depends(get_auth_principal),
    db: Session = Depends(get_db),
) -> Response:
    if principal.kind != "bearer" or principal.family_id is None:
        raise AppError(401, "TOKEN_INVALID", "请使用 App 登录凭证。")
    app_auth_service.logout_all(db, principal.user.id, principal.family_id, payload)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
