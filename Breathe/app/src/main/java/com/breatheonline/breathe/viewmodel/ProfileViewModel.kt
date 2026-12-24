package com.breatheonline.breathe.viewmodel

import com.breatheonline.breathe.utils.userMessage
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.utils.appLanguage
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import com.breatheonline.breathe.data.health.HealthConnectSync
import com.breatheonline.breathe.data.health.HealthSyncResult
import com.breatheonline.breathe.data.health.HealthSyncStep
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.*
import com.breatheonline.breathe.BuildConfig
import com.breatheonline.breathe.data.repository.AccountRepository
import com.breatheonline.breathe.utils.unescapeHtml
import java.io.File
import com.breatheonline.breathe.data.repository.MeditationRepository
import com.breatheonline.breathe.utils.NotificationScheduler
import com.breatheonline.breathe.utils.SessionCalculations
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.utils.UserPrefsKeys
import com.breatheonline.breathe.utils.mergeHeartRateDays
import com.breatheonline.breathe.utils.mergeSleepDays
import com.breatheonline.breathe.utils.userPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.datastore.preferences.core.edit
import com.breatheonline.breathe.data.models.BodyProfile
import com.breatheonline.breathe.data.models.ChallengeDto
import com.breatheonline.breathe.data.models.ChallengeRecommendationDto
import com.breatheonline.breathe.data.models.HealthConnectImportRequest
import com.breatheonline.breathe.data.models.HrDayDto
import com.breatheonline.breathe.data.models.HrvDayDto
import com.breatheonline.breathe.data.models.IntegrationStatusDto
import com.breatheonline.breathe.data.models.RemoteSession
import com.breatheonline.breathe.data.models.SleepDayDto
import com.breatheonline.breathe.data.models.UpdateProfileRequest
import com.breatheonline.breathe.data.models.UserChallengeDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import javax.inject.Inject

data class ProfileState(
    val userName: String = "",
    val userEmail: String = "",
    val avatar: String? = null,
    val height: Int? = null,
    val weight: Int? = null,
    val age: Int? = null,
    val gender: String? = null,
    val goal: String? = null,
    
    // Stats & Sessions
    val totalSessions: Int = 0,
    val totalMinutes: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val sessions: List<RemoteSession> = emptyList(),

    // Challenges
    val availableChallenges: List<ChallengeDto> = emptyList(),
    val myChallenges: List<UserChallengeDto> = emptyList(),
    val recommendation: ChallengeRecommendationDto? = null,

    // Integrations
    val integrations: List<IntegrationStatusDto> = emptyList(),
    val isSyncing: Boolean = false,
    val isConnecting: Boolean = false,
    val healthConnectAvailable: Boolean = false,
    val healthConnectError: String? = null,
    val needsHcPermissions: Boolean = false,
    val syncStep: String? = null,

    // UI State
    val notificationsEnabled:         Boolean = false,
    val reminderHour:                 Int     = 8,
    val reminderMinute:               Int     = 0,
    val reminderIsExact:              Boolean = true,
    val dataCollectionEnabled:        Boolean = true,
    val isSavingProfile:              Boolean = false,
    val isLoading:                    Boolean = false,
    val error:                        String? = null,
    /** One-off good news ("Changes saved."), shown once like [error]. */
    val notice:                       String? = null,
    val notificationPermissionNeeded: Boolean = false,
    val accountBusy:                  Boolean = false,
    val accountError:                 Boolean = false,
    val accountDeleted:               Boolean = false,
    val exportFile:                   File?   = null,

    // Password change (only for email+password accounts)
    val hasPassword:                  Boolean = false,
    val isPremium:                    Boolean = false,
    val passwordBusy:                 Boolean = false,
    val passwordError:                String? = null,
    val passwordChanged:              Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val apiService: ApiService,
    private val accountRepository: AccountRepository,
    private val meditationRepo: MeditationRepository,
    private val scheduler: NotificationScheduler,
    private val tokenManager: TokenManager,
    private val healthSync: HealthConnectSync,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    companion object {
        val HC_PERMISSIONS = HealthConnectSync.REQUESTED_PERMISSIONS
    }

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    init {
        observeLocalSessions()
        refreshAll()
        checkHealthConnectAvailability()
    }

    private fun checkHealthConnectAvailability() {
        val status = HealthConnectClient.getSdkStatus(context)
        _state.update {
            it.copy(healthConnectAvailable = status == HealthConnectClient.SDK_AVAILABLE)
        }
    }

    /** Show Room sessions immediately so the tab is never empty while the API loads. */
    private fun observeLocalSessions() {
        viewModelScope.launch {
            meditationRepo.getAllSessions().collect { local ->
                val zone  = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val mapped = local.sortedByDescending { it.date }.map { s ->
                    RemoteSession(
                        id = s.remoteId ?: s.id.toString(),
                        type = s.type,
                        duration = s.duration,
                        completedAt = Instant.ofEpochMilli(s.date).toString(),
                        sessionLength = s.duration / 60.0,
                    )
                }
                val dates = local.map { s ->
                    Instant.ofEpochMilli(s.date).atZone(zone).toLocalDate()
                }.toSet()
                _state.update {
                    it.copy(
                        sessions      = mapped,
                        totalSessions = mapped.size,
                        totalMinutes  = local.sumOf { s -> s.duration } / 60,
                        currentStreak = SessionCalculations.computeCurrentStreak(dates, today),
                        longestStreak = SessionCalculations.computeLongestStreak(dates),
                    )
                }
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            coroutineScope {
                val profile      = async { fetchProfile() }
                val challenges   = async { fetchChallenges() }
                val integrations = async { fetchIntegrations() }
                val reminder     = async { loadReminderSettings() }
                profile.await(); challenges.await()
                integrations.await(); reminder.await()
            }
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun clearError() { _state.update { it.copy(error = null) } }
    fun clearNotice() { _state.update { it.copy(notice = null) } }

    private suspend fun fetchProfile() {
        runCatching { apiService.getProfile() }
            .onSuccess { resp ->
                if (resp.isSuccessful) {
                    resp.body()?.let { user ->
                        tokenManager.saveProfile((user.nickname ?: user.name)?.unescapeHtml(), user.email)
                        _state.update {
                            it.copy(
                                userName  = (user.nickname ?: user.name)?.unescapeHtml() ?: "User",
                                userEmail = user.email,
                                avatar    = user.avatar,
                                gender    = user.bodyProfile?.gender,
                                height    = user.bodyProfile?.heightCm,
                                weight    = user.bodyProfile?.weightKg,
                                age       = user.bodyProfile?.age,
                                goal      = user.bodyProfile?.goal,
                                hasPassword = user.authType != "google",
                                isPremium   = user.premium,
                            )
                        }
                    }
                } else if (resp.code() != 401) {   // 401 = signed out; the app handles that elsewhere
                    _state.update { it.copy(error = tr("Could not load your profile. Try again later.")) }
                }
            }
            .onFailure { e ->
                _state.update {
                    it.copy(
                        error     = userMessage(e, tr("Network error loading profile")),
                        userName  = it.userName.ifBlank { tokenManager.cachedName().orEmpty() },
                        userEmail = it.userEmail.ifBlank { tokenManager.cachedEmail().orEmpty() },
                    )
                }
            }
    }



    private suspend fun fetchChallenges() = coroutineScope {
        val available = async {
            runCatching { apiService.getChallenges() }
                .onSuccess { r ->
                    if (r.isSuccessful) _state.update { it.copy(availableChallenges = r.body() ?: emptyList()) }
                    else _state.update { it.copy(error = tr("Could not load challenges. Try again later.")) }
                }
                .onFailure { e -> _state.update { it.copy(error = userMessage(e, tr("Network error loading challenges"))) } }
        }
        val mine = async {
            runCatching { apiService.getMyChallenges() }
                .onSuccess { r -> if (r.isSuccessful) _state.update { it.copy(myChallenges = r.body() ?: emptyList()) } }
        }
        val recommendation = async {
            runCatching { apiService.getChallengeRecommendation(appLanguage()) }
                .onSuccess { r -> if (r.isSuccessful) _state.update { it.copy(recommendation = r.body()) } }
        }
        available.await(); mine.await(); recommendation.await()
    }

    private suspend fun fetchIntegrations() {
        runCatching { apiService.getIntegrationStatus() }.onSuccess { r ->
            if (r.isSuccessful) _state.update { it.copy(integrations = r.body() ?: emptyList()) }
        }
    }

    fun saveProfile(nickname: String, avatar: String?, height: Int?, weight: Int?, age: String, gender: String, goal: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSavingProfile = true) }
            val bodyProfile = BodyProfile(
                heightCm = height,
                weightKg = weight,
                age = age.toIntOrNull(),
                gender = gender.ifBlank { null },
                goal = goal.ifBlank { null }
            )
            val req = UpdateProfileRequest(
                nickname = nickname,
                avatar = avatar,
                bodyProfile = bodyProfile
            )
            runCatching { apiService.updateProfile(req) }
                .onSuccess { r ->
                    if (r.isSuccessful) {
                        _state.update { it.copy(notice = tr("Changes saved.")) }
                        refreshAll()
                    } else {
                        _state.update { it.copy(error = tr("Could not save. Try again later.")) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(error = userMessage(e, tr("Could not save. Try again later."))) } }
            _state.update { it.copy(isSavingProfile = false) }
        }
    }

    fun joinChallenge(slug: String) = challengeAction { apiService.joinChallenge(slug) }

    fun checkInChallenge(id: String) = challengeAction { apiService.checkIn(id) }

    /** Runs a challenge call, reloads the list and says why it failed. 409 = already done: nothing to report. */
    private fun challengeAction(call: suspend () -> retrofit2.Response<*>) {
        viewModelScope.launch {
            runCatching { call() }
                .onSuccess { r ->
                    if (!r.isSuccessful && r.code() != 409) {
                        _state.update { it.copy(error = tr("That did not work. Try again later.")) }
                    }
                    fetchChallenges()
                }
                .onFailure { e -> _state.update { it.copy(error = userMessage(e, tr("That did not work. Try again later."))) } }
        }
    }

    fun syncIntegrations() {
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            runCatching { apiService.syncIntegrations() }.onSuccess { fetchIntegrations() }
            _state.update { it.copy(isSyncing = false) }
        }
    }

    /** Open Chrome Custom Tab to OAuth connect URL. Token passed as query param (backend reads it). */
    fun connectIntegration(provider: String, context: Context) {
        val token = tokenManager.getToken() ?: return
        // provider values: "fitbit" or "google-fit"
        val url = "${BuildConfig.API_BASE_URL}integrations/$provider/connect?token=$token"
        _state.update { it.copy(isConnecting = true) }
        CustomTabsIntent.Builder()
            .setShowTitle(false)
            .build()
            .launchUrl(context, url.toUri())
    }

    /** Call this from Activity.onResume after OAuth tab closes. */
    fun onResumeFromOAuth() {
        if (_state.value.isConnecting) {
            _state.update { it.copy(isConnecting = false) }
            viewModelScope.launch { fetchIntegrations() }
        }
    }

    fun disconnectIntegration(provider: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            runCatching { apiService.disconnectIntegration(provider) }
                .onSuccess { fetchIntegrations() }
                .onFailure { _state.update { s -> s.copy(error = userMessage(it, tr("Could not disconnect. Try again."))) } }
            _state.update { it.copy(isSyncing = false) }
        }
    }

    /** Reads Health Connect and sends it to the server, where the website shows the same data. */
    fun importFromHealthConnect() {
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true, healthConnectError = null) }
            try {
                val result = healthSync.sync { step ->
                    val text = context.getString(when (step) {
                        HealthSyncStep.PERMISSIONS -> com.breatheonline.breathe.R.string.hc_step_checking_permissions
                        HealthSyncStep.SLEEP       -> com.breatheonline.breathe.R.string.hc_step_reading_sleep
                        HealthSyncStep.HEART_RATE  -> com.breatheonline.breathe.R.string.hc_step_reading_heart_rate
                        HealthSyncStep.STEPS       -> com.breatheonline.breathe.R.string.hc_step_reading_steps
                        HealthSyncStep.SENDING     -> com.breatheonline.breathe.R.string.hc_step_sending
                    })
                    _state.update { it.copy(syncStep = text) }
                }
                when (result) {
                    is HealthSyncResult.Synced     -> fetchIntegrations()
                    HealthSyncResult.NoPermission  -> _state.update { it.copy(needsHcPermissions = true) }
                    HealthSyncResult.NotAvailable  -> _state.update {
                        it.copy(healthConnectAvailable = false, healthConnectError = tr("Health Connect is not available on this device."))
                    }
                    HealthSyncResult.NoData        -> _state.update {
                        it.copy(healthConnectError = context.getString(com.breatheonline.breathe.R.string.hc_no_data_error))
                    }
                    HealthSyncResult.NotSignedIn   -> _state.update { it.copy(healthConnectError = tr("Sign in to send health data to your account.")) }
                    is HealthSyncResult.Failed     -> _state.update {
                        it.copy(healthConnectError = result.code?.let { c -> tr("Server error %1\$s", c) } ?: tr("Sync failed"))
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(healthConnectError = tr("Sync failed")) }
            } finally {
                _state.update { it.copy(isSyncing = false, syncStep = null) }
            }
        }
    }

    fun clearHealthConnectError() { _state.update { it.copy(healthConnectError = null) } }

    fun clearHcPermissionsRequest() { _state.update { it.copy(needsHcPermissions = false) } }

    fun onHcPermissionsDenied() {
        _state.update { it.copy(needsHcPermissions = false, healthConnectError = tr("Health Connect permissions not granted. Check app settings.")) }
    }

    private suspend fun loadReminderSettings() {
        val prefs = context.userPrefs.data.first()
        _state.update {
            it.copy(
                notificationsEnabled  = prefs[UserPrefsKeys.NOTIFICATIONS_ENABLED]   == true,
                reminderHour          = prefs[UserPrefsKeys.REMINDER_HOUR]            ?: 8,
                reminderMinute        = prefs[UserPrefsKeys.REMINDER_MINUTE]          ?: 0,
                reminderIsExact       = scheduler.canScheduleExact(),
                dataCollectionEnabled = prefs[UserPrefsKeys.DATA_COLLECTION_ENABLED]  != false,
            )
        }
    }

    fun clearNotificationPermissionRequest() {
        _state.update { it.copy(notificationPermissionNeeded = false) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    _state.update { it.copy(notificationPermissionNeeded = true) }
                    return@launch
                }
            }
            context.userPrefs.edit { it[UserPrefsKeys.NOTIFICATIONS_ENABLED] = enabled }
            if (enabled) scheduler.schedule(_state.value.reminderHour, _state.value.reminderMinute)
            else scheduler.cancel()
            _state.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            context.userPrefs.edit {
                it[UserPrefsKeys.REMINDER_HOUR]   = hour
                it[UserPrefsKeys.REMINDER_MINUTE] = minute
            }
            if (_state.value.notificationsEnabled) scheduler.schedule(hour, minute)
            _state.update { it.copy(reminderHour = hour, reminderMinute = minute) }
        }
    }

    fun setDataCollectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            context.userPrefs.edit { it[UserPrefsKeys.DATA_COLLECTION_ENABLED] = enabled }
            _state.update { it.copy(dataCollectionEnabled = enabled) }
        }
    }

    fun abandonChallenge(id: String) = challengeAction { apiService.abandonChallenge(id) }

    fun logout() { viewModelScope.launch { accountRepository.signOut() } }

    fun deleteAccount() = accountAction {
        accountRepository.deleteAccount()
        _state.update { it.copy(accountDeleted = true) }
    }

    fun exportData() = accountAction {
        val file = accountRepository.exportData()
        _state.update { it.copy(exportFile = file) }
    }

    fun changePassword(current: String, new: String) {
        if (_state.value.passwordBusy) return
        viewModelScope.launch {
            _state.update { it.copy(passwordBusy = true, passwordError = null) }
            accountRepository.changePassword(current, new)
                .onSuccess { _state.update { it.copy(passwordBusy = false, passwordChanged = true) } }
                .onFailure { e ->
                    val text = if (e is AccountRepository.PasswordChangeError) tr(e.message.orEmpty())
                               else userMessage(e, tr("Something went wrong. Please try again."))
                    _state.update { it.copy(passwordBusy = false, passwordError = text) }
                }
        }
    }

    /** Dialog closed: forget its result. */
    fun resetPasswordChange() = _state.update { it.copy(passwordError = null, passwordChanged = false) }

    fun consumeExport()       = _state.update { it.copy(exportFile = null) }
    fun consumeAccountError() = _state.update { it.copy(accountError = false) }

    private fun accountAction(block: suspend () -> Unit) {
        if (_state.value.accountBusy) return
        viewModelScope.launch {
            _state.update { it.copy(accountBusy = true, accountError = false) }
            runCatching { block() }.onFailure { _state.update { it.copy(accountError = true) } }
            _state.update { it.copy(accountBusy = false) }
        }
    }
}
