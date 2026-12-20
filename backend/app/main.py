from __future__ import annotations

import logging
import uuid
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request, Response
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from sqlalchemy import text

from app import models as _models  # noqa: F401
from app.api.v1.router import api_router
from app.core.config import Settings, get_settings
from app.core.errors import register_exception_handlers
from app.db.base import Base
from app.db.session import create_app_engine, create_session_factory

logger = logging.getLogger("banshao")


def create_app(settings: Settings | None = None) -> FastAPI:
    config = settings or get_settings()
    engine = create_app_engine(config.database_url)
    session_factory = create_session_factory(engine)
    config.upload_dir.mkdir(parents=True, exist_ok=True)
    if not config.is_production:
        Base.metadata.create_all(engine)

    @asynccontextmanager
    async def lifespan(_: FastAPI) -> AsyncIterator[None]:
        yield
        engine.dispose()

    app = FastAPI(
        title="半勺 Banshao API",
        version="0.1.0",
        docs_url=None if config.is_production else "/api/v1/docs",
        redoc_url=None,
        openapi_url=None if config.is_production else "/api/v1/openapi.json",
        lifespan=lifespan,
    )
    app.state.settings = config
    app.state.engine = engine
    app.state.session_factory = session_factory
    app.add_middleware(
        CORSMiddleware,
        allow_origins=config.origins,
        allow_credentials=True,
        allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
        allow_headers=["Content-Type", "X-Request-ID"],
    )

    @app.middleware("http")
    async def request_context(request: Request, call_next: object) -> Response:
        request_id = request.headers.get("X-Request-ID") or f"req_{uuid.uuid4().hex}"
        request.state.request_id = request_id
        if request.method in {"POST", "PUT", "PATCH", "DELETE"}:
            origin = request.headers.get("origin")
            if origin:
                request_origin = origin.rstrip("/")
                if request_origin not in {*config.origins, config.app_base_url.rstrip("/")}:
                    return JSONResponse(
                        status_code=403,
                        media_type="application/problem+json",
                        content={
                            "code": "FORBIDDEN",
                            "message": "请求来源不被允许。",
                            "details": {},
                            "request_id": request_id,
                        },
                    )
        response: Response = await call_next(request)  # type: ignore[operator]
        response.headers["X-Request-ID"] = request_id
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
        response.headers["Permissions-Policy"] = "camera=(), geolocation=(), microphone=()"
        if config.is_production:
            response.headers["Strict-Transport-Security"] = "max-age=31536000; includeSubDomains"
            response.headers["Content-Security-Policy"] = (
                "default-src 'self'; img-src 'self' data: blob:; "
                "style-src 'self' 'unsafe-inline'; script-src 'self'; connect-src 'self'"
            )
        return response

    register_exception_handlers(app)
    app.include_router(api_router)

    @app.get("/api/v1/health", tags=["health"])
    def health() -> JSONResponse:
        try:
            with engine.connect() as connection:
                connection.execute(text("SELECT 1"))
            probe = config.upload_dir / ".write-probe"
            probe.write_bytes(b"ok")
            probe.unlink(missing_ok=True)
        except Exception:
            logger.exception("health check failed")
            return JSONResponse(status_code=503, content={"status": "unavailable"})
        return JSONResponse(content={"status": "ok"})

    return app


app = create_app()
