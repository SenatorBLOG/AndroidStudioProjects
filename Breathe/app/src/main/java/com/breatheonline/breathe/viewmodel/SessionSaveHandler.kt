package com.breatheonline.breathe.viewmodel

import android.content.Context
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.UnlockedAchievement
import com.breatheonline.breathe.data.repository.SessionRepository
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.worker.SyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/**
 * Persists a completed breathing session.
 * Extracted from [BreatheViewModel] to isolate the save/sync logic for testing and reuse.
 */
class SessionSaveHandler @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val tokenManager:      TokenManager,
    @ApplicationContext private val context: Context,
) {

    /**
     * Stores the session in Room first, so it survives anything that happens next, then
     * uploads it. If the upload fails, [SyncWorker] retries when the network is back.
     * Guests (no token) only get the local copy.
     *
     * @param feedback null when the user skipped the form: no ratings are made up for them
     * @return achievements unlocked by this session
     */
    suspend fun save(
        exerciseType:   String,
        elapsedSeconds: Int,
        cycles:         Int,
        completedAt:    Instant,
        feedback:       SessionFeedback?,
    ): List<UnlockedAchievement> {
        if (elapsedSeconds <= 0) return emptyList()

        sessionRepository.add(
            MeditationSession(
                duration         = elapsedSeconds,
                date             = completedAt.toEpochMilli(),
                type             = exerciseType,
                cycles           = cycles,
                moodBefore       = feedback?.moodBefore,
                moodAfter        = feedback?.moodAfter,
                focusLevel       = feedback?.focusLevel,
                stressLevel      = feedback?.stressLevel,
                breathingDepth   = feedback?.breathingDepth,
                calmnessScore    = feedback?.calmnessScore,
                distractionCount = feedback?.distractionCount ?: 0,
                noiseLevel       = feedback?.noiseLevel.orEmpty(),
                notes            = feedback?.notes.orEmpty(),
                timeOfDay        = feedback?.timeOfDay.orEmpty(),
            )
        )

        if (!tokenManager.isLoggedIn()) return emptyList()
        return runCatching { sessionRepository.sync() }
            .getOrElse {
                SyncWorker.schedule(context)
                emptyList()
            }
    }
}
