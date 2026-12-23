package com.breatheonline.breathe

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.EarnedBadge
import com.breatheonline.breathe.data.models.User
import com.breatheonline.breathe.data.models.WebsiteBadge
import com.breatheonline.breathe.utils.WEBSITE_BADGES
import com.breatheonline.breathe.utils.loadWebsiteBadges
import com.breatheonline.breathe.utils.translate
import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class WebsiteBadgesTest {

    private fun <T> error(code: Int): Response<T> = Response.error(code, "".toResponseBody(null))

    private fun api(badges: Response<List<WebsiteBadge>>, me: Response<User>? = null): ApiService = fake { method, _ ->
        when (method) {
            "getWebsiteBadges" -> badges
            "getProfile" -> me ?: error("getProfile should not be called")
            else -> error("Unexpected call: $method")
        }
    }

    private val user = User(
        id = "u1", name = "Mike", nickname = null, email = "m@example.com", avatar = null,
        bodyProfile = null, createdAt = null,
        achievements = listOf(EarnedBadge("first_breath", "2026-12-01T08:00:00.000Z"), EarnedBadge("streak_3")),
    )

    @Test
    fun `a server without GET achievements still shows the earned badges from the profile`() = runTest {
        val badges = loadWebsiteBadges(api(error(404), Response.success(user)))

        assertEquals(12, badges.size)
        assertEquals("first_breath", badges.first().id)
        assertEquals(listOf("first_breath", "streak_3"), badges.filter { it.unlocked }.map { it.id })
        assertEquals("2026-12-01T08:00:00.000Z", badges.first().unlockedAt)
        assertTrue(badges.none { it.title.isBlank() || it.desc.isNullOrBlank() })
    }

    @Test
    fun `a server with GET achievements is used as is`() = runTest {
        val fromServer = listOf(WebsiteBadge("first_breath", "First Breath", unlocked = true))
        assertEquals(fromServer, loadWebsiteBadges(api(Response.success(fromServer))))
    }

    @Test
    fun `guests and server errors show no badges`() = runTest {
        assertEquals(emptyList<WebsiteBadge>(), loadWebsiteBadges(api(error(401))))
        assertEquals(emptyList<WebsiteBadge>(), loadWebsiteBadges(api(error(500))))
        assertEquals(emptyList<WebsiteBadge>(), loadWebsiteBadges(api(error(404), error(401))))
    }

    @Test
    fun `the profile's achievements are read from the server's JSON`() {
        val json = """{"_id":"u1","email":"m@example.com","achievements":[{"id":"night_owl","unlockedAt":"2026-12-20T23:30:00.000Z","_id":"x"}]}"""
        val parsed = Gson().fromJson(json, User::class.java)
        assertEquals(listOf(EarnedBadge("night_owl", "2026-12-20T23:30:00.000Z")), parsed.achievements)
    }

    @Test
    fun `every badge has a Russian and Spanish name and description`() {
        for ((_, text) in WEBSITE_BADGES) {
            for (english in listOf(text.first, text.second)) {
                assertTrue("missing ru for $english", translate(english, "ru") != english)
                assertTrue("missing es for $english", translate(english, "es") != english)
            }
        }
    }
}
