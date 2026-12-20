from __future__ import annotations

import io
import os
import uuid
import warnings
from pathlib import Path

from PIL import Image, ImageOps, UnidentifiedImageError
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import utcnow
from app.models import Media, SpaceMember
from app.services.dish_service import _member_for_space
from app.services.serializers import media_asset


def _encode_webp(image: Image.Image, max_side: int, quality: int) -> tuple[bytes, int, int]:
    resized = image.copy()
    resized.thumbnail((max_side, max_side), Image.Resampling.LANCZOS)
    output = io.BytesIO()
    resized.save(output, "WEBP", quality=quality, method=4)
    return output.getvalue(), resized.width, resized.height


def _atomic_write(target: Path, data: bytes) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    temporary = target.with_suffix(target.suffix + ".tmp")
    temporary.write_bytes(data)
    os.replace(temporary, target)


def upload_media(
    db: Session,
    space_id: str,
    user_id: str,
    *,
    filename: str | None,
    content: bytes,
    upload_dir: Path,
    max_upload_mb: int,
    max_image_pixels: int,
) -> dict[str, object]:
    _member_for_space(db, space_id, user_id)
    if len(content) > max_upload_mb * 1024 * 1024:
        raise AppError(413, "MEDIA_TOO_LARGE", f"图片不能超过 {max_upload_mb}MB，请压缩后再试。")
    if not content:
        raise AppError(422, "INVALID_IMAGE", "这张图片好像是空的，请换一张。")
    previous_limit = Image.MAX_IMAGE_PIXELS
    Image.MAX_IMAGE_PIXELS = max_image_pixels
    try:
        with warnings.catch_warnings():
            warnings.simplefilter("error", Image.DecompressionBombWarning)
            with Image.open(io.BytesIO(content)) as source:
                if source.format not in {"JPEG", "PNG", "WEBP"}:
                    raise AppError(415, "UNSUPPORTED_MEDIA_TYPE", "只支持 JPG、PNG 或 WebP 图片。")
                source.load()
                image = ImageOps.exif_transpose(source)
                if image.mode in {"RGBA", "LA"} or (
                    image.mode == "P" and "transparency" in image.info
                ):
                    rgba = image.convert("RGBA")
                    background = Image.new("RGBA", rgba.size, "#FAF6EE")
                    image = Image.alpha_composite(background, rgba).convert("RGB")
                else:
                    image = image.convert("RGB")
    except AppError:
        raise
    except (
        UnidentifiedImageError,
        OSError,
        ValueError,
        Image.DecompressionBombError,
        Image.DecompressionBombWarning,
    ):
        raise AppError(422, "INVALID_IMAGE", "这张图片无法读取，请换一张。") from None
    finally:
        Image.MAX_IMAGE_PIXELS = previous_limit
    try:
        full_data, width, height = _encode_webp(image, 2000, 82)
        thumb_data, _, _ = _encode_webp(image, 640, 75)
    except OSError:
        raise AppError(422, "INVALID_IMAGE", "这张图片无法处理，请换一张。") from None
    media_id = str(uuid.uuid4())
    now = utcnow()
    relative_dir = Path(space_id) / f"{now.year:04d}" / f"{now.month:02d}"
    full_key = (relative_dir / f"{media_id}.webp").as_posix()
    thumb_key = (relative_dir / f"{media_id}_thumb.webp").as_posix()
    root = upload_dir.resolve()
    full_path = (root / full_key).resolve()
    thumb_path = (root / thumb_key).resolve()
    if not full_path.is_relative_to(root) or not thumb_path.is_relative_to(root):
        raise AppError(400, "BAD_REQUEST", "图片存储路径无效。")
    written: list[Path] = []
    try:
        _atomic_write(full_path, full_data)
        written.append(full_path)
        _atomic_write(thumb_path, thumb_data)
        written.append(thumb_path)
        safe_name = Path(filename or "image").name[:255]
        row = Media(
            id=media_id,
            space_id=space_id,
            uploader_id=user_id,
            storage_key=full_key,
            thumbnail_key=thumb_key,
            mime_type="image/webp",
            width=width,
            height=height,
            byte_size=len(full_data),
            original_name=safe_name,
            created_at=now,
        )
        db.add(row)
        db.commit()
    except Exception:
        db.rollback()
        for path in written:
            path.unlink(missing_ok=True)
        raise
    return media_asset(row)


def get_media_file(
    db: Session, media_id: str, user_id: str, variant: str, upload_dir: Path
) -> tuple[Path, str]:
    row = db.scalar(
        select(Media)
        .join(SpaceMember, SpaceMember.space_id == Media.space_id)
        .where(Media.id == media_id, SpaceMember.user_id == user_id)
    )
    if row is None:
        raise AppError(404, "NOT_FOUND", "找不到这张图片。")
    if variant not in {"full", "thumb"}:
        raise AppError(422, "VALIDATION_ERROR", "图片尺寸参数无效。")
    key = row.storage_key if variant == "full" else row.thumbnail_key
    root = upload_dir.resolve()
    target = (root / key).resolve()
    if not target.is_relative_to(root) or not target.is_file():
        raise AppError(404, "NOT_FOUND", "找不到这张图片。")
    return target, row.mime_type
