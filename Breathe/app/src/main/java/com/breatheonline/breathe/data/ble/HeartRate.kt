package com.breatheonline.breathe.data.ble

import kotlin.math.roundToInt

/** Same ranges as the website's heart-rate monitor. */
enum class HeartRateZone { REST, LIGHT, MODERATE, HARD, MAX }

fun heartRateZone(bpm: Int): HeartRateZone = when {
    bpm < 60  -> HeartRateZone.REST
    bpm < 100 -> HeartRateZone.LIGHT
    bpm < 140 -> HeartRateZone.MODERATE
    bpm < 170 -> HeartRateZone.HARD
    else      -> HeartRateZone.MAX
}

/**
 * Reads the standard Heart Rate Measurement value (0x2A37).
 * Returns null when the value is broken, or when the sensor says it has no skin contact.
 */
fun parseHeartRate(value: ByteArray): Int? {
    if (value.size < 2) return null
    val flags = value[0].toInt()
    val contactKnown = flags and 0b100 != 0
    val contact = flags and 0b010 != 0
    if (contactKnown && !contact) return null
    val bpm = if (flags and 1 == 0) {
        value[1].toInt() and 0xFF
    } else {
        if (value.size < 3) return null
        (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
    }
    return bpm.takeIf { it in 25..250 }
}

data class HeartRateChange(val start: Int, val end: Int)

/** Collects the pulse of one session and compares its beginning with its end. */
class SessionHeartRate {
    private val readings = mutableListOf<Pair<Int, Int>>()   // second of the session → bpm

    fun add(second: Int, bpm: Int) { readings += second to bpm }

    /** Null when the session is too short, or the sensor was not connected at both ends of it. */
    fun change(lengthSeconds: Int): HeartRateChange? {
        if (lengthSeconds < 2 * WINDOW) return null
        val start = readings.filter { it.first < WINDOW }
        val end = readings.filter { it.first >= lengthSeconds - WINDOW }
        if (start.size < MIN_READINGS || end.size < MIN_READINGS) return null
        return HeartRateChange(start.map { it.second }.average().roundToInt(), end.map { it.second }.average().roundToInt())
    }

    private companion object {
        const val WINDOW = 20
        const val MIN_READINGS = 5
    }
}
