package com.breatheonline.breathe

import com.breatheonline.breathe.viewmodel.BreathPhase
import com.breatheonline.breathe.viewmodel.BreathTimerController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Phase timing on virtual time. The controller waits 400 ms before the first phase. */
@OptIn(ExperimentalCoroutinesApi::class)
class BreathTimerControllerTest {

    private val phases = mutableListOf<BreathPhase>()
    private val guidance = mutableListOf<BreathPhase>()
    private val ticks = mutableListOf<Int>()
    private var elapsed = 0
    private var cycles = 0
    private var paused = false

    private fun TestScope.startTimer(inhale: Int, hold1: Int, exhale: Int, hold2: Int): BreathTimerController =
        BreathTimerController(backgroundScope).also {
            it.start(
                inhaleS = inhale, hold1S = hold1, exhaleS = exhale, hold2S = hold2,
                isPaused = { paused },
                onPhaseChanged = { phase, _, _ -> phases += phase },
                onPhaseTick = { ticks += it },
                onElapsedTick = { elapsed++ },
                onCycleCompleted = { cycles++ },
                onGuidance = { guidance += it },
            )
        }

    private fun TestScope.advance(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun `first phase starts only after the lead-in delay`() = runTest {
        startTimer(4, 4, 4, 4)
        advance(399)
        assertEquals(emptyList<BreathPhase>(), phases)
        advance(1)
        assertEquals(listOf(BreathPhase.INHALE), phases)
    }

    @Test
    fun `box breathing visits all four phases in order and completes a cycle`() = runTest {
        startTimer(4, 4, 4, 4)
        advance(400 + 15_999)
        assertEquals(
            listOf(BreathPhase.INHALE, BreathPhase.HOLD1, BreathPhase.EXHALE, BreathPhase.HOLD2),
            phases,
        )
        assertEquals(0, cycles)
        advance(1)
        assertEquals(1, cycles)
        assertEquals(BreathPhase.INHALE, phases.last())
    }

    @Test
    fun `4-7-8 skips the zero-length second hold`() = runTest {
        startTimer(4, 7, 8, 0)
        advance(400 + 19_000)
        assertEquals(1, cycles)
        assertEquals(
            listOf(BreathPhase.INHALE, BreathPhase.HOLD1, BreathPhase.EXHALE, BreathPhase.INHALE),
            phases,
        )
    }

    @Test
    fun `phase countdown reaches zero`() = runTest {
        startTimer(4, 0, 4, 0)
        advance(400 + 4_000)
        assertEquals(listOf(3, 2, 1, 0), ticks)
    }

    @Test
    fun `guidance fires once per phase`() = runTest {
        startTimer(2, 2, 2, 2)
        advance(400 + 7_999)
        assertEquals(phases, guidance)
        assertEquals(4, guidance.size)
    }

    @Test
    fun `pausing freezes elapsed time and the phase countdown`() = runTest {
        startTimer(4, 4, 4, 4)
        advance(2_500)
        val elapsedBefore = elapsed
        val ticksBefore = ticks.toList()
        paused = true
        advance(30_000)
        assertEquals(elapsedBefore, elapsed)
        assertEquals(ticksBefore, ticks)
        assertEquals(listOf(BreathPhase.INHALE), phases)
        paused = false
        advance(5_000)
        assertEquals(BreathPhase.HOLD1, phases.last())
    }

    @Test
    fun `stop cancels phases and elapsed ticks`() = runTest {
        val timer = startTimer(1, 0, 1, 0)
        advance(3_000)
        timer.stop()
        val elapsedBefore = elapsed
        val phasesBefore = phases.size
        advance(10_000)
        assertEquals(elapsedBefore, elapsed)
        assertEquals(phasesBefore, phases.size)
    }
}
