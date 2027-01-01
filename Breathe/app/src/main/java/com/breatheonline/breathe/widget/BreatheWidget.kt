package com.breatheonline.breathe.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.breatheonline.breathe.MainActivity
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.local.dao.MeditationDao
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/** Home-screen widget: the day streak, today's minutes and a button that opens breathing. */
class BreatheWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try { refresh(context) } finally { pending.finish() }
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun meditationDao(): MeditationDao
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Redraws every placed widget from the sessions on the phone. Quiet when none is placed. */
        suspend fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, BreatheWidget::class.java))
            if (ids.isEmpty()) return
            val dao = EntryPointAccessors.fromApplication(app, Deps::class.java).meditationDao()
            val summary = WidgetSummary.of(runCatching { dao.getSessionsOnce() }.getOrDefault(emptyList()), ZonedDateTime.now())
            manager.updateAppWidget(ids, views(app, summary))
        }

        fun views(context: Context, s: WidgetSummary): RemoteViews {
            val res = context.resources
            val title = if (s.streakDays > 0) {
                "🔥 " + res.getQuantityString(R.plurals.home_streak_count, s.streakDays, s.streakDays)
            } else {
                res.getString(R.string.widget_start_streak)
            }
            val subtitle = if (s.practisedToday) {
                res.getString(R.string.home_today_minutes, s.todayMinutes)
            } else {
                res.getString(R.string.widget_not_today)
            }
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val breathe = PendingIntent.getActivity(
                context, 1, OpenTarget.intent(context, OpenTarget.BREATHE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(context.packageName, R.layout.widget_breathe).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_subtitle, subtitle)
                // Set here too: the layout's own text follows the phone's language, not the app's
                setTextViewText(R.id.widget_button, res.getString(R.string.widget_breathe_button))
                setOnClickPendingIntent(R.id.widget_root, open)
                setOnClickPendingIntent(R.id.widget_button, breathe)
            }
        }
    }
}
