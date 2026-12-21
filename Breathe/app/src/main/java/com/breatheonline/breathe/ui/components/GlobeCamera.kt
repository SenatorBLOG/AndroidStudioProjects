package com.breatheonline.breathe.ui.components

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class GeoPoint(val lat: Double, val lng: Double)

/**
 * Perspective camera looking at the centre of a sphere of radius 1, from above [lat]/[lng].
 * Screen coordinates are relative to the centre of the view, y pointing down.
 */
class GlobeCamera(lat: Double, lng: Double, val distance: Float, viewSize: Float) {
    val focal = viewSize / 2f / FOV_TAN

    /** Radius of the globe's outline on screen. */
    val outlineRadius = focal / sqrt(distance * distance - 1f)

    private val sinLat = sin(lat * RAD).toFloat()
    private val cosLat = cos(lat * RAD).toFloat()
    private val sinLng = sin(lng * RAD).toFloat()
    private val cosLng = cos(lng * RAD).toFloat()

    // World axes: x → lat 0 lng 0, y → north pole, z → lat 0 lng 90.
    fun viewX(x: Float, z: Float) = z * cosLng - x * sinLng
    fun viewY(x: Float, y: Float, z: Float) = y * cosLat - (x * cosLng + z * sinLng) * sinLat
    /** Towards the camera. A point on the surface is visible when this is above 1 / distance. */
    fun viewZ(x: Float, y: Float, z: Float) = y * sinLat + (x * cosLng + z * sinLng) * cosLat

    /** Pixels per unit of length at [depth] towards the camera. */
    fun scaleAt(depth: Float) = focal / (distance - depth)

    /** Screen position of a place, or null when it is on the far side. */
    fun project(place: GeoPoint, altitude: Float = 0f): Pair<Float, Float>? {
        val (x, y, z) = unitVector(place.lat, place.lng)
        val depth = viewZ(x, y, z)
        if (depth <= 1f / distance) return null
        val r = 1f + altitude
        val scale = scaleAt(depth * r)
        return viewX(x, z) * r * scale to -viewY(x, y, z) * r * scale
    }

    /** The place under a screen point, or null when the point is outside the globe. */
    fun unproject(sx: Float, sy: Float): GeoPoint? {
        // Ray from the camera (0, 0, distance) towards (sx, -sy, -focal), first hit with the unit sphere.
        val dx = (sx / focal).toDouble()
        val dy = (-sy / focal).toDouble()
        val a = dx * dx + dy * dy + 1
        val d = distance.toDouble()
        val disc = d * d - a * (d * d - 1)
        if (disc < 0) return null
        val t = (d - sqrt(disc)) / a
        val vx = dx * t
        val vy = dy * t
        val vz = d - t
        val horizontal = vz * cosLat - vy * sinLat
        val y = vy * cosLat + vz * sinLat
        val x = horizontal * cosLng - vx * sinLng
        val z = horizontal * sinLng + vx * cosLng
        return GeoPoint(asin(y.coerceIn(-1.0, 1.0)) / RAD, atan2(z, x) / RAD)
    }

    companion object {
        const val RAD = PI / 180
        const val MIN_DISTANCE = 1.35f
        const val MAX_DISTANCE = 4.2f
        const val DEFAULT_DISTANCE = 2.75f
        private val FOV_TAN = tan(25 * RAD).toFloat()

        fun unitVector(lat: Double, lng: Double): Triple<Float, Float, Float> {
            val c = cos(lat * RAD)
            return Triple((c * cos(lng * RAD)).toFloat(), sin(lat * RAD).toFloat(), (c * sin(lng * RAD)).toFloat())
        }

        /** Shortest way round from one longitude to another, in -180..180. */
        fun lngDelta(from: Double, to: Double): Double = ((to - from + 540) % 360 + 360) % 360 - 180
    }
}
