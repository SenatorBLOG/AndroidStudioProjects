package com.breatheonline.breathe.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.breatheonline.breathe.data.health.HealthConnectSync
import com.breatheonline.breathe.data.health.HealthSyncResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Twice a day, sends new Health Connect data to the server so the website stays current
 * without opening the app. Does nothing unless the user allowed reading in the background.
 */
@HiltWorker
class HealthSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val healthSync: HealthConnectSync,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!healthSync.canSyncInBackground()) return Result.success()
        return when (val result = runCatching { healthSync.sync() }.getOrNull()) {
            is HealthSyncResult.Failed, null -> if (runAttemptCount < 2) Result.retry() else Result.success()
            else -> Result.success()
        }
    }

    companion object {
        private const val WORK_NAME = "health_connect_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
