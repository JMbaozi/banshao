#!/usr/bin/env python3
from __future__ import annotations

import argparse
import hashlib
import json
import re
from datetime import UTC, datetime
from pathlib import Path
from urllib.parse import urlparse

MAX_APK_BYTES = 256 * 1024 * 1024
MAX_VERSION_CODE = 2_100_000_000
MAX_RELEASE_NOTES = 20
MAX_RELEASE_NOTE_LENGTH = 500


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Generate the stable Android in-app update manifest."
    )
    parser.add_argument("--apk-file", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--apk-url", required=True)
    parser.add_argument("--version-code", required=True, type=int)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--minimum-supported-version-code", type=int, default=0)
    parser.add_argument("--notes-file", type=Path)
    parser.add_argument("--published-at")
    return parser.parse_args()


def validate_url(value: str) -> str:
    parsed = urlparse(value)
    if (
        parsed.scheme != "https"
        or not parsed.hostname
        or parsed.username is not None
        or parsed.password is not None
        or not parsed.path.lower().endswith(".apk")
    ):
        raise ValueError("APK URL must be an HTTPS URL ending in .apk")
    return value


def load_release_notes(path: Path | None) -> list[str]:
    if path is None:
        return ["稳定性改进与问题修复。"]
    notes: list[str] = []
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = re.sub(r"^\s*(?:[-*]|\d+[.)])\s+", "", raw_line).strip()
        if not line or line.startswith("#"):
            continue
        if len(line) > MAX_RELEASE_NOTE_LENGTH:
            raise ValueError(
                f"Release note is longer than {MAX_RELEASE_NOTE_LENGTH} chars"
            )
        notes.append(line)
    if not notes:
        return ["稳定性改进与问题修复。"]
    if len(notes) > MAX_RELEASE_NOTES:
        raise ValueError(f"At most {MAX_RELEASE_NOTES} release notes are supported")
    return notes


def build_manifest(args: argparse.Namespace) -> dict[str, object]:
    apk_file: Path = args.apk_file
    if not apk_file.is_file():
        raise ValueError(f"APK does not exist: {apk_file}")
    size = apk_file.stat().st_size
    if size < 1 or size > MAX_APK_BYTES:
        raise ValueError("APK size is outside the supported range")
    if args.version_code < 1 or args.version_code > MAX_VERSION_CODE:
        raise ValueError("version-code is outside the supported range")
    if not args.version_name or len(args.version_name) > 80:
        raise ValueError("version-name must contain 1 to 80 characters")
    if (
        args.minimum_supported_version_code < 0
        or args.minimum_supported_version_code > args.version_code
    ):
        raise ValueError("minimum-supported-version-code must not exceed version-code")

    digest = hashlib.sha256()
    with apk_file.open("rb") as apk:
        while chunk := apk.read(1024 * 1024):
            digest.update(chunk)
    published_at = args.published_at or datetime.now(UTC).replace(
        microsecond=0
    ).isoformat().replace("+00:00", "Z")
    return {
        "schema_version": 1,
        "package_name": "top.yucol.banshao",
        "version_code": args.version_code,
        "version_name": args.version_name,
        "minimum_supported_version_code": args.minimum_supported_version_code,
        "apk_url": validate_url(args.apk_url),
        "apk_size_bytes": size,
        "apk_sha256": digest.hexdigest(),
        "release_notes": load_release_notes(args.notes_file),
        "published_at": published_at,
    }


def main() -> None:
    args = parse_args()
    manifest = build_manifest(args)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(
        f"Wrote {args.output} for version {manifest['version_name']} "
        f"({manifest['version_code']}), {manifest['apk_size_bytes']} bytes, "
        f"sha256={manifest['apk_sha256']}"
    )


if __name__ == "__main__":
    main()
