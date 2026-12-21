package com.breatheonline.breathe.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.random.Random

enum class AmbientSound { RAIN, OCEAN, FOREST, WHITE }

/**
 * Generates ambient sounds as seamless loops, like the website does: no audio files to
 * ship or download, and they work offline. Pure Kotlin, so it is unit-tested on the JVM.
 */
object AmbientSynth {

    const val SAMPLE_RATE = 44_100

    /** Ocean waves swell once per loop, so the loop length is also the wave length. */
    const val LOOP_SECONDS = 8

    /** The end is blended into the start over this time, otherwise the loop point clicks. */
    private const val FADE_SAMPLES = SAMPLE_RATE / 2

    private const val PEAK = 0.8

    /** One loop of 16-bit mono samples. */
    fun generate(sound: AmbientSound, random: Random = Random.Default): ShortArray {
        val length = SAMPLE_RATE * LOOP_SECONDS
        val raw = when (sound) {
            AmbientSound.WHITE  -> DoubleArray(length + FADE_SAMPLES) { random.nextDouble(-1.0, 1.0) }
            AmbientSound.RAIN   -> brownNoise(length + FADE_SAMPLES, random)
            AmbientSound.OCEAN  -> pinkNoise(length + FADE_SAMPLES, random)
            AmbientSound.FOREST -> highPass(pinkNoise(length + FADE_SAMPLES, random), cutoffHz = 800.0)
        }
        val loop = crossfade(raw, length)
        if (sound == AmbientSound.OCEAN) {
            for (i in loop.indices) loop[i] *= 0.6 - 0.4 * cos(2 * PI * i / length)
        }
        return normalize(loop)
    }

    /** Low rumble that sounds like steady rain. */
    private fun brownNoise(size: Int, random: Random): DoubleArray {
        var last = 0.0
        return DoubleArray(size) {
            last = (last + 0.02 * random.nextDouble(-1.0, 1.0)) / 1.02
            last
        }
    }

    /** Paul Kellet's pink noise approximation. */
    private fun pinkNoise(size: Int, random: Random): DoubleArray {
        val b = DoubleArray(7)
        return DoubleArray(size) {
            val white = random.nextDouble(-1.0, 1.0)
            b[0] = 0.99886 * b[0] + white * 0.0555179
            b[1] = 0.99332 * b[1] + white * 0.0750759
            b[2] = 0.96900 * b[2] + white * 0.1538520
            b[3] = 0.86650 * b[3] + white * 0.3104856
            b[4] = 0.55000 * b[4] + white * 0.5329522
            b[5] = -0.7616 * b[5] - white * 0.0168980
            val out = b.sum() + white * 0.5362
            b[6] = white * 0.115926
            out
        }
    }

    /** Removes the low rumble, which leaves an airy rustle. */
    private fun highPass(input: DoubleArray, cutoffHz: Double): DoubleArray {
        val rc = 1.0 / (2 * PI * cutoffHz)
        val a = rc / (rc + 1.0 / SAMPLE_RATE)
        val out = DoubleArray(input.size)
        for (i in 1 until input.size) out[i] = a * (out[i - 1] + input[i] - input[i - 1])
        return out
    }

    private fun crossfade(raw: DoubleArray, length: Int) = DoubleArray(length) { i ->
        if (i >= FADE_SAMPLES) raw[i]
        else {
            val t = i.toDouble() / FADE_SAMPLES
            raw[i] * t + raw[length + i] * (1 - t)
        }
    }

    private fun normalize(samples: DoubleArray): ShortArray {
        val peak = samples.maxOf { abs(it) }.coerceAtLeast(1e-9)
        return ShortArray(samples.size) { (samples[it] / peak * PEAK * Short.MAX_VALUE).toInt().toShort() }
    }
}
