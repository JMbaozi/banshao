from __future__ import annotations

from typing import Literal

from fastapi import APIRouter, Depends, Query, Response, status
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models import User
from app.schemas.dish import (
    CookLogCreate,
    CurrentVersionRequest,
    DishCreate,
    DishUpdate,
    TastingInput,
    VersionCreate,
    VersionUpdate,
)
from app.services import dish_service

router = APIRouter(tags=["dishes"])


@router.get("/spaces/{space_id}/dishes")
def list_dishes(
    space_id: str,
    status_filter: str | None = Query(default=None, alias="status"),
    equipment: str | None = None,
    max_minutes: int | None = Query(default=None, ge=1, le=1440),
    q: str | None = Query(default=None, min_length=1, max_length=60),
    sort: Literal["recent", "rating", "most_cooked", "name"] = "recent",
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.list_dishes(
        db,
        space_id,
        user.id,
        status=status_filter,
        equipment=equipment,
        max_minutes=max_minutes,
        q=q,
        sort=sort,
        page_no=page,
        page_size=page_size,
    )


@router.get("/spaces/{space_id}/failed-versions")
def list_failed_versions(
    space_id: str,
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.list_failed_versions(db, space_id, user.id, page, page_size)


@router.post("/spaces/{space_id}/dishes", status_code=status.HTTP_201_CREATED)
def create_dish(
    space_id: str,
    payload: DishCreate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.create_dish(db, space_id, user.id, payload)


@router.get("/dishes/{dish_id}")
def get_dish(
    dish_id: str,
    version_id: str | None = None,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.get_dish(db, dish_id, user.id, version_id)


@router.patch("/dishes/{dish_id}")
def update_dish(
    dish_id: str,
    payload: DishUpdate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.update_dish(db, dish_id, user.id, payload)


@router.post("/dishes/{dish_id}/versions", status_code=status.HTTP_201_CREATED)
def create_version(
    dish_id: str,
    payload: VersionCreate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.create_version(db, dish_id, user.id, payload)


@router.patch("/versions/{version_id}")
def update_version(
    version_id: str,
    payload: VersionUpdate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.update_version(db, version_id, user.id, payload)


@router.post("/dishes/{dish_id}/current-version")
def set_current_version(
    dish_id: str,
    payload: CurrentVersionRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.set_current_version(db, dish_id, user.id, payload)


@router.put("/versions/{version_id}/tastings/me")
def upsert_tasting(
    version_id: str,
    payload: TastingInput,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.upsert_tasting(db, version_id, user.id, payload)


@router.delete("/versions/{version_id}/tastings/me", status_code=status.HTTP_204_NO_CONTENT)
def delete_tasting(
    version_id: str,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Response:
    dish_service.delete_tasting(db, version_id, user.id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/versions/{version_id}/cook-logs", status_code=status.HTTP_201_CREATED)
def create_cook_log(
    version_id: str,
    payload: CookLogCreate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return dish_service.create_cook_log(db, version_id, user.id, payload)
