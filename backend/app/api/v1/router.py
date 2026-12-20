from __future__ import annotations

from fastapi import APIRouter

from app.api.v1 import auth, discovery, dishes, media, spaces

api_router = APIRouter(prefix="/api/v1")
api_router.include_router(auth.router)
api_router.include_router(spaces.router)
api_router.include_router(dishes.router)
api_router.include_router(media.router)
api_router.include_router(discovery.router)
