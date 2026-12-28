package top.yucol.banshao.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yucol.banshao.data.IngredientDto
import top.yucol.banshao.data.MediaAssetDto
import top.yucol.banshao.data.StepDto
import top.yucol.banshao.data.VersionPayload

class VersionFormStateTest {
    @Test
    fun buildsCompleteVersionPayloadFromEditableFields() {
        val form = VersionFormState(
            VersionPayload(
                changeSummary = "糖减半",
                outcome = "partial",
                ingredients = listOf(IngredientDto("面粉", "30", "g")),
                steps = listOf(StepDto("搅匀", 2)),
                equipment = listOf("microwave"),
                equipmentParams = listOf(top.yucol.banshao.data.EquipmentParamDto("microwave", "700W 3 分钟")),
                timeMinutes = 8,
                servings = 2,
                mediaIds = listOf("m1")
            )
        )
        form.versionTitle = " 减糖版 "
        form.nextChange = "下次再少 10 秒"
        form.ingredients[0] = form.ingredients[0].copy(note = "过筛")
        form.updateStep(0) { copy(tip = "中途搅拌") }

        val payload = form.toPayload()

        assertEquals("减糖版", payload.versionTitle)
        assertEquals("下次再少 10 秒", payload.nextChange)
        assertEquals("过筛", payload.ingredients.first().note)
        assertEquals("中途搅拌", payload.steps.first().tip)
        assertEquals("700W 3 分钟", payload.equipmentParams.first().setting)
        assertEquals(listOf("m1"), payload.mediaIds)
        assertNull(form.validationError())
    }

    @Test
    fun rejectsIncompleteIngredientOrStepInsteadOfSendingInvalidPayload() {
        val form = VersionFormState(VersionPayload(changeSummary = "第一版"))
        form.ingredients.add(IngredientForm())
        assertTrue(form.validationError()?.contains("食材名") == true)

        form.ingredients.clear()
        form.steps.add(StepForm())
        assertTrue(form.validationError()?.contains("步骤内容") == true)
    }

    @Test
    fun keepsUploadedPhotosWhenEditingMediaList() {
        val asset = MediaAssetDto(id = "photo-1", thumbUrl = "/api/v1/media/photo-1?variant=thumb")
        val form = VersionFormState(VersionPayload(changeSummary = "初版"), listOf(asset))
        form.media.add(MediaAssetDto(id = "photo-2"))

        assertEquals(listOf("photo-1", "photo-2"), form.toPayload().mediaIds)
        form.media.remove(asset)
        assertEquals(listOf("photo-2"), form.toPayload().mediaIds)
    }
}
