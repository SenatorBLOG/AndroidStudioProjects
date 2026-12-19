package com.breatheonline.breathe

import android.content.ContextWrapper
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
import java.lang.reflect.Proxy

/** Failed sign-in path: request sent to the API, HTTP code to message mapping, UI state. */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowTest {

    private val dispatcher = StandardTestDispatcher()
    private val requests = mutableListOf<LoginRequest>()
    private var httpCode = 401
    private var errorBody = ""

    // Only login() is expected; any other call fails the test.
    private val api = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(ApiService::class.java)) { _, method, args ->
        check(method.name == "login") { "Unexpected API call: ${method.name}" }
        requests += args[0] as LoginRequest
        Response.error<AuthResponse>(httpCode, errorBody.toResponseBody(null))
    } as ApiService

    private val repository = AuthRepository(api, TokenManager(ContextWrapper(null)))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun messageFor(code: Int, body: String = ""): String? {
        httpCode = code
        errorBody = body
        return repository.login("a@example.com", "secret1").exceptionOrNull()?.message
    }

    @Test
    fun `http codes map to readable messages`() = runTest(dispatcher) {
        assertEquals("Email or password is incorrect.", messageFor(401))
        assertEquals("An account with this email already exists.", messageFor(409))
        assertEquals("Too many attempts. Please wait a moment.", messageFor(429))
        assertEquals("Server error (503). Please try again later.", messageFor(503))
    }

    @Test
    fun `unknown error body is truncated`() = runTest(dispatcher) {
        assertEquals("x".repeat(120), messageFor(418, "x".repeat(500)))
    }

    @Test
    fun `email is trimmed but password is sent as typed`() = runTest(dispatcher) {
        repository.login("  a@example.com ", " pass word ")
        assertEquals(LoginRequest("a@example.com", " pass word "), requests.single())
    }

    @Test
    fun `view model goes from loading to error and can be reset`() = runTest(dispatcher) {
        val vm = AuthViewModel(repository)
        vm.login("a@example.com", "secret1")
        assertEquals(AuthUiState.Loading, vm.loginState.value)
        advanceUntilIdle()
        assertEquals(AuthUiState.Error("Email or password is incorrect."), vm.loginState.value)
        vm.resetLoginState()
        assertEquals(AuthUiState.Idle, vm.loginState.value)
    }

    @Test
    fun `double tap sends only one login request`() = runTest(dispatcher) {
        val vm = AuthViewModel(repository)
        vm.login("a@example.com", "secret1")
        vm.login("a@example.com", "secret1")
        advanceUntilIdle()
        assertEquals(1, requests.size)
    }
}
