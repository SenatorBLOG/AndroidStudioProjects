package com.breatheonline.breathe

import com.breatheonline.breathe.ui.components.ManualSession
import com.breatheonline.breathe.viewmodel.manualSessionTiming
import com.breatheonline.breathe.viewmodel.timeOfDayFor
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ManualSessionTest {
    private val zone = ZoneId.of("America/Toronto")

    @Test
    fun `ends at the chosen day and time, with cycles from the technique`() {
        val entry = ManualSession("box", daysAgo = 2, time = LocalTime.of(21, 30), minutes = 8, moodBefore = 4, moodAfter = 7, notes = "")
        val (end, cycles) = manualSessionTiming(entry, zone, today = LocalDate.of(2026, 12, 21))
        assertEquals(ZonedDateTime.of(2026, 12, 19, 21, 30, 0, 0, zone).toInstant(), end)
        assertEquals(30, cycles)   // 480 s / 16 s per box cycle
    }

    @Test
    fun `time of day uses the words the website stores`() {
        assertEquals(listOf("Night", "Morning", "Afternoon", "Evening", "Night"),
            listOf(4, 5, 12, 17, 21).map { timeOfDayFor(LocalTime.of(it, 0)) })
    }
}
