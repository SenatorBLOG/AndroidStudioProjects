package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.widget.WidgetSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** What the home-screen widget shows: the day streak and today's minutes, in the phone's days. */
class WidgetSummaryTest {

    private val zone = ZoneId.of("America/Vancouver")
    private val now = ZonedDateTime.of(2027, 1, 2, 9, 0, 0, 0, zone)

    private fun s(daysAgo: Int, seconds: Int = 300, hour: Int = 8) = MeditationSession(
        duration = seconds,
        date = now.minusDays(daysAgo.toLong()).withHour(hour).toInstant().toEpochMilli(),
    )

    @Test
    fun `no sessions shows nothing yet`() {
        val w = WidgetSummary.of(emptyList(), now)
        assertEquals(0, w.streakDays)
        assertEquals(0, w.todayMinutes)
        assertFalse(w.practisedToday)
    }

    @Test
    fun `adds up only today's minutes`() {
        val w = WidgetSummary.of(listOf(s(0, 300), s(0, 240), s(1, 600)), now)
        assertEquals(9, w.todayMinutes)
        assertTrue(w.practisedToday)
        assertEquals(2, w.streakDays)
    }

    @Test
    fun `a short session today still counts as one minute`() {
        val w = WidgetSummary.of(listOf(s(0, 20)), now)
        assertEquals(1, w.todayMinutes)
    }

    @Test
    fun `streak from yesterday is kept until today ends`() {
        val w = WidgetSummary.of(listOf(s(1), s(2), s(3)), now)
        assertEquals(3, w.streakDays)
        assertFalse(w.practisedToday)
        assertEquals(0, w.todayMinutes)
    }

    @Test
    fun `a missed day resets the streak`() {
        val w = WidgetSummary.of(listOf(s(2), s(3)), now)
        assertEquals(0, w.streakDays)
    }
}
