package com.breatheonline.breathe.data.repository

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.VerifyPurchaseRequest
import com.breatheonline.breathe.data.models.VerifyPurchaseResponse
import com.breatheonline.breathe.utils.TokenManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

const val PREMIUM_PRODUCT_ID = "premium_lifetime"

/** What happened to a purchase once the server asked Google about it. */
sealed interface PurchaseOutcome {
    data object Active       : PurchaseOutcome
    data object Pending      : PurchaseOutcome
    data object OtherAccount : PurchaseOutcome
    /** Cancelled or refunded. */
    data object NotPurchased : PurchaseOutcome
    data class  Failed(val message: String) : PurchaseOutcome
}

internal fun outcomeOf(code: Int, body: VerifyPurchaseResponse?): PurchaseOutcome = when {
    code == 409                          -> PurchaseOutcome.OtherAccount
    code in 200..299 && body?.premium == true -> PurchaseOutcome.Active
    code in 200..299 && body?.pending == true -> PurchaseOutcome.Pending
    code in 200..299                     -> PurchaseOutcome.NotPurchased
    else                                 -> PurchaseOutcome.Failed("Could not confirm the purchase. We'll try again automatically.")
}

/** Google refunds a purchase nobody confirmed within 3 days, so it is re-sent until the server says Premium. */
internal fun needsSubmit(premium: Boolean, ownedTokens: List<String>): Boolean = !premium && ownedTokens.isNotEmpty()

/** Premium lives on the account; the server is the one that knows. */
@Singleton
class PremiumRepository @Inject constructor(
    private val api: ApiService,
    private val tokenManager: TokenManager,
) {
    private val _premium = MutableStateFlow(false)
    val premium: StateFlow<Boolean> = _premium.asStateFlow()

    /** Reads premium from /auth/me; keeps the last known value when offline. */
    suspend fun refresh() {
        if (!tokenManager.isLoggedIn()) { _premium.value = false; return }
        runCatching { api.getProfile() }.getOrNull()?.takeIf { it.isSuccessful }?.body()?.let { _premium.value = it.premium }
    }

    suspend fun submit(token: String): PurchaseOutcome {
        val resp = runCatching { api.verifyGooglePlay(VerifyPurchaseRequest(PREMIUM_PRODUCT_ID, token)) }.getOrNull()
            ?: return PurchaseOutcome.Failed("Could not confirm the purchase. We'll try again automatically.")
        val outcome = outcomeOf(resp.code(), resp.body())
        when (outcome) {
            PurchaseOutcome.Active       -> _premium.value = true
            PurchaseOutcome.NotPurchased -> _premium.value = false
            else -> Unit
        }
        return outcome
    }

    /** The server said "premium required": the local idea was stale. */
    fun markNotPremium() { _premium.value = false }
}
