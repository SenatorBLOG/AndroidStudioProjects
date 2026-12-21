package com.breatheonline.breathe.ui.components

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.graphics.Paint
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** A place on the globe. */
data class GlobeMarker(val id: String, val place: GeoPoint, val color: Color)

/** Where the globe is turned to. Survives recomposition through [remember] at the call site. */
@Stable
class GlobeState {
    var lat by mutableDoubleStateOf(25.0)
        internal set
    var lng by mutableDoubleStateOf(-30.0)
        internal set
    var distance by mutableFloatStateOf(GlobeCamera.DEFAULT_DISTANCE)
        internal set

    internal var lastTouch by mutableLongStateOf(0L)
    internal var touching = false
    internal var flight: Job? = null
    internal var spinLat = 0f
    internal var spinLng = 0f

    internal fun turn(dLat: Double, dLng: Double) {
        lat = (lat + dLat).coerceIn(-85.0, 85.0)
        lng = GlobeCamera.lngDelta(0.0, lng + dLng)
    }

    /** Turns the globe to [place] along the shortest way. */
    suspend fun flyTo(place: GeoPoint, instant: Boolean = false) {
        spinLat = 0f
        spinLng = 0f
        lastTouch = System.nanoTime()
        val fromLat = lat
        val fromLng = lng
        val byLat = place.lat.coerceIn(-85.0, 85.0) - fromLat
        val byLng = GlobeCamera.lngDelta(fromLng, place.lng)
        val fromDistance = distance
        val toDistance = minOf(distance, 2.2f)
        if (!instant) animate(0f, 1f, animationSpec = tween(900, easing = FastOutSlowInEasing)) { t, _ ->
            lat = fromLat + byLat * t
            lng = GlobeCamera.lngDelta(0.0, fromLng + byLng * t)
            distance = fromDistance + (toDistance - fromDistance) * t
        } else {
            lat = fromLat + byLat
            lng = GlobeCamera.lngDelta(0.0, fromLng + byLng)
            distance = toDistance
        }
        lastTouch = System.nanoTime()
    }
}

/** Same three palettes as the website's globe, plus a warm one for the Sunset theme. */
private class GlobePalette(
    val sphere: Color, val shade: Color, val dot: Color, val dotAlpha: ClosedFloatingPointRange<Float>, val halo: Color,
)

private fun paletteFor(colors: AppColors): GlobePalette = when {
    colors.isLight                 -> GlobePalette(Color(0xFFEFE7D4), Color(0xFFCDBF9C), Color(0xFF8B5E08), 0.45f..0.85f, Color(0xFFC8860A))
    colors.background.green > maxOf(colors.background.red, colors.background.blue) ->
        GlobePalette(Color(0xFF0D2A19), Color(0xFF051108), Color(0xFF4AE8A0), 0.35f..0.8f, Color(0xFF2ECC71))
    colors.background.red > colors.background.blue ->
        GlobePalette(Color(0xFF2C1A12), Color(0xFF120A06), Color(0xFFFFB38A), 0.35f..0.8f, Color(0xFFE07A4F))
    else                           -> GlobePalette(Color(0xFF101A44), Color(0xFF060A1C), Color(0xFF7AC4FF), 0.35f..0.8f, Color(0xFF3A82F7))
}

/** Continents as dots, prepared by the website's own h3 code (see docs/globe-dots.md). */
private class LandDots(val xyz: FloatArray, val radius: FloatArray, val shade: ByteArray) {
    val size get() = radius.size

    companion object {
        fun load(context: Context): LandDots = context.assets.open("globe_dots.bin").use { stream ->
            val bytes = stream.readBytes()
            val count = bytes.size / 5
            val input = DataInputStream(bytes.inputStream())
            val dots = LandDots(FloatArray(count * 3), FloatArray(count), ByteArray(count))
            val random = Random(7)
            for (i in 0 until count) {
                val lat = input.readShort() / 100.0
                val lng = input.readShort() / 100.0
                val (x, y, z) = GlobeCamera.unitVector(lat, lng)
                dots.xyz[i * 3] = x
                dots.xyz[i * 3 + 1] = y
                dots.xyz[i * 3 + 2] = z
                dots.radius[i] = input.readUnsignedByte() / 10_000f
                dots.shade[i] = random.nextInt(SHADES).toByte()
            }
            dots
        }
    }
}

private const val SHADES = 4   // brightness steps of the continent dots
private const val SIZES = 2    // small countries are drawn with finer dots so they keep their shape
private const val EDGES = 3    // dots get smaller towards the edge of the globe
private const val IDLE_BEFORE_SPIN_NANOS = 6_000_000_000L
private const val SPIN_DEGREES_PER_SECOND = 3.3   // one lap in about two minutes, as on the website

/**
 * The website's meditation globe, drawn natively: slow rotation that pauses while it is
 * touched, drag to turn, pinch to zoom, places as breathing points of light.
 */
@Composable
fun MeditationGlobe(
    state: GlobeState,
    markers: List<GlobeMarker>,
    selectedId: String?,
    choosingPlace: Boolean,
    placeOpen: Boolean,
    colors: AppColors,
    onMarkerClick: (String) -> Unit,
    onPlaceChosen: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = remember(colors) { paletteFor(colors) }
    val dots by produceState<LandDots?>(null) { value = withContext(Dispatchers.Default) { LandDots.load(context) } }
    val batches = remember { DotBatches() }
    var seconds by rememberSaveable { mutableFloatStateOf(0f) }

    val currentMarkers by rememberUpdatedState(markers)
    val currentChoosing by rememberUpdatedState(choosingPlace)
    val holdStill by rememberUpdatedState(choosingPlace || placeOpen)
    val currentOnMarker by rememberUpdatedState(onMarkerClick)
    val currentOnPlace by rememberUpdatedState(onPlaceChosen)

    // "Remove animations" in the phone settings keeps the globe still.
    val stillGlobe = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

    if (!stillGlobe) LaunchedEffect(state) {
        var previous = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - previous) / 1e9f
            if (dt < 0.015f) continue   // 60 frames a second are enough for a slow turn
            previous = now
            seconds += dt
            if (state.touching || state.flight?.isActive == true) continue
            if (hypot(state.spinLat, state.spinLng) > 1f) {
                state.turn((state.spinLat * dt).toDouble(), (state.spinLng * dt).toDouble())
                val friction = 0.04f.pow(dt)
                state.spinLat *= friction
                state.spinLng *= friction
            } else if (!holdStill && System.nanoTime() - state.lastTouch > IDLE_BEFORE_SPIN_NANOS) {
                state.turn(0.0, -SPIN_DEGREES_PER_SECOND * dt)
            }
        }
    }

    Canvas(
        modifier = modifier
            .semantics { contentDescription = tr("Globe with meditation places") }
            .pointerInput(state) {
                val viewSize = { minOf(size.width, size.height).toFloat() }
                fun camera() = GlobeCamera(state.lat, state.lng, state.distance, viewSize())

                awaitEachGesture {
                    val down = awaitFirstDown()
                    state.flight?.cancel()
                    state.touching = true
                    state.spinLat = 0f
                    state.spinLng = 0f
                    val velocity = VelocityTracker()
                    var moved = Offset.Zero
                    var dragging = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            moved += pan
                            if (!dragging && (moved.getDistance() > viewConfiguration.touchSlop || event.changes.size > 1)) dragging = true
                            if (dragging) {
                                val degrees = Math.toDegrees(1.0 / camera().scaleAt(1f))
                                state.turn(pan.y * degrees, -pan.x * degrees)
                                state.distance = (1f + (state.distance - 1f) / zoom)
                                    .coerceIn(GlobeCamera.MIN_DISTANCE, GlobeCamera.MAX_DISTANCE)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                            if (event.changes.size == 1) velocity.addPosition(event.changes[0].uptimeMillis, event.changes[0].position)
                            else velocity.resetTracking()
                        }
                    } finally {
                        state.touching = false
                        state.lastTouch = System.nanoTime()
                    }
                    if (dragging) {
                        val degrees = Math.toDegrees(1.0 / camera().scaleAt(1f)).toFloat()
                        val v = velocity.calculateVelocity()
                        state.spinLat = (v.y * degrees).coerceIn(-240f, 240f)
                        state.spinLng = (-v.x * degrees).coerceIn(-240f, 240f)
                    } else {
                        val x = down.position.x - size.width / 2f
                        val y = down.position.y - size.height / 2f
                        val camera = camera()
                        if (currentChoosing) {
                            camera.unproject(x, y)?.let(currentOnPlace)
                        } else {
                            currentMarkers
                                .mapNotNull { m -> camera.project(m.place)?.let { m to hypot(it.first - x, it.second - y) } }
                                .minByOrNull { it.second }
                                ?.takeIf { it.second < 24.dp.toPx() }
                                ?.let { (marker, _) ->
                                    currentOnMarker(marker.id)
                                    state.flight = scope.launch { state.flyTo(marker.place, stillGlobe) }
                                }
                        }
                    }
                }
            },
    ) {
        val camera = GlobeCamera(state.lat, state.lng, state.distance, size.minDimension)
        drawSphere(camera, palette)
        dots?.let { batches.draw(this, camera, it, palette) }
        drawMarkers(camera, markers, selectedId, seconds)
    }
}

private fun DrawScope.drawSphere(camera: GlobeCamera, palette: GlobePalette) {
    val r = camera.outlineRadius
    val halo = r * 1.22f
    drawCircle(
        brush = Brush.radialGradient(
            0f to palette.halo.copy(alpha = 0.55f),
            r / halo to palette.halo.copy(alpha = 0.5f),
            (r / halo + 1f) / 2f to palette.halo.copy(alpha = 0.13f),
            1f to Color.Transparent,
            center = center, radius = halo,
        ),
        radius = halo,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(lerp(palette.sphere, Color.White, 0.07f), palette.sphere, palette.shade),
            center = center + Offset(-r * 0.3f, -r * 0.4f), radius = r * 1.6f,
        ),
        radius = r,
    )
    // Thin light along the edge
    drawCircle(
        brush = Brush.radialGradient(
            0.86f to Color.Transparent, 1f to palette.halo.copy(alpha = 0.34f), center = center, radius = r,
        ),
        radius = r,
    )
}

/** Draws the ~11 500 continent dots with two dozen draw calls, without allocating per frame. */
private class DotBatches {
    private val points = Array(SHADES * SIZES * EDGES) { FloatArray(2_048) }
    private val counts = IntArray(SHADES * SIZES * EDGES)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }

    fun draw(scope: DrawScope, camera: GlobeCamera, dots: LandDots, palette: GlobePalette) = with(scope) {
        counts.fill(0)
        val horizon = 1f / camera.distance
        val cx = center.x
        val cy = center.y
        for (i in 0 until dots.size) {
            val x = dots.xyz[i * 3]
            val y = dots.xyz[i * 3 + 1]
            val z = dots.xyz[i * 3 + 2]
            val depth = camera.viewZ(x, y, z)
            if (depth <= horizon) continue
            val scale = camera.scaleAt(depth)
            val px = cx + camera.viewX(x, z) * scale
            val py = cy - camera.viewY(x, y, z) * scale
            if (px < 0f || py < 0f || px > size.width || py > size.height) continue
            val facing = (depth - horizon) / (1f - horizon)
            val edge = if (facing > 0.45f) 0 else if (facing > 0.18f) 1 else 2
            val fine = if (dots.radius[i] < FINE_BELOW) 1 else 0
            val batch = (edge * SIZES + fine) * SHADES + dots.shade[i]
            var array = points[batch]
            val n = counts[batch]
            if (n + 2 > array.size) {
                array = array.copyOf(array.size * 2)
                points[batch] = array
            }
            array[n] = px
            array[n + 1] = py
            counts[batch] = n + 2
        }
        val base = 2f * MEAN_RADIUS * camera.scaleAt(0.9f)
        drawIntoCanvas { canvas ->
            for (batch in counts.indices) {
                if (counts[batch] == 0) continue
                val edge = batch / (SHADES * SIZES)
                val fine = batch / SHADES % SIZES == 1
                val t = (batch % SHADES) / (SHADES - 1f)
                val alpha = palette.dotAlpha.start + (palette.dotAlpha.endInclusive - palette.dotAlpha.start) * t
                paint.color = palette.dot.copy(alpha = alpha * (1f - edge * 0.25f)).toArgb()
                paint.strokeWidth = (base * (1f - edge * 0.22f) * (if (fine) 0.42f else 1f)).coerceAtLeast(if (fine) 1f else 1.5f)
                canvas.nativeCanvas.drawPoints(points[batch], 0, counts[batch], paint)
            }
        }
    }

    private companion object {
        /** The website's dots, slightly larger so they read on a phone. */
        const val MEAN_RADIUS = 0.0044f
        const val FINE_BELOW = 0.0018f
    }
}

private fun DrawScope.drawMarkers(camera: GlobeCamera, markers: List<GlobeMarker>, selectedId: String?, seconds: Float) {
    markers.sortedBy { it.id == selectedId }.forEachIndexed { index, marker ->
        val selected = marker.id == selectedId
        val (x, y) = camera.project(marker.place, if (selected) 0.03f else 0.01f) ?: return@forEachIndexed
        val at = center + Offset(x, y)
        val breath = 0.5f + 0.5f * sin(seconds * 2 * PI.toFloat() / 4f + index)
        val core = (if (selected) 6.5.dp else 4.dp).toPx()
        val glow = core * (2.4f + 0.6f * breath)
        if (selected) repeat(2) { ring ->
            val t = (seconds / 2.6f + ring / 2f) % 1f
            drawCircle(marker.color.copy(alpha = (1f - t) * 0.6f), core + t * 34.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
        }
        drawCircle(
            Brush.radialGradient(listOf(marker.color.copy(alpha = 0.55f), Color.Transparent), center = at, radius = glow),
            glow, at,
        )
        drawCircle(marker.color, core, at)
        drawCircle(Color.White.copy(alpha = 0.85f), core * 0.38f, at)
    }
}
