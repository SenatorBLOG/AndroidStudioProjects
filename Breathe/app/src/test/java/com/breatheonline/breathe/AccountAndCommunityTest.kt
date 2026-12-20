package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.RemoteSession
import com.breatheonline.breathe.data.repository.AccountRepository
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.utils.unescapeHtml
import com.breatheonline.breathe.viewmodel.SupportViewModel
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class AccountAndCommunityTest {

    private fun jwt(payload: String) =
        "header." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray()) + ".signature"

    @Test
    fun `user id is read from the token`() =
        assertEquals("abc123", TokenManager.userIdFromJwt(jwt("""{"userId":"abc123","iat":1}""")))

    @Test
    fun `broken token has no user id`() {
        assertNull(TokenManager.userIdFromJwt("not-a-token"))
        assertNull(TokenManager.userIdFromJwt(jwt("""{"iat":1}""")))
    }

    @Test
    fun `export keeps account data and adds health data`() {
        val account = JsonParser.parseString("""{"account":{"email":"a@example.com"},"breathingSessions":[]}""").asJsonObject
        val merged = AccountRepository.mergeExport(account, JsonParser.parseString("""[{"provider":"apple_health"}]"""))
        assertEquals("a@example.com", merged["account"].asJsonObject["email"].asString)
        assertEquals("apple_health", merged["healthData"].asJsonArray[0].asJsonObject["provider"].asString)
    }

    @Test
    fun `escaped post text is readable`() =
        assertEquals("""I don't <3 "box" & 4/7""", "I don&#x27;t &lt;3 &quot;box&quot; &amp; 4&#x2F;7".unescapeHtml())

    @Test
    fun `text that only looks like an entity is decoded once`() =
        assertEquals("&lt;", "&amp;lt;".unescapeHtml())

    @Test
    fun `support form needs an email and ten characters`() {
        assertTrue(SupportViewModel.canSend("a@example.com", "Hello there"))
        assertFalse(SupportViewModel.canSend("example.com", "Hello there"))
        assertFalse(SupportViewModel.canSend("a@example.com", "  short   "))
    }

    @Test
    fun `session length from the server is converted to seconds`() {
        assertEquals(90, RemoteSession(id = "1", type = null, duration = 0, sessionLength = 1.5).durationSeconds)
        assertEquals(40, RemoteSession(id = "1", type = null, duration = 40).durationSeconds)
    }
}
