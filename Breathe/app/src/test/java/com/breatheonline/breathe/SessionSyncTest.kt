package com.breatheonline.breathe

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.CreateSessionRequest
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.RemoteSession
import com.breatheonline.breathe.data.models.UnlockedAchievement
import com.breatheonline.breathe.data.repository.MeditationRepository
import com.breatheonline.breathe.data.repository.SessionRepository
import com.breatheonline.breathe.data.repository.planSessionSync
import com.breatheonline.breathe.data.repository.secondsToMinutes
import com.breatheonline.breathe.utils.TokenManager
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.time.Instant

private const val NIGHT = "2026-01-10T06:30:15Z"   // the evening of January 9 in Vancouver
private val NIGHT_MS = Instant.parse(NIGHT).toEpochMilli()

/** The phone and the website must end up with the same sessions, once each. */
class SessionSyncTest {

    private val serverSessions = mutableListOf<RemoteSession>()
    private val uploads = mutableListOf<CreateSessionRequest>()
    private val analyzed = mutableListOf<String>()
    private var loseNextReply = false
    private var rejectUploads = false

    private val api = fake<ApiService> { method, args ->
        when (method) {
            "getSessions" -> Response.success(serverSessions.toList())
            "createSession" -> {
                val request = args[0] as CreateSessionRequest
                uploads += request
                if (rejectUploads) {
                    Response.error<RemoteSession>(400, "".toResponseBody(null))
                } else {
                    val saved = RemoteSession(
                        id = "srv${serverSessions.size + 1}", type = null, duration = 0,
                        sessionDate = request.sessionDate, sessionLength = request.sessionLength,
                        newAchievements = listOf(UnlockedAchievement("first_breath", "First Breath")),
                    )
                    serverSessions += saved
                    if (loseNextReply) { loseNextReply = false; throw IOException("timeout") }
                    Response.success(saved)
                }
            }
            "deleteSession" -> {
                val removed = serverSessions.removeAll { it.id == args[0] }
                if (removed) Response.success(Unit) else Response.error<Unit>(404, "".toResponseBody(null))
            }
            "analyzeNotes" -> { analyzed += args[0] as String; Response.success(Unit) }
            "verifyGooglePlay" -> Response.success(com.breatheonline.breathe.data.models.VerifyPurchaseResponse(premium = true))
            else -> error("Unexpected API call: $method")
        }
    }

    private val dao = FakeMeditationDao()
    private val context = FakeContext(token = "jwt")
    private val premium = com.breatheonline.breathe.data.repository.PremiumRepository(api, TokenManager(context))
    private val repository = SessionRepository(MeditationRepository(dao), api, TokenManager(context), context, premium)

    private fun local(id: Int = 0, date: Long = NIGHT_MS, synced: Boolean = false, remoteId: String? = null, notes: String = "") =
        MeditationSession(id = id, duration = 95, date = date, isSynced = synced, remoteId = remoteId, type = "box", notes = notes)

    private fun remote(id: String, date: String = NIGHT, minutes: Double = 10.0) =
        RemoteSession(id = id, type = null, duration = 0, sessionDate = date, sessionLength = minutes)

    @Test
    fun `new session is uploaded with its real time and exact length`() = runTest {
        repository.add(local())
        val unlocked = repository.sync()

        assertEquals(NIGHT, uploads.single().sessionDate)
        assertEquals(1.58, uploads.single().sessionLength, 0.0)
        assertEquals("srv1", dao.rows.value.single().remoteId)
        assertTrue(dao.rows.value.single().isSynced)
        assertEquals(listOf("First Breath"), unlocked.map { it.title })
    }

    @Test
    fun `lost reply does not create a duplicate on retry`() = runTest {
        repository.add(local())
        loseNextReply = true
        assertTrue(runCatching { repository.sync() }.isFailure)
        assertNull(dao.rows.value.single().remoteId)

        repository.sync()
        assertEquals(1, uploads.size)
        assertEquals(1, serverSessions.size)
        assertEquals("srv1", dao.rows.value.single().remoteId)
    }

    @Test
    fun `session made on the website appears on the phone`() = runTest {
        serverSessions += remote("web", minutes = 2.5)
        repository.sync()
        val row = dao.rows.value.single()
        assertEquals("web", row.remoteId)
        assertEquals(150, row.duration)
        assertEquals(NIGHT_MS, row.date)
        assertEquals(0, uploads.size)
    }

    @Test
    fun `syncing twice changes nothing`() = runTest {
        serverSessions += remote("web", date = "2026-01-08T10:00:00Z")
        repository.add(local())
        repository.sync()
        val rows = dao.rows.value
        repository.sync()
        assertEquals(rows, dao.rows.value)
        assertEquals(1, uploads.size)
    }

    @Test
    fun `rejected upload stays on the phone for a retry`() = runTest {
        repository.add(local())
        rejectUploads = true
        assertTrue(runCatching { repository.sync() }.isFailure)
        assertEquals(false, dao.rows.value.single().isSynced)
    }

    @Test
    fun `a Premium account's notes are analyzed for the journal, empty notes are not`() = runTest {
        premium.submit("purchase-token")
        repository.add(local())
        repository.add(local(date = NIGHT_MS + 60_000, notes = "Felt calm"))
        repository.sync()
        assertEquals(1, analyzed.size)
    }

    @Test
    fun `a free account's notes are not sent for analysis`() = runTest {
        repository.add(local(notes = "Felt calm"))
        repository.sync()
        assertEquals(0, analyzed.size)
    }

    @Test
    fun `delete removes the session on both sides`() = runTest {
        repository.add(local())
        repository.sync()
        repository.delete(dao.rows.value.single())
        assertEquals(0, serverSessions.size)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `deleting a session the website already deleted still works`() = runTest {
        repository.add(local())
        repository.sync()
        serverSessions.clear()
        repository.delete(dao.rows.value.single())
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `a rated session tells the server it was rated, a skipped one that it was not`() = runTest {
        repository.add(local().copy(moodBefore = 4, moodAfter = 7))
        repository.add(local(date = NIGHT_MS + 60_000))
        repository.sync()

        assertEquals(listOf(true, false), uploads.map { it.feedbackSubmitted })
    }

    @Test
    fun `placeholder moods of a rating skipped on the website are not taken as answers`() = runTest {
        serverSessions += remote("web").copy(moodBefore = 5, moodAfter = 5, feedbackSubmitted = false)
        serverSessions += remote("rated", date = "2026-01-11T06:30:15Z").copy(moodBefore = 3, moodAfter = 8, feedbackSubmitted = true)
        repository.sync()

        val rows = dao.rows.value.sortedBy { it.date }
        assertNull(rows[0].moodBefore)
        assertNull(rows[0].moodAfter)
        assertEquals(3, rows[1].moodBefore)
        assertEquals(8, rows[1].moodAfter)
    }

    // ── Plan ──────────────────────────────────────────────────────────────────

    @Test
    fun `plan removes rows that were deleted on the website`() {
        val plan = planSessionSync(listOf(local(id = 1, synced = true, remoteId = "gone")), emptyList())
        assertEquals(listOf(1), plan.delete)
        assertEquals(0, plan.upload.size)
    }

    @Test
    fun `plan links an old row saved minutes after its server time`() {
        val old = local(id = 1, date = NIGHT_MS + 4 * 60_000, synced = true)
        val plan = planSessionSync(listOf(old), listOf(remote("srv")))
        assertEquals(mapOf(1 to "srv"), plan.link)
        assertEquals(0, plan.insert.size)
    }

    @Test
    fun `plan does not merge two different sessions minutes apart`() {
        val unsynced = local(id = 1, date = NIGHT_MS + 4 * 60_000)
        val plan = planSessionSync(listOf(unsynced), listOf(remote("srv")))
        assertEquals(listOf(1), plan.upload.map { it.id })
        assertEquals(listOf("srv"), plan.insert.map { it.remoteId })
    }

    @Test
    fun `plan never uses one server session twice`() {
        val plan = planSessionSync(
            listOf(local(id = 1), local(id = 2, date = NIGHT_MS + 1_000)),
            listOf(remote("srv")),
        )
        assertEquals(mapOf(1 to "srv"), plan.link)
        assertEquals(listOf(2), plan.upload.map { it.id })
    }

    @Test
    fun `seconds are kept as fractions of a minute`() {
        assertEquals(0.33, secondsToMinutes(20), 0.0)
        assertEquals(10.0, secondsToMinutes(600), 0.0)
    }
}
