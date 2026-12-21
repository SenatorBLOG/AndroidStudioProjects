package com.breatheonline.breathe.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.localDateFormat
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.viewmodel.BREATH_PRESETS
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

/** What the user filled in for a session done without the app. */
data class ManualSession(
    val technique: String,
    val daysAgo: Int,
    val time: LocalTime,
    val minutes: Int,
    val moodBefore: Int,
    val moodAfter: Int,
    val notes: String,
)

/** Log a breathing session done away from the app, like "New session" on the website. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSessionSheet(colors: AppColors, onSave: (ManualSession) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var technique by rememberSaveable { mutableStateOf("box") }
    var daysAgo by rememberSaveable { mutableIntStateOf(0) }
    var minuteOfDay by rememberSaveable { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    var minutes by rememberSaveable { mutableFloatStateOf(10f) }
    var moodBefore by rememberSaveable { mutableFloatStateOf(5f) }
    var moodAfter by rememberSaveable { mutableFloatStateOf(7f) }
    var notes by rememberSaveable { mutableStateOf("") }
    val today = LocalDate.now()
    val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
    val inFuture = daysAgo == 0 && time.isAfter(LocalTime.now())

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.subtitle.copy(alpha = 0.4f)) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(tr("Add a session"), style = MaterialTheme.typography.titleMedium, color = colors.title, fontWeight = FontWeight.SemiBold)
            Text(tr("For breathing you did without the app. It counts in your statistics and on the website."),
                style = MaterialTheme.typography.bodySmall, color = colors.subtitle)

            Label(tr("Technique"), colors)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BREATH_PRESETS) { p ->
                    PillButton(stringResource(p.labelRes), technique == p.key, colors, { technique = p.key })
                }
            }

            Label(tr("Day"), colors)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((0..6).toList()) { n ->
                    val label = when (n) {
                        0 -> tr("Today")
                        1 -> tr("Yesterday")
                        else -> today.minusDays(n.toLong()).format(localDateFormat("EEE, MMM d"))
                    }
                    PillButton(label, daysAgo == n, colors, { daysAgo = n })
                }
            }

            Row {
                Label(tr("Time"), colors, Modifier.weight(1f).padding(top = 12.dp))
                TextButton(onClick = {
                    TimePickerDialog(context, { _, h, m -> minuteOfDay = h * 60 + m }, time.hour, time.minute,
                        android.text.format.DateFormat.is24HourFormat(context)).show()
                }) { Text("%02d:%02d".format(time.hour, time.minute), color = colors.primary) }
            }
            if (inFuture) Text(tr("This time has not come yet today."), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)

            SliderRow(tr("Length"), tr("%1\$s min", minutes.roundToInt()), minutes, 1f..60f, 58, colors) { minutes = it }
            SliderRow(tr("Mood before"), "${moodBefore.roundToInt()}/10", moodBefore, 1f..10f, 8, colors) { moodBefore = it }
            SliderRow(tr("Mood after"), "${moodAfter.roundToInt()}/10", moodAfter, 1f..10f, 8, colors) { moodAfter = it }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 500) notes = it },
                label = { Text(tr("Notes (optional)")) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
            )

            Button(
                onClick = {
                    onSave(ManualSession(technique, daysAgo, time, minutes.roundToInt(), moodBefore.roundToInt(), moodAfter.roundToInt(), notes.trim()))
                },
                enabled = !inFuture,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                shape = RoundedCornerShape(14.dp),
            ) { Text(tr("Save session")) }
        }
    }
}

@Composable
private fun Label(text: String, colors: AppColors, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = colors.subtitle, modifier = modifier)

@Composable
private fun SliderRow(label: String, value: String, current: Float, range: ClosedFloatingPointRange<Float>, steps: Int, colors: AppColors, onChange: (Float) -> Unit) {
    Column {
        Row {
            Label(label, colors, Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = colors.title)
        }
        Slider(
            value = current, onValueChange = onChange, valueRange = range, steps = steps,
            colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary),
        )
    }
}
