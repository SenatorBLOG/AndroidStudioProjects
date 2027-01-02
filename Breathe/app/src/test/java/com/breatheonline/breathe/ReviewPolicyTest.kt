package com.breatheonline.breathe

import com.breatheonline.breathe.review.ReviewPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPolicyTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Test
    fun `asks after the third finished session when never asked`() {
        assertTrue(ReviewPolicy.shouldAsk(sessionCount = 3, moodBefore = null, moodAfter = null, lastAskedAt = null, now = now))
    }

    @Test
    fun `does not ask before the third session`() {
        assertFalse(ReviewPolicy.shouldAsk(sessionCount = 2, moodBefore = null, moodAfter = null, lastAskedAt = null, now = now))
    }

    @Test
    fun `does not ask when the session left the user feeling worse`() {
        assertFalse(ReviewPolicy.shouldAsk(sessionCount = 5, moodBefore = 4, moodAfter = 2, lastAskedAt = null, now = now))
    }

    @Test
    fun `asks when mood stayed the same or improved`() {
        assertTrue(ReviewPolicy.shouldAsk(sessionCount = 5, moodBefore = 3, moodAfter = 3, lastAskedAt = null, now = now))
        assertTrue(ReviewPolicy.shouldAsk(sessionCount = 5, moodBefore = 2, moodAfter = 4, lastAskedAt = null, now = now))
    }

    @Test
    fun `waits 90 days after the last ask`() {
        assertFalse(ReviewPolicy.shouldAsk(sessionCount = 10, moodBefore = null, moodAfter = null, lastAskedAt = now - 89 * day, now = now))
        assertTrue(ReviewPolicy.shouldAsk(sessionCount = 10, moodBefore = null, moodAfter = null, lastAskedAt = now - 90 * day, now = now))
    }
}
