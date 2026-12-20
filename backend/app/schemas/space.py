from __future__ import annotations

from typing import Annotated

from pydantic import BaseModel, ConfigDict, Field, StringConstraints

SpaceName = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=30)]


class SpaceCreateRequest(BaseModel):
    name: SpaceName = "我们的厨房"


class SpaceUpdateRequest(BaseModel):
    name: SpaceName


class InviteAcceptRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    token: Annotated[str, Field(min_length=20, max_length=256)]


class SpaceDeleteRequest(BaseModel):
    confirm_name: Annotated[str, Field(min_length=1, max_length=30)]
