package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.utils.userMessage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.models.AuthResponse
import com.breatheonline.breathe.data.repository.AuthRepository
import com.breatheonline.breathe.data.repository.ResetError
import com.breatheonline.breathe.utils.appLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── UI state ──────────────────────────────────────────────────────────────────

sealed interface AuthUiState {
    data object Idle    : AuthUiState
    data object Loading : AuthUiState
    data class  Success(val response: AuthResponse) : AuthUiState
    data class  Error(val message: String)          : AuthUiState
}

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    private val _loginState    = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val loginState: StateFlow<AuthUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val registerState: StateFlow<AuthUiState> = _registerState.asStateFlow()

    // ── Actions ───────────────────────────────────────────────────────────────

    fun login(email: String, password: String) {
        if (_loginState.value is AuthUiState.Loading) return
        _loginState.value = AuthUiState.Loading
        viewModelScope.launch {
            repository.login(email, password)
                .onSuccess { _loginState.value = AuthUiState.Success(it) }
                .onFailure { _loginState.value = AuthUiState.Error(authMessage(it, "Login failed")) }
        }
    }

    fun register(name: String, email: String, password: String) {
        if (_registerState.value is AuthUiState.Loading) return
        _registerState.value = AuthUiState.Loading
        viewModelScope.launch {
            repository.register(name, email, password)
                .onSuccess { _registerState.value = AuthUiState.Success(it) }
                .onFailure { _registerState.value = AuthUiState.Error(authMessage(it, "Registration failed")) }
        }
    }

    fun loginWithGoogle(idToken: String) {
        if (_loginState.value is AuthUiState.Loading) return
        _loginState.value = AuthUiState.Loading
        viewModelScope.launch {
            repository.loginWithGoogle(idToken)
                .onSuccess { _loginState.value = AuthUiState.Success(it) }
                .onFailure { _loginState.value = AuthUiState.Error(authMessage(it, "Google sign-in failed. Please try again.")) }
        }
    }

    // ── Password reset: email → code → new password ──────────────────────────

    enum class ResetStep { EMAIL, CODE, PASSWORD }

    data class ResetUi(
        val step: ResetStep = ResetStep.EMAIL,
        val email: String = "",
        val code: String = "",
        val busy: Boolean = false,
        val error: String? = null,
        /** When "send again" becomes available (epoch ms). */
        val resendAt: Long = 0L,
    )

    private val _reset = MutableStateFlow(ResetUi())
    val reset: StateFlow<ResetUi> = _reset.asStateFlow()

    private fun Throwable.resetMessage(): String =
        (this as? ResetError)?.let { e -> e.attemptsLeft?.let { tr(e.message.orEmpty(), it) } ?: tr(e.message.orEmpty()) }
            ?: tr("No connection. Check the internet and try again.")

    fun sendResetCode(email: String) {
        if (_reset.value.busy) return
        _reset.value = _reset.value.copy(busy = true, error = null)
        viewModelScope.launch {
            repository.requestPasswordReset(email, appLanguage())
                .onSuccess {
                    _reset.value = ResetUi(step = ResetStep.CODE, email = email.trim(), resendAt = System.currentTimeMillis() + RESEND_AFTER_MS)
                }
                .onFailure { _reset.value = _reset.value.copy(busy = false, error = it.resetMessage()) }
        }
    }

    fun checkResetCode(code: String) {
        val state = _reset.value
        if (state.busy) return
        _reset.value = state.copy(busy = true, error = null)
        viewModelScope.launch {
            repository.checkResetCode(state.email, code)
                .onSuccess { _reset.value = state.copy(step = ResetStep.PASSWORD, code = code.trim(), busy = false, error = null) }
                .onFailure { _reset.value = state.copy(busy = false, error = it.resetMessage()) }
        }
    }

    fun setNewPassword(password: String) {
        val state = _reset.value
        if (state.busy) return
        _reset.value = state.copy(busy = true, error = null)
        viewModelScope.launch {
            repository.resetPassword(state.email, state.code, password)
                .onSuccess {
                    _reset.value = ResetUi()
                    _loginState.value = AuthUiState.Success(it)   // signed straight in
                }
                .onFailure { e ->
                    // A code that died meanwhile sends the user back to ask for a new one
                    val dead = (e as? ResetError)?.message?.let { "expired" in it || "Too many wrong" in it } == true
                    _reset.value = state.copy(step = if (dead) ResetStep.CODE else state.step, busy = false, error = e.resetMessage())
                }
        }
    }

    fun changeResetEmail() { _reset.value = ResetUi(email = _reset.value.email) }

    fun closeReset() { _reset.value = ResetUi() }

    /** No internet → "No connection"; otherwise the repository's English message, translated. */
    private fun authMessage(e: Throwable, fallback: String): String =
        if (e is java.io.IOException) userMessage(e, tr(fallback)) else tr(e.message ?: fallback)

    fun setLoginError(message: String) { _loginState.value = AuthUiState.Error(message) }

    fun resetLoginState()    { _loginState.value    = AuthUiState.Idle }
    fun resetRegisterState() { _registerState.value = AuthUiState.Idle }
}

private const val RESEND_AFTER_MS = 60_000L
