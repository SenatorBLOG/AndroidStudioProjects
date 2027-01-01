package com.breatheonline.breathe.widget

import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.utils.ProgressInsights
import java.time.Instant
import java.time.ZonedDateTime

/** What the home-screen widget shows. Days are the phone's, the same as the Progress page. */
data class WidgetSummary(
    val streakDays: Int,
    val todayMinutes: Int,
    val practisedToday: Boolean,
) {
    companion object {
        fun of(sessions: List<MeditationSession>, now: ZonedDateTime): WidgetSummary {
            val today = now.toLocalDate()
            val todays = sessions.filter { Instant.ofEpochMilli(it.date).atZone(now.zone).toLocalDate() == today }
            val seconds = todays.sumOf { it.duration }
            // Any practice today shows at least one minute, so a short session doesn't read as none
            val minutes = if (todays.isEmpty()) 0 else maxOf(1, (seconds + 30) / 60)
            return WidgetSummary(
                streakDays = ProgressInsights.currentStreak(sessions, now),
                todayMinutes = minutes,
                practisedToday = todays.isNotEmpty(),
            )
        }
    }
}
