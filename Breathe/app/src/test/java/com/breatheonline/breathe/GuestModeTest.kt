package com.breatheonline.breathe

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.api.RetrofitClient
import com.breatheonline.breathe.data.models.RemoteSession
import com.breatheonline.breathe.data.repository.MeditationRepository
import com.breatheonline.breathe.data.repository.SessionRepository
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.viewmodel.SessionFeedback
import com.breatheonline.breathe.viewmodel.SessionSaveHandler
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.time.Instant

/** Guests use the app without a token: nothing may reach the API or force a login. */
class GuestModeTest {

    private val apiCalls = mutableListOf<String>()
    private val api = fake<ApiService> { method, _ ->
        apiCalls += method
        when (method) {
            "getSessions" -> Response.success(emptyList<RemoteSession>())
            else -> Response.success(RemoteSession(id = "remote", type = "box", duration = 60))
        }
    }

    private val dao = FakeMeditationDao()
    private val context = FakeContext()
    private val tokenManager = TokenManager(context)
    private val repository = SessionRepository(MeditationRepository(dao), api, tokenManager, context,
        com.breatheonline.breathe.data.repository.PremiumRepository(api, tokenManager))
    private val handler = SessionSaveHandler(repository, tokenManager, context)

    private suspend fun save(seconds: Int, feedback: SessionFeedback? = SessionFeedback()) =
        handler.save("box", seconds, cycles = 2, completedAt = Instant.parse("2026-01-10T08:00:00Z"), feedback = feedback)

    @Test
    fun `guest session is stored locally without calling the api`() = runTest {
        save(seconds = 90)
        assertEquals(emptyList<String>(), apiCalls)
        assertEquals(90, dao.rows.value.single().duration)
        assertFalse(dao.rows.value.single().isSynced)
    }

    @Test
    fun `guest session is uploaded after signing in`() = runTest {
        save(seconds = 90)
        context.token = "jwt"
        repository.sync()
        assertEquals(listOf("getSessions", "createSession"), apiCalls)
        assertTrue(dao.rows.value.single().isSynced)
    }

    @Test
    fun `signed-in session is uploaded and stored as synced`() = runTest {
        context.token = "jwt"
        save(seconds = 90)
        assertEquals(listOf("getSessions", "createSession"), apiCalls)
        assertTrue(dao.rows.value.single().isSynced)
    }

    @Test
    fun `empty session is not stored`() = runTest {
        save(seconds = 0)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `skipping feedback does not invent ratings`() = runTest {
        save(seconds = 90, feedback = null)
        val row = dao.rows.value.single()
        assertNull(row.moodBefore)
        assertNull(row.moodAfter)
        assertNull(row.calmnessScore)
    }

    @Test
    fun `background sync does nothing for a guest`() = runTest {
        repository.sync()
        assertEquals(emptyList<String>(), apiCalls)
    }

    @Test
    fun `only a rejected token counts as an expired session`() {
        val guest = Request.Builder().url("https://breatheonline.app/api/sessions").build()
        val signedIn = guest.newBuilder().header("Authorization", "Bearer jwt").build()
        assertFalse(RetrofitClient.isSessionExpired(guest, 401))
        assertTrue(RetrofitClient.isSessionExpired(signedIn, 401))
        assertFalse(RetrofitClient.isSessionExpired(signedIn, 403))
    }
}
