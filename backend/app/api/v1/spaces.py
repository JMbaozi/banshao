from __future__ import annotations

from fastapi import APIRouter, Depends, Request, Response, status
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models import User
from app.schemas.space import (
    InviteAcceptRequest,
    SpaceCreateRequest,
    SpaceDeleteRequest,
    SpaceUpdateRequest,
)
from app.services import space_service

router = APIRouter(tags=["spaces"])


@router.get("/spaces")
def list_spaces(
    user: User = Depends(get_current_user), db: Session = Depends(get_db)
) -> list[dict[str, object]]:
    return space_service.list_spaces(db, user.id)


@router.post("/spaces", status_code=status.HTTP_201_CREATED)
def create_space(
    payload: SpaceCreateRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return space_service.create_space(db, user.id, payload)


@router.get("/spaces/{space_id}")
def get_space(
    space_id: str,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return space_service.get_space_detail(db, space_id, user.id)


@router.patch("/spaces/{space_id}")
def rename_space(
    space_id: str,
    payload: SpaceUpdateRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return space_service.rename_space(db, space_id, user.id, payload)


@router.post("/spaces/{space_id}/invites", status_code=status.HTTP_201_CREATED)
def create_invite(
    space_id: str,
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return space_service.create_invite(
        db, space_id, user.id, request.app.state.settings.app_base_url
    )


@router.post("/invites/accept")
def accept_invite(
    payload: InviteAcceptRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return space_service.accept_invite(db, user.id, payload)


@router.delete("/spaces/{space_id}/members/me", status_code=status.HTTP_204_NO_CONTENT)
def leave_space(
    space_id: str,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Response:
    space_service.leave_space(db, space_id, user.id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.delete("/spaces/{space_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_space(
    space_id: str,
    payload: SpaceDeleteRequest,
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Response:
    space_service.delete_space(
        db, space_id, user.id, payload.confirm_name, request.app.state.settings.upload_dir
    )
    return Response(status_code=status.HTTP_204_NO_CONTENT)
