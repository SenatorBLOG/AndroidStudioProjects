package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.HrDayDto
import com.breatheonline.breathe.data.models.SleepDayDto
import com.breatheonline.breathe.utils.formatHealthDate
import com.breatheonline.breathe.utils.mergeHeartRateDays
import com.breatheonline.breathe.utils.mergeSleepDays
import com.breatheonline.breathe.utils.parseHealthDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class HealthDataUtilsTest {

    private val utc = ZoneId.of("UTC")
    private val vancouver = ZoneId.of("America/Vancouver")

    @Test
    fun `plain date is parsed without a timezone shift`() =
        assertEquals(LocalDate.of(2026, 1, 10), parseHealthDate("2026-01-10", vancouver))

    @Test
    fun `instant is converted to the local calendar day`() {
        assertEquals(LocalDate.of(2026, 1, 10), parseHealthDate("2026-01-10T05:00:00Z", utc))
        assertEquals(LocalDate.of(2026, 1, 9), parseHealthDate("2026-01-10T05:00:00Z", vancouver))
    }

    @Test
    fun `offset timestamp is converted to the requested zone`() =
        assertEquals(LocalDate.of(2026, 1, 9), parseHealthDate("2026-01-10T01:00:00+03:00", utc))

    @Test
    fun `garbage date is null when parsed and unchanged when formatted`() {
        assertNull(parseHealthDate("not a date", utc))
        assertEquals("not a date", formatHealthDate("not a date", utc))
    }

    @Test
    fun `sleep entries for the same day are merged`() {
        val merged = mergeSleepDays(
            listOf(
                SleepDayDto(date = "2026-01-10", duration = 400, deepSleepMin = 60, score = 70, bedtime = "2026-01-09T23:30:00Z"),
                SleepDayDto(date = "2026-01-10T08:00:00Z", duration = 450, deepSleepMin = 20, score = 80, bedtime = "2026-01-09T22:45:00Z"),
            ),
            utc,
        ).single()
        assertEquals("2026-01-10", merged.date)
        assertEquals(450, merged.duration)
        assertEquals(80, merged.deepSleepMin)
        assertEquals(75, merged.score)
        assertEquals("2026-01-09T22:45:00Z", merged.bedtime)
    }

    @Test
    fun `missing stage data stays null instead of becoming zero`() {
        val merged = mergeSleepDays(listOf(SleepDayDto(date = "2026-01-10", duration = 400)), utc).single()
        assertNull(merged.deepSleepMin)
        assertNull(merged.score)
        assertNull(merged.stages)
    }

    @Test
    fun `merged days are sorted chronologically`() {
        val merged = mergeSleepDays(
            listOf("2026-02-01", "2026-01-09", "2026-01-10").map { SleepDayDto(date = it, duration = 400) },
            utc,
        )
        assertEquals(listOf("2026-01-09", "2026-01-10", "2026-02-01"), merged.map { it.date })
    }

    @Test
    fun `heart rate samples are averaged and nulls ignored`() {
        val merged = mergeHeartRateDays(
            listOf(
                HrDayDto("2026-01-10", restingRate = 50, avgRate = 70),
                HrDayDto("2026-01-10", restingRate = null, avgRate = 75),
            ),
            utc,
        ).single()
        assertEquals(50, merged.restingRate)
        assertEquals(73, merged.avgRate)
    }
}
