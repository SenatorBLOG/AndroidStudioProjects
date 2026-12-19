package com.breatheonline.breathe

import com.breatheonline.breathe.utils.Regularity
import com.breatheonline.breathe.utils.buildLocalInsight
import com.breatheonline.breathe.viewmodel.SleepDayView
import com.breatheonline.breathe.viewmodel.StageTotals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LocalSleepInsightTest {

    private fun night(durationMin: Int = 480, deepMin: Int = 90, score: Int = 85) = SleepDayView(
        date = LocalDate.of(2026, 1, 10),
        durationMin = durationMin,
        bedtime = "23:00",
        wakeTime = "07:00",
        stages = emptyList(),
        stageTotals = StageTotals(deepMin, 250, 100, 10),
        score = score,
        qualityLabel = "",
        avgSleepingHrBpm = null,
        deltaVsAvg7dMin = null,
        nightMetrics = emptyList(),
    )

    private fun assertInsight(expected: String, night: SleepDayView, regularity: Regularity = Regularity.REGULAR) {
        val actual = buildLocalInsight(night, regularity)
        assertTrue("Expected \"$expected\" in \"$actual\"", actual.contains(expected))
    }

    @Test
    fun `short night takes priority over every other insight`() =
        assertInsight("less than 6 hours", night(durationMin = 359, deepMin = 0), Regularity.IRREGULAR)

    @Test
    fun `exactly six hours is not a short night`() =
        assertInsight("quality looks strong", night(durationMin = 360))

    @Test
    fun `low deep sleep is reported before irregular schedule`() =
        assertInsight("Deep sleep was limited", night(deepMin = 56), Regularity.IRREGULAR)

    @Test
    fun `irregular wake time is reported when the night itself is fine`() =
        assertInsight("irregular", night(), Regularity.IRREGULAR)

    @Test
    fun `unknown regularity is not treated as irregular`() =
        assertInsight("quality looks strong", night(score = 80), Regularity.UNKNOWN)

    @Test
    fun `average score falls back to the generic advice`() =
        assertInsight("decent overall", night(score = 79))
}
