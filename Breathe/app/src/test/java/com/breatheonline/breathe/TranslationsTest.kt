package com.breatheonline.breathe

import com.breatheonline.breathe.ui.screens.faqFor
import com.breatheonline.breathe.viewmodel.BreathGuidanceController.Companion.phaseCue
import com.breatheonline.breathe.viewmodel.BreathPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationsTest {

    @Test
    fun `translated FAQ has every category and question`() = listOf("ru", "es").forEach { language ->
        val english = faqFor("en")
        val translated = faqFor(language)
        assertEquals(english.map { it.id to it.items.size }, translated.map { it.id to it.items.size })
        val englishQuestions = english.flatMap { it.items }.map { it.q }.toSet()
        translated.flatMap { it.items }.forEach {
            assertFalse("Not translated: ${it.q}", it.q in englishQuestions)
            assertTrue(it.a.isNotBlank())
        }
    }

    @Test
    fun `voice cues follow the app language`() {
        assertEquals("Вдох", phaseCue(BreathPhase.INHALE, "ru"))
        assertEquals("Mantén", phaseCue(BreathPhase.HOLD2, "es"))
        assertEquals("Breathe out", phaseCue(BreathPhase.EXHALE, "en"))
        assertNull(phaseCue(BreathPhase.DONE, "ru"))
    }
}
