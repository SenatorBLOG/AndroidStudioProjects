package com.breatheonline.breathe

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.AuthResponse
import com.breatheonline.breathe.data.models.LoginRequest
import com.breatheonline.breathe.data.repository.AuthRepository
import com.breatheonline.breathe.utils.TokenManager
import com.breatheonline.breathe.viewmodel.AuthUiState
import com.breatheonline.breathe.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/** Failed sign-in and sign-up: request sent to the API, HTTP code to message mapping, UI state. */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowTest {

    private val dispatcher = StandardTestDispatcher()
    private val requests = mutableListOf<Any?>()
    private var reply: Response<AuthResponse> = failure(401)

    private fun failure(code: Int, body: String = ""): Response<AuthResponse> =
        Response.error(code, body.toResponseBody(null))

    private val api = fake<ApiService> { method, args ->
        check(method in setOf("login", "register", "loginWithGoogle")) { "Unexpected API call: $method" }
        requests += args[0]
        reply
    }

    private val repository = AuthRepository(api, TokenManager(FakeContext()))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun loginError(code: Int, body: String = ""): String? {
        reply = failure(code, body)
        return repository.login("a@example.com", "secret12").exceptionOrNull()?.message
    }

    private suspend fun registerError(response: Response<AuthResponse>): String? {
        reply = response
        return repository.register("Ann", "a@example.com", "secret12").exceptionOrNull()?.message
    }

    @Test
    fun `http codes map to readable messages`() = runTest(dispatcher) {
        assertEquals("Email or password is incorrect.", loginError(401))
        assertEquals("Too many attempts. Please wait a moment.", loginError(429))
        assertEquals("Server error. Please try again later.", loginError(503))
    }

    @Test
    fun `wrong password, which the server reports as 400, is explained`() = runTest(dispatcher) {
        assertEquals("Email or password is incorrect.", loginError(400, """{"error":"Invalid email or password"}"""))
    }

    @Test
    fun `sign-up shows the reason given by the server`() = runTest(dispatcher) {
        assertEquals(
            "Password must be at least 8 characters",
            registerError(failure(400, """{"error":"Password must be at least 8 characters"}""")),
        )
        assertEquals("Please check your details and try again.", registerError(failure(400, "<html>")))
    }

    @Test
    fun `sign-up with a taken email suggests signing in`() = runTest(dispatcher) {
        // The server answers 200 without a token so that it does not reveal who has an account
        assertEquals(
            "This email may already have an account. Try signing in instead.",
            registerError(Response.success(AuthResponse(token = null, user = null))),
        )
    }

    @Test
    fun `failed google sign-in does not mention a password`() = runTest(dispatcher) {
        reply = failure(401)
        assertEquals(
            "Google sign-in failed. Please try again.",
            repository.loginWithGoogle("id-token").exceptionOrNull()?.message,
        )
    }

    @Test
    fun `an unknown error body is not shown to the user`() = runTest(dispatcher) {
        assertEquals("Something went wrong. Please try again.", loginError(418, "x".repeat(500)))
    }

    @Test
    fun `email is trimmed but password is sent as typed`() = runTest(dispatcher) {
        repository.login("  a@example.com ", " pass word ")
        assertEquals(LoginRequest("a@example.com", " pass word "), requests.single())
    }

    @Test
    fun `view model goes from loading to error and can be reset`() = runTest(dispatcher) {
        val vm = AuthViewModel(repository)
        vm.login("a@example.com", "secret12")
        assertEquals(AuthUiState.Loading, vm.loginState.value)
        advanceUntilIdle()
        assertEquals(AuthUiState.Error("Email or password is incorrect."), vm.loginState.value)
        vm.resetLoginState()
        assertEquals(AuthUiState.Idle, vm.loginState.value)
    }

    @Test
    fun `double tap sends only one login request`() = runTest(dispatcher) {
        val vm = AuthViewModel(repository)
        vm.login("a@example.com", "secret12")
        vm.login("a@example.com", "secret12")
        advanceUntilIdle()
        assertEquals(1, requests.size)
    }
}
