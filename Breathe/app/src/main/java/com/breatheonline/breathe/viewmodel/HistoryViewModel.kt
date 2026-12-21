package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.userMessage
import com.breatheonline.breathe.utils.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryState(
    val sessions:     List<MeditationSession> = emptyList(),
    val status:       SessionsStatus          = SessionsStatus.Loading,
    val deleteFailed: Boolean                 = false,
)

/** Shows Room, which [SessionRepository.sync] keeps identical to the server. */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.getAll()
                .catch { err -> _state.update { it.copy(status = SessionsStatus.Error(userMessage(err, tr("Could not read your sessions.")))) } }
                .collect { sessions ->
                    _state.update {
                        it.copy(
                            sessions = sessions,
                            status   = if (sessions.isEmpty()) SessionsStatus.Empty else SessionsStatus.Success,
                        )
                    }
                }
        }
        fetch()
    }

    fun fetch() {
        // Offline is fine here: the local history is already on screen
        viewModelScope.launch { runCatching { sessionRepository.sync() } }
    }

    fun delete(session: MeditationSession) {
        viewModelScope.launch {
            runCatching { sessionRepository.delete(session) }
                .onFailure { _state.update { it.copy(deleteFailed = true) } }
        }
    }

    fun consumeDeleteFailed() = _state.update { it.copy(deleteFailed = false) }
}
