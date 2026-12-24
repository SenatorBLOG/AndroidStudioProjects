package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.userMessage
import com.breatheonline.breathe.utils.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.JournalSession
import com.breatheonline.breathe.data.models.MeditationSession
import com.breatheonline.breathe.data.models.NlpInsights
import com.breatheonline.breathe.data.repository.MeditationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class JournalState(
    val insights:  NlpInsights? = null,
    val isLoading: Boolean      = false,
    val error:     String?      = null,
)

/**
 * The server lists only notes its AI has analysed. Notes it hasn't (AI unavailable, offline,
 * not synced yet) are added from the phone, without analysis, so no note goes missing.
 */
internal fun withUnanalyzedNotes(insights: NlpInsights?, local: List<MeditationSession>): NlpInsights? {
    val analyzed = insights?.sessions.orEmpty()
    val analyzedIds = analyzed.map { it.id }.toSet()
    val extra = local
        .filter { it.notes.isNotBlank() && (it.remoteId == null || it.remoteId !in analyzedIds) }
        .map {
            JournalSession(
                id            = it.remoteId ?: "local-${it.id}",
                sessionDate   = Instant.ofEpochMilli(it.date).toString(),
                sessionLength = it.duration / 60.0,
                moodBefore    = it.moodBefore,
                moodAfter     = it.moodAfter,
                notes         = it.notes,
                nlp           = null,
            )
        }
    if (extra.isEmpty()) return insights
    val all = (analyzed + extra).sortedByDescending { s ->
        s.sessionDate?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: Instant.EPOCH
    }
    return insights?.copy(sessions = all) ?: NlpInsights(totalAnalyzed = 0, avgScore = null, sessions = all)
}

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val apiService: ApiService,
    private val meditationRepository: MeditationRepository,
    private val premiumRepository: com.breatheonline.breathe.data.repository.PremiumRepository,
) : ViewModel() {

    /** AI insights from notes are a Premium feature. */
    val premium: StateFlow<Boolean> = premiumRepository.premium

    private val _state = MutableStateFlow(JournalState())
    val state: StateFlow<JournalState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch { premiumRepository.refresh() }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val local = runCatching { meditationRepository.getSessionsOnce() }.getOrDefault(emptyList())
            runCatching { apiService.getNlpInsights() }
                .onSuccess { resp ->
                    if (resp.isSuccessful) {
                        _state.update { it.copy(insights = withUnanalyzedNotes(resp.body(), local), isLoading = false) }
                    } else {
                        _state.update {
                            it.copy(insights = withUnanalyzedNotes(null, local), isLoading = false, error = tr("Server error. Please try again later."))
                        }
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(insights = withUnanalyzedNotes(null, local), isLoading = false, error = userMessage(err, tr("Network error")))
                    }
                }
        }
    }
}
