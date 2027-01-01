package com.breatheonline.breathe

import com.breatheonline.breathe.ui.screens.Route
import com.breatheonline.breathe.widget.OpenTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The widget and launcher shortcuts open only these screens; anything else in an intent is ignored. */
class OpenTargetTest {

    @Test
    fun `breathe opens the breathing tab`() = assertEquals(Route.MEDITATION, OpenTarget.routeFor("breathe"))

    @Test
    fun `box opens box breathing`() = assertEquals("breathe/box", OpenTarget.routeFor("box"))

    @Test
    fun `sleep opens the sleep tab of stats`() = assertEquals("history?initialTab=sleep", OpenTarget.routeFor("sleep"))

    @Test
    fun `unknown or missing keys open nothing`() {
        assertNull(OpenTarget.routeFor(null))
        assertNull(OpenTarget.routeFor(""))
        assertNull(OpenTarget.routeFor("profile"))
        assertNull(OpenTarget.routeFor("article?url=https://evil.example"))
    }
}
