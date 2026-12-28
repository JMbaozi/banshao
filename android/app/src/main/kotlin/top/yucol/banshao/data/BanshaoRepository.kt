package top.yucol.banshao.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yucol.banshao.BuildConfig
import top.yucol.banshao.core.auth.TokenStore
import top.yucol.banshao.core.network.ApiException
import top.yucol.banshao.core.network.BanshaoApi
import top.yucol.banshao.core.network.BanshaoWriteJson

data class SessionSnapshot(
    val user: UserDto,
    val spaces: List<SpaceSummaryDto>
)

class BanshaoRepository(
    private val api: BanshaoApi,
    private val tokenStore: TokenStore,
    context: Context
) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("banshao_preferences", Context.MODE_PRIVATE)
    private val imageCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun restore(): SessionSnapshot? {
        if (!tokenStore.hasSession()) return null
        return try {
            api.me().toSnapshot()
        } catch (_: ApiException) {
            null
        }
    }

    suspend fun register(email: String, password: String, nickname: String): SessionSnapshot {
        val tokens = api.register(
            RegisterAppRequest(
                email = email.trim(),
                password = password,
                nickname = nickname.trim(),
                device = currentDevice()
            )
        )
        tokenStore.save(tokens.accessToken, tokens.refreshToken)
        return requireNotNull(tokens.toSnapshot())
    }

    suspend fun login(email: String, password: String): SessionSnapshot {
        val tokens = api.login(
            LoginAppRequest(email = email.trim(), password = password, device = currentDevice())
        )
        tokenStore.save(tokens.accessToken, tokens.refreshToken)
        return requireNotNull(tokens.toSnapshot())
    }

    suspend fun refreshSession(): SessionSnapshot = api.me().toSnapshot()

    suspend fun createSpace(name: String): SessionSnapshot {
        val created = api.createSpace(name.trim())
        setActiveSpace(created.id)
        return api.me().toSnapshot()
    }

    suspend fun acceptInvite(rawToken: String): SessionSnapshot {
        val token = extractInviteToken(rawToken)
        val space = api.acceptInvite(token)
        setActiveSpace(space.id)
        return api.me().toSnapshot()
    }

    suspend fun space(spaceId: String): SpaceDetailDto = api.space(spaceId)

    suspend fun renameSpace(spaceId: String, name: String): SpaceDetailDto =
        api.renameSpace(spaceId, name.trim())

    suspend fun createInvite(spaceId: String): InviteResultDto = api.createInvite(spaceId)

    suspend fun leaveSpace(spaceId: String) = api.leaveSpace(spaceId)

    suspend fun deleteSpace(spaceId: String, confirmName: String) =
        api.deleteSpace(spaceId, confirmName)

    suspend fun updateProfile(nickname: String): UserDto = api.updateProfile(nickname.trim())

    suspend fun changePassword(currentPassword: String, newPassword: String) =
        api.changePassword(currentPassword, newPassword)

    suspend fun overview(spaceId: String): OverviewDto = api.overview(spaceId)

    suspend fun dishes(
        spaceId: String,
        status: String?,
        equipment: String?,
        maxMinutes: Int?,
        query: String?,
        sort: String,
        page: Int
    ): PageDto<DishDto> = api.dishes(
        spaceId = spaceId,
        status = status,
        equipment = equipment,
        maxMinutes = maxMinutes,
        query = query,
        sort = sort,
        page = page
    )

    suspend fun failedVersions(spaceId: String, page: Int): PageDto<FailedVersionItemDto> =
        api.failedVersions(spaceId, page)

    suspend fun createDish(spaceId: String, request: DishCreateRequest): DishDto =
        api.createDish(spaceId, request)

    suspend fun dish(dishId: String, versionId: String?): DishDto = api.dish(dishId, versionId)

    suspend fun updateDishStatus(dishId: String, status: String, revision: Int): DishDto =
        api.updateDishStatus(dishId, status, revision)

    suspend fun createVersion(
        dishId: String,
        payload: VersionPayload,
        basedOnVersionId: String?,
        setAsCurrent: Boolean
    ): VersionDto = api.createVersion(dishId, payload, basedOnVersionId, setAsCurrent)

    suspend fun updateVersion(versionId: String, payload: VersionPayload, revision: Int): VersionDto =
        api.updateVersion(versionId, payload, revision)

    suspend fun setCurrentVersion(dishId: String, versionId: String, revision: Int) =
        api.setCurrentVersion(dishId, versionId, revision)

    suspend fun upsertTasting(versionId: String, input: TastingInputDto): TastingDto =
        api.upsertTasting(versionId, input)

    suspend fun createCookLog(versionId: String, note: String?): CookLogDto =
        api.createCookLog(versionId, note)

    suspend fun tonight(
        spaceId: String,
        equipment: String?,
        maxMinutes: Int?,
        includeExperiment: Boolean,
        exclude: List<String>
    ): TonightResponseDto = api.tonight(spaceId, equipment, maxMinutes, includeExperiment, exclude)

    suspend fun upload(spaceId: String, uri: Uri): MediaAssetDto = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val mimeType = resolver.getType(uri)?.lowercase().orEmpty()
        if (mimeType !in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")) {
            throw ApiException(422, "UNSUPPORTED_IMAGE", "请选择 JPG、PNG 或 WebP 图片。")
        }
        var displayName = "photo-${System.currentTimeMillis()}"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0) displayName = cursor.getString(column) ?: displayName
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw ApiException(422, "IMAGE_UNREADABLE", "这张照片暂时读不出来，请换一张。")
        if (bytes.size > 10 * 1024 * 1024) {
            throw ApiException(413, "IMAGE_TOO_LARGE", "单张照片不能超过 10MB，请先压缩后再选。")
        }
        api.uploadMedia(
            spaceId = spaceId,
            filename = displayName,
            mimeType = if (mimeType == "image/jpg") "image/jpeg" else mimeType,
            bytes = bytes
        )
    }

    suspend fun loadBitmap(path: String): Bitmap? {
        imageCache.get(path)?.let { return it }
        return try {
            val bytes = api.downloadMedia(path)
            val bitmap = withContext(Dispatchers.Default) {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } ?: return null
            imageCache.put(path, bitmap)
            bitmap
        } catch (_: ApiException) {
            null
        }
    }

    fun saveDraft(key: String, payload: VersionPayload) {
        preferences.edit {
            putString("$DRAFT_PREFIX$key", BanshaoWriteJson.encodeToString(VersionPayload.serializer(), payload))
            putLong("${DRAFT_PREFIX}${key}_updated", System.currentTimeMillis())
        }
    }

    fun loadDraft(key: String): VersionPayload? {
        val savedAt = preferences.getLong("${DRAFT_PREFIX}${key}_updated", 0L)
        if (savedAt == 0L || System.currentTimeMillis() - savedAt > 7L * 24 * 60 * 60 * 1000) {
            clearDraft(key)
            return null
        }
        val encoded = preferences.getString("$DRAFT_PREFIX$key", null) ?: return null
        return runCatching { BanshaoWriteJson.decodeFromString<VersionPayload>(encoded) }.getOrNull()
    }

    fun clearDraft(key: String) {
        preferences.edit {
            remove("$DRAFT_PREFIX$key")
            remove("${DRAFT_PREFIX}${key}_updated")
        }
    }

    suspend fun logout() {
        try {
            api.logout()
        } catch (_: ApiException) {
        } finally {
            tokenStore.clear()
        }
    }

    fun activeSpaceId(): String? = preferences.getString(KEY_ACTIVE_SPACE, null)

    fun setActiveSpace(spaceId: String) {
        preferences.edit { putString(KEY_ACTIVE_SPACE, spaceId) }
    }

    private fun TokenResponse.toSnapshot(): SessionSnapshot? {
        val user = user ?: return null
        return SessionSnapshot(user, spaces)
    }

    private fun MeResponse.toSnapshot() = SessionSnapshot(user, spaces)

    private fun currentDevice(): DeviceDto {
        val installId = preferences.getString(KEY_INSTALL_ID, null) ?: UUID.randomUUID().toString().also {
            preferences.edit { putString(KEY_INSTALL_ID, it) }
        }
        return DeviceDto(
            installId = installId,
            name = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().take(80),
            appVersion = BuildConfig.VERSION_NAME
        )
    }

    private fun extractInviteToken(value: String): String {
        val trimmed = value.trim()
        val marker = "/invite/"
        return if (marker in trimmed) {
            trimmed.substringAfter(marker).substringBefore('?').substringBefore('#')
        } else {
            trimmed
        }
    }

    private companion object {
        const val KEY_ACTIVE_SPACE = "active_space_id"
        const val KEY_INSTALL_ID = "install_id"
        const val DRAFT_PREFIX = "version_draft_"
    }
}
