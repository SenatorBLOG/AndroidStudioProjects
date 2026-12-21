package com.breatheonline.breathe

import com.breatheonline.breathe.ui.screens.GUIDE_SECTIONS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidesTest {

    private val guides = GUIDE_SECTIONS.flatMap { it.guides }

    @Test
    fun `list has every guide once`() {
        assertEquals(33, guides.size)
        assertEquals(guides.size, guides.map { it.path }.toSet().size)
    }

    @Test
    fun `paths are absolute and texts are filled in`() = guides.forEach {
        assertTrue(it.path, it.path.matches(Regex("/(breathing|science|sleep)/[a-z0-9-]+")))
        assertTrue(it.path, it.title.isNotBlank() && it.summary.isNotBlank() && it.emoji.isNotBlank())
    }
}
