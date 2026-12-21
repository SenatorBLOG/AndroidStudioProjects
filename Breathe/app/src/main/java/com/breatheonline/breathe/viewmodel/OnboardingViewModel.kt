package com.breatheonline.breathe.viewmodel

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.utils.NotificationScheduler
import com.breatheonline.breathe.utils.UserPrefsKeys
import com.breatheonline.breathe.utils.userPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingState(
    val goal:     String?      = null,
    val guidance: GuidanceMode = GuidanceMode.SILENT,
    val reminder: Boolean      = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val scheduler: NotificationScheduler,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun setGoal(goal: String)                 = _state.update { it.copy(goal = goal) }
    fun setGuidance(guidance: GuidanceMode)   = _state.update { it.copy(guidance = guidance) }
    /** Call with true only once the notification permission is granted. */
    fun setReminder(enabled: Boolean)         = _state.update { it.copy(reminder = enabled) }

    /** Saves the choices, then calls [onSaved]. Skipping saves too, so this screen shows once. */
    fun finish(onSaved: () -> Unit) {
        val s = _state.value
        viewModelScope.launch {
            context.userPrefs.edit { prefs ->
                prefs[UserPrefsKeys.ONBOARDED]     = true
                prefs[UserPrefsKeys.GUIDANCE_MODE] = s.guidance.name
                if (s.reminder) {
                    prefs[UserPrefsKeys.NOTIFICATIONS_ENABLED] = true
                    prefs[UserPrefsKeys.REMINDER_HOUR]         = REMINDER_HOUR
                    prefs[UserPrefsKeys.REMINDER_MINUTE]       = 0
                }
            }
            if (s.reminder) scheduler.schedule(REMINDER_HOUR, 0)
            onSaved()
        }
    }

    companion object {
        const val REMINDER_HOUR = 20

        /** The same first exercise for each goal as on the website. */
        fun exerciseFor(goal: String?): String = when (goal) {
            "stress" -> "box"
            "focus"  -> "coherent"
            "energy" -> "wimhof"
            else     -> "4-7-8"
        }
    }
}
