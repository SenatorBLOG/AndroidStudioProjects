package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.utils.ProgressInsights
import com.breatheonline.breathe.utils.ProgressInsights.BadgeProgress
import com.breatheonline.breathe.utils.ProgressInsights.DayPart
import com.breatheonline.breathe.utils.ProgressInsights.Period
import com.breatheonline.breathe.utils.ProgressInsights.Suggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

/** The same answers as the website's Progress page (frontend/src/utils/insights.test.ts). */
class ProgressInsightsTest {

    private val zone = ZoneId.of("America/Vancouver")
    private val now = ZonedDateTime.of(2026, 12, 30, 20, 0, 0, 0, zone) // Wednesday evening

    private fun s(
        daysAgo: Int,
        hour: Int = 12,
        type: String = "",
        before: Int? = 4,
        after: Int? = 6,
        minutes: Int = 5,
    ) = MeditationSession(
        duration = minutes * 60,
        date = now.minusDays(daysAgo.toLong()).withHour(hour).toInstant().toEpochMilli(),
        type = type,
        moodBefore = before,
        moodAfter = after,
    )

    private fun many(n: Int, type: String, after: Int? = 6, before: Int? = 4, hour: Int = 12) =
        List(n) { s(it, hour, type, before, after) }

    private val p = ProgressInsights

    // ── Techniques ────────────────────────────────────────────────────────────

    @Test
    fun `technique ids are read the way the website reads them`() {
        assertEquals("box", p.normalizeTechnique("box"))
        assertEquals("wimhof", p.normalizeTechnique("wim-hof"))
        assertEquals("4-7-8", p.normalizeTechnique("sleep478"))
        assertEquals("coherent", p.normalizeTechnique("custom_4_2_6_2"))
        assertEquals("custom", p.normalizeTechnique("custom_3_0_5_2"))
        assertNull(p.normalizeTechnique(""))
        assertNull(p.normalizeTechnique("toString"))
    }

    // ── Periods ───────────────────────────────────────────────────────────────

    @Test
    fun `last 30 days count today in and split from the 30 before`() {
        val (current, previous) = p.comparePeriods(listOf(s(0), s(0, 8), s(29), s(30), s(59), s(60)), 30, now)
        assertEquals(Period(minutes = 15, sessions = 3, days = 2), current)
        assertEquals(Period(minutes = 10, sessions = 2, days = 2), previous)
    }

    // ── Mood ──────────────────────────────────────────────────────────────────

    @Test
    fun `techniques are ranked by mood change and skipped ratings are left out`() {
        val groups = p.moodByTechnique(
            many(3, "box", after = 5) + many(3, "4-7-8", after = 8) + many(4, "box", before = null, after = null),
            zone,
        )
        assertEquals(listOf("4-7-8", "box"), groups.map { it.id })
        assertEquals(4.0, groups[0].shift!!, 1e-9)
        assertEquals(1.0, groups[1].shift!!, 1e-9)
        assertEquals(listOf(3, 3), groups.map { it.rated })
        assertEquals(listOf(3, 7), groups.map { it.sessions })
        assertEquals("4-7-8", p.bestGroup(groups)?.id)
    }

    @Test
    fun `no winner from too few ratings, one technique, a tie or a loss`() {
        assertNull(p.bestGroup(p.moodByTechnique(many(2, "box") + many(5, "4-7-8"), zone)))
        assertNull(p.bestGroup(p.moodByTechnique(many(9, "box"), zone)))
        assertNull(p.bestGroup(p.moodByTechnique(many(3, "box") + many(3, "4-7-8"), zone)))
        assertNull(p.bestGroup(p.moodByTechnique(many(3, "box", after = 3) + many(3, "4-7-8", after = 2), zone)))
    }

    @Test
    fun `parts of the day follow the local hour and keep their order`() {
        assertEquals(
            listOf(DayPart.NIGHT, DayPart.MORNING, DayPart.MORNING, DayPart.AFTERNOON,
                DayPart.AFTERNOON, DayPart.EVENING, DayPart.EVENING, DayPart.NIGHT),
            listOf(4, 5, 11, 12, 17, 18, 22, 23).map { p.dayPart(it) },
        )
        assertEquals(
            listOf("morning", "afternoon", "evening"),
            p.moodByDayPart(listOf(s(0, 21), s(1, 8), s(2, 14)), zone).map { it.id },
        )
    }

    // ── Suggestion ────────────────────────────────────────────────────────────

    @Test
    fun `the hour's technique first, then the user's own best`() {
        assertEquals(Suggestion("4-7-8", "evening"), p.suggestTechnique(emptyList(), now))
        val sessions = many(3, "belly", after = 9) + many(3, "box")
        assertEquals(Suggestion("belly", "best"), p.suggestTechnique(sessions, now))
    }

    // ── Calendar ──────────────────────────────────────────────────────────────

    @Test
    fun `calendar starts on Monday, ends this week and adds up a day`() {
        val weeks = p.practiceCalendar(listOf(s(0), s(0, 8), s(3)), 2, now)
        assertEquals(listOf(7, 7), weeks.map { it.size })
        assertEquals(DayOfWeek.MONDAY, weeks[0][0].date.dayOfWeek)
        assertEquals(10, weeks[1][2].minutes)
        assertEquals(2, weeks[1][2].sessions)
        assertFalse(weeks[1][2].future)
        assertTrue(weeks[1][3].future)
        assertEquals(1, weeks[0][6].sessions)
    }

    // ── Badges ────────────────────────────────────────────────────────────────

    @Test
    fun `the nearest open badge of each kind`() {
        assertEquals(
            listOf(BadgeProgress("sessions_5", 2, 5), BadgeProgress("streak_3", 2, 3)),
            p.nextBadges(listOf(s(0), s(1)), setOf("first_breath"), now),
        )
        assertEquals(
            BadgeProgress("streak_7", 1, 7),
            p.nextBadges(listOf(s(0)), setOf("first_breath", "streak_3"), now)[1],
        )
    }
}
