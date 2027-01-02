package com.breatheonline.breathe

import com.breatheonline.breathe.ui.screens.orbGlow
import com.breatheonline.breathe.viewmodel.BreathPhase
import org.junit.Assert.assertEquals
import org.junit.Test

/** The app orb glows like the website orb: brightest on the inhale, dimmest on the rest after exhaling. */
class OrbGlowTest {
    @Test
    fun `glow follows the website phase values`() {
        assertEquals(1.00f, orbGlow(BreathPhase.INHALE, paused = false), 0f)
        assertEquals(0.80f, orbGlow(BreathPhase.HOLD1, paused = false), 0f)
        assertEquals(0.36f, orbGlow(BreathPhase.EXHALE, paused = false), 0f)
        assertEquals(0.20f, orbGlow(BreathPhase.HOLD2, paused = false), 0f)
    }

    @Test
    fun `resting and paused orb keeps a soft glow`() {
        assertEquals(0.28f, orbGlow(BreathPhase.IDLE, paused = false), 0f)
        assertEquals(0.28f, orbGlow(BreathPhase.INHALE, paused = true), 0f)
    }
}
