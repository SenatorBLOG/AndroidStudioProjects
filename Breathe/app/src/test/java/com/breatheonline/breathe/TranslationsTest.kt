package com.breatheonline.breathe

import com.breatheonline.breathe.ui.screens.faqFor
import com.breatheonline.breathe.utils.TRANSLATIONS
import com.breatheonline.breathe.utils.localDatePattern
import com.breatheonline.breathe.utils.translate
import com.breatheonline.breathe.viewmodel.BreathGuidanceController.Companion.phaseCue
import com.breatheonline.breathe.viewmodel.BreathPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
    fun `every tr text in the code has a translation`() {
        val call = Regex("""\btr\(\s*"((?:[^"\\]|\\.)*)"""")
        val used = File("src/main/java").walk().filter { it.extension == "kt" }
            .flatMap { file -> call.findAll(file.readText().lines().filterNot { it.trim().startsWith("*") }.joinToString("\n")) }
            .map { it.groupValues[1].replace("\\\$", "$").replace("\\\"", "\"") }
            .toSet()
        assertTrue("Found only ${used.size} texts", used.size > 150)
        assertEquals(emptyList<String>(), used.filterNot { it in TRANSLATIONS })
    }

    @Test
    fun `translations keep every placeholder`() = TRANSLATIONS.forEach { (english, translation) ->
        val placeholders = Regex("%\\d\\\$s").findAll(english).map { it.value }.toSet()
        listOf(translation.ru, translation.es).forEach { text ->
            assertEquals(text, placeholders, Regex("%\\d\\\$s").findAll(text).map { it.value }.toSet())
        }
    }

    @Test
    fun `texts and dates follow the app language`() {
        assertEquals("5 мин назад", translate("%1\$sm ago", "ru", 5))
        assertEquals("5m ago", translate("%1\$sm ago", "en", 5))
        assertEquals("Not in the list", translate("Not in the list", "es"))
        assertEquals("d MMM", localDatePattern("MMM d", "ru"))
        assertEquals("MMM d", localDatePattern("MMM d", "en"))
    }

    @Test
    fun `every challenge the server offers has a translated title`() {
        // Titles as seeded in the website's api/models/Challenge.js
        listOf(
            "Box Breathing — 7 Days", "Morning Ritual — 7 Days", "Sleep Reset — 7 Days",
            "Box Breathing — 21 Days", "Anxiety Buster — 21 Days", "Energy Boost — 21 Days",
        ).forEach { assertTrue(it, it in TRANSLATIONS) }
        assertEquals("Заряд энергии — 21 день", translate("Energy Boost — 21 Days", "ru"))
        assertEquals("A New Challenge", translate("A New Challenge", "ru"))
    }

    @Test
    fun `voice cues follow the app language`() {
        assertEquals("Вдох", phaseCue(BreathPhase.INHALE, "ru"))
        assertEquals("Mantén", phaseCue(BreathPhase.HOLD2, "es"))
        assertEquals("Breathe out", phaseCue(BreathPhase.EXHALE, "en"))
        assertNull(phaseCue(BreathPhase.DONE, "ru"))
    }
}
