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
data class UserBriefDto(
    val id: String = "",
    val nickname: String = "已离开的成员"
)

@Serializable
data class SpaceSummaryDto(
    val id: String,
    val name: String,
    val role: String,
    @SerialName("joined_at") val joinedAt: String = "",
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class SpaceMemberDto(
    @SerialName("user_id") val userId: String,
    val nickname: String,
    val email: String,
    val role: String,
    @SerialName("joined_at") val joinedAt: String = ""
)

@Serializable
data class SpaceDetailDto(
    val id: String,
    val name: String,
    @SerialName("owner_id") val ownerId: String = "",
    val members: List<SpaceMemberDto> = emptyList(),
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class MeResponse(
    val user: UserDto,
    val spaces: List<SpaceSummaryDto> = emptyList()
)

@Serializable
data class SpaceNameRequest(val name: String)

@Serializable
data class InviteAcceptRequest(val token: String)

@Serializable
data class InviteResultDto(
    val token: String,
    @SerialName("invite_url") val inviteUrl: String,
    @SerialName("expires_at") val expiresAt: String
)

@Serializable
data class SpaceDeleteRequest(@SerialName("confirm_name") val confirmName: String)

@Serializable
data class ProfileUpdateRequest(val nickname: String)

@Serializable
data class ProfileResponseDto(val user: UserDto)

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String
)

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
    val id: String = "",
    @SerialName("version_id") val versionId: String = "",
    @SerialName("user_id") val userId: String = "",
    val nickname: String = "",
    val score: Int,
    @SerialName("would_repeat") val wouldRepeat: Boolean? = null,
    val note: String? = null,
    @SerialName("is_me") val isMe: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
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
data class EquipmentParamDto(
    val equipment: String,
    val setting: String
)

@Serializable
data class MediaAssetDto(
    val id: String,
    val url: String = "",
    @SerialName("thumb_url") val thumbUrl: String = "",
    val width: Int = 0,
    val height: Int = 0,
    @SerialName("mime_type") val mimeType: String = "",
    @SerialName("byte_size") val byteSize: Long = 0,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class VersionDto(
    val id: String,
    @SerialName("dish_id") val dishId: String = "",
    @SerialName("version_no") val versionNo: Int,
    @SerialName("version_title") val versionTitle: String? = null,
    @SerialName("source_type") val sourceType: String = "original",
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("change_summary") val changeSummary: String,
    val outcome: String,
    @SerialName("result_note") val resultNote: String? = null,
    @SerialName("next_change") val nextChange: String? = null,
    val ingredients: List<IngredientDto> = emptyList(),
    val steps: List<StepDto> = emptyList(),
    val equipment: List<String> = emptyList(),
    @SerialName("equipment_params") val equipmentParams: List<EquipmentParamDto> = emptyList(),
    @SerialName("time_minutes") val timeMinutes: Int? = null,
    val servings: Int? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("created_by") val createdBy: UserBriefDto = UserBriefDto(),
    @SerialName("based_on_version_id") val basedOnVersionId: String? = null,
    val tastings: List<TastingDto> = emptyList(),
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val revision: Int = 1,
    val media: List<MediaAssetDto> = emptyList()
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
data class DishDto(
    val id: String,
    val name: String,
    val status: String,
    val tags: List<String> = emptyList(),
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("current_version") val currentVersion: CurrentVersionDto? = null,
    @SerialName("last_cooked_at") val lastCookedAt: String? = null,
    @SerialName("cook_count") val cookCount: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val revision: Int = 1,
    @SerialName("archived_at") val archivedAt: String? = null,
    val versions: List<VersionDto> = emptyList(),
    @SerialName("selected_version") val selectedVersion: VersionDto? = null,
    @SerialName("cook_logs") val cookLogs: List<CookLogDto> = emptyList()
)

@Serializable
data class CookLogDto(
    val id: String,
    @SerialName("dish_id") val dishId: String = "",
    @SerialName("dish_name") val dishName: String,
    @SerialName("version_id") val versionId: String = "",
    @SerialName("version_no") val versionNo: Int,
    @SerialName("cooked_by") val cookedBy: UserBriefDto = UserBriefDto(),
    @SerialName("cooked_at") val cookedAt: String,
    val note: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class OverviewDto(
    val space: SpaceOverviewDto,
    val counts: CountsDto,
    @SerialName("recent_experiments") val recentExperiments: List<DishDto> = emptyList(),
    @SerialName("want_to_remake") val wantToRemake: List<DishDto> = emptyList(),
    @SerialName("recent_cook_logs") val recentCookLogs: List<CookLogDto> = emptyList(),
    @SerialName("recent_updates") val recentUpdates: List<DishDto> = emptyList()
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
data class FailedVersionItemDto(
    val id: String,
    @SerialName("dish_id") val dishId: String,
    @SerialName("dish_name") val dishName: String,
    @SerialName("version_no") val versionNo: Int,
    val outcome: String = "failed",
    @SerialName("change_summary") val changeSummary: String,
    @SerialName("result_note") val resultNote: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    val tastings: List<TastingDto> = emptyList(),
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("created_by") val createdBy: UserBriefDto = UserBriefDto()
)

@Serializable
data class TastingInputDto(
    val score: Int,
    @SerialName("would_repeat") val wouldRepeat: Boolean? = null,
    val note: String? = null
)

@Serializable
data class VersionPayload(
    @SerialName("version_title") val versionTitle: String? = null,
    @SerialName("source_type") val sourceType: String = "original",
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("change_summary") val changeSummary: String,
    val outcome: String = "untested",
    @SerialName("result_note") val resultNote: String? = null,
    @SerialName("next_change") val nextChange: String? = null,
    val ingredients: List<IngredientDto> = emptyList(),
    val steps: List<StepDto> = emptyList(),
    val equipment: List<String> = emptyList(),
    @SerialName("equipment_params") val equipmentParams: List<EquipmentParamDto> = emptyList(),
    @SerialName("time_minutes") val timeMinutes: Int? = null,
    val servings: Int? = null,
    @SerialName("media_ids") val mediaIds: List<String> = emptyList(),
    val tasting: TastingInputDto? = null
)

@Serializable
data class QuickVersionRequest(
    @SerialName("version_title") val versionTitle: String? = null,
    @SerialName("source_type") val sourceType: String = "original",
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("change_summary") val changeSummary: String,
    val outcome: String,
    @SerialName("result_note") val resultNote: String? = null,
    @SerialName("next_change") val nextChange: String? = null,
    val ingredients: List<IngredientDto> = emptyList(),
    val steps: List<StepDto> = emptyList(),
    val equipment: List<String> = emptyList(),
    @SerialName("equipment_params") val equipmentParams: List<EquipmentParamDto> = emptyList(),
    @SerialName("time_minutes") val timeMinutes: Int? = null,
    val servings: Int? = null,
    @SerialName("media_ids") val mediaIds: List<String> = emptyList(),
    val tasting: TastingInputDto? = null
)

@Serializable
data class DishCreateRequest(
    val name: String,
    val status: String,
    val tags: List<String> = emptyList(),
    @SerialName("cover_media_id") val coverMediaId: String? = null,
    @SerialName("first_version") val firstVersion: QuickVersionRequest? = null
)

@Serializable
data class DishStatusUpdateRequest(
    val status: String,
    val revision: Int
)

@Serializable
data class CurrentVersionRequest(
    @SerialName("version_id") val versionId: String,
    val revision: Int
)

@Serializable
data class CookLogCreateRequest(val note: String? = null)

@Serializable
data class TonightResponseDto(
    val items: List<TonightItemDto> = emptyList(),
    @SerialName("applied_filters") val appliedFilters: AppliedFiltersDto = AppliedFiltersDto()
)

@Serializable
data class AppliedFiltersDto(
    val equipment: String? = null,
    @SerialName("max_minutes") val maxMinutes: Int? = null,
    @SerialName("include_experiment") val includeExperiment: Boolean = true,
    @SerialName("exclude_count") val excludeCount: Int = 0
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
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("current_version_id") val currentVersionId: String = ""
)

val EquipmentOptions = listOf(
    "stove" to "灶台",
    "microwave" to "微波炉",
    "oven" to "烤箱",
    "air_fryer" to "空气炸锅",
    "no_cook" to "免开火",
    "other" to "其他"
)

fun equipmentLabel(value: String): String =
    EquipmentOptions.firstOrNull { it.first == value }?.second ?: value

fun statusLabel(value: String): String = when (value) {
    "signature" -> "招牌"
    "experiment" -> "实验中"
    "remake" -> "待复刻"
    "archived" -> "已归档"
    "success" -> "成功"
    "partial" -> "还行"
    "failed" -> "翻车"
    "untested" -> "还没试"
    else -> value
}
