package top.yucol.banshao.data

import android.content.Context
import androidx.core.content.edit
import java.util.UUID
import top.yucol.banshao.BuildConfig
import top.yucol.banshao.core.auth.TokenStore
import top.yucol.banshao.core.network.ApiException
import top.yucol.banshao.core.network.BanshaoApi

data class SessionSnapshot(
    val user: UserDto,
    val spaces: List<SpaceSummaryDto>
)

class BanshaoRepository(
    private val api: BanshaoApi,
    private val tokenStore: TokenStore,
    context: Context
) {
    private val preferences = context.getSharedPreferences("banshao_preferences", Context.MODE_PRIVATE)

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

    suspend fun overview(spaceId: String): OverviewDto = api.overview(spaceId)

    suspend fun dishes(spaceId: String): PageDto<DishCardDto> = api.dishes(spaceId)

    suspend fun createDish(
        spaceId: String,
        name: String,
        changeSummary: String,
        outcome: String
    ): CreatedDishDto = api.createDish(
        spaceId,
        QuickDishRequest(
            name = name.trim(),
            firstVersion = QuickVersionRequest(
                changeSummary = changeSummary.trim(),
                outcome = outcome
            )
        )
    )

    suspend fun tonight(spaceId: String, exclude: List<String>): TonightResponseDto =
        api.tonight(spaceId, exclude)

    suspend fun logout() {
        try {
            api.logout()
        } catch (_: ApiException) {
            // Local tokens must still be discarded if the network is unavailable.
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
    }
}
