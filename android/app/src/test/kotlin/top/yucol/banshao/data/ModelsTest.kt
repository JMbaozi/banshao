package top.yucol.banshao.data

import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import top.yucol.banshao.core.network.BanshaoJson

class ModelsTest {
    @Test
    fun decodesTokenResponseAndIgnoresFutureFields() {
        val response = BanshaoJson.decodeFromString<TokenResponse>(
            """
            {
              "access_token": "access",
              "access_expires_at": "2026-12-20T12:15:00Z",
              "refresh_token": "refresh",
              "refresh_expires_at": "2027-01-19T12:00:00Z",
              "token_type": "Bearer",
              "user": {"id":"u1","nickname":"小半","email":"a@example.com","future":true},
              "spaces": [],
              "server_new_field": 42
            }
            """.trimIndent()
        )
        assertEquals("小半", response.user?.nickname)
        assertEquals("refresh", response.refreshToken)
        assertEquals("Bearer", response.tokenType)
    }

    @Test
    fun encodesQuickDishUsingSnakeCaseApiContract() {
        val payload = QuickDishRequest(
            name = "微波炉蛋糕",
            firstVersion = QuickVersionRequest(
                changeSummary = "糖减到 30g",
                outcome = "partial"
            )
        )
        val encoded = BanshaoJson.encodeToString(payload)
        assertEquals(true, encoded.contains("\"first_version\""))
        assertEquals(true, encoded.contains("\"change_summary\""))
        assertEquals(true, encoded.contains("\"outcome\":\"partial\""))
    }

    @Test
    fun decodesOverviewWithUnknownServerFields() {
        val overview = BanshaoJson.decodeFromString<OverviewDto>(
            """
            {
              "space":{"id":"s1","name":"我们的厨房","member_count":2},
              "counts":{"dishes":3,"versions":5,"failed_versions":1,"cooked_this_month":2},
              "recent_experiments":[],
              "want_to_remake":[],
              "recent_cook_logs":[],
              "recent_updates":[],
              "future_field":null
            }
            """.trimIndent()
        )
        assertEquals("我们的厨房", overview.space.name)
        assertEquals(5, overview.counts.versions)
        assertNull(overview.recentExperiments.firstOrNull())
    }
}
