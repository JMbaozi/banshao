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
        val payload = DishCreateRequest(
            name = "微波炉蛋糕",
            status = "experiment",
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

    @Test
    fun decodesDishDetailWithVersionMediaAndIndependentTastings() {
        val dish = BanshaoJson.decodeFromString<DishDto>(
            """
            {
              "id":"d1",
              "name":"微波炉蛋糕",
              "status":"experiment",
              "tags":["甜品"],
              "cover_url":"/api/v1/media/m1?variant=thumb",
              "current_version":{"id":"v2","version_no":2,"outcome":"partial","change_summary":"少糖","time_minutes":8,"equipment":["microwave"],"tastings":[]},
              "cook_count":1,
              "updated_at":"2026-12-28T10:00:00Z",
              "revision":4,
              "versions":[{"id":"v2","dish_id":"d1","version_no":2,"change_summary":"少糖","outcome":"partial","revision":2}],
              "selected_version":{
                "id":"v2","dish_id":"d1","version_no":2,"change_summary":"少糖","outcome":"partial",
                "ingredients":[{"name":"可可粉","amount":"20","unit":"g"}],
                "steps":[{"text":"搅匀","duration_min":2}],
                "equipment_params":[{"equipment":"microwave","setting":"700W 3 分钟"}],
                "media":[{"id":"m1","url":"/api/v1/media/m1?variant=full","thumb_url":"/api/v1/media/m1?variant=thumb","width":1000,"height":800,"mime_type":"image/webp","byte_size":1234}],
                "tastings":[{"id":"t1","version_id":"v2","user_id":"u1","nickname":"小半","score":4,"would_repeat":true,"is_me":true}],
                "revision":2
              },
              "cook_logs":[]
            }
            """.trimIndent()
        )
        assertEquals(2, dish.selectedVersion?.versionNo)
        assertEquals("可可粉", dish.selectedVersion?.ingredients?.first()?.name)
        assertEquals(4, dish.selectedVersion?.tastings?.first()?.score)
        assertEquals(true, dish.selectedVersion?.tastings?.first()?.wouldRepeat)
        assertEquals("m1", dish.selectedVersion?.media?.first()?.id)
    }
}
