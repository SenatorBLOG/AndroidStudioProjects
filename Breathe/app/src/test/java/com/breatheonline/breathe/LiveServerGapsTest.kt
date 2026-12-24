package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.JournalSession
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.NlpData
import com.breatheonline.breathe.data.models.NlpInsights
import com.breatheonline.breathe.data.models.UserChallengeDto
import com.breatheonline.breathe.data.repository.resetFailure
import com.breatheonline.breathe.data.repository.utcOffsetMinutesAt
import com.breatheonline.breathe.ui.screens.profile.splitChallenges
import com.breatheonline.breathe.utils.FEELING_KEYS
import com.breatheonline.breathe.utils.THEME_KEYS
import com.breatheonline.breathe.utils.themeLabel
import com.breatheonline.breathe.utils.feelingLabel
import com.breatheonline.breathe.utils.readableNotes
import com.breatheonline.breathe.utils.translate
import com.breatheonline.breathe.viewmodel.withUnanalyzedNotes
import com.breatheonline.breathe.viewmodel.toggledLike
import com.breatheonline.breathe.data.models.GlobePinDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the app does itself where the live server falls short (no AI analysis, English fallbacks). */
class LiveServerGapsTest {

    private fun local(id: Int, notes: String, remoteId: String? = null, date: Long = 1_766_000_000_000L) =
        MeditationSession(id = id, duration = 600, date = date, remoteId = remoteId, notes = notes, moodBefore = 4, moodAfter = 7)

    @Test
    fun `a place is liked once and a second tap takes the like back`() {
        val pin = GlobePinDto(id = "p", lat = 0.0, lng = 0.0, likeCount = 3)
        val liked = toggledLike(pin)
        assertEquals(4, liked.likeCount)
        assertEquals(true, liked.likedByMe)
        val unliked = toggledLike(liked)
        assertEquals(3, unliked.likeCount)
        assertEquals(false, unliked.likedByMe)
        assertEquals(0, toggledLike(pin.copy(likeCount = 0, likedByMe = true)).likeCount)
        assertNotEquals("Could not like the place. Try again.", translate("Could not like the place. Try again.", "ru"))
    }

    @Test
    fun `every theme the server's note analysis can return reads in Russian and Spanish`() {
        // Same 15 words as the prompt in api/routes/nlp.js
        val server = "anxiety, stress, calm, gratitude, focus, fatigue, sadness, joy, overwhelm, peace, frustration, hope, tension, relief, clarity"
            .split(", ").toSet()
        assertEquals(server, THEME_KEYS)
        server.forEach { key ->
            assertNotEquals(key, themeLabel(key, "ru").lowercase())
            assertNotEquals(key, themeLabel(key, "es").lowercase())
        }
        assertEquals("Облегчение", themeLabel("relief", "ru"))
        assertEquals("Relief", themeLabel("relief", "en"))
        assertEquals("Wonder", themeLabel("wonder", "ru"))   // unknown word stays readable
    }

    @Test
    fun `a finished challenge leaves the active list, a given-up one disappears`() {
        fun uc(id: String, completedAt: String? = null, abandoned: Boolean = false) =
            UserChallengeDto(id = id, challenge = null, startedAt = "2026-12-01T00:00:00Z", completedAt = completedAt, abandoned = abandoned)
        val (active, done) = splitChallenges(listOf(uc("a"), uc("b", completedAt = "2026-12-08T00:00:00Z"), uc("c", abandoned = true)))
        assertEquals(listOf("a"), active.map { it.id })
        assertEquals(listOf("b"), done.map { it.id })
    }

    @Test
    fun `password reset errors read as plain words in every language`() {
        val wrong = resetFailure(400, """{"error":"invalid_code","attemptsLeft":3}""")
        assertEquals(3, wrong.attemptsLeft)
        assertEquals("Неверный код. Осталось попыток: 3", translate(wrong.message!!, "ru", wrong.attemptsLeft!!))
        assertEquals("Срок действия кода истёк. Запросите новый.", translate(resetFailure(400, """{"error":"expired_code"}""").message!!, "ru"))
        assertEquals("Demasiados códigos incorrectos. Pide uno nuevo.", translate(resetFailure(400, """{"error":"too_many_attempts"}""").message!!, "es"))
        // No mail provider on the server: a plain "try again later", never "write to support"
        val noMail = resetFailure(503, """{"error":"email_unavailable"}""").message!!
        assertEquals("Не удалось отправить письмо. Попробуйте ещё раз через несколько минут.", translate(noMail, "ru"))
        assertEquals("Слишком много попыток. Подождите несколько минут.", translate(resetFailure(429, null).message!!, "ru"))
    }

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

    @Test
    fun `change password errors are translated`() {
        val fail = com.breatheonline.breathe.data.repository.AccountRepository.Companion::changePasswordFailure
        assertEquals("Текущий пароль неверный.", translate(fail(400, """{"error":"wrong_password"}"""), "ru"))
        assertEquals("La contraseña necesita al menos 8 caracteres.", translate(fail(400, """{"error":"weak_password"}"""), "es"))
        assertEquals("Вы входите через Google, у этого аккаунта нет пароля.", translate(fail(400, """{"error":"google_account"}"""), "ru"))
        assertEquals("Слишком много попыток. Подождите несколько минут.", translate(fail(429, null), "ru"))
        for (key in listOf("Change password", "Current password", "Password changed.", "Save")) {
            assertNotEquals(key, translate(key, "ru"))
            assertNotEquals(key, translate(key, "es"))
        }
    }

    @Test
    fun `sign-in and sign-up errors are translated`() {
        val keys = listOf(
            "Google sign-in failed. Please try again.", "Sign-in failed. Please try again.",
            "This email may already have an account. Try signing in instead.", "Too many attempts. Please wait a moment.",
            "Password must be at least 8 characters", "Server error. Please try again later.",
            "Changes saved.", "Could not save. Try again later.", "That did not work. Try again later.",
        )
        for (key in keys) {
            assertNotEquals(key, translate(key, "ru"))
            assertNotEquals(key, translate(key, "es"))
        }
    }
}
