package top.yucol.banshao.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeviceDto(
    @SerialName("install_id") val installId: String,
    val name: String,
    val platform: String = "android",
    @SerialName("app_version") val appVersion: String
)

@Serializable
data class RegisterAppRequest(
    val email: String,
    val password: String,
    val nickname: String,
    val device: DeviceDto
)

@Serializable
data class LoginAppRequest(
    val email: String,
    val password: String,
    val device: DeviceDto
)

@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class UserDto(
    val id: String,
    val nickname: String,
    val email: String
)

@Serializable
data class SpaceSummaryDto(
    val id: String,
    val name: String,
    val role: String,
    @SerialName("joined_at") val joinedAt: String,
    @SerialName("member_count") val memberCount: Int,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class MeResponse(
    val user: UserDto,
    val spaces: List<SpaceSummaryDto> = emptyList()
)

@Serializable
data class SpaceDetailDto(
    val id: String,
    val name: String
)

@Serializable
data class SpaceNameRequest(val name: String)

@Serializable
data class InviteAcceptRequest(val token: String)

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("access_expires_at") val accessExpiresAt: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("refresh_expires_at") val refreshExpiresAt: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    val user: UserDto? = null,
    val spaces: List<SpaceSummaryDto> = emptyList()
)

@Serializable
data class ProblemDto(
    val code: String = "UNKNOWN",
    val message: String = "服务暂时没有回应，请稍后再试。",
    @SerialName("request_id") val requestId: String = ""
)

@Serializable
data class TastingDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val nickname: String,
    val score: Int,
    @SerialName("would_repeat") val wouldRepeat: Boolean? = null,
    val note: String? = null,
    @SerialName("is_me") val isMe: Boolean = false
)

@Serializable
data class CurrentVersionDto(
    val id: String,
    @SerialName("version_no") val versionNo: Int,
    val outcome: String,
    @SerialName("change_summary") val changeSummary: String,
    @SerialName("time_minutes") val timeMinutes: Int? = null,
    val equipment: List<String> = emptyList(),
    val tastings: List<TastingDto> = emptyList()
)

@Serializable
data class DishCardDto(
    val id: String,
    val name: String,
    val status: String,
    val tags: List<String> = emptyList(),
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("current_version") val currentVersion: CurrentVersionDto? = null,
    @SerialName("last_cooked_at") val lastCookedAt: String? = null,
    @SerialName("cook_count") val cookCount: Int = 0,
    @SerialName("updated_at") val updatedAt: String,
    val revision: Int
)

@Serializable
data class CookLogDto(
    val id: String,
    @SerialName("dish_name") val dishName: String,
    @SerialName("version_no") val versionNo: Int,
    @SerialName("cooked_at") val cookedAt: String,
    val note: String? = null
)

@Serializable
data class OverviewDto(
    val space: SpaceOverviewDto,
    val counts: CountsDto,
    @SerialName("recent_experiments") val recentExperiments: List<DishCardDto> = emptyList(),
    @SerialName("want_to_remake") val wantToRemake: List<DishCardDto> = emptyList(),
    @SerialName("recent_cook_logs") val recentCookLogs: List<CookLogDto> = emptyList()
)

@Serializable
data class SpaceOverviewDto(
    val id: String,
    val name: String,
    @SerialName("member_count") val memberCount: Int
)

@Serializable
data class CountsDto(
    val dishes: Int = 0,
    val versions: Int = 0,
    @SerialName("failed_versions") val failedVersions: Int = 0,
    @SerialName("cooked_this_month") val cookedThisMonth: Int = 0
)

@Serializable
data class PageDto<T>(
    val items: List<T>,
    val total: Int,
    val page: Int,
    @SerialName("page_size") val pageSize: Int
)

@Serializable
data class QuickDishRequest(
    val name: String,
    val status: String = "experiment",
    val tags: List<String> = emptyList(),
    @SerialName("cover_media_id") val coverMediaId: String? = null,
    @SerialName("first_version") val firstVersion: QuickVersionRequest
)

@Serializable
data class QuickVersionRequest(
    @SerialName("version_title") val versionTitle: String? = null,
    @SerialName("source_type") val sourceType: String = "original",
    @SerialName("change_summary") val changeSummary: String,
    val outcome: String,
    val ingredients: List<IngredientDto> = emptyList(),
    val steps: List<StepDto> = emptyList(),
    val equipment: List<String> = emptyList(),
    @SerialName("media_ids") val mediaIds: List<String> = emptyList()
)

@Serializable
data class IngredientDto(
    val name: String,
    val amount: String? = null,
    val unit: String? = null,
    val note: String? = null
)

@Serializable
data class StepDto(
    val text: String,
    @SerialName("duration_min") val durationMin: Int? = null,
    val tip: String? = null
)

@Serializable
data class CreatedDishDto(
    val id: String,
    val name: String
)

@Serializable
data class TonightResponseDto(
    val items: List<TonightItemDto> = emptyList()
)

@Serializable
data class TonightItemDto(
    val dish: TonightDishDto,
    @SerialName("version_id") val versionId: String,
    @SerialName("version_no") val versionNo: Int,
    val outcome: String,
    val reason: String,
    val tags: List<String> = emptyList()
)

@Serializable
data class TonightDishDto(
    val id: String,
    val name: String,
    val status: String,
    @SerialName("cover_url") val coverUrl: String? = null
)
