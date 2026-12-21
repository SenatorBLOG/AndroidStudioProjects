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
    private val saveHandler: SessionSaveHandler,
) : ViewModel() {

    /** Saves a session done without the app; it syncs like any other. */
    fun addManual(entry: com.breatheonline.breathe.ui.components.ManualSession) {
        viewModelScope.launch {
            val (completedAt, cycles) = manualSessionTiming(entry, java.time.ZoneId.systemDefault())
            saveHandler.save(
                exerciseType   = entry.technique,
                elapsedSeconds = entry.minutes * 60,
                cycles         = cycles,
                completedAt    = completedAt,
                feedback       = SessionFeedback(moodBefore = entry.moodBefore, moodAfter = entry.moodAfter, notes = entry.notes,
                    timeOfDay = timeOfDayFor(entry.time)),
            )
        }
    }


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

/** When the session ended and about how many breathing cycles it had. */
internal fun manualSessionTiming(
    entry: com.breatheonline.breathe.ui.components.ManualSession,
    zone: java.time.ZoneId,
    today: java.time.LocalDate = java.time.LocalDate.now(zone),
): Pair<java.time.Instant, Int> {
    val completedAt = today.minusDays(entry.daysAgo.toLong()).atTime(entry.time).atZone(zone).toInstant()
    val preset = BREATH_PRESETS.firstOrNull { it.key == entry.technique }
    val cycleSeconds = preset?.let { it.inhaleS + it.hold1S + it.exhaleS + it.hold2S }?.takeIf { it > 0 } ?: 12
    return completedAt to (entry.minutes * 60 / cycleSeconds)
}

/** Same words the session form stores, as the website does. */
internal fun timeOfDayFor(time: java.time.LocalTime): String = when (time.hour) {
    in 5..11  -> "Morning"
    in 12..16 -> "Afternoon"
    in 17..20 -> "Evening"
    else      -> "Night"
}
