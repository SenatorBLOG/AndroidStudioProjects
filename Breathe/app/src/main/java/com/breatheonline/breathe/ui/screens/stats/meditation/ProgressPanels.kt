package com.breatheonline.breathe.ui.screens.stats.meditation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.size
import androidx.navigation.NavController
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.ui.components.MoodShiftRow
import com.breatheonline.breathe.ui.components.ProgressCard
import com.breatheonline.breathe.ui.components.StartPill
import com.breatheonline.breathe.ui.components.WeekStrip
import com.breatheonline.breathe.ui.components.minutesText
import com.breatheonline.breathe.ui.components.oneDecimal
import com.breatheonline.breathe.ui.components.suggestionReason
import com.breatheonline.breathe.ui.components.techniqueName
import com.breatheonline.breathe.ui.screens.Route
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.ProgressInsights
import com.breatheonline.breathe.utils.WEBSITE_BADGES
import com.breatheonline.breathe.utils.tr
import java.time.ZonedDateTime

// The website's Progress page (/statistics) on the phone: streak and calendar, what helps,
// the last 30 days and the next badges. Newcomers get a first-session card instead of zeros.

private const val CALENDAR_WEEKS = 12

/** Adds the Progress cards to the stats list, above the detailed charts. */
internal fun LazyListScope.progressItems(
    sessions: List<MeditationSession>,
    earned: Set<String>,
    syncFailed: Boolean,
    onRetry: () -> Unit,
    colors: AppColors,
    navController: NavController,
) {
    val start: (String) -> Unit = { navController.navigate(Route.breathe(it)) }
    if (syncFailed) item(key = "progress_sync_failed") { SyncFailedCard(onRetry, colors) }
    if (sessions.isEmpty()) {
        item(key = "progress_first") { FirstSessionCard(colors, start) }
        return
    }
    item(key = "progress_practice") { PracticeCard(sessions, colors, start) }
    item(key = "progress_technique") { ByTechniqueCard(sessions, colors) }
    item(key = "progress_part") { ByPartCard(sessions, colors) }
    item(key = "progress_last30") { LastMonthCard(sessions, colors) }
    item(key = "progress_badges") {
        NextBadgesCard(sessions, earned, colors) { navController.navigate(Route.ACHIEVEMENTS) }
    }
}

@Composable
private fun SyncFailedCard(onRetry: () -> Unit, colors: AppColors) {
    ProgressCard(colors) {
        Text(stringResource(R.string.progress_load_error), style = MaterialTheme.typography.bodyMedium, color = colors.title)
        StartPill(stringResource(R.string.progress_retry), colors, quiet = true, onClick = onRetry)
    }
}

@Composable
private fun FirstSessionCard(colors: AppColors, start: (String) -> Unit) {
    ProgressCard(colors, title = stringResource(R.string.progress_first_title), sub = stringResource(R.string.progress_first_text)) {
        listOf(
            "belly" to R.string.progress_first_calm,
            "4-7-8" to R.string.progress_first_sleep,
            "box" to R.string.progress_first_focus,
        ).forEach { (id, goal) ->
            HorizontalDivider(color = colors.subtitle.copy(alpha = 0.15f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(goal), style = MaterialTheme.typography.bodyLarge, color = colors.title)
                    Text(techniqueName(id), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
                }
                StartPill(stringResource(R.string.progress_start), colors, quiet = true) { start(id) }
            }
        }
        Text(stringResource(R.string.progress_first_tip), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
    }
}

@Composable
private fun PracticeCard(sessions: List<MeditationSession>, colors: AppColors, start: (String) -> Unit) {
    val now = remember(sessions) { ZonedDateTime.now() }
    val streak = ProgressInsights.currentStreak(sessions, now)
    val longest = ProgressInsights.longestStreak(sessions, now.zone)
    val today = ProgressInsights.practisedOn(sessions, now.toLocalDate(), now.zone)
    val suggestion = ProgressInsights.suggestTechnique(sessions, now)
    ProgressCard(colors) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Warm flame badge: the streak is the thing to protect, it should feel alive
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(if (streak > 0) listOf(Flame1, Flame2) else listOf(colors.subtitle.copy(alpha = 0.25f), colors.subtitle.copy(alpha = 0.10f)))),
                contentAlignment = Alignment.Center,
            ) { Text(if (streak > 0) "🔥" else "🌱", fontSize = 26.sp) }
            Text(
                pluralStringResource(R.plurals.progress_streak, streak, streak),
                style = MaterialTheme.typography.headlineSmall,
                color = if (streak > 0) Flame2 else colors.title,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val status = stringResource(
            when {
                today      -> R.string.progress_streak_today
                streak > 0 -> R.string.progress_streak_keep
                else       -> R.string.progress_streak_none
            }
        )
        val longestText = if (longest > streak) " " + pluralStringResource(R.plurals.progress_longest, longest, longest) else ""
        Text(status + longestText, style = MaterialTheme.typography.bodyMedium, color = colors.subtitle)
        WeekStrip(sessions, now, colors)
        PracticeCalendar(sessions, now, colors)
        StartPill(stringResource(R.string.progress_start_named, techniqueName(suggestion.technique)), colors) {
            start(suggestion.technique)
        }
        Text(suggestionReason(suggestion.reason), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
    }
}

/** 12 weeks, a row per week, Monday first; brighter = more minutes that day. */
@Composable
private fun PracticeCalendar(sessions: List<MeditationSession>, now: ZonedDateTime, colors: AppColors) {
    val weeks = remember(sessions, now) { ProgressInsights.practiceCalendar(sessions, CALENDAR_WEEKS, now) }
    val days = weeks.flatten()
    val most = days.maxOf { it.minutes }.coerceAtLeast(1)
    val practised = days.count { it.sessions > 0 }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Columns are weeks (oldest on the left), rows are weekdays, as on the website.
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            weeks.forEach { week ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    week.forEach { day ->
                        val alpha = when {
                            day.future       -> 0f
                            day.sessions == 0 -> 0.08f
                            else             -> 0.35f + 0.65f * day.minutes / most
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (day.sessions == 0 || day.future) colors.primary.copy(alpha = alpha)
                                    else lerp(colors.primary, HeatHigh, day.minutes.toFloat() / most).copy(alpha = alpha),
                                ),
                        )
                    }
                }
            }
        }
        Text(
            pluralStringResource(R.plurals.progress_calendar_summary, practised, practised, CALENDAR_WEEKS),
            style = MaterialTheme.typography.labelSmall,
            color = colors.subtitle,
        )
    }
}

@Composable
private fun ByTechniqueCard(sessions: List<MeditationSession>, colors: AppColors) {
    val now = remember(sessions) { ZonedDateTime.now() }
    val groups = remember(sessions) { ProgressInsights.moodByTechnique(sessions, now.zone) }
    val best = ProgressInsights.bestGroup(groups)
    val sub = when {
        best != null -> stringResource(R.string.progress_best_technique, techniqueName(best.id), best.shift!!.oneDecimal())
        groups.isNotEmpty() -> stringResource(R.string.progress_technique_soon)
        else -> stringResource(R.string.progress_technique_none)
    }
    ProgressCard(colors, title = stringResource(R.string.progress_by_technique), sub = sub) {
        groups.forEach { MoodShiftRow(techniqueName(it.id), it, it.id == best?.id, colors) }
    }
}

@Composable
private fun ByPartCard(sessions: List<MeditationSession>, colors: AppColors) {
    val now = remember(sessions) { ZonedDateTime.now() }
    val groups = remember(sessions) { ProgressInsights.moodByDayPart(sessions, now.zone) }
    val best = ProgressInsights.bestGroup(groups)
    val sub = if (best != null) stringResource(R.string.progress_best_part, partIn(best.id), best.shift!!.oneDecimal())
              else stringResource(R.string.progress_part_soon)
    ProgressCard(colors, title = stringResource(R.string.progress_by_part), sub = sub) {
        if (groups.any { it.shift != null }) {
            groups.forEach { MoodShiftRow(partName(it.id), it, it.id == best?.id, colors) }
        }
    }
}

@Composable
private fun partName(id: String) = stringResource(
    when (id) {
        "morning"   -> R.string.progress_part_morning
        "afternoon" -> R.string.progress_part_afternoon
        "evening"   -> R.string.progress_part_evening
        else        -> R.string.progress_part_night
    }
)

@Composable
private fun partIn(id: String) = stringResource(
    when (id) {
        "morning"   -> R.string.progress_part_in_morning
        "afternoon" -> R.string.progress_part_in_afternoon
        "evening"   -> R.string.progress_part_in_evening
        else        -> R.string.progress_part_in_night
    }
)

@Composable
private fun LastMonthCard(sessions: List<MeditationSession>, colors: AppColors) {
    val (current, previous) = remember(sessions) { ProgressInsights.comparePeriods(sessions, 30, ZonedDateTime.now()) }
    val tiles = listOf(
        MonthTile("⏱", stringResource(R.string.progress_time_practised), minutesText(current.minutes), minutesText(previous.minutes), TileViolet),
        MonthTile("🫁", stringResource(R.string.progress_sessions), "${current.sessions}", "${previous.sessions}", TileTeal),
        MonthTile(
            "📅", stringResource(R.string.progress_days_practised),
            stringResource(R.string.progress_of_days, current.days), stringResource(R.string.progress_of_days, previous.days), TileAmber,
        ),
    )
    ProgressCard(colors, title = stringResource(R.string.progress_last30)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEach { t ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(t.color.copy(alpha = 0.20f), t.color.copy(alpha = 0.06f))))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(t.emoji, fontSize = 18.sp)
                    Text(t.value, style = MaterialTheme.typography.titleMedium, color = t.color, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(t.label, style = MaterialTheme.typography.labelSmall, color = colors.title)
                    if (previous.sessions > 0) {
                        Text(stringResource(R.string.progress_was_before, t.before), style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
                    }
                }
            }
        }
    }
}

private data class MonthTile(val emoji: String, val label: String, val value: String, val before: String, val color: Color)

private val Flame1     = Color(0xFFFFB547)
private val Flame2     = Color(0xFFFF7A45)
private val HeatHigh   = Color(0xFF22D3EE)
private val TileViolet = Color(0xFFA78BFA)
private val TileTeal   = Color(0xFF2DD4BF)
private val TileAmber  = Color(0xFFFBBF24)
private val BadgeGold  = Color(0xFFF5B942)

@Composable
private fun NextBadgesCard(sessions: List<MeditationSession>, earned: Set<String>, colors: AppColors, onAll: () -> Unit) {
    val badges = remember(sessions, earned) { ProgressInsights.nextBadges(sessions, earned, ZonedDateTime.now()) }
    val texts = WEBSITE_BADGES.toMap()
    ProgressCard(colors, title = stringResource(R.string.progress_next_badges)) {
        if (badges.isEmpty()) {
            Text(stringResource(R.string.progress_all_badges), style = MaterialTheme.typography.bodyMedium, color = colors.subtitle)
        }
        badges.forEach { b ->
            val (title, desc) = texts[b.id] ?: (b.id to "")
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text(tr(title), style = MaterialTheme.typography.bodyMedium, color = colors.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.progress_of_goal, b.value, b.goal), style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(BadgeGold.copy(alpha = 0.15f)),
                ) {
                    Box(
                        Modifier.fillMaxWidth((b.value.toFloat() / b.goal).coerceIn(0f, 1f)).height(6.dp)
                            .clip(RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(Flame2, BadgeGold))),
                    )
                }
                if (desc.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(tr(desc), style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
                }
            }
        }
        Text(
            stringResource(R.string.progress_see_badges),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.primary,
            modifier = Modifier.clickable(onClick = onAll).padding(vertical = 4.dp),
        )
    }
}
