package com.breatheonline.breathe.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** One heart rate reading as Health Connect stores it, with the app that wrote it. */
data class PulseSample(val bpm: Int, val time: Instant, val sourcePackage: String?)

/** The last pulse a watch app (Garmin Connect, Mi Fitness, Zepp…) put into Health Connect. */
data class WatchPulse(val bpm: Int, val time: Instant, val brand: String?)

private val BRANDS = listOf(
    "com.garmin."         to "Garmin",
    "com.mi.health"       to "Xiaomi",
    "com.xiaomi."         to "Xiaomi",
    "com.huami."          to "Amazfit",
    "com.zepp."           to "Amazfit",
    "com.huawei.health"   to "Huawei",
    "com.hihonor."        to "Honor",
    "com.samsung.android.app.shealth" to "Samsung",
    "com.fitbit."         to "Fitbit",
    "com.google.android.apps.fitness" to "Google Fit",
    "com.polar."          to "Polar",
    "com.withings."       to "Withings",
    "com.ouraring."       to "Oura",
    "com.whoop."          to "Whoop",
    "com.coros."          to "COROS",
    "com.suunto."         to "Suunto",
)

/** Watch brand behind the app that wrote a record, or null if we don't know it. */
fun watchBrand(packageName: String?): String? =
    packageName?.let { pkg -> BRANDS.firstOrNull { pkg.startsWith(it.first) }?.second }

/** Newest believable reading no older than [maxAge], or null. */
fun latestPulse(samples: List<PulseSample>, now: Instant, maxAge: Duration): WatchPulse? =
    samples
        .filter { it.bpm in 25..230 && !it.time.isAfter(now) && Duration.between(it.time, now) <= maxAge }
        .maxByOrNull { it.time }
        ?.let { WatchPulse(it.bpm, it.time, watchBrand(it.sourcePackage)) }

/**
 * Reads the most recent heart rate from Health Connect. Watches sync there in the background,
 * so this is "your pulse a few minutes ago" even when the watch isn't broadcasting live.
 */
@Singleton
class WatchPulseReader @Inject constructor(@ApplicationContext private val context: Context) {

    /** Null when Health Connect is missing, the permission isn't granted, or nothing recent. */
    suspend fun latest(maxAge: Duration = Duration.ofHours(3)): WatchPulse? = runCatching {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val client = HealthConnectClient.getOrCreate(context)
        val permission = HealthPermission.getReadPermission(HeartRateRecord::class)
        if (permission !in client.permissionController.getGrantedPermissions()) return null
        val now = Instant.now()
        val records = client.readRecords(
            ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(now.minus(maxAge), now), ascendingOrder = false, pageSize = 50),
        ).records
        val samples = records.flatMap { r -> r.samples.map { PulseSample(it.beatsPerMinute.toInt(), it.time, r.metadata.dataOrigin.packageName) } }
        latestPulse(samples, now, maxAge)
    }.getOrNull()
}
