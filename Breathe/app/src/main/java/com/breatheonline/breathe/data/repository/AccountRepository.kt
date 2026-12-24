package com.breatheonline.breathe.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.local.dao.SleepInsightFeedbackDao
import com.breatheonline.breathe.utils.NotificationScheduler
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.utils.userPrefs
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Sign-out, data export and account deletion. */
@Singleton
class AccountRepository @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    private val meditationRepo: MeditationRepository,
    private val sleepFeedbackDao: SleepInsightFeedbackDao,
    private val integrationRepository: IntegrationRepository,
    private val scheduler: NotificationScheduler,
    @ApplicationContext private val context: Context,
) {

    /** NonCancellable: leaving the profile screen must not leave the next user this one's data. */
    suspend fun signOut() = withContext(NonCancellable) {
        tokenManager.clearToken()
        integrationRepository.clear()
        meditationRepo.deleteSynced()
        sleepFeedbackDao.deleteAll()
    }

    /**
     * Permanently deletes the account and all data.
     *
     * Health integrations go first: the server's account deletion does not remove them.
     * If one cannot be removed, the account is kept so the user can try again.
     */
    suspend fun deleteAccount() {
        val integrations = apiService.getIntegrationStatus().bodyOrThrow()
        integrations.forEach { apiService.disconnectIntegration(it.provider).orThrow() }
        apiService.deleteAccount().orThrow()

        withContext(NonCancellable) {
            tokenManager.clearToken()
            integrationRepository.clear()
            meditationRepo.deleteAll()
            sleepFeedbackDao.deleteAll()
            scheduler.cancel()
            context.userPrefs.edit { it.clear() }
        }
    }

    /** Changes the password of a signed-in user. Failures carry an English message for tr(). */
    suspend fun changePassword(current: String, new: String): Result<Unit> = runCatching {
        val response = apiService.changePassword(mapOf("currentPassword" to current, "newPassword" to new))
        if (!response.isSuccessful) throw PasswordChangeError(changePasswordFailure(response.code(), response.errorBody()?.string()))
    }

    /** The server refused the change; [message] is English for tr(). Network failures stay IOExceptions. */
    class PasswordChangeError(message: String) : Exception(message)

    /** Writes everything the server holds about the user to a JSON file ready to share. */
    suspend fun exportData(): File = withContext(Dispatchers.IO) {
        val account = apiService.exportData().bodyOrThrow().use { JsonParser.parseString(it.string()).asJsonObject }
        // The server's export leaves out health data, so add it here
        val health = apiService.getIntegrationStatus().bodyOrThrow()
        val json = mergeExport(account, GsonBuilder().create().toJsonTree(health))

        File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
            .resolve("breathe-my-data.json")
            .apply { writeText(GsonBuilder().setPrettyPrinting().create().toJson(json)) }
    }

    private fun <T> Response<T>.orThrow() {
        if (!isSuccessful) throw IOException("Server error ${code()}")
    }

    private fun <T> Response<T>.bodyOrThrow(): T {
        orThrow()
        return body() ?: throw IOException("Empty response")
    }

    companion object {
        const val EXPORT_DIR = "exports"

        internal fun changePasswordFailure(code: Int, rawBody: String?): String {
            val error = runCatching { JsonParser.parseString(rawBody.orEmpty()).asJsonObject["error"].asString }.getOrNull()
            return when {
                error == "wrong_password" -> "The current password is wrong."
                error == "weak_password"  -> "The password needs at least 8 characters."
                error == "google_account" -> "You sign in with Google, so this account has no password."
                code == 429               -> "Too many attempts. Please wait a few minutes."
                else                      -> "Something went wrong. Please try again."
            }
        }

        internal fun mergeExport(account: JsonObject, health: com.google.gson.JsonElement): JsonObject =
            account.deepCopy().apply { add("healthData", health) }
    }
}
