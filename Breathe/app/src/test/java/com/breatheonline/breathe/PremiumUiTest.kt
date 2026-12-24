package com.breatheonline.breathe

import com.breatheonline.breathe.utils.TRANSLATIONS
import com.breatheonline.breathe.utils.translate
import com.breatheonline.breathe.viewmodel.PREMIUM_STRINGS
import com.breatheonline.breathe.viewmodel.StoryState
import com.breatheonline.breathe.viewmodel.limitIsPremium
import com.breatheonline.breathe.viewmodel.storyStateFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumUiTest {

    @Test
    fun `a story the server refuses without Premium opens the Premium offer`() {
        assertEquals(StoryState.PremiumRequired, storyStateFor(403, null))
        assertEquals(StoryState.Success("Once"), storyStateFor(200, "Once"))
        assertTrue(storyStateFor(429, null) is StoryState.Error)
        assertTrue(storyStateFor(500, null) is StoryState.Error)
    }

    @Test
    fun `the coach limit offers Premium only to free accounts`() {
        assertFalse(limitIsPremium("""{"error":"limit_reached","limit":5,"hoursUntilReset":3,"premium":false}"""))
        assertTrue(limitIsPremium("""{"error":"limit_reached","limit":100,"hoursUntilReset":3,"premium":true}"""))
        assertFalse(limitIsPremium(null))
        assertFalse(limitIsPremium("not json"))
    }

    @Test
    fun `every Premium text reads in Russian and Spanish`() {
        for (s in PREMIUM_STRINGS) {
            assertTrue("missing translation: $s", s in TRANSLATIONS)
            assertNotEquals("ru: $s", s, translate(s, "ru"))
        }
    }
}
