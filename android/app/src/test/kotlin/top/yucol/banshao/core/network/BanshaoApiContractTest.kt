package top.yucol.banshao.core.network

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yucol.banshao.data.DishCreateRequest
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.VersionPayload

class BanshaoApiContractTest {
    private val requests = mutableListOf<Request>()
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request()
            requests += request
            val responseJson = when {
                request.method == "PATCH" && request.url.encodedPath.endsWith("/auth/me") -> PROFILE_JSON
                request.method == "GET" && request.url.encodedPath.endsWith("/dishes") -> PAGE_JSON
                else -> VERSION_JSON
            }
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(responseJson.toResponseBody("application/json".toMediaType()))
                .build()
        }
        .build()
    private val api = BanshaoApi("https://example.test/api/v1/", client)

    @Test
    fun createVersionSendsBaseAndSetCurrentWithFullPayload() = runBlocking {
        api.createVersion(
            dishId = "dish-1",
            payload = VersionPayload(
                changeSummary = "糖减到 30g",
                outcome = "partial",
                mediaIds = listOf("media-1"),
                tasting = TastingInputDto(4, null, null)
            ),
            basedOnVersionId = "version-1",
            setAsCurrent = false
        )

        val request = requests.single()
        assertEquals("/api/v1/dishes/dish-1/versions", request.url.encodedPath)
        val body = request.bodyJson()
        assertEquals("version-1", body["based_on_version_id"]?.jsonPrimitive?.content)
        assertEquals(false, body["set_as_current"]?.jsonPrimitive?.boolean)
        assertEquals("[]", body["ingredients"]?.toString())
        assertEquals("[\"media-1\"]", body["media_ids"]?.toString())
        assertEquals(JsonNull, body["result_note"])
    }

    @Test
    fun updateVersionKeepsRevisionAndExplicitNullsForClearingFields() = runBlocking {
        api.updateVersion(
            versionId = "version-2",
            payload = VersionPayload(changeSummary = "重新整理", outcome = "success"),
            revision = 7
        )

        val request = requests.single()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/versions/version-2", request.url.encodedPath)
        val body = request.bodyJson()
        assertEquals(7, body["revision"]?.jsonPrimitive?.content?.toInt())
        assertEquals(JsonNull, body["result_note"])
        assertEquals(JsonNull, body["next_change"])
    }

    @Test
    fun dishCreationCanRepresentPendingRemakeWithoutInventingFirstVersion() = runBlocking {
        api.createDish(
            "space-1",
            DishCreateRequest(name = " someday ", status = "remake", firstVersion = null)
        )

        val body = requests.single().bodyJson()
        assertEquals("remake", body["status"]?.jsonPrimitive?.content)
        assertEquals(JsonNull, body["first_version"])
    }

    @Test
    fun listFiltersUseServerQueryContract() = runBlocking {
        api.dishes(
            spaceId = "space-1",
            status = "experiment",
            equipment = "microwave",
            maxMinutes = 30,
            query = "可可 粉",
            sort = "rating",
            page = 2
        )

        val url = requests.single().url
        assertEquals("experiment", url.queryParameter("status"))
        assertEquals("microwave", url.queryParameter("equipment"))
        assertEquals("30", url.queryParameter("max_minutes"))
        assertEquals("可可 粉", url.queryParameter("q"))
        assertEquals("rating", url.queryParameter("sort"))
        assertEquals("2", url.queryParameter("page"))
        assertTrue(url.encodedQuery.orEmpty().contains("q=%E5%8F%AF%E5%8F%AF"))
    }

    @Test
    fun profileUpdateUnwrapsTheUserEnvelope() = runBlocking {
        val user = api.updateProfile("小半同学")

        assertEquals("小半同学", user.nickname)
        assertEquals("android@example.com", user.email)
        assertEquals("PATCH", requests.single().method)
    }

    private fun Request.bodyJson() = kotlinx.serialization.json.Json
        .parseToJsonElement(bodyText())
        .jsonObject

    private fun Request.bodyText(): String {
        val buffer = Buffer()
        requireNotNull(body).writeTo(buffer)
        return buffer.readUtf8()
    }

    private companion object {
        const val VERSION_JSON = """
            {
              "id":"version-2",
              "name":"微波炉蛋糕",
              "status":"experiment",
              "dish_id":"dish-1",
              "version_no":2,
              "change_summary":"糖减到 30g",
              "outcome":"partial",
              "ingredients":[],
              "steps":[],
              "equipment":[],
              "equipment_params":[],
              "media":[],
              "tastings":[],
              "revision":2
            }
        """
        const val PAGE_JSON = """
            {
              "items":[{
                "id":"dish-1",
                "name":"微波炉蛋糕",
                "status":"experiment",
                "tags":[],
                "current_version":{"id":"v1","version_no":1,"outcome":"partial","change_summary":"少糖","equipment":[],"tastings":[]},
                "cook_count":0,
                "updated_at":"2026-12-28T10:00:00Z",
                "revision":1
              }],
              "total":1,
              "page":2,
              "page_size":12
            }
        """
        const val PROFILE_JSON = """
            {"user":{"id":"user-1","nickname":"小半同学","email":"android@example.com"}}
        """
    }
}
