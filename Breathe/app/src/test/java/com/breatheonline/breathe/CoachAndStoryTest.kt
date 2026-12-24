package com.breatheonline.breathe

import com.breatheonline.breathe.data.repository.PremiumRepository

import com.breatheonline.breathe.audio.StoryNarrator
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.CoachMessageResponse
import com.breatheonline.breathe.data.models.LeaderboardEntryDto
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.utils.supportedLanguage
import com.breatheonline.breathe.viewmodel.AiCoachViewModel
import com.breatheonline.breathe.viewmodel.BREATH_PRESETS
import com.breatheonline.breathe.viewmodel.ChatRole
import com.breatheonline.breathe.viewmodel.LeaderboardTab
import com.breatheonline.breathe.viewmodel.LeaderboardViewModel
import com.breatheonline.breathe.viewmodel.OnboardingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class CoachAndStoryTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `crisis message shows help and never reaches the AI`() {
        val api = fake<ApiService> { method, _ -> error("Unexpected API call: $method") }
        val vm = AiCoachViewModel(api, PremiumRepository(api, TokenManager(FakeContext())))
        val before = vm.state.value.messages
        vm.send("I want to die")
        assertTrue(vm.state.value.showCrisisHelp)
        assertEquals(before, vm.state.value.messages)
        vm.dismissCrisisHelp()
        assertEquals(false, vm.state.value.showCrisisHelp)
    }

    @Test
    fun `a coach reply is typed out once, not again when the sheet reopens`() {
        val api = fake<ApiService> { _, _ ->
            Response.success(CoachMessageResponse("Try box breathing.", null, 9, true))
        }
        val vm = AiCoachViewModel(api, PremiumRepository(api, TokenManager(FakeContext())))
        fun reply(n: Int) = vm.state.value.messages.filter { it.role == ChatRole.COACH }[n]

        vm.send("I feel tense")
        assertTrue(reply(1).animate)

        // Typewriter finished (or bubble left the screen): stays revealed from then on
        vm.markRevealed(reply(1).id)
        assertFalse(reply(1).animate)

        // A reply still being typed is shown whole once the user sends the next message
        vm.send("thanks")
        assertTrue(reply(2).animate)
        vm.send("one more")
        assertFalse(reply(2).animate)
    }

    @Test
    fun `leaderboard asks for the selected tab and reports a failure`() {
        val asked = mutableListOf<Any?>()
        var online = true
        val api = fake<ApiService> { _, args ->
            asked += args[0]
            if (!online) throw RuntimeException(IOException("offline"))
            Response.success(listOf(LeaderboardEntryDto(rank = 1, displayName = "Ann", streak = 3)))
        }
        val vm = LeaderboardViewModel(api, TokenManager(FakeContext()))
        assertEquals("Ann", vm.state.value.entries?.single()?.displayName)
        online = false
        vm.select(LeaderboardTab.STREAK)
        assertEquals(listOf<Any?>("time", "streak"), asked)
        assertTrue(vm.state.value.failed)
    }

    @Test
    fun `every goal starts an exercise the app has`() {
        val known = BREATH_PRESETS.map { it.key }
        listOf("sleep", "stress", "focus", "energy", null).forEach {
            assertTrue("$it", OnboardingViewModel.exerciseFor(it) in known)
        }
    }

    @Test
    fun `unsupported phone language falls back to english`() {
        assertEquals("ru", supportedLanguage(Locale.forLanguageTag("ru-RU")))
        assertEquals("en", supportedLanguage(Locale.FRENCH))
    }

    @Test
    fun `long story is split at sentences and nothing is lost`() {
        val story = "The sea is calm. You breathe slowly. The stars are bright."
        val parts = StoryNarrator.splitForSpeech(story, 40)
        assertEquals(listOf("The sea is calm. You breathe slowly.", "The stars are bright."), parts)
        assertEquals(listOf(story), StoryNarrator.splitForSpeech(story, 4000))
        assertEquals("abcdefghij", StoryNarrator.splitForSpeech("abcdefghij", 4).joinToString(""))
        assertEquals(emptyList<String>(), StoryNarrator.splitForSpeech("  ", 10))
    }
}
