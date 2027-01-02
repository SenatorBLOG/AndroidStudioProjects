package com.breatheonline.breathe.review

/**
 * When to show Google Play's "Rate this app" sheet: at a good moment, after the user has
 * seen enough of the app to judge it, and rarely. Google also caps how often the sheet
 * appears, so a true here is a request, not a guarantee.
 */
object ReviewPolicy {
    const val MIN_SESSIONS = 3
    private const val COOLDOWN_MS = 90L * 24 * 60 * 60 * 1000

    fun shouldAsk(sessionCount: Int, moodBefore: Int?, moodAfter: Int?, lastAskedAt: Long?, now: Long): Boolean {
        if (sessionCount < MIN_SESSIONS) return false
        // Not right after a session that left them feeling worse
        if (moodBefore != null && moodAfter != null && moodAfter < moodBefore) return false
        return lastAskedAt == null || now - lastAskedAt >= COOLDOWN_MS
    }
}
