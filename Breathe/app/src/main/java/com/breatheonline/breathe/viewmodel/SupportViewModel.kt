package com.breatheonline.breathe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.SupportRequest
import com.breatheonline.breathe.utils.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SupportStatus { IDLE, SENDING, SENT, FAILED }

data class SupportState(
    val name:   String        = "",
    val email:  String        = "",
    val status: SupportStatus = SupportStatus.IDLE,
)

@HiltViewModel
class SupportViewModel @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _state = MutableStateFlow(SupportState())
    val state: StateFlow<SupportState> = _state.asStateFlow()

    /** Fills in the contact details of a signed-in user. */
    fun prefill() {
        _state.update { it.copy(status = SupportStatus.IDLE) }
        if (!tokenManager.isLoggedIn() || _state.value.email.isNotBlank()) return
        viewModelScope.launch {
            runCatching { apiService.getProfile().body() }.getOrNull()?.let { user ->
                _state.update {
                    if (it.email.isNotBlank()) it
                    else it.copy(name = user.nickname ?: user.name.orEmpty(), email = user.email)
                }
            }
        }
    }

    fun setEmail(email: String) = _state.update { it.copy(email = email) }

    fun send(message: String) {
        val s = _state.value
        if (s.status == SupportStatus.SENDING) return
        _state.update { it.copy(status = SupportStatus.SENDING) }
        viewModelScope.launch {
            val sent = runCatching {
                apiService.contactSupport(
                    SupportRequest(
                        name    = s.name.ifBlank { s.email.substringBefore("@") },
                        email   = s.email.trim(),
                        message = message.trim(),
                    )
                ).isSuccessful
            }.getOrDefault(false)
            _state.update { it.copy(status = if (sent) SupportStatus.SENT else SupportStatus.FAILED) }
        }
    }

    companion object {
        /** The server rejects anything shorter or longer. */
        const val MIN_MESSAGE = 10
        const val MAX_MESSAGE = 5000

        fun canSend(email: String, message: String): Boolean =
            '@' in email.trim().drop(1) && message.trim().length in MIN_MESSAGE..MAX_MESSAGE
    }
}
