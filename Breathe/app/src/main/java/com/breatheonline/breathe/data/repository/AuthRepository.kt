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

    /** True when the server sends reset emails; false when it can't (older server: 404, no mail provider: 503). */
    suspend fun requestPasswordReset(email: String): Result<Boolean> = runCatching {
        val response = apiService.forgotPassword(mapOf("email" to email.trim()))
        when {
            response.isSuccessful    -> true
            response.code() == 404 || response.code() == 503 -> false
            else                     -> throw IOException("Password reset failed: ${response.code()}")
        }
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
