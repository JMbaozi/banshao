from __future__ import annotations

import argparse
import hashlib
import json
import shutil
import sqlite3
import tarfile
import uuid
from contextlib import closing
from datetime import UTC, datetime, timedelta
from pathlib import Path

from sqlalchemy.engine import make_url

from app.core.config import Settings, get_settings


def _sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest()


def _sqlite_path(database_url: str) -> Path:
    url = make_url(database_url)
    if url.get_backend_name() != "sqlite" or not url.database:
        raise ValueError("backup only supports a file-backed SQLite database")
    return Path(url.database)


def _remove_old(root: Path, keep_days: int, now: datetime) -> list[Path]:
    cutoff = now - timedelta(days=keep_days)
    removed: list[Path] = []
    for child in root.iterdir():
        if not child.is_dir() or not child.name.startswith("banshao-"):
            continue
        changed = datetime.fromtimestamp(child.stat().st_mtime, tz=UTC)
        if changed < cutoff:
            shutil.rmtree(child)
            removed.append(child)
    return removed


def run_backup(settings: Settings, keep_days: int = 30) -> Path:
    now = datetime.now(UTC)
    database = _sqlite_path(settings.database_url)
    if not database.is_file():
        raise FileNotFoundError(f"database does not exist: {database}")
    root = settings.backup_dir.resolve()
    root.mkdir(parents=True, exist_ok=True)
    name = f"banshao-{now:%Y%m%d-%H%M%S}-{uuid.uuid4().hex[:6]}"
    temporary = root / f".{name}.tmp"
    final = root / name
    temporary.mkdir()
    try:
        database_copy = temporary / "banshao.db"
        with (
            closing(sqlite3.connect(database)) as source,
            closing(sqlite3.connect(database_copy)) as target,
        ):
            source.backup(target)
            integrity = target.execute("PRAGMA integrity_check").fetchone()
        if not integrity or integrity[0] != "ok":
            raise RuntimeError("backup database failed integrity_check")

        uploads_copy = temporary / "uploads.tar.gz"
        uploads = settings.upload_dir.resolve()
        uploads.mkdir(parents=True, exist_ok=True)
        with tarfile.open(uploads_copy, "w:gz") as archive:
            for child in sorted(uploads.iterdir()):
                archive.add(child, arcname=f"uploads/{child.name}", recursive=True)

        manifest = {
            "created_at": now.isoformat().replace("+00:00", "Z"),
            "database": {
                "file": "banshao.db",
                "bytes": database_copy.stat().st_size,
                "sha256": _sha256(database_copy),
                "integrity": "ok",
            },
            "uploads": {
                "file": "uploads.tar.gz",
                "bytes": uploads_copy.stat().st_size,
                "sha256": _sha256(uploads_copy),
            },
        }
        (temporary / "manifest.json").write_text(
            json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8"
        )
        temporary.rename(final)
    except Exception:
        if temporary.exists():
            shutil.rmtree(temporary)
        raise
    _remove_old(root, keep_days, now)
    return final


def main() -> None:
    parser = argparse.ArgumentParser(description="Create an integrity-checked Banshao backup.")
    parser.add_argument("--keep-days", type=int, default=30)
    args = parser.parse_args()
    if args.keep_days < 1:
        parser.error("--keep-days must be at least 1")
    settings = get_settings()
    target = run_backup(settings, args.keep_days)
    print(target)


if __name__ == "__main__":
    main()
