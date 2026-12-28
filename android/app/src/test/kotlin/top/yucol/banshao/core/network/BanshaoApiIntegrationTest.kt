package top.yucol.banshao.core.network

import java.util.Base64
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import top.yucol.banshao.data.DeviceDto
import top.yucol.banshao.data.DishCreateRequest
import top.yucol.banshao.data.EquipmentParamDto
import top.yucol.banshao.data.IngredientDto
import top.yucol.banshao.data.LoginAppRequest
import top.yucol.banshao.data.ProfileUpdateRequest
import top.yucol.banshao.data.QuickVersionRequest
import top.yucol.banshao.data.RegisterAppRequest
import top.yucol.banshao.data.StepDto
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.VersionPayload

class BanshaoApiIntegrationTest {
    @Test
    fun nativeContractRunsCompleteCoreFlowAgainstIsolatedBackend() = runBlocking {
        val baseUrl = System.getenv("BANSHAO_INTEGRATION_BASE_URL").orEmpty()
        assumeTrue("Set BANSHAO_INTEGRATION_BASE_URL to run the local API flow.", baseUrl.isNotBlank())
        val accessToken = AtomicReference<String>()
        val client = authenticatedClient(accessToken)
        val api = BanshaoApi(baseUrl, client)
        val suffix = UUID.randomUUID().toString().take(8)
        val email = "android-$suffix@example.com"
        val password = "native-flow-pass-123"
        val device = DeviceDto(
            installId = "integration-$suffix",
            name = "Native contract test",
            appVersion = "test"
        )

        val registered = api.register(RegisterAppRequest(email, password, "小半", device))
        accessToken.set(registered.accessToken)
        val space = api.createSpace("安卓原生联调")

        val png = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
        )
        val media = api.uploadMedia(space.id, "dish.png", "image/png", png)
        assertTrue(media.id.isNotBlank())
        assertTrue(api.downloadMedia(media.thumbUrl).isNotEmpty())

        val firstPayload = VersionPayload(
            versionTitle = "初版",
            sourceType = "adapted",
            sourceName = "家里的旧食谱",
            sourceUrl = "https://example.com/recipe",
            changeSummary = "糖减到 30g，微波炉 700W 3 分钟。",
            outcome = "partial",
            resultNote = "中间有点湿。",
            nextChange = "多转 20 秒。",
            ingredients = listOf(IngredientDto("可可粉", "20", "g", "过筛")),
            steps = listOf(StepDto("搅匀。", 2), StepDto("微波加热。", 3, "中途搅拌。")),
            equipment = listOf("microwave"),
            equipmentParams = listOf(EquipmentParamDto("microwave", "700W，3 分钟")),
            timeMinutes = 8,
            servings = 2,
            mediaIds = listOf(media.id),
            tasting = TastingInputDto(4, true, "偏湿润，但味道不错。")
        )
        val created = api.createDish(
            space.id,
            DishCreateRequest(
                name = "微波炉巧克力蛋糕",
                status = "experiment",
                tags = listOf("微波炉", "甜品"),
                firstVersion = firstPayload.toQuickVersion()
            )
        )
        assertEquals(1, created.selectedVersion?.versionNo)
        assertEquals("可可粉", created.selectedVersion?.ingredients?.first()?.name)
        assertEquals(1, created.selectedVersion?.media?.size)
        assertEquals(media.id, created.selectedVersion?.media?.first()?.id)

        val second = api.createVersion(
            dishId = created.id,
            payload = firstPayload.copy(
                versionTitle = "加时版",
                changeSummary = "微波炉再加 20 秒。",
                outcome = "success",
                mediaIds = emptyList(),
                tasting = null
            ),
            basedOnVersionId = created.selectedVersion?.id,
            setAsCurrent = true
        )
        assertEquals(2, second.versionNo)
        assertEquals("success", second.outcome)

        val edited = api.updateVersion(
            second.id,
            second.copy(
                nextChange = null,
                resultNote = "这次中心刚好。",
                versionTitle = "最终加时版"
            ).toPayload(),
            second.revision
        )
        assertEquals("这次中心刚好。", edited.resultNote)
        assertEquals(null, edited.nextChange)

        val tasting = api.upsertTasting(
            created.selectedVersion!!.id,
            TastingInputDto(5, false, "冷却后更紧实。")
        )
        assertEquals(5, tasting.score)
        assertEquals(false, tasting.wouldRepeat)

        val cookLog = api.createCookLog(second.id, "这次没有夹生。")
        assertEquals(2, cookLog.versionNo)
        assertEquals("这次没有夹生。", cookLog.note)

        val detail = api.dish(created.id, edited.id)
        assertEquals(2, detail.versions.size)
        assertEquals(edited.id, detail.selectedVersion?.id)
        assertEquals(1, detail.cookLogs.size)

        val firstVersionId = created.selectedVersion!!.id
        api.setCurrentVersion(created.id, firstVersionId, detail.revision)
        val switched = api.dish(created.id)
        assertEquals(firstVersionId, switched.currentVersion?.id)
        api.setCurrentVersion(created.id, edited.id, switched.revision)
        val switchedBack = api.dish(created.id)
        assertEquals(edited.id, switchedBack.currentVersion?.id)
        val archived = api.updateDishStatus(created.id, "archived", switchedBack.revision)
        assertEquals("archived", archived.status)
        val restored = api.updateDishStatus(created.id, "experiment", archived.revision)
        assertEquals("experiment", restored.status)

        val filtered = api.dishes(
            spaceId = space.id,
            status = "experiment",
            equipment = "microwave",
            maxMinutes = 15,
            query = "可可",
            sort = "rating"
        )
        assertEquals(1, filtered.total)
        assertEquals(created.id, filtered.items.single().id)

        val tonight = api.tonight(space.id, equipment = "microwave", includeExperiment = true)
        assertEquals(1, tonight.items.size)
        assertEquals(created.id, tonight.items.single().dish.id)

        val overview = api.overview(space.id)
        assertEquals(1, overview.counts.dishes)
        assertEquals(2, overview.counts.versions)
        assertEquals(1, overview.counts.cookedThisMonth)

        val invite = api.createInvite(space.id)
        assertTrue(invite.inviteUrl.contains("/invite/"))
        val renamed = api.renameSpace(space.id, "安卓原生完整联调")
        assertEquals("安卓原生完整联调", renamed.name)
        val profile = api.updateProfile("小半同学")
        assertEquals("小半同学", profile.nickname)

        val partnerToken = AtomicReference<String>()
        val partnerApi = BanshaoApi(baseUrl, authenticatedClient(partnerToken))
        val partner = partnerApi.register(
            RegisterAppRequest(
                email = "android-partner-$suffix@example.com",
                password = password,
                nickname = "另一半",
                device = device.copy(installId = "partner-$suffix")
            )
        )
        partnerToken.set(partner.accessToken)
        val joined = partnerApi.acceptInvite(invite.token)
        assertEquals(space.id, joined.id)
        assertEquals(2, joined.memberCount)
        partnerApi.leaveSpace(space.id)
        api.deleteSpace(space.id, renamed.name)

        api.changePassword(password, "native-flow-pass-456")

        val anonymous = BanshaoApi(baseUrl, OkHttpClient.Builder().build())
        val relogin = anonymous.login(LoginAppRequest(email, "native-flow-pass-456", device))
        assertEquals(email, relogin.user?.email)
    }

    private fun authenticatedClient(accessToken: AtomicReference<String>): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val current = accessToken.get()
                val request = if (current.isNullOrBlank()) {
                    chain.request()
                } else {
                    chain.request().newBuilder().header("Authorization", "Bearer $current").build()
                }
                chain.proceed(request)
            }
            .build()

    private fun VersionPayload.toQuickVersion() = QuickVersionRequest(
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
        mediaIds = mediaIds,
        tasting = tasting
    )

    private fun top.yucol.banshao.data.VersionDto.toPayload() = VersionPayload(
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
        mediaIds = media.map { it.id }
    )
}
