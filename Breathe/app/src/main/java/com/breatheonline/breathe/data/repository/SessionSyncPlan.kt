package com.breatheonline.breathe.data.repository

import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.RemoteSession
import java.time.Instant
import kotlin.math.abs
import kotlin.math.roundToInt

/** What has to change so that Room and the server hold the same sessions. */
internal data class SessionSyncPlan(
    /** Local id to server id, for rows the server already has. */
    val link:   Map<Int, String>,
    /** Local rows the server has never received. */
    val upload: List<MeditationSession>,
    /** Server sessions missing on this phone (made on the website or another device). */
    val insert: List<MeditationSession>,
    /** Local ids of rows that were deleted on the server. */
    val delete: List<Int>,
)

/** The same session has the same completion time on both sides. */
private const val SAME_SESSION_MS = 2_000L

/**
 * Older app versions stored the moment the feedback form was closed, while the server
 * received the moment the session ended, so the server time can be earlier.
 */
private const val LEGACY_FEEDBACK_MS = 15 * 60_000L

internal fun planSessionSync(
    local: List<MeditationSession>,
    remote: List<RemoteSession>,
): SessionSyncPlan {
    val remoteIds = remote.map { it.id }.toSet()
    val unclaimed = remote
        .mapNotNull { session -> session.epochMillis()?.let { session to it } }
        .toMutableList()

    val link   = mutableMapOf<Int, String>()
    val upload = mutableListOf<MeditationSession>()
    val delete = mutableListOf<Int>()

    val (linked, unlinked) = local.partition { it.remoteId != null }
    linked.forEach { row ->
        if (row.remoteId in remoteIds) unclaimed.removeAll { it.first.id == row.remoteId }
        else delete += row.id
    }

    unlinked.sortedBy { it.date }.forEach { row ->
        val match = unclaimed
            .filter { (_, time) ->
                val diff = time - row.date
                abs(diff) <= SAME_SESSION_MS || (row.isSynced && diff in -LEGACY_FEEDBACK_MS..0)
            }
            .minByOrNull { (_, time) -> abs(time - row.date) }
        when {
            match != null -> { link[row.id] = match.first.id; unclaimed.remove(match) }
            row.isSynced  -> delete += row.id
            else          -> upload += row
        }
    }

    return SessionSyncPlan(
        link   = link,
        upload = upload,
        insert = unclaimed.map { (session, time) -> session.toLocal(time) },
        delete = delete,
    )
}

internal fun RemoteSession.epochMillis(): Long? =
    runCatching { Instant.parse(effectiveDate).toEpochMilli() }.getOrNull()

private fun RemoteSession.toLocal(time: Long): MeditationSession {
    // A rating skipped on the website still carries placeholder numbers: keep them out.
    val rated = feedbackSubmitted != false
    return MeditationSession(
        duration         = durationSeconds,
        date             = time,
        isSynced         = true,
        remoteId         = id,
        type             = technique?.takeIf { it.isNotBlank() } ?: type.orEmpty(),
        cycles           = cycles ?: 0,
        moodBefore       = moodBefore.takeIf { rated },
        moodAfter        = moodAfter.takeIf { rated },
        focusLevel       = focusLevel.takeIf { rated },
        stressLevel      = stressLevel.takeIf { rated },
        breathingDepth   = breathingDepth.takeIf { rated },
        calmnessScore    = calmnessScore.takeIf { rated },
        distractionCount = distractionCount ?: 0,
        notes            = notes.orEmpty(),
        timeOfDay        = timeOfDay.orEmpty(),
    )
}

/** Minutes with two decimals: the server field is in minutes and accepts fractions. */
internal fun secondsToMinutes(seconds: Int): Double = (seconds / 60.0 * 100).roundToInt() / 100.0
