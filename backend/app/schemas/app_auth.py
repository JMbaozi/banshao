from __future__ import annotations

from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, EmailStr, Field, StringConstraints

Nickname = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=24)]


class DeviceInfo(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    install_id: Annotated[str, Field(min_length=16, max_length=128)]
    name: Annotated[str, Field(min_length=1, max_length=80)]
    platform: Literal["android"] = "android"
    app_version: Annotated[str, Field(min_length=1, max_length=32)]


class AppRegisterRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    email: EmailStr
    password: Annotated[str, Field(min_length=8, max_length=128)]
    nickname: Nickname
    device: DeviceInfo


class AppLoginRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    email: EmailStr
    password: Annotated[str, Field(min_length=1, max_length=128)]
    device: DeviceInfo


class AppRefreshRequest(BaseModel):
    refresh_token: Annotated[str, Field(min_length=32, max_length=256)]


class AppLogoutAllRequest(BaseModel):
    keep_current: bool = True
