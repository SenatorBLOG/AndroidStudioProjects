package com.breatheonline.breathe.data.repository

import java.io.IOException
import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.api.GoogleLoginRequest
import com.breatheonline.breathe.data.models.AuthResponse
import com.breatheonline.breathe.data.models.LoginRequest
import com.breatheonline.breathe.data.models.RegisterRequest
import com.breatheonline.breathe.utils.TokenManager
import com.google.gson.JsonParser
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
) {

    suspend fun login(email: String, password: String): Result<AuthResponse> = runCatching {
        // The server answers 400 for a wrong password as well as for a malformed request
        apiService.login(LoginRequest(email.trim(), password))
            .saveTokenOrThrow(badRequest = { WRONG_CREDENTIALS }, noToken = "Sign-in failed. Please try again.")
    }

    suspend fun register(name: String, email: String, password: String): Result<AuthResponse> = runCatching {
        // For an existing email the server answers 200 without a token
        apiService.register(RegisterRequest(name.trim(), email.trim(), password))
            .saveTokenOrThrow(
                badRequest = { serverMessage(it) ?: "Please check your details and try again." },
                noToken    = "This email may already have an account. Try signing in instead.",
            )
    }

    // ── Password reset: email → 6-digit code → new password (signs the user in) ──

    /** Asks the server to email a reset code. Failures carry an English message for [tr]. */
    suspend fun requestPasswordReset(email: String, language: String): Result<Unit> = runCatching {
        val response = apiService.forgotPassword(mapOf("email" to email.trim(), "language" to language))
        if (!response.isSuccessful) throw resetFailure(response.code(), response.errorBody()?.string())
    }

    suspend fun checkResetCode(email: String, code: String): Result<Unit> = runCatching {
        val response = apiService.checkResetCode(mapOf("email" to email.trim(), "code" to code.trim()))
        if (!response.isSuccessful) throw resetFailure(response.code(), response.errorBody()?.string())
    }

    suspend fun resetPassword(email: String, code: String, password: String): Result<AuthResponse> = runCatching {
        val response = apiService.resetPassword(mapOf("email" to email.trim(), "code" to code.trim(), "password" to password))
        if (!response.isSuccessful) throw resetFailure(response.code(), response.errorBody()?.string())
        val body = response.body()
        val token = body?.token ?: error("Sign-in failed. Please try again.")
        tokenManager.saveToken(token)
        body
    }

    suspend fun loginWithGoogle(idToken: String): Result<AuthResponse> = runCatching {
        val failed = "Google sign-in failed. Please try again."
        apiService.loginWithGoogle(GoogleLoginRequest(accessToken = idToken))
            .saveTokenOrThrow(badRequest = { failed }, unauthorized = failed, noToken = failed)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun Response<AuthResponse>.saveTokenOrThrow(
        badRequest: (rawBody: String?) -> String,
        noToken: String,
        unauthorized: String = WRONG_CREDENTIALS,
    ): AuthResponse {
        if (isSuccessful) {
            val body  = body()
            val token = body?.token ?: error(noToken)
            tokenManager.saveToken(token)
            return body
        }
        val rawBody = errorBody()?.string()
        error(
            when (code()) {
                400         -> badRequest(rawBody)
                401         -> unauthorized
                409         -> "An account with this email already exists."
                422         -> "Please check your inputs and try again."
                429         -> "Too many attempts. Please wait a moment."
                in 500..599 -> "Server error (${code()}). Please try again later."
                else        -> rawBody?.take(120) ?: "Something went wrong (${code()})."
            }
        )
    }

    /** Reads {"error": "..."} from an error response. */
    private fun serverMessage(rawBody: String?): String? = runCatching {
        JsonParser.parseString(rawBody).asJsonObject["error"].asString
    }.getOrNull()

    private companion object {
        const val WRONG_CREDENTIALS = "Email or password is incorrect."
    }
}

/** A failed reset step: [message] is English for tr(); [attemptsLeft] fills "%1$d" when set. */
class ResetError(message: String, val attemptsLeft: Int? = null) : Exception(message)

internal fun resetFailure(code: Int, rawBody: String?): ResetError {
    val json = runCatching { JsonParser.parseString(rawBody.orEmpty()).asJsonObject }.getOrNull()
    val error = runCatching { json?.get("error")?.asString }.getOrNull()
    val left = runCatching { json?.get("attemptsLeft")?.asInt }.getOrNull()
    return when {
        error == "invalid_code" && left != null -> ResetError("Wrong code. Attempts left: %1\$d", left)
        error == "invalid_code"      -> ResetError("This code is not right. Check the email and try again.")
        error == "expired_code"      -> ResetError("This code has expired. Ask for a new one.")
        error == "too_many_attempts" -> ResetError("Too many wrong codes. Ask for a new one.")
        error == "weak_password"     -> ResetError("The password needs at least 8 characters.")
        code == 429                  -> ResetError("Too many attempts. Please wait a few minutes.")
        code == 404 || code == 503   -> ResetError("We couldn't send the email. Please try again in a few minutes.")
        else                         -> ResetError("Something went wrong. Please try again.")
    }
}
