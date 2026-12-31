package com.breatheonline.breathe.utils

import com.breatheonline.breathe.data.models.MeditationSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.roundToInt

/**
 * What a signed-in user's own sessions say about their practice: the same rules as the
 * website's Progress page (frontend/src/utils/insights.ts), so both show the same answers.
 * Days and hours are the phone's.
 */
object ProgressInsights {

    /** An average over fewer rated sessions than this says little, so it is not shown. */
    const val MIN_RATED = 3

    // ── Techniques ────────────────────────────────────────────────────────────

    /** inhale_hold_exhale_pause of each technique, as the website and this app start them. */
    private val PATTERNS = linkedMapOf(
        "box" to "4_4_4_4", "4-7-8" to "4_7_8_1", "coherent" to "5_0_5_1", "belly" to "4_0_6_2",
        "wimhof" to "2_1_2_1", "alternate" to "4_4_4_2", "deep" to "4_0_8_1", "energy" to "6_0_2_1",
        "morning" to "4_4_4_0", "balanced" to "4_2_5_3",
    )
    private val BY_PATTERN: Map<String, String> =
        PATTERNS.entries.associate { (id, key) -> key to id } +
            mapOf("4_2_6_2" to "coherent", "4_0_6_1" to "belly", "4_7_8_0" to "4-7-8")
    private val ALIASES = mapOf(
        "box-breathing" to "box", "wim-hof" to "wimhof", "sleep478" to "4-7-8", "morning-ritual" to "morning",
    )

    /** A known technique, "custom" for the user's own rhythms, or null when none was recorded. */
    fun normalizeTechnique(raw: String?): String? = when {
        raw.isNullOrBlank()        -> null
        raw in PATTERNS            -> raw
        raw in ALIASES             -> ALIASES[raw]
        raw.startsWith("custom_")  -> BY_PATTERN[raw.removePrefix("custom_")] ?: "custom"
        else                       -> null
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun MeditationSession.minutes() = duration / 60.0
    private fun MeditationSession.time(zone: ZoneId) = Instant.ofEpochMilli(date).atZone(zone)
    private fun MeditationSession.day(zone: ZoneId) = time(zone).toLocalDate()
    private fun MeditationSession.isRated() = moodBefore != null && moodAfter != null

    fun currentStreak(sessions: List<MeditationSession>, now: ZonedDateTime): Int =
        SessionCalculations.computeCurrentStreak(sessions.map { it.day(now.zone) }.toSet(), now.toLocalDate())

    fun longestStreak(sessions: List<MeditationSession>, zone: ZoneId): Int =
        SessionCalculations.computeLongestStreak(sessions.map { it.day(zone) }.toSet())

    fun practisedOn(sessions: List<MeditationSession>, day: LocalDate, zone: ZoneId): Boolean =
        sessions.any { it.day(zone) == day }

    // ── Last 30 days ──────────────────────────────────────────────────────────

    data class Period(val minutes: Int, val sessions: Int, val days: Int)

    /** The last [n] days, today included, and the [n] days before them. */
    fun comparePeriods(sessions: List<MeditationSession>, n: Int = 30, now: ZonedDateTime): Pair<Period, Period> {
        val zone = now.zone
        val today = now.toLocalDate()
        fun total(from: LocalDate, until: LocalDate): Period {
            val inside = sessions.filter { val d = it.day(zone); d >= from && d < until }
            return Period(
                minutes = inside.sumOf { it.minutes() }.roundToInt(),
                sessions = inside.size,
                days = inside.map { it.day(zone) }.toSet().size,
            )
        }
        val tomorrow = today.plusDays(1)
        val from = today.plusDays(1L - n)
        return total(from, tomorrow) to total(today.plusDays(1L - 2 * n), from)
    }

    // ── Mood ──────────────────────────────────────────────────────────────────

    data class MoodGroup(
        val id: String,
        val sessions: Int,
        val minutes: Int,
        val rated: Int,
        /** Averages over the rated sessions; null with fewer than [MIN_RATED]. */
        val before: Double?,
        val after: Double?,
        val shift: Double?,
    )

    private fun groupMood(sessions: List<MeditationSession>, idOf: (MeditationSession) -> String?): List<MoodGroup> =
        sessions.groupBy(idOf).filterKeys { it != null }.map { (id, list) ->
            val rated = list.filter { it.isRated() }
            val enough = rated.size >= MIN_RATED
            val before = if (enough) rated.map { it.moodBefore!!.toDouble() }.average() else null
            val after = if (enough) rated.map { it.moodAfter!!.toDouble() }.average() else null
            MoodGroup(
                id = id!!, sessions = list.size, rated = rated.size, before = before, after = after,
                minutes = list.sumOf { it.minutes() }.roundToInt(),
                shift = if (before != null && after != null) after - before else null,
            )
        }

    private val byShift = compareByDescending<MoodGroup> { it.shift ?: Double.NEGATIVE_INFINITY }
        .thenByDescending { it.sessions }

    /** Best mood change first; techniques without enough ratings last. */
    fun moodByTechnique(sessions: List<MeditationSession>, zone: ZoneId): List<MoodGroup> =
        groupMood(sessions) { normalizeTechnique(it.type) }.sortedWith(byShift)

    enum class DayPart(val id: String) { MORNING("morning"), AFTERNOON("afternoon"), EVENING("evening"), NIGHT("night") }

    fun dayPart(hour: Int): DayPart = when (hour) {
        in 5..11  -> DayPart.MORNING
        in 12..17 -> DayPart.AFTERNOON
        in 18..22 -> DayPart.EVENING
        else      -> DayPart.NIGHT
    }

    /** In the order of the day. */
    fun moodByDayPart(sessions: List<MeditationSession>, zone: ZoneId): List<MoodGroup> =
        groupMood(sessions) { dayPart(it.time(zone).hour).id }
            .sortedBy { g -> DayPart.entries.indexOfFirst { it.id == g.id } }

    /**
     * The group with the biggest mood gain, or null when nothing can be called best:
     * it takes two groups with enough ratings, and a gain above zero that is not a tie.
     */
    fun bestGroup(groups: List<MoodGroup>): MoodGroup? {
        val ranked = groups.filter { it.shift != null }.sortedWith(byShift)
        val first = ranked.getOrNull(0) ?: return null
        val second = ranked.getOrNull(1) ?: return null
        return first.takeIf { it.shift!! > 0 && it.shift - second.shift!! >= 0.1 }
    }

    // ── Suggestion ────────────────────────────────────────────────────────────

    /** [reason] is "best" or the part of the day ("morning", "evening", …). */
    data class Suggestion(val technique: String, val reason: String)

    /** The technique to offer now: the user's own best one, otherwise one that fits the hour. */
    fun suggestTechnique(sessions: List<MeditationSession>, now: ZonedDateTime): Suggestion {
        val best = bestGroup(moodByTechnique(sessions, now.zone).filter { it.id != "custom" })
        if (best != null) return Suggestion(best.id, "best")
        val part = dayPart(now.hour)
        val technique = when (part) {
            DayPart.MORNING   -> "coherent"
            DayPart.AFTERNOON -> "box"
            DayPart.EVENING, DayPart.NIGHT -> "4-7-8"
        }
        return Suggestion(technique, part.id)
    }

    // ── Calendar ──────────────────────────────────────────────────────────────

    data class CalendarDay(val date: LocalDate, val minutes: Int, val sessions: Int, val future: Boolean)

    /** [weeks] rows of 7 days, Monday first, ending with the current week. */
    fun practiceCalendar(sessions: List<MeditationSession>, weeks: Int, now: ZonedDateTime): List<List<CalendarDay>> {
        val zone = now.zone
        val today = now.toLocalDate()
        val byDay = sessions.groupBy { it.day(zone) }
        val firstMonday = today.minusDays((today.dayOfWeek.value - 1).toLong()).minusWeeks(weeks - 1L)
        return List(weeks) { w ->
            List(7) { d ->
                val date = firstMonday.plusDays(w * 7L + d)
                val found = byDay[date].orEmpty()
                CalendarDay(date, found.sumOf { it.minutes() }.roundToInt(), found.size, date.isAfter(today))
            }
        }
    }

    // ── Badges ────────────────────────────────────────────────────────────────

    data class BadgeProgress(val id: String, val value: Int, val goal: Int)

    private val COUNT_BADGES = listOf("first_breath" to 1, "sessions_5" to 5, "sessions_10" to 10, "sessions_50" to 50, "sessions_100" to 100)
    private val STREAK_BADGES = listOf("streak_3" to 3, "streak_7" to 7, "streak_30" to 30)

    /** The next session-count badge and the next streak badge that are not earned yet. */
    fun nextBadges(sessions: List<MeditationSession>, earned: Set<String>, now: ZonedDateTime): List<BadgeProgress> {
        fun next(list: List<Pair<String, Int>>, value: Int) =
            list.firstOrNull { (id, goal) -> id !in earned && value < goal }
                ?.let { (id, goal) -> listOf(BadgeProgress(id, value, goal)) }.orEmpty()
        return next(COUNT_BADGES, sessions.size) + next(STREAK_BADGES, currentStreak(sessions, now))
    }
}
