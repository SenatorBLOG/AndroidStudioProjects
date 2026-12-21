package com.breatheonline.breathe.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.LeaderboardEntryDto
import com.breatheonline.breathe.utils.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LeaderboardTab(val type: String, @StringRes val labelRes: Int) {
    ALL_TIME("time", R.string.leaderboard_all_time),
    WEEK("weekly", R.string.leaderboard_week),
    STREAK("streak", R.string.leaderboard_streaks),
}

data class LeaderboardState(
    val tab:      LeaderboardTab            = LeaderboardTab.ALL_TIME,
    /** null while loading */
    val entries:  List<LeaderboardEntryDto>? = null,
    val failed:   Boolean                   = false,
    val myUserId: String?                   = null,
)

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val apiService: ApiService,
    tokenManager: TokenManager,
) : ViewModel() {

    private val _state = MutableStateFlow(LeaderboardState(myUserId = tokenManager.userId()))
    val state: StateFlow<LeaderboardState> = _state.asStateFlow()

    private var loading: Job? = null

    init { load() }

    fun select(tab: LeaderboardTab) {
        if (_state.value.tab == tab) return
        _state.update { it.copy(tab = tab) }
        load()
    }

    fun load() {
        // A slow reply for the previous tab must not replace the new one
        loading?.cancel()
        _state.update { it.copy(entries = null, failed = false) }
        loading = viewModelScope.launch {
            val entries = runCatching { apiService.getLeaderboard(_state.value.tab.type) }.getOrNull()
                ?.takeIf { it.isSuccessful }?.body()
            _state.update { it.copy(entries = entries, failed = entries == null) }
        }
    }
}
