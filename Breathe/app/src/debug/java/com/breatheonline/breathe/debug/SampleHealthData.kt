package com.breatheonline.breathe.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Debug build only: 14 days of plausible sleep, pulse, HRV and steps, the same every time. */
class SampleHealthData : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val records = sample()
                HealthConnectClient.getOrCreate(context).insertRecords(records)
                Log.i(TAG, "Inserted ${records.size} records")
            } catch (e: Exception) {
                Log.e(TAG, "Could not insert", e)
            } finally {
                done.finish()
            }
        }
    }

    private fun sample(): List<Record> {
        val zone = ZoneId.systemDefault()
        val offset: ZoneOffset = zone.rules.getOffset(java.time.Instant.now())
        val today = LocalDate.now(zone)
        val records = mutableListOf<Record>()
        for (n in 1..14) {
            val day = today.minusDays(n.toLong())
            fun meta(kind: String) = Metadata.manualEntry(clientRecordId = "breathe-sample-$kind-$day")
            // Night from 23:10 (+ up to 40 min) to about 7:00
            val bed = day.minusDays(1).atTime(23, 10).plusMinutes((n * 13 % 40).toLong()).atZone(zone).toInstant()
            val stages = mutableListOf<SleepSessionRecord.Stage>()
            var t = bed
            val cycle = listOf(SleepSessionRecord.STAGE_TYPE_LIGHT to 35L, SleepSessionRecord.STAGE_TYPE_DEEP to (20L + n % 4 * 5),
                SleepSessionRecord.STAGE_TYPE_LIGHT to 20L, SleepSessionRecord.STAGE_TYPE_REM to (15L + n % 3 * 5))
            repeat(5) { c ->
                cycle.forEach { (stage, minutes) ->
                    val end = t.plusSeconds(minutes * 60)
                    stages += SleepSessionRecord.Stage(t, end, stage); t = end
                }
                if (c == 2 && n % 3 == 0) { val end = t.plusSeconds(600); stages += SleepSessionRecord.Stage(t, end, SleepSessionRecord.STAGE_TYPE_AWAKE); t = end }
            }
            records += SleepSessionRecord(startTime = bed, startZoneOffset = offset, endTime = t, endZoneOffset = offset,
                metadata = meta("sleep"), title = "Sample night", stages = stages)

            val morning = day.atTime(8, 0).atZone(zone).toInstant()
            records += RestingHeartRateRecord(time = morning, zoneOffset = offset, beatsPerMinute = 56L + n % 5, metadata = meta("rhr"))
            records += HeartRateVariabilityRmssdRecord(time = morning, zoneOffset = offset,
                heartRateVariabilityMillis = 38.0 + (n * 7 % 15), metadata = meta("hrv"))
            val samples = (0 until 12).map { h ->
                HeartRateRecord.Sample(day.atTime(9 + h, 0).atZone(zone).toInstant(), 64L + (h * 5 + n) % 22)
            }
            records += HeartRateRecord(startTime = samples.first().time, startZoneOffset = offset,
                endTime = samples.last().time.plusSeconds(60), endZoneOffset = offset, samples = samples, metadata = meta("hr"))
            records += StepsRecord(startTime = day.atTime(9, 0).atZone(zone).toInstant(), startZoneOffset = offset,
                endTime = day.atTime(20, 0).atZone(zone).toInstant(), endZoneOffset = offset,
                count = 5200L + n * 431 % 4800, metadata = meta("steps"))
        }
        return records
    }

    private companion object { const val TAG = "SampleHealthData" }
}
