package com.breatheonline.breathe.data.repository

import android.content.Context
import androidx.datastore.preferences.core.emptyPreferences
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.CreateSessionRequest
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.NlpAnalyzeRequest
import com.breatheonline.breathe.data.models.UnlockedAchievement
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.utils.appLanguage
import com.breatheonline.breathe.utils.UserPrefsKeys
import com.breatheonline.breathe.utils.userPrefs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for sessions: every screen reads Room, and [sync] keeps Room
 * and the server identical, so the phone and the website show the same history.
 */
@Singleton
class SessionRepository @Inject constructor(
    private val meditationRepo: MeditationRepository,
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    @ApplicationContext private val context: Context,
    private val premiumRepository: PremiumRepository,
) {
    // One sync at a time, otherwise two of them could upload the same session
    private val mutex = Mutex()

    /** All sessions from Room, ordered newest-first. Reacts to DB changes. */
    fun getAll(): Flow<List<MeditationSession>> = meditationRepo.getAllSessions()

    /** Stores a finished session on the device. Call [sync] afterwards to upload it. */
    suspend fun add(session: MeditationSession) {
        meditationRepo.insertSession(session)
    }

    /**
     * Two-way sync: uploads local sessions the server lacks, and brings in sessions made
     * elsewhere. The server list is read first, so a retry after a lost response links
     * the existing session instead of creating a duplicate.
     *
     * @return achievements the server unlocked for the uploaded sessions
     * @throws IOException if the server could not be reached or refused something; safe to retry
     */
    suspend fun sync(): List<UnlockedAchievement> = mutex.withLock {
        // Guests have no account to sync to; their sessions stay in Room until they sign in
        if (!tokenManager.isLoggedIn()) return@withLock emptyList()

        val response = apiService.getSessions()
        if (!response.isSuccessful) throw IOException("Could not load sessions (${response.code()})")

        val plan = planSessionSync(meditationRepo.getSessionsOnce(), response.body().orEmpty())
        meditationRepo.applyServerState(plan.link, plan.insert, plan.delete)

        if (plan.upload.isEmpty() || !uploadAllowed()) return@withLock emptyList()

        val unlocked = mutableListOf<UnlockedAchievement>()
        var failures = 0
        plan.upload.forEach { session ->
            val created = apiService.createSession(session.toRequest())
            val body = created.body()
            if (created.isSuccessful && body != null) {
                meditationRepo.linkToServer(session.id, body.id)
                unlocked += body.newAchievements.orEmpty()
                // Same as the website: notes feed the emotional journal (a Premium feature). Not critical if it fails.
                if (session.notes.isNotBlank() && premiumRepository.premium.value) runCatching { apiService.analyzeNotes(body.id, NlpAnalyzeRequest(appLanguage())) }
            } else {
                failures++
            }
        }
        if (failures > 0) throw IOException("$failures session(s) were not accepted by the server")
        unlocked
    }

    /** Deletes a session here and, if it was uploaded, on the server too. */
    suspend fun delete(session: MeditationSession) = mutex.withLock {
        session.remoteId?.takeIf { tokenManager.isLoggedIn() }?.let { remoteId ->
            val response = apiService.deleteSession(remoteId)
            // 404: already deleted on the website
            if (!response.isSuccessful && response.code() != 404) {
                throw IOException("Could not delete the session (${response.code()})")
            }
        }
        meditationRepo.deleteSessions(listOf(session.id))
    }

    /** The user can opt out of uploading in Profile. Reading their own history still works. */
    private suspend fun uploadAllowed(): Boolean {
        val prefs = context.userPrefs.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        return prefs[UserPrefsKeys.DATA_COLLECTION_ENABLED] != false
    }
}

private fun MeditationSession.toRequest(): CreateSessionRequest {
    val completedAt = Instant.ofEpochMilli(date).toString()
    return CreateSessionRequest(
        type             = type,
        sessionLength    = secondsToMinutes(duration),
        cycles           = cycles,
        completedAt      = completedAt,
        sessionDate      = completedAt,   // full time, not just the day: a bare date means midnight UTC
        timeOfDay        = timeOfDay,
        moodBefore       = moodBefore,
        moodAfter        = moodAfter,
        focusLevel       = focusLevel,
        stressLevel      = stressLevel,
        breathingDepth   = breathingDepth,
        calmnessScore    = calmnessScore,
        distractionCount = distractionCount,
        notes            = notes,
        noiseLevel       = noiseLevel,
        technique        = type.take(40),
        utcOffsetMinutes = utcOffsetMinutesAt(date),
        feedbackSubmitted = moodBefore != null || moodAfter != null,
    )
}

/** Minutes east of UTC on this phone at that moment (PST = -480), DST included. */
internal fun utcOffsetMinutesAt(epochMillis: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Int =
    zone.rules.getOffset(Instant.ofEpochMilli(epochMillis)).totalSeconds / 60
