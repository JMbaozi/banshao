from __future__ import annotations

from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models import User
from app.services import discovery_service

router = APIRouter(tags=["discovery"])


@router.get("/spaces/{space_id}/overview")
def get_overview(
    space_id: str,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return discovery_service.overview(db, space_id, user.id)


@router.get("/spaces/{space_id}/tonight")
def get_tonight(
    space_id: str,
    count: int = Query(default=3, ge=1, le=5),
    equipment: str | None = None,
    max_minutes: int | None = Query(default=None, ge=1, le=1440),
    include_experiment: bool = True,
    exclude: str | None = None,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    return discovery_service.tonight(
        db,
        space_id,
        user.id,
        count=count,
        equipment=equipment,
        max_minutes=max_minutes,
        include_experiment=include_experiment,
        exclude=[item for item in (exclude or "").split(",") if item],
    )
