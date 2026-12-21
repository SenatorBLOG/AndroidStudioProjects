package com.breatheonline.breathe.utils

import com.breatheonline.breathe.data.models.HrDayDto
import com.breatheonline.breathe.data.models.HrvDayDto
import com.breatheonline.breathe.data.models.SleepDayDto
import kotlin.math.roundToInt

/**
 * The website's health numbers (frontend/src/hooks/useHealthData.ts), computed the same way so
 * the app and the site never disagree: 7-day sleep and HRV averages, last resting pulse, recovery.
 */
data class WebsiteHealth(val avgSleep7dMin: Int?, val avgHrv7d: Int?, val restingHr: Int?, val recovery: Int?)

fun websiteHealth(sleep: List<SleepDayDto>, hrv: List<HrvDayDto>, heartRate: List<HrDayDto>): WebsiteHealth {
    val sleep7 = sleep.sortedBy { it.date }.takeLast(7)
    val hrv7 = hrv.sortedBy { it.date }.takeLast(7).mapNotNull { it.rmssd }.filter { it != 0.0 }
    val avgSleep = sleep7.takeIf { it.isNotEmpty() }?.map { it.duration }?.average()?.let(::jsRound)
    val avgHrv = hrv7.takeIf { it.isNotEmpty() }?.average()?.let(::jsRound)
    val last = heartRate.sortedBy { it.date }.lastOrNull()
    return WebsiteHealth(avgSleep, avgHrv, last?.restingRate ?: last?.avgRate, websiteRecovery(avgHrv, avgSleep))
}

/** computeRecovery() of the website. Sleep efficiency is not known for Health Connect data. */
fun websiteRecovery(avgHrv: Int?, avgSleepMin: Int?): Int? {
    if ((avgHrv == null || avgHrv == 0) && (avgSleepMin == null || avgSleepMin == 0)) return null
    var score = 50
    if (avgSleepMin != null && avgSleepMin != 0) score += when {
        avgSleepMin >= 450 -> 25
        avgSleepMin >= 360 -> 15
        else               -> -10
    }
    if (avgHrv != null && avgHrv != 0) score += when {
        avgHrv >= 60 -> 25
        avgHrv >= 40 -> 15
        else         -> -5
    }
    return score.coerceIn(0, 100)
}

/** JavaScript's Math.round: halves go up, also for negative numbers. */
private fun jsRound(value: Double): Int = kotlin.math.floor(value + 0.5).toInt()
