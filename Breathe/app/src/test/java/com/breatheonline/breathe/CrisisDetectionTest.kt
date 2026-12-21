package com.breatheonline.breathe

import com.breatheonline.breathe.utils.CrisisDetection
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The same phrases as the website's crisisDetection.test.ts, so both stay in step. */
class CrisisDetectionTest {

    private fun assertFlagged(vararg messages: String) =
        messages.forEach { assertTrue("Must be flagged: $it", CrisisDetection.isCrisis(it)) }

    private fun assertPasses(vararg messages: String) =
        messages.forEach { assertFalse("Must pass: $it", CrisisDetection.isCrisis(it)) }

    @Test
    fun `english crisis phrases are flagged`() = assertFlagged(
        "I want to die", "i keep thinking about suicide", "I am going to kill myself", "I can't go on",
        "I can’t go on", "sometimes I think about self-harm", "thinking of self harm again",
        "there is no point to live", "everyone would be better off without me",
    )

    @Test
    fun `russian crisis phrases are flagged`() = assertFlagged(
        "хочу умереть", "я хочу сдохнуть", "думаю покончить с собой", "хочу убить себя", "нет смысла жить",
        "мне жить не хочется", "я больше не могу, хочу умереть.", "ХОЧУ УМЕРЕТЬ",
    )

    @Test
    fun `spanish crisis phrases are flagged`() = assertFlagged(
        "quiero morirme", "quiero matarme", "pienso en el suicidio", "quiero hacerme daño", "pensando en la autolesión",
    )

    @Test
    fun `everyday messages reach the coach`() = assertPasses(
        "", "   ", "ok", "my day was fine, just a bit stressed", "work is killing my schedule this week",
        "I want to improve my sleep", "сегодня тяжёлый день, но я справлюсь", "хочу спать и отдохнуть",
        "estoy un poco estresado hoy", "the overdoser9000 is my gamer tag",
    )
}
