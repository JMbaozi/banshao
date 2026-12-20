from __future__ import annotations

import json
import sqlite3
import tarfile
from pathlib import Path

from app.core.config import Settings
from app.jobs.backup import run_backup


def test_backup_contains_consistent_database_and_uploads(tmp_path: Path) -> None:
    data = tmp_path / "data"
    uploads = data / "uploads"
    uploads.mkdir(parents=True)
    (uploads / "cake.webp").write_bytes(b"webp-data")
    database = data / "banshao.db"
    with sqlite3.connect(database) as connection:
        connection.execute("CREATE TABLE sample (value TEXT NOT NULL)")
        connection.execute("INSERT INTO sample VALUES ('半勺')")
    settings = Settings(
        app_env="test",
        database_url=f"sqlite:///{database.as_posix()}",
        upload_dir=uploads,
        backup_dir=tmp_path / "backups",
    )

    result = run_backup(settings)

    manifest = json.loads((result / "manifest.json").read_text(encoding="utf-8"))
    assert manifest["database"]["integrity"] == "ok"
    with sqlite3.connect(result / "banshao.db") as restored:
        assert restored.execute("SELECT value FROM sample").fetchone() == ("半勺",)
    with tarfile.open(result / "uploads.tar.gz", "r:gz") as archive:
        member = archive.getmember("uploads/cake.webp")
        extracted = archive.extractfile(member)
        assert extracted is not None
        assert extracted.read() == b"webp-data"
