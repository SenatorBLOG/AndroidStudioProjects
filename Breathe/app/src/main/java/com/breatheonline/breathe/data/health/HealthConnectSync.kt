package com.breatheonline.breathe.data.health

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.HealthConnectImportRequest
import com.breatheonline.breathe.data.models.SleepDayDto
import com.breatheonline.breathe.data.models.SleepStage
import com.breatheonline.breathe.data.models.SleepStageSegment
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.utils.mergeSleepDays
import com.breatheonline.breathe.utils.userPrefs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface HealthSyncResult {
    data class Synced(val upload: HealthUpload) : HealthSyncResult
    data object NotAvailable : HealthSyncResult
    data object NoPermission : HealthSyncResult
    data object NotSignedIn : HealthSyncResult
    data object NoData : HealthSyncResult
    data class Failed(val code: Int?) : HealthSyncResult
}

enum class HealthSyncStep { PERMISSIONS, SLEEP, HEART_RATE, STEPS, SENDING }

/**
 * Reads the last 30 days from Health Connect and sends them to the server, where the website
 * shows the same numbers. Used by the profile button, when the app opens, and in the background.
 */
@Singleton
class HealthConnectSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
    private val tokens: TokenManager,
) {
    private val mutex = Mutex()

    val available: Boolean
        get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    /** Syncs when signed in, allowed, and the last sync is older than [DUE_AFTER]. Never asks for anything. */
    suspend fun syncIfDue(): HealthSyncResult? {
        if (!tokens.isLoggedIn() || !available) return null
        val last = context.userPrefs.data.first()[LAST_SYNC] ?: 0L
        if (System.currentTimeMillis() - last < DUE_AFTER.toMillis()) return null
        if (grantedReadPermissions().isEmpty()) return null
        return sync()
    }

    /** True when Health Connect lets this app read while it is closed. */
    suspend fun canSyncInBackground(): Boolean {
        if (!available) return false
        val client = HealthConnectClient.getOrCreate(context)
        val supported = client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        return supported && HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND in client.permissionController.getGrantedPermissions()
    }

    suspend fun grantedReadPermissions(): Set<String> {
        if (!available) return emptySet()
        return HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions() intersect READ_PERMISSIONS
    }

    suspend fun sync(onStep: (HealthSyncStep) -> Unit = {}): HealthSyncResult = mutex.withLock {
        if (!tokens.isLoggedIn()) return HealthSyncResult.NotSignedIn
        if (!available) return HealthSyncResult.NotAvailable
        onStep(HealthSyncStep.PERMISSIONS)
        val granted = grantedReadPermissions()
        if (granted.isEmpty()) return HealthSyncResult.NoPermission

        val client = HealthConnectClient.getOrCreate(context)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(DAYS - 1)
        val instants = TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), Instant.now())
        val localDays = TimeRangeFilter.between(firstDay.atStartOfDay(), LocalDateTime.now())
        fun allowed(record: kotlin.reflect.KClass<out androidx.health.connect.client.records.Record>) =
            HealthPermission.getReadPermission(record) in granted

        suspend fun daily(metric: AggregateMetric<Long>): Map<LocalDate, Long> =
            client.aggregateGroupByPeriod(AggregateGroupByPeriodRequest(setOf(metric), localDays, Period.ofDays(1)))
                .mapNotNull { day -> day.result[metric]?.let { day.startTime.toLocalDate() to it } }
                .toMap()

        onStep(HealthSyncStep.SLEEP)
        val sleep = if (allowed(SleepSessionRecord::class)) {
            mergeSleepDays(readAll(client, SleepSessionRecord::class, instants).map { it.toSleepDay(zone) }, zone)
        } else emptyList()

        onStep(HealthSyncStep.HEART_RATE)
        val heartRate = dailyHeartRate(
            average = if (allowed(HeartRateRecord::class)) daily(HeartRateRecord.BPM_AVG) else emptyMap(),
            resting = if (allowed(RestingHeartRateRecord::class)) daily(RestingHeartRateRecord.BPM_AVG) else emptyMap(),
        )
        val hrv = if (allowed(HeartRateVariabilityRmssdRecord::class)) {
            dailyHrv(readAll(client, HeartRateVariabilityRmssdRecord::class, instants).map {
                it.time.atZone(zone).toLocalDate() to it.heartRateVariabilityMillis
            })
        } else emptyList()

        onStep(HealthSyncStep.STEPS)
        val steps = if (allowed(StepsRecord::class)) dailySteps(daily(StepsRecord.COUNT_TOTAL)) else emptyList()

        val upload = HealthUpload(sleep, hrv, heartRate, steps)
        if (upload.isEmpty) return HealthSyncResult.NoData

        onStep(HealthSyncStep.SENDING)
        val result = send(upload)
        if (result is HealthSyncResult.Synced) context.userPrefs.edit { it[LAST_SYNC] = System.currentTimeMillis() }
        return result
    }

    private suspend fun send(upload: HealthUpload): HealthSyncResult {
        val response = api.uploadHealthConnect(upload)
        if (response.isSuccessful) return HealthSyncResult.Synced(upload)
        // A server without the Health Connect endpoint yet: the older import keeps sleep, HRV and pulse.
        if (response.code() == 404 && (upload.sleep.isNotEmpty() || upload.hrv.isNotEmpty() || upload.heartRate.isNotEmpty())) {
            val old = api.importHealthData(HealthConnectImportRequest(upload.sleep, upload.hrv, upload.heartRate))
            if (old.isSuccessful) return HealthSyncResult.Synced(upload)
            return HealthSyncResult.Failed(old.code())
        }
        return HealthSyncResult.Failed(response.code())
    }

    private suspend fun <T : androidx.health.connect.client.records.Record> readAll(
        client: HealthConnectClient, type: kotlin.reflect.KClass<T>, range: TimeRangeFilter,
    ): List<T> {
        val records = mutableListOf<T>()
        var page: String? = null
        do {
            val response = client.readRecords(ReadRecordsRequest(type, range, pageToken = page))
            records += response.records
            page = response.pageToken
        } while (page != null && records.size < 20_000)
        return records
    }

    companion object {
        private const val DAYS = 30L
        private val DUE_AFTER: Duration = Duration.ofHours(3)
        private val LAST_SYNC = longPreferencesKey("health_connect_last_sync")

        val READ_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(StepsRecord::class),
        )

        /** What the app asks for: reading, and reading while closed so the website stays current. */
        val REQUESTED_PERMISSIONS: Set<String> = READ_PERMISSIONS + HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
    }
}

private fun SleepSessionRecord.toSleepDay(zone: ZoneId): SleepDayDto {
    fun minutes(from: Instant, to: Instant) = Duration.between(from, to).toMinutes().toInt()
    val byStage = stages.groupBy { it.stage }.mapValues { (_, list) -> list.sumOf { minutes(it.startTime, it.endTime) } }
    val segments = stages.mapNotNull { stage ->
        val start = minutes(startTime, stage.startTime)
        val end = minutes(startTime, stage.endTime)
        val mapped = when (stage.stage) {
            SleepSessionRecord.STAGE_TYPE_DEEP  -> SleepStage.DEEP
            SleepSessionRecord.STAGE_TYPE_REM   -> SleepStage.REM
            SleepSessionRecord.STAGE_TYPE_LIGHT, SleepSessionRecord.STAGE_TYPE_SLEEPING -> SleepStage.LIGHT
            SleepSessionRecord.STAGE_TYPE_AWAKE, SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED -> SleepStage.AWAKE
            else -> null
        }
        if (mapped == null || end <= start) null else SleepStageSegment(start, end, mapped)
    }.sortedBy { it.startMin }
    return SleepDayDto(
        // A night belongs to the day you wake up, as on Fitbit and the website
        date          = endTime.atZone(zone).toLocalDate().toString(),
        duration      = minutes(startTime, endTime) - (byStage[SleepSessionRecord.STAGE_TYPE_AWAKE] ?: 0) -
                        (byStage[SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED] ?: 0) - (byStage[SleepSessionRecord.STAGE_TYPE_OUT_OF_BED] ?: 0),
        deepSleepMin  = byStage[SleepSessionRecord.STAGE_TYPE_DEEP],
        remSleepMin   = byStage[SleepSessionRecord.STAGE_TYPE_REM],
        lightSleepMin = byStage[SleepSessionRecord.STAGE_TYPE_LIGHT]?.plus(byStage[SleepSessionRecord.STAGE_TYPE_SLEEPING] ?: 0),
        awakeMin      = (byStage[SleepSessionRecord.STAGE_TYPE_AWAKE] ?: 0) + (byStage[SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED] ?: 0),
        bedtime       = startTime.toString(),
        wakeTime      = endTime.toString(),
        stages        = segments.takeIf { it.isNotEmpty() },
    )
}
