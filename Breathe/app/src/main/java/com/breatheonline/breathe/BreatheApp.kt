package com.breatheonline.breathe

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.breatheonline.breathe.data.local.dao.MeditationDao
import com.breatheonline.breathe.widget.AppShortcuts
import com.breatheonline.breathe.widget.BreatheWidget
import com.breatheonline.breathe.worker.SyncWorker
import com.breatheonline.breathe.worker.HealthSyncWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@HiltAndroidApp
class BreatheApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var meditationDao: MeditationDao

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Tell WorkManager to use the Hilt-generated factory so @HiltWorker injection works
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        SyncWorker.schedule(this)
        HealthSyncWorker.schedule(this)
        AppShortcuts.publish(this)
        // The home-screen widget follows every change to the sessions: a finished session, a sync, a sign-out
        meditationDao.getAllSessions()
            .onEach { runCatching { BreatheWidget.refresh(this) } }
            .launchIn(appScope)
    }
}
