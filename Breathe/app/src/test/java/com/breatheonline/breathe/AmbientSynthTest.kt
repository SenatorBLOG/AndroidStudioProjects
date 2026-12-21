package com.breatheonline.breathe

import com.breatheonline.breathe.audio.AmbientSound
import com.breatheonline.breathe.audio.AmbientSynth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

class AmbientSynthTest {

    private fun generate(sound: AmbientSound) = AmbientSynth.generate(sound, Random(1))

    private fun rms(samples: ShortArray, fromSecond: Double, toSecond: Double): Double {
        val part = samples.slice((fromSecond * AmbientSynth.SAMPLE_RATE).toInt() until (toSecond * AmbientSynth.SAMPLE_RATE).toInt())
        return sqrt(part.sumOf { it.toDouble() * it } / part.size)
    }

    @Test
    fun `every sound fills one loop, is audible and never clips`() = AmbientSound.entries.forEach { sound ->
        val samples = generate(sound)
        assertEquals(AmbientSynth.SAMPLE_RATE * AmbientSynth.LOOP_SECONDS, samples.size)
        val peak = samples.maxOf { abs(it.toInt()) }
        assertTrue("$sound peak $peak", peak in 25_000..27_000)
    }

    @Test
    fun `loop point does not click`() {
        // Rain is the smoothest sound, so a jump at the loop point would stand out most
        val samples = generate(AmbientSound.RAIN)
        val biggestStep = (1 until samples.size).maxOf { abs(samples[it] - samples[it - 1]) }
        assertTrue(abs(samples.first() - samples.last()) <= biggestStep * 2)
    }

    @Test
    fun `ocean swells in the middle of the loop, rain stays steady`() {
        val ocean = generate(AmbientSound.OCEAN)
        assertTrue(rms(ocean, 3.5, 4.5) > 2 * rms(ocean, 0.0, 0.5))
        val white = generate(AmbientSound.WHITE)
        assertEquals(1.0, rms(white, 3.5, 4.5) / rms(white, 1.0, 2.0), 0.1)
    }
}
