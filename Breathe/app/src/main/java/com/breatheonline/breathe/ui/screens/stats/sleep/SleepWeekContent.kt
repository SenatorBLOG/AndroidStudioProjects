package com.breatheonline.breathe.ui.screens.stats.sleep

import com.breatheonline.breathe.utils.tr
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.viewmodel.SleepWeekView

@Composable
internal fun SleepWeekContent(
    view: SleepWeekView,
    colors: AppColors,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SleepScoreChart(
            points = view.scorePoints,
            avg = view.scoreAvg,
            deltaLine = view.scoreDeltaVsPrevWeek?.let { d ->
                if (d == 0) null else if (d > 0) tr("%1\$s vs last week", "↑ $d") else tr("%1\$s vs last week", "↓ ${-d}")
            },
            baseline = null,
            colors = colors,
        )
        Spacer(Modifier.height(16.dp))
        SleepScheduleSection(view.schedule, colors)
        Spacer(Modifier.height(16.dp))
        IdealSleepDurationChart(
            stacks = view.idealDuration,
            avgLabel = tr("%1\$s hrs %2\$s mins", view.idealAvgMin / 60, view.idealAvgMin % 60),
            deltaLine = view.idealDeltaVsPrevWeekMin?.let { d ->
                if (d == 0) null else if (d > 0) tr("%1\$s vs last week", tr("%1\$s min", "↑ $d")) else tr("%1\$s vs last week", tr("%1\$s min", "↓ ${-d}"))
            },
            colors = colors,
        )
    }
}
