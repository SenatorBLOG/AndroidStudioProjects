package com.breatheonline.breathe

import com.breatheonline.breathe.data.ble.HeartRateChange
import com.breatheonline.breathe.data.ble.HeartRateZone
import com.breatheonline.breathe.data.ble.SessionHeartRate
import com.breatheonline.breathe.data.ble.heartRateZone
import com.breatheonline.breathe.data.ble.parseHeartRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartRateTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun `reads one-byte and two-byte values`() {
        assertEquals(72, parseHeartRate(bytes(0x00, 72)))
        assertEquals(200, parseHeartRate(bytes(0x00, 200)))
        assertEquals(180, parseHeartRate(bytes(0x01, 180, 0)))
        // Contact detected, energy and beat intervals present: only the pulse is read
        assertEquals(65, parseHeartRate(bytes(0x1E, 65, 10, 0, 0x9A, 0x03)))
    }

    @Test
    fun `no pulse without skin contact or with broken data`() {
        assertNull(parseHeartRate(bytes(0x04, 72)))
        assertNull(parseHeartRate(bytes(0x00, 0)))
        assertNull(parseHeartRate(bytes(0x01, 72)))
        assertNull(parseHeartRate(bytes(0x00)))
        assertNull(parseHeartRate(bytes()))
    }

    @Test
    fun `zones match the website`() {
        assertEquals(
            listOf(HeartRateZone.REST, HeartRateZone.LIGHT, HeartRateZone.MODERATE, HeartRateZone.HARD, HeartRateZone.MAX),
            listOf(59, 60, 100, 169, 170).map { heartRateZone(it) },
        )
    }

    @Test
    fun `compares the beginning of a session with its end`() {
        val session = SessionHeartRate()
        for (second in 0 until 120) session.add(second, if (second < 20) 80 else if (second < 100) 75 else 66)
        assertEquals(HeartRateChange(80, 66), session.change(120))
    }

    @Test
    fun `no comparison for a short session or a sensor connected halfway`() {
        val short = SessionHeartRate()
        for (second in 0 until 30) short.add(second, 80)
        assertNull(short.change(30))
        val late = SessionHeartRate()
        for (second in 60 until 120) late.add(second, 70)
        assertNull(late.change(120))
    }
}
