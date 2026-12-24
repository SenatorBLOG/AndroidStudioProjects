package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.tr
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.CoachHistoryItem
import com.breatheonline.breathe.data.models.CoachMessageRequest
import com.breatheonline.breathe.data.models.CoachTechnique
import com.breatheonline.breathe.utils.CrisisDetection
import com.breatheonline.breathe.utils.appLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── Chat message ──────────────────────────────────────────────────────────────

enum class ChatRole { USER, COACH }

data class ChatMessage(
    val id:        String,
    val role:      ChatRole,
    val text:      String,
    val technique: CoachTechnique? = null,
    // True until the typewriter has shown it once; kept here so reopening the sheet doesn't replay it
    val animate:   Boolean         = false,
)

// ── UI state ──────────────────────────────────────────────────────────────────

data class AiCoachUiState(
    val messages:        List<ChatMessage> = emptyList(),
    val isLoading:       Boolean           = false,
    val limitReached:    Boolean           = false,
    /** The limit hit was Premium's safety cap, so there is nothing to offer. */
    val limitIsPremium:  Boolean           = false,
    /** Premium accounts don't see a countdown of messages left. */
    val premium:         Boolean           = false,
    val hoursUntilReset: Int               = 0,
    val messagesLeft:    Int?              = null,
    val showCrisisHelp:  Boolean           = false,
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

private const val WELCOME_ID   = "welcome"
private val WELCOME_TEXT get() =
    tr("Hi! I'm your AI breathing coach. Tell me how you're feeling — stressed, anxious, tired — and I'll recommend the perfect technique for you. 🌿")

@HiltViewModel
class AiCoachViewModel @Inject constructor(
    private val apiService: ApiService,
    premiumRepository: com.breatheonline.breathe.data.repository.PremiumRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AiCoachUiState())

    init {
        // Bought Premium while the free limit was showing: let the user write again
        viewModelScope.launch { premiumRepository.premium.collect { p -> _state.update { it.withPremium(p) } } }
    }
    val state: StateFlow<AiCoachUiState> = _state.asStateFlow()

    init { addCoachMessage(WELCOME_ID, WELCOME_TEXT, animate = true) }

    // ── Public API ────────────────────────────────────────────────────────────

    fun send(text: String) {
        if (text.isBlank() || _state.value.isLoading) return

        // Never let an AI improvise an answer to someone who may be in danger
        if (CrisisDetection.isCrisis(text)) {
            _state.update { it.copy(showCrisisHelp = true) }
            return
        }

        // Snapshot history BEFORE adding the new user message
        val history = _state.value.messages
            .filterNot { it.id == WELCOME_ID }
            .map { CoachHistoryItem(if (it.role == ChatRole.COACH) "model" else "user", it.text) }

        _state.update { s ->
            s.copy(
                // A reply still being typed is shown in full once the user moves on
                messages = s.messages.map { if (it.animate) it.copy(animate = false) else it } + ChatMessage(
                    id   = System.currentTimeMillis().toString(),
                    role = ChatRole.USER,
                    text = text.trim(),
                ),
                isLoading    = true,
                limitReached = false,
            )
        }

        viewModelScope.launch {
            runCatching {
                apiService.sendCoachMessage(CoachMessageRequest(text.trim(), history, appLanguage()))
            }
            .onSuccess { resp ->
                when {
                    resp.isSuccessful -> {
                        val body = resp.body()
                        if (body == null) {
                            appendError(tr("Empty response from server. Please try again."))
                            return@onSuccess
                        }
                        _state.update { s ->
                            s.copy(
                                messages = s.messages + ChatMessage(
                                    id        = "${System.currentTimeMillis()}_c",
                                    role      = ChatRole.COACH,
                                    text      = body.reply,
                                    technique = body.technique,
                                    animate   = true,
                                ),
                                isLoading    = false,
                                messagesLeft = body.messagesLeft,
                            )
                        }
                    }
                    resp.code() == 429 -> {
                        val err   = resp.errorBody()?.string()
                        val hours = parseHours(err)
                        _state.update { it.copy(isLoading = false, limitReached = true, hoursUntilReset = hours, limitIsPremium = limitIsPremium(err)) }
                    }
                    // 5xx: the AI behind the coach is down or not set up on the server
                    resp.code() >= 500 -> appendError(tr("The AI coach is unavailable right now. Please try again later."))
                    else -> appendError(tr("Server error %1\$s. Please try again.", resp.code()))
                }
            }
            .onFailure { e ->
                Log.e("AiCoachViewModel", "sendCoachMessage failed", e)
                appendError(tr("Network error. Check your connection and try again."))
            }
        }
    }

    fun sendPrefilled(prompt: String) {
        if (prompt.isBlank()) return
        send(prompt)
    }

    fun dismissCrisisHelp() = _state.update { it.copy(showCrisisHelp = false) }

    /** The typewriter finished, or its bubble left the screen: from now on show the text at once. */
    fun markRevealed(id: String) = _state.update { s ->
        s.copy(messages = s.messages.map { if (it.id == id && it.animate) it.copy(animate = false) else it })
    }

    fun reset() {
        _state.value = AiCoachUiState()
        addCoachMessage(WELCOME_ID, WELCOME_TEXT, animate = true)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun addCoachMessage(id: String, text: String, animate: Boolean = false) {
        _state.update { s ->
            s.copy(messages = s.messages + ChatMessage(id, ChatRole.COACH, text, animate = animate))
        }
    }

    private fun appendError(msg: String) {
        _state.update { s ->
            s.copy(
                messages  = s.messages + ChatMessage("err_${System.currentTimeMillis()}", ChatRole.COACH, msg),
                isLoading = false,
            )
        }
    }

    private fun parseHours(body: String?): Int = try {
        Regex(""""hoursUntilReset"\s*:\s*(\d+)""").find(body ?: "")
            ?.groupValues?.get(1)?.toInt() ?: 6
    } catch (_: Exception) { 6 }
}

/** True when the server says the limit hit belongs to a Premium account (its daily safety cap). */
internal fun limitIsPremium(body: String?): Boolean =
    Regex(""""premium"\s*:\s*true""").containsMatchIn(body ?: "")

/** Premium lifts the free daily limit at once; Premium's own safety cap stays until it resets. */
internal fun AiCoachUiState.withPremium(premium: Boolean): AiCoachUiState =
    copy(premium = premium, limitReached = limitReached && !(premium && !limitIsPremium))
