package com.breatheonline.breathe.ui.components

import androidx.compose.runtime.saveable.rememberSaveable
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.breatheonline.breathe.data.health.WatchPulse
import java.time.Duration
import java.time.Instant
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.breatheonline.breathe.data.ble.HeartRateMonitor
import com.breatheonline.breathe.data.ble.HeartRateState
import com.breatheonline.breathe.data.ble.HeartRateZone
import com.breatheonline.breathe.data.ble.SensorStatus
import com.breatheonline.breathe.data.ble.heartRateZone
import com.breatheonline.breathe.ui.icons.LucideAppIcons
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.viewmodel.HeartRateViewModel
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

val PulseRed = Color(0xFFFF6B8A)

/**
 * Pulse card on the breathing screen: the live pulse from a watch or strap over Bluetooth,
 * otherwise the last pulse the watch app put into Health Connect, otherwise an invitation to
 * connect a watch. A tap opens the sheet with the search and per-brand instructions.
 */
@Composable
fun HeartRateSensorRow(colors: AppColors, modifier: Modifier = Modifier, viewModel: HeartRateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val watch by viewModel.watchPulse.collectAsState()
    var open by rememberSaveable { mutableStateOf(false) }
    PulseCard(state, watch, colors, modifier) { open = true }
    if (open) PulseSheet(colors, viewModel) { open = false }
}

@Composable
private fun PulseCard(state: HeartRateState, watch: WatchPulse?, colors: AppColors, modifier: Modifier, onClick: () -> Unit) {
    val connected = state.status == SensorStatus.CONNECTED
    val live = connected && state.bpm != null
    val shape = RoundedCornerShape(22.dp)
    val glow = if (live) PulseRed else if (watch != null) PulseRed.copy(alpha = 0.7f) else colors.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(glow.copy(alpha = 0.16f), colors.surface.copy(alpha = 0.85f))))
            .border(1.dp, glow.copy(alpha = if (live) 0.45f else 0.22f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(Modifier.size(46.dp).background(PulseRed.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
            BeatingHeart(if (live) state.bpm else null, 22.dp, if (live || watch != null) PulseRed else colors.subtitle)
        }
        Column(Modifier.weight(1f)) {
            val bpm = if (live) state.bpm else watch?.bpm
            if (bpm != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$bpm", color = colors.title, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                    Text(" " + tr("bpm"), color = colors.subtitle, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 4.dp))
                }
                Text(
                    text  = if (live) tr("Live pulse") + " · " + state.sensor?.name.orEmpty()
                            else (watch?.brand ?: tr("Watch")) + " · " + ago(watch!!.time),
                    color = colors.subtitle, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                )
            } else {
                Text(
                    text = when {
                        connected                               -> tr("Waiting for the pulse…")
                        state.status == SensorStatus.CONNECTING -> tr("Connecting…")
                        state.status == SensorStatus.LOST       -> tr("Sensor disconnected")
                        else                                    -> tr("Connect your watch")
                    },
                    color = colors.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    tr("See your pulse while you breathe: Garmin, Xiaomi, Amazfit, Huawei or a chest strap"),
                    color = colors.subtitle, style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        if (live) {
            val zone = heartRateZone(state.bpm!!)
            Text(
                zoneLabel(zone), style = MaterialTheme.typography.labelSmall, color = zoneColor(zone),
                modifier = Modifier.background(zoneColor(zone).copy(alpha = 0.12f), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        } else {
            Text(
                if (watch != null) tr("Live") else tr("Connect"),
                style = MaterialTheme.typography.labelLarge, color = colors.onPrimary,
                modifier = Modifier.background(colors.primary, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** "5m ago" / "2h ago"; "now" for the last minute. */
private fun ago(time: Instant): String {
    val minutes = Duration.between(time, Instant.now()).toMinutes().coerceAtLeast(0)
    return when {
        minutes < 1  -> tr("now")
        minutes < 60 -> tr("%1\$sm ago", minutes)
        else         -> tr("%1\$sh ago", minutes / 60)
    }
}

/** Search, live pulse and how to make each watch brand broadcast its pulse. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseSheet(colors: AppColors, viewModel: HeartRateViewModel = hiltViewModel(), onDismiss: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val watch by viewModel.watchPulse.collectAsState()
    val connected = state.status == SensorStatus.CONNECTED
    ModalBottomSheet(
        onDismissRequest = { onDismiss(); viewModel.stopSearch() },
        sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor   = colors.surface,
        dragHandle       = { BottomSheetDefaults.DragHandle(color = colors.subtitle.copy(alpha = 0.4f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(tr("Live pulse"), style = MaterialTheme.typography.titleMedium, color = colors.title, fontWeight = FontWeight.SemiBold)
            if (connected) LivePulse(state, colors, viewModel::disconnect)
            else {
                if (!viewModel.supported) Text(tr("This phone has no Bluetooth LE."), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
                else SensorSearch(state, colors, viewModel)
                watch?.let {
                    Text(
                        tr("Last pulse from your watch app: %1\$s bpm", it.bpm) + " · " + ago(it.time),
                        style = MaterialTheme.typography.bodySmall, color = colors.subtitle,
                    )
                }
                WatchGuide(colors)
            }
        }
    }
}

private data class BrandGuide(val brand: String, val color: Color, val steps: String)

@Composable
private fun WatchGuide(colors: AppColors) {
    val guides = listOf(
        BrandGuide("Garmin", Color(0xFF1E90FF), tr("On the watch: hold the menu button, open Settings › Health & Wellness (or Sensors & Accessories) › Wrist Heart Rate › Broadcast Heart Rate. On many models it is also in the controls menu. Then tap Find a sensor.")),
        BrandGuide("Xiaomi · Redmi", Color(0xFFFF6900), tr("Smart Band 7 and newer, Redmi Watch: on the band open Settings › Heart rate broadcast, or in Mi Fitness open your device › Heart rate broadcast. Then tap Find a sensor.")),
        BrandGuide("Amazfit", Color(0xFF22C55E), tr("In the Zepp app open Profile › your watch › Heart rate sharing (Discoverable) and turn it on. Some models share only during a workout.")),
        BrandGuide("Huawei · Honor", Color(0xFFE11D48), tr("In the Huawei Health app open your watch › Heart rate sharing and turn it on (Watch GT, Watch Fit and newer).")),
        BrandGuide(tr("Chest strap"), PulseRed, tr("Polar, Wahoo, Garmin HRM and others: put it on with a little moisture on the pads and tap Find a sensor.")),
        BrandGuide("Apple Watch", Color(0xFFA3A3A3), tr("Apple Watch works only with an iPhone. Breathe for iPhone will read your pulse from Apple Health and show it here too.")),
    )
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    Text(tr("How to turn on pulse broadcast"), style = MaterialTheme.typography.labelLarge, color = colors.title, fontWeight = FontWeight.SemiBold)
    Text(tr("Also keep your watch app syncing to Health Connect: then Breathe shows your pulse even without broadcast."), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
    guides.forEach { g ->
        val open = expanded == g.brand
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.background.copy(alpha = 0.5f))
                .clickable { expanded = if (open) null else g.brand }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(10.dp).background(g.color, CircleShape))
                Text(g.brand, style = MaterialTheme.typography.bodyMedium, color = colors.title, modifier = Modifier.weight(1f))
                Text(if (open) "−" else "+", style = MaterialTheme.typography.titleMedium, color = colors.subtitle)
            }
            if (open) Text(g.steps, style = MaterialTheme.typography.bodySmall, color = colors.subtitle, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun SensorSearch(state: HeartRateState, colors: AppColors, viewModel: HeartRateViewModel) {
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    var bluetoothOff by rememberSaveable { mutableStateOf(false) }

    val turnOn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        bluetoothOff = !viewModel.bluetoothOn
        if (viewModel.bluetoothOn) viewModel.search()
    }
    fun searchOrTurnOn() {
        denied = false
        if (viewModel.bluetoothOn) { bluetoothOff = false; viewModel.search() }
        else turnOn.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (viewModel.permissionsGranted) searchOrTurnOn() else denied = true
    }
    val start = { if (viewModel.permissionsGranted) searchOrTurnOn() else ask.launch(HeartRateMonitor.PERMISSIONS) }

    Text(
        tr("Works with chest straps, arm bands and watches that broadcast heart rate over Bluetooth. Your pulse is only shown here: it is not saved or sent anywhere."),
        style = MaterialTheme.typography.bodySmall, color = colors.subtitle,
    )

    val busy = state.status == SensorStatus.SCANNING || state.status == SensorStatus.CONNECTING
    val message = when {
        denied                                  -> tr("Bluetooth access is needed to find the sensor.")
        bluetoothOff                            -> tr("Bluetooth is off.")
        state.status == SensorStatus.SCANNING   -> tr("Searching. Put the sensor on so it wakes up.")
        state.status == SensorStatus.CONNECTING -> tr("Connecting…")
        state.status == SensorStatus.NOT_FOUND  -> tr("No sensors found. Put the sensor on and disconnect it from other apps.")
        state.status == SensorStatus.LOST       -> tr("Sensor disconnected")
        state.status == SensorStatus.FAILED     -> tr("Could not connect. Try again.")
        else                                    -> null
    }
    if (message != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (busy) CircularProgressIndicator(color = colors.primary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.title)
    }

    state.found.forEach { sensor ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.background.copy(alpha = 0.6f))
                .clickable { viewModel.connect(sensor) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Icon(LucideAppIcons.Heart, contentDescription = null, tint = PulseRed, modifier = Modifier.size(18.dp))
            Text(sensor.name, style = MaterialTheme.typography.bodyMedium, color = colors.title, modifier = Modifier.weight(1f))
            Text(tr("Connect"), style = MaterialTheme.typography.labelLarge, color = colors.primary)
        }
    }

    if (!busy) Button(
        onClick  = start,
        modifier = Modifier.fillMaxWidth(),
        colors   = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
        shape    = RoundedCornerShape(14.dp),
    ) {
        Text(if (state.status == SensorStatus.IDLE && state.found.isEmpty()) tr("Find a sensor") else tr("Search again"))
    }
    if (denied) TextButton(onClick = {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }) { Text(tr("Open app settings"), color = colors.primary) }
}

@Composable
private fun LivePulse(state: HeartRateState, colors: AppColors, onDisconnect: () -> Unit) {
    val bpm = state.bpm
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BeatingHeart(bpm, 30.dp, PulseRed)
        Text(bpm?.toString() ?: "--", color = PulseRed, fontSize = 48.sp, fontWeight = FontWeight.Light)
        if (bpm != null) {
            val zone = heartRateZone(bpm)
            Text(
                text = zoneLabel(zone),
                style = MaterialTheme.typography.labelMedium,
                color = zoneColor(zone),
                modifier = Modifier
                    .background(zoneColor(zone).copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
    Text(
        text = if (bpm == null) tr("No signal. Check that the sensor touches the skin.") else state.sensor?.name.orEmpty(),
        style = MaterialTheme.typography.bodySmall, color = colors.subtitle,
    )
    if (state.history.size > 2) {
        PulseChart(state.history, Modifier.fillMaxWidth().height(64.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            listOf(
                tr("Average") to state.history.average().roundToInt(),
                tr("Lowest") to state.history.min(),
                tr("Highest") to state.history.max(),
            ).forEach { (label, value) ->
                Column {
                    Text("$value", style = MaterialTheme.typography.titleMedium, color = colors.title)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
                }
            }
        }
    }
    TextButton(onClick = onDisconnect) { Text(tr("Disconnect"), color = colors.subtitle) }
}

@Composable
private fun PulseChart(values: List<Int>, modifier: Modifier) = Canvas(modifier) {
    val min = values.min() - 4f
    val range = values.max() + 4f - min
    val dot = 3.dp.toPx()
    val points = values.mapIndexed { i, v ->
        Offset(i * (size.width - dot) / (values.size - 1), size.height - (v - min) / range * size.height)
    }
    val line = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
    drawPath(
        line,
        Brush.horizontalGradient(listOf(PulseRed.copy(alpha = 0.1f), PulseRed)),
        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawCircle(PulseRed, dot, points.last())
}

/** A heart that beats at the measured pulse, and rests when there is none. */
@Composable
private fun BeatingHeart(bpm: Int?, size: Dp, tint: Color) {
    val scale = remember { Animatable(1f) }
    val current by rememberUpdatedState(bpm)
    LaunchedEffect(bpm != null) {
        while (isActive) {
            val beat = 60_000 / (current ?: break)
            scale.animateTo(1.22f, tween(beat * 15 / 100))
            scale.animateTo(1f, tween(beat * 20 / 100))
            scale.animateTo(1f, tween(beat * 65 / 100))
        }
        scale.snapTo(1f)
    }
    Icon(LucideAppIcons.Heart, contentDescription = null, tint = tint, modifier = Modifier.size(size).scale(scale.value))
}

private fun zoneLabel(zone: HeartRateZone): String = when (zone) {
    HeartRateZone.REST     -> tr("At rest")
    HeartRateZone.LIGHT    -> tr("Calm pulse")
    HeartRateZone.MODERATE -> tr("Raised")
    HeartRateZone.HARD     -> tr("High pulse")
    HeartRateZone.MAX      -> tr("Very high")
}

private fun zoneColor(zone: HeartRateZone): Color = when (zone) {
    HeartRateZone.REST     -> Color(0xFF4AE8A0)
    HeartRateZone.LIGHT    -> Color(0xFF7AC4FF)
    HeartRateZone.MODERATE -> Color(0xFFFFD97D)
    HeartRateZone.HARD     -> Color(0xFFFF9A5C)
    HeartRateZone.MAX      -> Color(0xFFFF6B8A)
}
