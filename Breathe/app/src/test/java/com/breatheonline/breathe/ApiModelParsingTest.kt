package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.CoachLimitError
import com.breatheonline.breathe.data.models.JamendoTrack
import com.breatheonline.breathe.data.models.RemoteSession
import com.breatheonline.breathe.data.models.User
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Parses real JSON through Gson, because Gson bypasses Kotlin null-safety. */
class ApiModelParsingTest {

    private val gson = Gson()

    private fun session(json: String) = gson.fromJson(json, RemoteSession::class.java)
    private fun track(json: String) = gson.fromJson(json, JamendoTrack::class.java).toMusicTrack()

    @Test
    fun `session prefers completedAt over the legacy sessionDate`() =
        assertEquals("new", session("""{"_id":"1","completedAt":"new","sessionDate":"old"}""").effectiveDate)

    @Test
    fun `legacy session falls back to sessionDate`() =
        assertEquals("old", session("""{"_id":"1","sessionDate":"old"}""").effectiveDate)

    @Test
    fun `session without any date yields an empty string`() =
        assertEquals("", session("""{"_id":"1"}""").effectiveDate)

    @Test
    fun `user with only required fields parses`() {
        val user = gson.fromJson("""{"_id":"u1","email":"a@example.com"}""", User::class.java)
        assertEquals("u1", user.id)
        assertNull(user.nickname)
        assertNull(user.bodyProfile)
    }

    @Test
    fun `coach limit error uses defaults for missing fields`() =
        assertEquals(CoachLimitError(hoursUntilReset = 6, isAnonymous = false), gson.fromJson("{}", CoachLimitError::class.java))

    @Test
    fun `track without artwork or tags gets safe defaults`() {
        val track = track("""{"id":"1","name":"Calm","artist_name":"A","duration":60,"audio":"u"}""")
        assertEquals("", track.imageUrl)
        assertEquals("meditation", track.genre)
        assertEquals(listOf("meditation"), track.tags)
    }

    @Test
    fun `track keeps three tags and prefers album artwork`() {
        val track = track(
            """{"id":"1","name":"Calm","artist_name":"A","duration":60,"audio":"u","album_image":"album","image":"img",
               "musicinfo":{"tags":{"genres":["ambient","chill"],"instruments":["piano"],"vartags":["soft"]}}}""",
        )
        assertEquals("album", track.imageUrl)
        assertEquals("ambient", track.genre)
        assertEquals(listOf("ambient", "chill", "piano"), track.tags)
    }
}
