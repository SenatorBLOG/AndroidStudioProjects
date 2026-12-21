package com.breatheonline.breathe.data.health

import com.breatheonline.breathe.data.models.HrDayDto
import com.breatheonline.breathe.data.models.HrvDayDto
import com.breatheonline.breathe.data.models.SleepDayDto
import com.google.gson.annotations.SerializedName
import java.time.LocalDate
import kotlin.math.roundToInt

data class StepsDayDto(@SerializedName("date") val date: String, @SerializedName("count") val count: Int)

/** Body of POST /integrations/health-connect: one entry per day and kind. */
data class HealthUpload(
    val sleep:     List<SleepDayDto> = emptyList(),
    val hrv:       List<HrvDayDto>   = emptyList(),
    val heartRate: List<HrDayDto>    = emptyList(),
    val steps:     List<StepsDayDto> = emptyList(),
) {
    val isEmpty get() = sleep.isEmpty() && hrv.isEmpty() && heartRate.isEmpty() && steps.isEmpty()
}

/** Average of each day's HRV readings, rounded to 0.1 ms like the website. */
fun dailyHrv(readings: List<Pair<LocalDate, Double>>): List<HrvDayDto> =
    readings.filter { it.second in 1.0..300.0 }
        .groupBy({ it.first }, { it.second })
        .toSortedMap()
        .map { (date, values) -> HrvDayDto(date.toString(), (values.average() * 10).roundToInt() / 10.0) }

/** One entry per day with average and resting pulse, from Health Connect's daily totals. */
fun dailyHeartRate(average: Map<LocalDate, Long>, resting: Map<LocalDate, Long>): List<HrDayDto> =
    (average.keys + resting.keys).toSortedSet().map { date ->
        HrDayDto(date.toString(), restingRate = resting[date]?.toInt(), avgRate = average[date]?.toInt())
    }

fun dailySteps(totals: Map<LocalDate, Long>): List<StepsDayDto> =
    totals.filterValues { it > 0 }.toSortedMap().map { (date, count) -> StepsDayDto(date.toString(), count.toInt()) }
