from __future__ import annotations

from datetime import datetime
from typing import Annotated, Literal
from urllib.parse import urlparse

from pydantic import BaseModel, ConfigDict, Field, field_validator, model_validator

DishStatus = Literal["signature", "experiment", "remake", "archived"]
VersionOutcome = Literal["untested", "success", "partial", "failed"]
SourceType = Literal["original", "adapted"]
Equipment = Literal["stove", "microwave", "oven", "air_fryer", "no_cook", "other"]


def clean_optional(value: str | None) -> str | None:
    if value is None:
        return None
    cleaned = value.strip()
    return cleaned or None


class IngredientInput(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    name: Annotated[str, Field(min_length=1, max_length=60)]
    amount: Annotated[str | None, Field(max_length=30)] = None
    unit: Annotated[str | None, Field(max_length=20)] = None
    note: Annotated[str | None, Field(max_length=120)] = None

    _clean = field_validator("amount", "unit", "note")(clean_optional)


class StepInput(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    text: Annotated[str, Field(min_length=1, max_length=1000)]
    duration_min: Annotated[int | None, Field(ge=0, le=1440)] = None
    tip: Annotated[str | None, Field(max_length=300)] = None

    _clean = field_validator("tip")(clean_optional)


class EquipmentParamInput(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    equipment: Equipment
    setting: Annotated[str, Field(min_length=1, max_length=300)]


class TastingInput(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    score: Annotated[int, Field(ge=1, le=5)]
    would_repeat: bool | None = None
    note: Annotated[str | None, Field(max_length=500)] = None

    _clean = field_validator("note")(clean_optional)


class VersionFields(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    version_title: Annotated[str | None, Field(max_length=60)] = None
    source_type: SourceType = "original"
    source_name: Annotated[str | None, Field(max_length=80)] = None
    source_url: Annotated[str | None, Field(max_length=500)] = None
    change_summary: Annotated[str, Field(min_length=1, max_length=300)] = "初版"
    outcome: VersionOutcome = "untested"
    result_note: Annotated[str | None, Field(max_length=1000)] = None
    next_change: Annotated[str | None, Field(max_length=500)] = None
    ingredients: Annotated[list[IngredientInput], Field(max_length=40)] = []
    steps: Annotated[list[StepInput], Field(max_length=50)] = []
    equipment: list[Equipment] = []
    equipment_params: list[EquipmentParamInput] = []
    time_minutes: Annotated[int | None, Field(ge=1, le=1440)] = None
    servings: Annotated[int | None, Field(ge=1, le=20)] = None
    media_ids: Annotated[list[str], Field(max_length=6)] = []
    tasting: TastingInput | None = None

    _clean = field_validator(
        "version_title", "source_name", "source_url", "result_note", "next_change"
    )(clean_optional)

    @field_validator("source_url")
    @classmethod
    def validate_source_url(cls, value: str | None) -> str | None:
        if value is None:
            return None
        parsed = urlparse(value)
        if parsed.scheme not in {"http", "https"} or not parsed.netloc:
            raise ValueError("source_url 只支持 http/https 链接")
        return value

    @field_validator("equipment")
    @classmethod
    def dedupe_equipment(cls, value: list[Equipment]) -> list[Equipment]:
        return list(dict.fromkeys(value))

    @field_validator("equipment_params")
    @classmethod
    def unique_equipment_params(cls, value: list[EquipmentParamInput]) -> list[EquipmentParamInput]:
        keys = [item.equipment for item in value]
        if len(keys) != len(set(keys)):
            raise ValueError("每个设备只能填写一条参数")
        return value

    @field_validator("media_ids")
    @classmethod
    def unique_media(cls, value: list[str]) -> list[str]:
        if len(value) != len(set(value)):
            raise ValueError("同一张图片不能重复添加")
        return value


class VersionCreate(VersionFields):
    based_on_version_id: str | None = None
    set_as_current: bool = True


class VersionUpdate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    version_title: Annotated[str | None, Field(max_length=60)] = None
    source_type: SourceType | None = None
    source_name: Annotated[str | None, Field(max_length=80)] = None
    source_url: Annotated[str | None, Field(max_length=500)] = None
    change_summary: Annotated[str | None, Field(min_length=1, max_length=300)] = None
    outcome: VersionOutcome | None = None
    result_note: Annotated[str | None, Field(max_length=1000)] = None
    next_change: Annotated[str | None, Field(max_length=500)] = None
    ingredients: Annotated[list[IngredientInput], Field(max_length=40)] | None = None
    steps: Annotated[list[StepInput], Field(max_length=50)] | None = None
    equipment: list[Equipment] | None = None
    equipment_params: list[EquipmentParamInput] | None = None
    time_minutes: Annotated[int | None, Field(ge=1, le=1440)] = None
    servings: Annotated[int | None, Field(ge=1, le=20)] = None
    media_ids: Annotated[list[str], Field(max_length=6)] | None = None
    revision: Annotated[int, Field(ge=1)]

    _clean = field_validator(
        "version_title", "source_name", "source_url", "result_note", "next_change"
    )(clean_optional)

    @field_validator("source_url")
    @classmethod
    def validate_optional_source_url(cls, value: str | None) -> str | None:
        return VersionFields.validate_source_url(value)

    @field_validator("equipment")
    @classmethod
    def dedupe_equipment(cls, value: list[Equipment] | None) -> list[Equipment] | None:
        return list(dict.fromkeys(value)) if value is not None else None

    @field_validator("media_ids")
    @classmethod
    def unique_media(cls, value: list[str] | None) -> list[str] | None:
        if value is not None and len(value) != len(set(value)):
            raise ValueError("同一张图片不能重复添加")
        return value

    @model_validator(mode="after")
    def ensure_some_change(self) -> VersionUpdate:
        if not self.model_fields_set - {"revision"}:
            raise ValueError("至少提交一个需要修改的字段")
        return self


class DishCreate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    name: Annotated[str, Field(min_length=1, max_length=60)]
    status: DishStatus = "experiment"
    tags: Annotated[list[str], Field(max_length=10)] = []
    cover_media_id: str | None = None
    first_version: VersionFields | None = None

    @field_validator("tags")
    @classmethod
    def validate_tags(cls, value: list[str]) -> list[str]:
        cleaned: list[str] = []
        for tag in value:
            item = tag.strip()
            if not item or len(item) > 20:
                raise ValueError("每个标签须为 1—20 个字")
            if item not in cleaned:
                cleaned.append(item)
        return cleaned


class DishUpdate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    name: Annotated[str | None, Field(min_length=1, max_length=60)] = None
    status: DishStatus | None = None
    tags: Annotated[list[str], Field(max_length=10)] | None = None
    cover_media_id: str | None = None
    revision: Annotated[int, Field(ge=1)]

    @field_validator("tags")
    @classmethod
    def validate_tags(cls, value: list[str] | None) -> list[str] | None:
        if value is None:
            return None
        cleaned: list[str] = []
        for tag in value:
            item = tag.strip()
            if not item or len(item) > 20:
                raise ValueError("每个标签须为 1—20 个字")
            if item not in cleaned:
                cleaned.append(item)
        return cleaned

    @model_validator(mode="after")
    def ensure_some_change(self) -> DishUpdate:
        allowed = {"name", "status", "tags", "cover_media_id"}
        if not self.model_fields_set & allowed:
            raise ValueError("至少提交一个需要修改的字段")
        return self


class CurrentVersionRequest(BaseModel):
    version_id: str
    revision: Annotated[int, Field(ge=1)]


class CookLogCreate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    cooked_at: datetime | None = None
    note: Annotated[str | None, Field(max_length=500)] = None

    _clean = field_validator("note")(clean_optional)
