package top.yucol.banshao.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import top.yucol.banshao.data.EquipmentParamDto
import top.yucol.banshao.data.IngredientDto
import top.yucol.banshao.data.MediaAssetDto
import top.yucol.banshao.data.StepDto
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.VersionDto
import top.yucol.banshao.data.VersionPayload

data class IngredientForm(
    var name: String = "",
    var amount: String = "",
    var unit: String = "",
    var note: String = ""
)

data class StepForm(
    var text: String = "",
    var durationMinutes: String = "",
    var tip: String = ""
)

@Stable
class VersionFormState(
    initial: VersionPayload,
    initialMedia: List<MediaAssetDto> = initial.mediaIds.map(::mediaAssetFromId)
) {
    var versionTitle by mutableStateOf(initial.versionTitle.orEmpty())
    var sourceType by mutableStateOf(initial.sourceType)
    var sourceName by mutableStateOf(initial.sourceName.orEmpty())
    var sourceUrl by mutableStateOf(initial.sourceUrl.orEmpty())
    var changeSummary by mutableStateOf(initial.changeSummary)
    var outcome by mutableStateOf(initial.outcome)
    var resultNote by mutableStateOf(initial.resultNote.orEmpty())
    var nextChange by mutableStateOf(initial.nextChange.orEmpty())
    var timeMinutes by mutableStateOf(initial.timeMinutes?.toString().orEmpty())
    var servings by mutableStateOf(initial.servings?.toString().orEmpty())

    val ingredients = mutableStateListOf<IngredientForm>().apply {
        addAll(initial.ingredients.map { IngredientForm(it.name, it.amount.orEmpty(), it.unit.orEmpty(), it.note.orEmpty()) })
    }
    val steps = mutableStateListOf<StepForm>().apply {
        addAll(initial.steps.map {
            StepForm(it.text, it.durationMin?.toString().orEmpty(), it.tip.orEmpty())
        })
    }
    val equipment = mutableStateListOf<String>().apply { addAll(initial.equipment) }
    val equipmentParams = mutableStateMapOf<String, String>().apply {
        initial.equipmentParams.forEach { put(it.equipment, it.setting) }
    }
    val media = mutableStateListOf<MediaAssetDto>().apply { addAll(initialMedia) }

    fun toggleEquipment(value: String) {
        if (value in equipment) {
            equipment.remove(value)
            equipmentParams.remove(value)
        } else {
            equipment.add(value)
        }
    }

    fun updateIngredient(index: Int, transform: IngredientForm.() -> IngredientForm) {
        ingredients[index] = ingredients[index].transform()
    }

    fun updateStep(index: Int, transform: StepForm.() -> StepForm) {
        steps[index] = steps[index].transform()
    }

    fun moveStep(index: Int, delta: Int) {
        val target = index + delta
        if (index !in steps.indices || target !in steps.indices) return
        val current = steps[index]
        steps[index] = steps[target]
        steps[target] = current
    }

    fun toPayload(tasting: TastingInputDto? = null): VersionPayload = VersionPayload(
        versionTitle = versionTitle.trim().takeIf { it.isNotEmpty() },
        sourceType = sourceType,
        sourceName = sourceName.trim().takeIf { it.isNotEmpty() },
        sourceUrl = sourceUrl.trim().takeIf { it.isNotEmpty() },
        changeSummary = changeSummary.trim(),
        outcome = outcome,
        resultNote = resultNote.trim().takeIf { it.isNotEmpty() },
        nextChange = nextChange.trim().takeIf { it.isNotEmpty() },
        ingredients = ingredients.map {
            IngredientDto(
                name = it.name.trim(),
                amount = it.amount.trim().takeIf(String::isNotEmpty),
                unit = it.unit.trim().takeIf(String::isNotEmpty),
                note = it.note.trim().takeIf(String::isNotEmpty)
            )
        },
        steps = steps.map {
            StepDto(
                text = it.text.trim(),
                durationMin = it.durationMinutes.trim().toIntOrNull(),
                tip = it.tip.trim().takeIf(String::isNotEmpty)
            )
        },
        equipment = equipment.toList(),
        equipmentParams = equipment.mapNotNull { item ->
            equipmentParams[item]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                EquipmentParamDto(item, it)
            }
        },
        timeMinutes = timeMinutes.trim().toIntOrNull(),
        servings = servings.trim().toIntOrNull(),
        mediaIds = media.map(MediaAssetDto::id),
        tasting = tasting
    )

    fun validationError(): String? {
        if (versionTitle.trim().length > 60) return "版本名最多 60 个字。"
        if (sourceName.trim().length > 80) return "来源名最多 80 个字。"
        if (sourceUrl.isNotBlank() && !Regex("^https?://\\S+$", RegexOption.IGNORE_CASE).matches(sourceUrl.trim())) {
            return "来源链接需要以 http:// 或 https:// 开头。"
        }
        if (changeSummary.isBlank()) return "写一句这次改了什么。"
        if (changeSummary.trim().length > 300) return "这次改了什么最多 300 个字。"
        if (resultNote.trim().length > 1000) return "结果说明最多 1000 个字。"
        if (nextChange.trim().length > 500) return "下次调整最多 500 个字。"
        if (timeMinutes.isNotBlank()) {
            val value = timeMinutes.toIntOrNull()
            if (value == null || value !in 1..1440) return "耗时请输入 1—1440 的整数分钟。"
        }
        if (servings.isNotBlank()) {
            val value = servings.toIntOrNull()
            if (value == null || value !in 1..20) return "份数请输入 1—20 的整数。"
        }
        if (ingredients.size > 40) return "最多 40 项食材。"
        if (ingredients.any { it.name.isBlank() }) return "食材名不能为空，空行可以先删掉。"
        if (ingredients.any { it.name.trim().length > 60 }) return "食材名最多 60 个字。"
        if (steps.size > 50) return "最多 50 个步骤。"
        if (steps.any { it.text.isBlank() }) return "步骤内容不能为空，空行可以先删掉。"
        if (steps.any { it.text.trim().length > 1000 }) return "单步最多 1000 个字。"
        if (steps.any {
                val value = it.durationMinutes.trim().toIntOrNull()
                it.durationMinutes.isNotBlank() && (value == null || value !in 0..1440)
            }
        ) return "步骤用时请输入 0—1440 的整数分钟。"
        if (media.size > 6) return "一个版本最多放 6 张照片。"
        return null
    }
}

fun VersionDto.toPayload(): VersionPayload = VersionPayload(
    versionTitle = versionTitle,
    sourceType = sourceType,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    changeSummary = changeSummary,
    outcome = outcome,
    resultNote = resultNote,
    nextChange = nextChange,
    ingredients = ingredients,
    steps = steps,
    equipment = equipment,
    equipmentParams = equipmentParams,
    timeMinutes = timeMinutes,
    servings = servings,
    mediaIds = media.map(MediaAssetDto::id)
)

fun mediaAssetFromId(id: String): MediaAssetDto = MediaAssetDto(
    id = id,
    url = "/api/v1/media/$id?variant=full",
    thumbUrl = "/api/v1/media/$id?variant=thumb"
)
