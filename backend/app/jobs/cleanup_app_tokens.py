from __future__ import annotations

from datetime import timedelta

from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from app.core.config import get_settings
from app.core.security import utcnow
from app.db.session import create_app_engine, create_session_factory
from app.models import AppAccessToken, AppRefreshToken, AppTokenFamily


def cleanup(db: Session) -> dict[str, int]:
    now = utcnow()
    access_result = db.execute(delete(AppAccessToken).where(AppAccessToken.expires_at <= now))
    refresh_result = db.execute(delete(AppRefreshToken).where(AppRefreshToken.expires_at <= now))
    revoked_families = db.scalars(
        select(AppTokenFamily).where(
            AppTokenFamily.revoked_at.is_not(None),
            AppTokenFamily.revoked_at <= now - timedelta(days=30),
        )
    ).all()
    for family in revoked_families:
        db.delete(family)
    db.commit()
    return {
        "expired_access_tokens": int(getattr(access_result, "rowcount", 0) or 0),
        "expired_refresh_tokens": int(getattr(refresh_result, "rowcount", 0) or 0),
        "revoked_families": len(revoked_families),
    }


def main() -> None:
    settings = get_settings()
    engine = create_app_engine(settings.database_url)
    factory = create_session_factory(engine)
    try:
        with factory() as session:
            result = cleanup(session)
        print(
            "cleaned "
            f"access={result['expired_access_tokens']} "
            f"refresh={result['expired_refresh_tokens']} "
            f"families={result['revoked_families']}"
        )
    finally:
        engine.dispose()


if __name__ == "__main__":
    main()
