package com.breatheonline.breathe.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.R
import com.breatheonline.breathe.audio.StoryNarrator
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.SleepStoryRequest
import com.breatheonline.breathe.utils.appLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface StoryState {
    data object Idle    : StoryState
    data object Loading : StoryState
    data class  Success(val text: String) : StoryState
    data class  Error(@StringRes val messageRes: Int) : StoryState
    /** Sleep stories are a Premium feature. */
    data object PremiumRequired : StoryState
}

/** [prompt] goes to the AI and stays in English; the story itself is written in the app language. */
internal fun storyStateFor(code: Int, story: String?): StoryState = when {
    code in 200..299 && !story.isNullOrBlank() -> StoryState.Success(story)
    code == 403 -> StoryState.PremiumRequired
    // Stories share the AI coach's daily limit
    code == 429 -> StoryState.Error(R.string.story_error_limit)
    code >= 500 -> StoryState.Error(R.string.story_error_unavailable)
    else        -> StoryState.Error(R.string.story_error)
}

enum class StoryTheme(@StringRes val labelRes: Int, val emoji: String, val prompt: String) {
    FOREST(R.string.story_theme_forest, "🌲", "a quiet forest at dusk with fireflies"),
    OCEAN(R.string.story_theme_ocean, "🌊", "a calm ocean shore at night with gentle waves"),
    CABIN(R.string.story_theme_cabin, "🏔️", "a cozy mountain cabin with a crackling fireplace"),
    CLOUDS(R.string.story_theme_clouds, "☁️", "floating gently through soft pink clouds"),
    GARDEN(R.string.story_theme_garden, "⛩️", "a serene Japanese garden with a koi pond"),
    DESERT(R.string.story_theme_desert, "🌌", "a warm desert under a breathtaking starlit sky"),
}

enum class StoryLength(@StringRes val labelRes: Int, val key: String) {
    SHORT(R.string.story_length_short, "short"),
    MEDIUM(R.string.story_length_medium, "medium"),
    LONG(R.string.story_length_long, "long"),
}

data class StoryOptions(
    val theme:  StoryTheme  = StoryTheme.FOREST,
    val length: StoryLength = StoryLength.MEDIUM,
    val speed:  Float       = 0.85f,
)

val STORY_SPEEDS = listOf(0.7f, 0.85f, 1.0f)

@HiltViewModel
class SleepStoryViewModel @Inject constructor(
    private val apiService: ApiService,
    @ApplicationContext context: Context,
) : ViewModel() {

    private val _storyState = MutableStateFlow<StoryState>(StoryState.Idle)
    val storyState: StateFlow<StoryState> = _storyState.asStateFlow()

    private val _options = MutableStateFlow(StoryOptions())
    val options: StateFlow<StoryOptions> = _options.asStateFlow()

    private val narrator = StoryNarrator(context)
    val speaking: StateFlow<Boolean> = narrator.speaking

    // Narrate in the language the story was written in, even if the app language changes later
    private var storyLanguage = "en"

    fun setTheme(theme: StoryTheme)    = _options.update { it.copy(theme = theme) }
    fun setLength(length: StoryLength) = _options.update { it.copy(length = length) }

    fun setSpeed(speed: Float) {
        _options.update { it.copy(speed = speed) }
        if (speaking.value) narrate()
    }

    fun generateStory() {
        if (_storyState.value is StoryState.Loading) return
        narrator.stop()
        _storyState.value = StoryState.Loading
        val language = appLanguage()
        val options  = _options.value
        viewModelScope.launch {
            _storyState.value = runCatching {
                apiService.generateSleepStory(
                    SleepStoryRequest(theme = options.theme.prompt, duration = options.length.key, language = language)
                )
            }.fold(
                onSuccess = { resp ->
                    storyStateFor(resp.code(), resp.body()?.story).also {
                        if (it is StoryState.Success) storyLanguage = language
                    }
                },
                onFailure = { StoryState.Error(R.string.story_error) },
            )
        }
    }

    fun toggleNarration() = if (speaking.value) narrator.stop() else narrate()

    private fun narrate() {
        val story = (_storyState.value as? StoryState.Success)?.text ?: return
        narrator.speak(com.breatheonline.breathe.utils.plainText(story), storyLanguage, _options.value.speed)
    }

    fun reset() {
        narrator.stop()
        _storyState.value = StoryState.Idle
    }

    override fun onCleared() {
        narrator.release()
        super.onCleared()
    }
}
