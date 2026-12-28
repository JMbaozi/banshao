package top.yucol.banshao.core.network

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import okhttp3.Authenticator
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import top.yucol.banshao.core.auth.TokenStore
import top.yucol.banshao.data.ChangePasswordRequest
import top.yucol.banshao.data.CookLogCreateRequest
import top.yucol.banshao.data.CookLogDto
import top.yucol.banshao.data.CurrentVersionRequest
import top.yucol.banshao.data.DishCreateRequest
import top.yucol.banshao.data.DishDto
import top.yucol.banshao.data.DishStatusUpdateRequest
import top.yucol.banshao.data.FailedVersionItemDto
import top.yucol.banshao.data.InviteAcceptRequest
import top.yucol.banshao.data.InviteResultDto
import top.yucol.banshao.data.LoginAppRequest
import top.yucol.banshao.data.MeResponse
import top.yucol.banshao.data.MediaAssetDto
import top.yucol.banshao.data.OverviewDto
import top.yucol.banshao.data.PageDto
import top.yucol.banshao.data.ProblemDto
import top.yucol.banshao.data.ProfileUpdateRequest
import top.yucol.banshao.data.ProfileResponseDto
import top.yucol.banshao.data.RefreshRequest
import top.yucol.banshao.data.RegisterAppRequest
import top.yucol.banshao.data.SpaceDeleteRequest
import top.yucol.banshao.data.SpaceDetailDto
import top.yucol.banshao.data.SpaceNameRequest
import top.yucol.banshao.data.TastingDto
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.TokenResponse
import top.yucol.banshao.data.TonightResponseDto
import top.yucol.banshao.data.UserDto
import top.yucol.banshao.data.VersionDto
import top.yucol.banshao.data.VersionPayload

class ApiException(
    val status: Int,
    val code: String,
    override val message: String,
    val requestId: String = ""
) : Exception(message)

val BanshaoJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

val BanshaoWriteJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = true
    encodeDefaults = true
    coerceInputValues = true
}

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private const val NO_AUTH_HEADER = "X-Banshao-No-Auth"

class AuthHeaderInterceptor(private val tokenStore: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(NO_AUTH_HEADER) != null) {
            return chain.proceed(request.newBuilder().removeHeader(NO_AUTH_HEADER).build())
        }
        val token = tokenStore.accessToken()
        val authenticated = if (token != null && request.header("Authorization") == null) {
            request.newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            request
        }
        return chain.proceed(authenticated)
    }
}

class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val baseUrl: String,
    private val refreshClient: OkHttpClient,
    private val json: Json
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.header("Authorization") == null) return null
        synchronized(lock) {
            val currentAccess = tokenStore.accessToken()
            val failedAccess = response.request.header("Authorization")?.removePrefix("Bearer ")
            if (currentAccess != null && currentAccess != failedAccess) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccess")
                    .build()
            }
            val refreshToken = tokenStore.refreshToken() ?: return null
            val request = Request.Builder()
                .url("${baseUrl}auth/app/refresh")
                .post(
                    json.encodeToString(RefreshRequest(refreshToken))
                        .toRequestBody(JSON_MEDIA_TYPE)
                )
                .build()
            return try {
                refreshClient.newCall(request).execute().use { refreshResponse ->
                    val body = refreshResponse.body.string()
                    if (!refreshResponse.isSuccessful) {
                        tokenStore.clear()
                        return null
                    }
                    val tokens = json.decodeFromString<TokenResponse>(body)
                    tokenStore.save(tokens.accessToken, tokens.refreshToken)
                    response.request.newBuilder()
                        .header("Authorization", "Bearer ${tokens.accessToken}")
                        .build()
                }
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                tokenStore.clear()
                null
            }
        }
    }

    private companion object {
        val lock = Any()
    }
}

class BanshaoApi(
    private val baseUrl: String,
    private val client: OkHttpClient,
    private val json: Json = BanshaoJson
) {
    private val rootUrl = baseUrl.removeSuffix("api/v1/").removeSuffix("/")

    suspend fun register(request: RegisterAppRequest): TokenResponse =
        decode(send("POST", "auth/app/register", body = json.encodeToString(request), authenticated = false))

    suspend fun login(request: LoginAppRequest): TokenResponse =
        decode(send("POST", "auth/app/login", body = json.encodeToString(request), authenticated = false))

    suspend fun logout() {
        send("POST", "auth/app/logout")
    }

    suspend fun me(): MeResponse = decode(send("GET", "auth/me"))

    suspend fun updateProfile(nickname: String): UserDto =
        decode<ProfileResponseDto>(
            send("PATCH", "auth/me", body = BanshaoWriteJson.encodeToString(ProfileUpdateRequest(nickname)))
        ).user

    suspend fun changePassword(currentPassword: String, newPassword: String) {
        send(
            "POST",
            "auth/change-password",
            body = BanshaoWriteJson.encodeToString(ChangePasswordRequest(currentPassword, newPassword))
        )
    }

    suspend fun createSpace(name: String): SpaceDetailDto =
        decode(send("POST", "spaces", body = BanshaoWriteJson.encodeToString(SpaceNameRequest(name))))

    suspend fun space(spaceId: String): SpaceDetailDto =
        decode(send("GET", "spaces/$spaceId"))

    suspend fun renameSpace(spaceId: String, name: String): SpaceDetailDto =
        decode(send("PATCH", "spaces/$spaceId", body = BanshaoWriteJson.encodeToString(SpaceNameRequest(name))))

    suspend fun createInvite(spaceId: String): InviteResultDto =
        decode(send("POST", "spaces/$spaceId/invites"))

    suspend fun acceptInvite(token: String): SpaceDetailDto =
        decode(send("POST", "invites/accept", body = BanshaoWriteJson.encodeToString(InviteAcceptRequest(token))))

    suspend fun leaveSpace(spaceId: String) {
        send("DELETE", "spaces/$spaceId/members/me")
    }

    suspend fun deleteSpace(spaceId: String, confirmName: String) {
        send(
            "DELETE",
            "spaces/$spaceId",
            body = BanshaoWriteJson.encodeToString(SpaceDeleteRequest(confirmName))
        )
    }

    suspend fun overview(spaceId: String): OverviewDto =
        decode(send("GET", "spaces/$spaceId/overview"))

    suspend fun dishes(
        spaceId: String,
        status: String? = null,
        equipment: String? = null,
        maxMinutes: Int? = null,
        query: String? = null,
        sort: String = "recent",
        page: Int = 1,
        pageSize: Int = 12
    ): PageDto<DishDto> {
        val parameters = buildList {
            if (!status.isNullOrBlank() && status != "all") add("status" to status)
            if (!equipment.isNullOrBlank()) add("equipment" to equipment)
            if (maxMinutes != null) add("max_minutes" to maxMinutes.toString())
            if (!query.isNullOrBlank()) add("q" to query)
            add("sort" to sort)
            add("page" to page.toString())
            add("page_size" to pageSize.toString())
        }
        return decode(send("GET", "spaces/$spaceId/dishes", parameters))
    }

    suspend fun failedVersions(
        spaceId: String,
        page: Int = 1,
        pageSize: Int = 12
    ): PageDto<FailedVersionItemDto> =
        decode(
            send(
                "GET",
                "spaces/$spaceId/failed-versions",
                listOf("page" to page.toString(), "page_size" to pageSize.toString())
            )
        )

    suspend fun createDish(spaceId: String, request: DishCreateRequest): DishDto =
        decode(send("POST", "spaces/$spaceId/dishes", body = BanshaoWriteJson.encodeToString(request)))

    suspend fun dish(dishId: String, versionId: String? = null): DishDto =
        decode(
            send(
                "GET",
                "dishes/$dishId",
                if (versionId.isNullOrBlank()) emptyList() else listOf("version_id" to versionId)
            )
        )

    suspend fun updateDishStatus(dishId: String, status: String, revision: Int): DishDto =
        decode(
            send(
                "PATCH",
                "dishes/$dishId",
                body = BanshaoWriteJson.encodeToString(DishStatusUpdateRequest(status, revision))
            )
        )

    suspend fun createVersion(
        dishId: String,
        payload: VersionPayload,
        basedOnVersionId: String?,
        setAsCurrent: Boolean
    ): VersionDto {
        val payloadObject = BanshaoWriteJson.encodeToJsonElement(payload).jsonObject
        val requestObject = JsonObject(
            payloadObject + mapOf(
                "based_on_version_id" to (basedOnVersionId?.let(::JsonPrimitive) ?: JsonNull),
                "set_as_current" to JsonPrimitive(setAsCurrent)
            )
        )
        return decode(send("POST", "dishes/$dishId/versions", body = requestObject.toString()))
    }

    suspend fun updateVersion(versionId: String, payload: VersionPayload, revision: Int): VersionDto {
        val payloadObject = BanshaoWriteJson.encodeToJsonElement(payload).jsonObject
        val requestObject = JsonObject(payloadObject + ("revision" to JsonPrimitive(revision)))
        return decode(send("PATCH", "versions/$versionId", body = requestObject.toString()))
    }

    suspend fun setCurrentVersion(dishId: String, versionId: String, revision: Int) {
        send(
            "POST",
            "dishes/$dishId/current-version",
            body = BanshaoWriteJson.encodeToString(CurrentVersionRequest(versionId, revision))
        )
    }

    suspend fun upsertTasting(versionId: String, input: TastingInputDto): TastingDto =
        decode(
            send(
                "PUT",
                "versions/$versionId/tastings/me",
                body = BanshaoWriteJson.encodeToString(input)
            )
        )

    suspend fun deleteTasting(versionId: String) {
        send("DELETE", "versions/$versionId/tastings/me")
    }

    suspend fun createCookLog(versionId: String, note: String?): CookLogDto =
        decode(
            send(
                "POST",
                "versions/$versionId/cook-logs",
                body = BanshaoWriteJson.encodeToString(CookLogCreateRequest(note))
            )
        )

    suspend fun uploadMedia(
        spaceId: String,
        filename: String,
        mimeType: String,
        bytes: ByteArray
    ): MediaAssetDto = withContext(Dispatchers.IO) {
        val mediaType = mimeType.toMediaType()
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", filename, bytes.toRequestBody(mediaType))
            .build()
        val request = Request.Builder()
            .url(url("spaces/$spaceId/media"))
            .header("Accept", "application/json")
            .post(body)
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val responseBody = response.body.string()
                if (!response.isSuccessful) throw response.toApiException(responseBody, json)
                decode(responseBody)
            }
        } catch (error: IOException) {
            throw ApiException(0, "NETWORK_ERROR", "网络好像断开了，照片暂时没有上传。")
        }
    }

    suspend fun downloadMedia(path: String): ByteArray = withContext(Dispatchers.IO) {
        val target = when {
            path.startsWith("http://") || path.startsWith("https://") -> path
            path.startsWith("/") -> rootUrl + path
            else -> rootUrl + "/" + path
        }
        val request = Request.Builder()
            .url(target)
            .header("Accept", "image/*")
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw response.toApiException(response.body.string(), json)
                }
                response.body.bytes()
            }
        } catch (error: IOException) {
            throw ApiException(0, "NETWORK_ERROR", "照片暂时没有加载出来。")
        }
    }

    suspend fun tonight(
        spaceId: String,
        equipment: String? = null,
        maxMinutes: Int? = null,
        includeExperiment: Boolean = true,
        exclude: List<String> = emptyList()
    ): TonightResponseDto {
        val parameters = buildList {
            add("count" to "3")
            add("include_experiment" to includeExperiment.toString())
            if (!equipment.isNullOrBlank()) add("equipment" to equipment)
            if (maxMinutes != null) add("max_minutes" to maxMinutes.toString())
            if (exclude.isNotEmpty()) add("exclude" to exclude.joinToString(","))
        }
        return decode(send("GET", "spaces/$spaceId/tonight", parameters))
    }

    private fun url(path: String, query: List<Pair<String, String>> = emptyList()): HttpUrl {
        val builder = (baseUrl + path.removePrefix("/")).toHttpUrl().newBuilder()
        query.forEach { (name, value) -> builder.addQueryParameter(name, value) }
        return builder.build()
    }

    private suspend fun send(
        method: String,
        path: String,
        query: List<Pair<String, String>> = emptyList(),
        body: String? = null,
        authenticated: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path, query))
            .header("Accept", "application/json")
        if (!authenticated) builder.header(NO_AUTH_HEADER, "1")
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: "").toRequestBody(JSON_MEDIA_TYPE))
            "PUT" -> builder.put((body ?: "").toRequestBody(JSON_MEDIA_TYPE))
            "PATCH" -> builder.patch((body ?: "").toRequestBody(JSON_MEDIA_TYPE))
            "DELETE" -> {
                if (body == null) builder.delete()
                else builder.delete(body.toRequestBody(JSON_MEDIA_TYPE))
            }
            else -> error("unsupported method: $method")
        }
        try {
            client.newCall(builder.build()).execute().use { response ->
                val responseBody = response.body.string()
                if (!response.isSuccessful) throw response.toApiException(responseBody, json)
                responseBody
            }
        } catch (error: IOException) {
            throw ApiException(0, "NETWORK_ERROR", "网络好像断开了，请稍后再试。")
        }
    }

    private inline fun <reified T> decode(value: String): T = json.decodeFromString(value)
}

private fun Response.toApiException(body: String, json: Json): ApiException {
    val problem = runCatching { json.decodeFromString<ProblemDto>(body) }
        .getOrElse { ProblemDto(code = "HTTP_$code", requestId = header("X-Request-ID") ?: "") }
    return ApiException(
        status = code,
        code = problem.code,
        message = problem.message,
        requestId = problem.requestId.ifBlank { header("X-Request-ID") ?: "" }
    )
}

fun buildHttpClients(
    baseUrl: String,
    tokenStore: TokenStore,
    json: Json = BanshaoJson
): Pair<OkHttpClient, OkHttpClient> {
    val refreshClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
    val authenticator = TokenAuthenticator(tokenStore, baseUrl, refreshClient, json)
    val apiClient = refreshClient.newBuilder()
        .addInterceptor(AuthHeaderInterceptor(tokenStore))
        .authenticator(authenticator)
        .build()
    return apiClient to refreshClient
}
