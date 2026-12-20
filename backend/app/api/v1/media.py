from __future__ import annotations

from typing import Literal

from fastapi import APIRouter, Depends, File, Query, Request, UploadFile, status
from fastapi.responses import FileResponse
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models import User
from app.services import media_service

router = APIRouter(tags=["media"])


@router.post("/spaces/{space_id}/media", status_code=status.HTTP_201_CREATED)
async def upload_media(
    space_id: str,
    request: Request,
    file: UploadFile = File(...),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    settings = request.app.state.settings
    limit = settings.max_upload_mb * 1024 * 1024
    content = await file.read(limit + 1)
    return media_service.upload_media(
        db,
        space_id,
        user.id,
        filename=file.filename,
        content=content,
        upload_dir=settings.upload_dir,
        max_upload_mb=settings.max_upload_mb,
        max_image_pixels=settings.max_image_pixels,
    )


@router.get("/media/{media_id}")
def get_media(
    media_id: str,
    request: Request,
    variant: Literal["full", "thumb"] = Query(default="full"),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> FileResponse:
    target, mime_type = media_service.get_media_file(
        db, media_id, user.id, variant, request.app.state.settings.upload_dir
    )
    return FileResponse(
        target,
        media_type=mime_type,
        headers={"Cache-Control": "private, no-store"},
    )
