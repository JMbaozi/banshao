package top.yucol.banshao.core.network

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import top.yucol.banshao.core.auth.TokenStore
import top.yucol.banshao.data.DishCardDto
import top.yucol.banshao.data.CreatedDishDto
import top.yucol.banshao.data.InviteAcceptRequest
import top.yucol.banshao.data.LoginAppRequest
import top.yucol.banshao.data.MeResponse
import top.yucol.banshao.data.OverviewDto
import top.yucol.banshao.data.PageDto
import top.yucol.banshao.data.ProblemDto
import top.yucol.banshao.data.QuickDishRequest
import top.yucol.banshao.data.RefreshRequest
import top.yucol.banshao.data.RegisterAppRequest
import top.yucol.banshao.data.SpaceDetailDto
import top.yucol.banshao.data.SpaceNameRequest
import top.yucol.banshao.data.TokenResponse
import top.yucol.banshao.data.TonightResponseDto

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
    suspend fun register(request: RegisterAppRequest): TokenResponse =
        decode(send("POST", "auth/app/register", json.encodeToString(request), authenticated = false))

    suspend fun login(request: LoginAppRequest): TokenResponse =
        decode(send("POST", "auth/app/login", json.encodeToString(request), authenticated = false))

    suspend fun logout() {
        send("POST", "auth/app/logout", null, authenticated = true)
    }

    suspend fun me(): MeResponse = decode(send("GET", "auth/me"))

    suspend fun createSpace(name: String): SpaceDetailDto =
        decode(send("POST", "spaces", json.encodeToString(SpaceNameRequest(name))))

    suspend fun acceptInvite(token: String): SpaceDetailDto =
        decode(send("POST", "invites/accept", json.encodeToString(InviteAcceptRequest(token))))

    suspend fun overview(spaceId: String): OverviewDto =
        decode(send("GET", "spaces/$spaceId/overview"))

    suspend fun dishes(spaceId: String): PageDto<DishCardDto> =
        decode(send("GET", "spaces/$spaceId/dishes?page=1&page_size=20"))

    suspend fun createDish(spaceId: String, request: QuickDishRequest): CreatedDishDto =
        decode(send("POST", "spaces/$spaceId/dishes", json.encodeToString(request)))

    suspend fun tonight(spaceId: String, exclude: List<String>): TonightResponseDto {
        val suffix = if (exclude.isEmpty()) "" else "&exclude=${exclude.joinToString(",")}"
        return decode(send("GET", "spaces/$spaceId/tonight?count=3&include_experiment=true$suffix"))
    }

    private suspend fun send(
        method: String,
        path: String,
        body: String? = null,
        authenticated: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(baseUrl + path)
            .header("Accept", "application/json")
        if (!authenticated) builder.header(NO_AUTH_HEADER, "1")
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: "").toRequestBody(JSON_MEDIA_TYPE))
            else -> error("unsupported method: $method")
        }
        try {
            client.newCall(builder.build()).execute().use { response ->
                val responseBody = response.body.string()
                if (!response.isSuccessful) throw response.toApiException(responseBody, json)
                responseBody
            }
        } catch (error: IOException) {
            throw ApiException(0, "NETWORK_ERROR", "网络好像断开了，内容已留在本机，稍后再试。")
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
