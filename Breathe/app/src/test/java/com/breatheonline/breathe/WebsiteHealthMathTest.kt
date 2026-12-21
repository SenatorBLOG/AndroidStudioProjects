package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.HrDayDto
import com.breatheonline.breathe.data.models.HrvDayDto
import com.breatheonline.breathe.data.models.SleepDayDto
import com.breatheonline.breathe.utils.WebsiteHealth
import com.breatheonline.breathe.utils.websiteHealth
import com.breatheonline.breathe.utils.websiteRecovery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Numbers the website shows for the same data (checked against the site on the test server). */
class WebsiteHealthMathTest {
    private fun day(n: Int) = "2026-12-%02d".format(n)

    @Test
    fun `seven-day averages round like the website`() {
        val sleep = (1..9).map { SleepDayDto(day(it), 500 + it) }          // last 7: 503..509
        val hrv = listOf(46.0, 47.0, 47.0, 48.0, 46.0, 47.0, 48.5).mapIndexed { i, v -> HrvDayDto(day(i + 1), v) }
        val hr = listOf(HrDayDto(day(1), 60, 70), HrDayDto(day(2), 57, 72))
        assertEquals(WebsiteHealth(506, 47, 57, 90), websiteHealth(sleep, hrv, hr))
    }

    @Test
    fun `resting pulse falls back to the day's average like the website`() {
        assertEquals(72, websiteHealth(emptyList(), emptyList(), listOf(HrDayDto(day(2), null, 72))).restingHr)
    }

    @Test
    fun `recovery uses the website's steps`() {
        assertNull(websiteRecovery(null, null))
        assertEquals(90, websiteRecovery(47, 518))
        assertEquals(65, websiteRecovery(null, 400))
        assertEquals(35, websiteRecovery(30, 300))
        assertEquals(100, websiteRecovery(70, 480))
    }
}
