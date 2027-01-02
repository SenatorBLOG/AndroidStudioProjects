package com.breatheonline.breathe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.ProgressInsights
import com.breatheonline.breathe.utils.appLocale
import com.breatheonline.breathe.utils.tr
import java.time.ZonedDateTime
import java.time.format.TextStyle
import kotlin.math.roundToInt

// Pieces of the Progress screen that the home screen uses too.

@Composable
fun techniqueName(id: String): String = stringResource(
    when (id) {
        "box"       -> R.string.progress_tech_box
        "4-7-8"     -> R.string.progress_tech_478
        "coherent"  -> R.string.progress_tech_coherent
        "belly"     -> R.string.progress_tech_belly
        "wimhof"    -> R.string.progress_tech_wimhof
        "alternate" -> R.string.progress_tech_alternate
        "deep"      -> R.string.progress_tech_deep
        "energy"    -> R.string.progress_tech_energy
        "morning"   -> R.string.progress_tech_morning
        "balanced"  -> R.string.progress_tech_balanced
        else        -> R.string.progress_tech_custom
    }
)

@Composable
fun suggestionReason(reason: String): String = stringResource(
    when (reason) {
        "best"      -> R.string.progress_reason_best
        "morning"   -> R.string.progress_reason_morning
        "afternoon" -> R.string.progress_reason_afternoon
        "night"     -> R.string.progress_reason_night
        else        -> R.string.progress_reason_evening
    }
)

/** One line about today: first session, done, keep the streak, or start again. */
@Composable
fun todayLine(sessions: List<MeditationSession>, now: ZonedDateTime): String {
    val streak = ProgressInsights.currentStreak(sessions, now)
    val done = ProgressInsights.practisedOn(sessions, now.toLocalDate(), now.zone)
    return when {
        sessions.isEmpty() -> stringResource(R.string.progress_today_first)
        done               -> pluralStringResource(R.plurals.progress_today_done, streak, streak)
        streak > 0         -> pluralStringResource(R.plurals.progress_today_keep, streak, streak)
        else               -> stringResource(R.string.progress_today_restart)
    }
}

/** A rounded card in the app's style. */
@Composable
fun ProgressCard(
    colors: AppColors,
    modifier: Modifier = Modifier,
    title: String? = null,
    sub: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.primary.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (title != null) {
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.title)
                if (sub != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
                }
            }
        }
        content()
    }
}

@Composable
fun StartPill(text: String, colors: AppColors, quiet: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .then(
                if (quiet) Modifier.border(1.dp, colors.primary.copy(alpha = 0.45f), shape)
                else Modifier.background(Brush.linearGradient(listOf(colors.primary, colors.orbSecondary)))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (quiet) colors.title else Color.White,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** The last seven days: a filled circle is a day with practice (minutes inside), today has a ring. */
@Composable
fun WeekStrip(sessions: List<MeditationSession>, now: ZonedDateTime, colors: AppColors, modifier: Modifier = Modifier) {
    val days = ProgressInsights.practiceCalendar(sessions, 2, now).flatten()
        .filter { !it.future }.takeLast(7)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEachIndexed { i, day ->
            val today = i == days.lastIndex
            val done = day.sessions > 0
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(
                            when {
                                done  -> Modifier.background(Brush.linearGradient(listOf(colors.primary, colors.orbSecondary)))
                                today -> Modifier.border(1.dp, colors.primary, CircleShape)
                                else  -> Modifier.border(1.dp, colors.subtitle.copy(alpha = 0.3f), CircleShape)
                            }
                        ),
                ) {
                    if (done) Text(
                        "${day.minutes.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (today) stringResource(R.string.progress_today)
                    else day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, appLocale()).trimEnd('.'),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (today) colors.title else colors.subtitle,
                )
            }
        }
    }
}

/** A mood change row: name, before → after and a bar from before to after on the 1–10 scale. */
@Composable
fun MoodShiftRow(label: String, group: ProgressInsights.MoodGroup, best: Boolean, colors: AppColors) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.title,
                fontWeight = if (best) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            val shift = group.shift
            Text(
                if (shift != null) (if (shift >= 0) "+" else "") + "%.1f".format(appLocale(), shift) else "",
                style = MaterialTheme.typography.bodyMedium,
                color = moodShiftColor(shift, colors),
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(4.dp))
        if (group.before != null && group.after != null) {
            MoodBar(group.before, group.after, colors)
            Spacer(Modifier.height(3.dp))
            Text(
                stringResource(
                    R.string.progress_mood_from_to,
                    "%.1f".format(appLocale(), group.before),
                    "%.1f".format(appLocale(), group.after),
                    group.rated,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.subtitle,
            )
        } else {
            val missing = ProgressInsights.MIN_RATED - group.rated
            Text(
                pluralStringResource(R.plurals.progress_more_ratings, missing, missing),
                style = MaterialTheme.typography.labelSmall,
                color = colors.subtitle,
            )
        }
    }
}

/** Better mood in green, worse in coral, no change in the muted text colour. */
val MoodUp   = Color(0xFF4ADE80)
val MoodDown = Color(0xFFFB7185)
fun moodShiftColor(shift: Double?, colors: AppColors): Color = when {
    shift == null  -> colors.subtitle
    shift >= 0.05  -> MoodUp
    shift <= -0.05 -> MoodDown
    else           -> colors.subtitle
}

@Composable
private fun MoodBar(before: Double, after: Double, colors: AppColors) {
    val lo = ((minOf(before, after) - 1) / 9).toFloat().coerceIn(0f, 1f)
    val hi = ((maxOf(before, after) - 1) / 9).toFloat().coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(colors.primary.copy(alpha = 0.12f)),
    ) {
        Row(Modifier.fillMaxWidth()) {
            if (lo > 0f) Spacer(Modifier.weight(lo))
            Box(
                Modifier
                    .weight((hi - lo).coerceAtLeast(0.02f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.horizontalGradient(
                            moodShiftColor(after - before, colors).let { listOf(it.copy(alpha = 0.55f), it) },
                        ),
                    ),
            )
            if (hi < 1f) Spacer(Modifier.weight(1f - hi))
        }
    }
}

/** Minutes as "1 h 20 min" style text, from the existing chart labels. */
@Composable
fun minutesText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h == 0) pluralStringResource(R.plurals.progress_minutes, m, m)
    else if (m == 0) tr("%1\$sh", h) else tr("%1\$sh %2\$sm", h, m)
}

internal fun Double.oneDecimal(): String = "%.1f".format(appLocale(), (this * 10).roundToInt() / 10.0)
