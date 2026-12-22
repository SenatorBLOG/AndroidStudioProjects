package com.breatheonline.breathe

import androidx.compose.ui.text.font.FontWeight
import com.breatheonline.breathe.utils.plainText
import com.breatheonline.breathe.utils.simpleMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleMarkdownTest {
    @Test
    fun `bold and lists lose their symbols`() {
        val text = simpleMarkdown("Try **Box Breathing 4-4-4-4**.\n\n**Instructions:**\n- Inhale for 4\n* Hold for 4\n## Why")
        assertEquals("Try Box Breathing 4-4-4-4.\n\nInstructions:\n• Inhale for 4\n• Hold for 4\nWhy", text.text)
        val bold = text.spanStyles.filter { it.item.fontWeight == FontWeight.SemiBold }.map { text.text.substring(it.start, it.end) }
        assertTrue(bold.toString(), bold.containsAll(listOf("Box Breathing 4-4-4-4", "Instructions:", "Why")))
    }

    @Test
    fun `story sounds in italics are shown without stars`() {
        assertEquals(
            "Волна шуршит: шш-ш-ш. Вдох — волна накатывает.",
            simpleMarkdown("Волна шуршит: *шш-ш-ш*. *Вдох* — волна накатывает.").text,
        )
    }

    @Test
    fun `plain text keeps sums and single stars in words`() {
        assertEquals("4 * 4 = 16, Мягкий песок", plainText("4 * 4 = 16, Мягкий песок"))
        assertEquals("Inhale slowly\nhold", plainText("- Inhale *slowly*\n- hold"))
    }
}
