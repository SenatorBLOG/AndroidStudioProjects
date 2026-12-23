package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.JournalSession
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.NlpData
import com.breatheonline.breathe.data.models.NlpInsights
import com.breatheonline.breathe.data.repository.utcOffsetMinutesAt
import com.breatheonline.breathe.utils.FEELING_KEYS
import com.breatheonline.breathe.utils.feelingLabel
import com.breatheonline.breathe.utils.readableNotes
import com.breatheonline.breathe.utils.translate
import com.breatheonline.breathe.viewmodel.withUnanalyzedNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the app does itself where the live server falls short (no AI analysis, English fallbacks). */
class LiveServerGapsTest {

    private fun local(id: Int, notes: String, remoteId: String? = null, date: Long = 1_766_000_000_000L) =
        MeditationSession(id = id, duration = 600, date = date, remoteId = remoteId, notes = notes, moodBefore = 4, moodAfter = 7)

    @Test
    fun `sessions tell the server the phone's offset, summer time included`() {
        val la = java.time.ZoneId.of("America/Los_Angeles")
        assertEquals(-480, utcOffsetMinutesAt(java.time.Instant.parse("2026-12-23T00:58:00Z").toEpochMilli(), la))
        assertEquals(-420, utcOffsetMinutesAt(java.time.Instant.parse("2026-07-01T12:00:00Z").toEpochMilli(), la))
        assertEquals(180, utcOffsetMinutesAt(0L, java.time.ZoneId.of("Europe/Moscow")))
    }

    @Test
    fun `notes the server's AI never analysed still show in the journal`() {
        val merged = withUnanalyzedNotes(
            NlpInsights(totalAnalyzed = 0, avgScore = null, sessions = emptyList()),
            listOf(local(1, "Felt calmer", remoteId = "r1"), local(2, ""), local(3, "Offline note", date = 1_766_100_000_000L)),
        )!!
        assertEquals(listOf("local-3", "r1"), merged.sessions.map { it.id })
        assertEquals(10.0, merged.sessions.last().sessionLength, 0.0)
        assertNull(merged.sessions.last().nlp)
    }

    @Test
    fun `analysed notes are not listed twice and keep their analysis`() {
        val analysed = JournalSession("r1", "2026-12-20T10:00:00Z", 10.0, notes = "Felt calmer", nlp = NlpData(sentiment = "positive"))
        val merged = withUnanalyzedNotes(
            NlpInsights(totalAnalyzed = 1, avgScore = 0.5, sessions = listOf(analysed)),
            listOf(local(1, "Felt calmer", remoteId = "r1")),
        )!!
        assertEquals(listOf(analysed), merged.sessions)
    }

    @Test
    fun `a journal with no notes anywhere stays empty`() {
        assertNull(withUnanalyzedNotes(null, listOf(local(1, ""))))
    }

    @Test
    fun `feelings show in the app language without gendered words`() {
        assertEquals("Спокойствие", feelingLabel("calm", "ru"))
        assertEquals("Concentración", feelingLabel("focused", "es"))
        assertEquals("Drowsy", feelingLabel("drowsy", "en"))
        assertEquals(8, FEELING_KEYS.size)
        assertEquals("Felt calmer\nСамочувствие: Спокойствие, Собранность", readableNotes("Felt calmer | Feelings: calm, focused", "ru"))
        assertEquals("Felt calmer\nFeelings: Calm", readableNotes("Felt calmer | Feelings: calm", "en"))
        assertEquals("Just text", readableNotes("Just text", "ru"))
    }

    @Test
    fun `the server's fallback challenge reasons are translated`() {
        for (reason in listOf("A great starting point for any breathing goal.", "A great starting point for any goal.")) {
            assertNotEquals(reason, translate(reason, "ru"))
            assertNotEquals(reason, translate(reason, "es"))
        }
    }
}
