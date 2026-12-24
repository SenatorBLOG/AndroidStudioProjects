package com.breatheonline.breathe.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.breatheonline.breathe.data.repository.PREMIUM_PRODUCT_ID
import com.breatheonline.breathe.data.repository.PremiumRepository
import com.breatheonline.breathe.data.repository.PurchaseOutcome
import com.breatheonline.breathe.data.repository.needsSubmit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Why the purchase screen could not open Google Play's purchase sheet. */
enum class LaunchProblem { StoreUnavailable, ProductMissing }

/**
 * Google Play side of Premium: price, the purchase sheet, and handing every
 * owned purchase to the server (which confirms it with Google).
 */
@Singleton
class BillingClientWrapper @Inject constructor(
    @ApplicationContext context: Context,
    private val premium: PremiumRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _outcomes = MutableSharedFlow<PurchaseOutcome>(extraBufferCapacity = 4)
    /** Results of purchases made in the sheet, and of re-sent ones. */
    val outcomes: SharedFlow<PurchaseOutcome> = _outcomes.asSharedFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                scope.launch { handle(purchases) }
            } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
                Log.w(TAG, "purchase failed: ${result.responseCode} ${result.debugMessage}")
                _outcomes.tryEmit(PurchaseOutcome.Failed("The purchase did not go through. Try again."))
            }
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private suspend fun ready(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }
                override fun onBillingServiceDisconnected() {
                    if (cont.isActive) cont.resume(false)
                }
            })
        }
    }

    private suspend fun productDetails(): ProductDetails? {
        if (!ready()) return null
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PREMIUM_PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            ))
            .build()
        return runCatching { client.queryProductDetails(params).productDetailsList?.firstOrNull() }.getOrNull()
    }

    /** The price as Google Play shows it in the user's country, or null if the store can't say. */
    suspend fun productPrice(): String? = productDetails()?.oneTimePurchaseOfferDetails?.formattedPrice

    /** Opens Google Play's purchase sheet; the result arrives in [outcomes]. Null when it opened. */
    suspend fun launch(activity: Activity): LaunchProblem? {
        if (!ready()) return LaunchProblem.StoreUnavailable
        val details = productDetails() ?: return LaunchProblem.ProductMissing
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()
            ))
            .build()
        val result = client.launchBillingFlow(activity, params)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) null else LaunchProblem.StoreUnavailable
    }

    /** Sends purchases this Google account already owns to the server ("Restore", and on every start). */
    suspend fun syncOwned(): PurchaseOutcome? {
        if (!ready()) return null
        val owned = runCatching {
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()).purchasesList
        }.getOrNull() ?: return null
        return handle(owned, announce = false)
    }

    private suspend fun handle(purchases: List<Purchase>, announce: Boolean = true): PurchaseOutcome? {
        val mine = purchases.filter { PREMIUM_PRODUCT_ID in it.products }
        val bought = mine.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.map { it.purchaseToken }
        if (!needsSubmit(premium.premium.value, bought)) {
            val outcome = when {
                premium.premium.value && bought.isNotEmpty()                    -> PurchaseOutcome.Active
                mine.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> PurchaseOutcome.Pending
                else                                                           -> null
            }
            if (announce && outcome != null) _outcomes.emit(outcome)
            return outcome
        }
        var last: PurchaseOutcome? = null
        for (token in bought) {
            last = premium.submit(token)
            if (last == PurchaseOutcome.Active) break
        }
        last?.let { if (announce || it == PurchaseOutcome.Active) _outcomes.emit(it) }
        return last
    }

    private companion object { const val TAG = "Billing" }
}
