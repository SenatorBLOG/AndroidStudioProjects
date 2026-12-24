package com.breatheonline.breathe.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.billing.BillingClientWrapper
import com.breatheonline.breathe.billing.LaunchProblem
import com.breatheonline.breathe.data.repository.PremiumRepository
import com.breatheonline.breathe.data.repository.PurchaseOutcome
import com.breatheonline.breathe.utils.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Every English text the Premium screens show; each has ru/es in Translations.kt. */
internal val PREMIUM_STRINGS = listOf(
    "Premium",
    "Premium forever",
    "Get Premium",
    "Active",
    "The price of one cup of coffee. Once, forever, no subscriptions.",
    "Unlimited AI coach",
    "Talk as much as you need. Free accounts get 5 messages a day.",
    "Sleep stories",
    "A new calm story every night, read aloud.",
    "AI insights from your diary",
    "Themes and mood in your notes, explained.",
    "Buy for %1\$s",
    "Restore purchase",
    "Payment through Google Play. One time, no subscription, nothing charged later.",
    "Premium is active. Thank you!",
    "Your payment is waiting for confirmation. Premium turns on as soon as it goes through.",
    "This purchase belongs to another Breathe account. Sign in with that account.",
    "No purchase found on this Google account.",
    "Google Play is not available right now. Try again later.",
    "Premium isn't on sale yet. Check back soon.",
    "Could not confirm the purchase. We'll try again automatically.",
    "The purchase did not go through. Try again.",
    "5 free messages a day. Unlimited with Premium.",
    "Resets in %1\$sh.",
    "Sleep stories are part of Premium.",
    "AI insights from your notes are part of Premium.",
    "Unlimited AI coach, sleep stories and diary insights",
)

data class PremiumUiState(
    val price:   String? = null,
    val premium: Boolean = false,
    val busy:    Boolean = false,
    val message: String? = null,
)

internal fun messageFor(outcome: PurchaseOutcome): String = when (outcome) {
    PurchaseOutcome.Active       -> tr("Premium is active. Thank you!")
    PurchaseOutcome.Pending      -> tr("Your payment is waiting for confirmation. Premium turns on as soon as it goes through.")
    PurchaseOutcome.OtherAccount -> tr("This purchase belongs to another Breathe account. Sign in with that account.")
    PurchaseOutcome.NotPurchased -> tr("No purchase found on this Google account.")
    is PurchaseOutcome.Failed    -> tr(outcome.message)
}

@HiltViewModel
class PremiumViewModel @Inject constructor(
    private val billing: BillingClientWrapper,
    private val repository: PremiumRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PremiumUiState(premium = repository.premium.value))
    val state: StateFlow<PremiumUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { repository.premium.collect { p -> _state.update { it.copy(premium = p) } } }
        viewModelScope.launch { repository.refresh() }
        viewModelScope.launch { billing.productPrice()?.let { p -> _state.update { it.copy(price = p) } } }
        viewModelScope.launch {
            billing.outcomes.collect { o -> _state.update { it.copy(busy = false, message = messageFor(o)) } }
        }
    }

    fun buy(activity: Activity) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val problem = billing.launch(activity)
            _state.update {
                it.copy(
                    busy    = false,
                    message = when (problem) {
                        null                           -> null
                        LaunchProblem.ProductMissing   -> tr("Premium isn't on sale yet. Check back soon.")
                        LaunchProblem.StoreUnavailable -> tr("Google Play is not available right now. Try again later.")
                    },
                )
            }
        }
    }

    fun restore() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val outcome = billing.syncOwned() ?: PurchaseOutcome.NotPurchased
            _state.update { it.copy(busy = false, message = messageFor(outcome)) }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
