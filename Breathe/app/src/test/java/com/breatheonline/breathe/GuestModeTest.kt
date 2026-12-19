package com.breatheonline.breathe

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.api.RetrofitClient
import com.breatheonline.breathe.data.local.dao.MeditationDao
import com.breatheonline.breathe.data.models.MeditationSession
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
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.lang.reflect.Proxy

/** Guests use the app without a token: nothing may reach the API or force a login. */
class GuestModeTest {

    private var token: String? = null
    private val apiCalls = mutableListOf<String>()
    private val saved = mutableListOf<MeditationSession>()

    private inline fun <reified T> fake(crossinline handler: (String, Array<Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            handler(method.name, args ?: emptyArray())
        } as T

    // The Android Keystore does not exist on the JVM, so TokenManager uses its plain-prefs fallback
    private val context = object : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
            fake { method, _ -> if (method == "getString") token else error("Unexpected prefs call: $method") }
    }

    private val api = fake<ApiService> { method, _ ->
        apiCalls += method
        Response.success(RemoteSession(id = "remote", type = "box", duration = 60))
    }

    private val meditationRepo = MeditationRepository(
        fake<MeditationDao> { method, args ->
            check(method == "insertSession") { "Unexpected DAO call: $method" }
            saved += args[0] as MeditationSession
            1L
        },
    )

    private val tokenManager = TokenManager(context)
    private val handler = SessionSaveHandler(api, meditationRepo, tokenManager, context)

    private suspend fun save(seconds: Int) =
        handler.save("box", seconds, cycles = 2, completedAt = "2026-01-10T08:00:00Z", feedback = SessionFeedback())

    @Test
    fun `guest session is stored locally without calling the api`() = runTest {
        save(seconds = 90)
        assertEquals(emptyList<String>(), apiCalls)
        assertEquals(90, saved.single().duration)
        assertFalse(saved.single().isSynced)
    }

    @Test
    fun `signed-in session is uploaded and stored as synced`() = runTest {
        token = "jwt"
        save(seconds = 90)
        assertEquals(listOf("createSession"), apiCalls)
        assertTrue(saved.single().isSynced)
    }

    @Test
    fun `empty session is not stored`() = runTest {
        save(seconds = 0)
        assertEquals(emptyList<MeditationSession>(), saved)
    }

    @Test
    fun `background sync does nothing for a guest`() = runTest {
        SessionRepository(meditationRepo, api, tokenManager, context).sync()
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
