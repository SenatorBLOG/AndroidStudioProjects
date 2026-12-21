package com.breatheonline.breathe

import com.breatheonline.breathe.data.health.HealthUpload
import com.breatheonline.breathe.data.health.StepsDayDto
import com.breatheonline.breathe.data.health.dailyHeartRate
import com.breatheonline.breathe.data.health.dailyHrv
import com.breatheonline.breathe.data.health.dailySteps
import com.breatheonline.breathe.data.models.HrDayDto
import com.breatheonline.breathe.data.models.HrvDayDto
import com.breatheonline.breathe.data.models.SleepDayDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HealthUploadTest {
    private val mon = LocalDate.of(2026, 12, 14)
    private val tue = mon.plusDays(1)

    @Test
    fun `HRV is one average per day, without impossible readings`() {
        val days = dailyHrv(listOf(tue to 50.0, mon to 40.0, mon to 45.0, mon to 900.0, tue to 0.0))
        assertEquals(listOf(HrvDayDto("2026-12-14", 42.5), HrvDayDto("2026-12-15", 50.0)), days)
    }

    @Test
    fun `resting and average pulse are joined by day`() {
        val days = dailyHeartRate(average = mapOf(mon to 72L, tue to 70L), resting = mapOf(tue to 57L))
        assertEquals(listOf(HrDayDto("2026-12-14", null, 72), HrDayDto("2026-12-15", 57, 70)), days)
    }

    @Test
    fun `days without steps are left out`() {
        assertEquals(listOf(StepsDayDto("2026-12-15", 8400)), dailySteps(mapOf(mon to 0L, tue to 8400L)))
    }

    @Test
    fun `upload uses the names the server expects`() {
        val json = Gson().toJson(HealthUpload(
            sleep = listOf(SleepDayDto("2026-12-15", 420, deepSleepMin = 80)),
            steps = listOf(StepsDayDto("2026-12-15", 8400)),
        ))
        assertTrue(json, json.contains("\"deepSleepMin\":80") && json.contains("\"steps\":[{\"date\":\"2026-12-15\",\"count\":8400}]"))
        assertTrue(HealthUpload().isEmpty)
    }

    @Test
    fun `sleep from Fitbit or the server reads with both field names`() {
        val day = Gson().fromJson("""{"date":"2026-12-15","duration":400,"deepMins":70,"remSleepMin":90}""", SleepDayDto::class.java)
        assertEquals(70, day.deepSleepMin)
        assertEquals(90, day.remSleepMin)
    }
}
