package com.grittech.pathfit.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.grittech.pathfit.domain.SubscriptionRules
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** A purchasable plan with the localized price Google Play reports for the user's country. */
data class PlanOffer(
    val productId: String,
    /** Formatted, localized price such as "$4.99" or "Rs 1,299". */
    val price: String,
    val priceMicros: Long,
    /** "month" or "year". */
    val period: String,
    val offerToken: String,
    val details: ProductDetails,
)

sealed interface PurchaseEvent {
    data class Purchased(val purchase: Purchase) : PurchaseEvent
    data object Pending : PurchaseEvent
    data object Cancelled : PurchaseEvent
    data class Failed(val code: Int) : PurchaseEvent
}

/**
 * Thin wrapper over Google Play Billing for the two subscription plans. It only talks to Google
 * Play; entitlement is decided by the backend after it verifies the purchase token.
 */
class BillingManager(context: Context, private val onEvent: (PurchaseEvent) -> Unit) {

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases -> handle(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private fun handle(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { purchase ->
                when (purchase.purchaseState) {
                    Purchase.PurchaseState.PURCHASED -> onEvent(PurchaseEvent.Purchased(purchase))
                    Purchase.PurchaseState.PENDING -> onEvent(PurchaseEvent.Pending)
                    else -> Unit
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> onEvent(PurchaseEvent.Cancelled)
            else -> {
                Log.w(TAG, "purchase failed code=${result.responseCode} msg=${result.debugMessage}")
                onEvent(PurchaseEvent.Failed(result.responseCode))
            }
        }
    }

    /** Connects to Google Play (or reuses the connection). False when Play is unavailable on this device. */
    suspend fun ensureConnected(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    // The next ensureConnected() call reconnects.
                }
            })
        }
    }

    suspend fun loadPlans(): List<PlanOffer> {
        if (!ensureConnected()) return emptyList()
        val products = SubscriptionRules.productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val result = client.queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(products).build())
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()
        return result.productDetailsList.orEmpty().mapNotNull { details ->
            // Prefer a plain recurring offer (a single pricing phase) over any promotional one.
            val offers = details.subscriptionOfferDetails.orEmpty()
            val offer = offers.firstOrNull { it.pricingPhases.pricingPhaseList.size == 1 } ?: offers.firstOrNull()
                ?: return@mapNotNull null
            val phase = offer.pricingPhases.pricingPhaseList.last()
            PlanOffer(
                productId = details.productId,
                price = phase.formattedPrice,
                priceMicros = phase.priceAmountMicros,
                period = if (phase.billingPeriod.contains("Y")) "year" else "month",
                offerToken = offer.offerToken,
                details = details,
            )
        }.sortedBy { if (it.period == "month") 0 else 1 }
    }

    /** Opens Google Play's purchase sheet. The outcome arrives through [onEvent]. */
    fun launch(activity: Activity, plan: PlanOffer): Boolean {
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(plan.details)
                        .setOfferToken(plan.offerToken)
                        .build(),
                ),
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            onEvent(PurchaseEvent.Failed(result.responseCode))
            return false
        }
        return true
    }

    /** Purchases Google Play says the user currently owns. Used by "Restore purchases". */
    suspend fun activePurchases(): List<Purchase> {
        if (!ensureConnected()) return emptyList()
        val result = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        return result.purchasesList.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
    }

    /**
     * Acknowledges a verified purchase. Google refunds unacknowledged purchases after three days, so
     * the app does this itself as a safety net; acknowledging twice is harmless.
     */
    suspend fun acknowledge(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        runCatching {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build())
        }
    }

    fun close() {
        if (client.isReady) client.endConnection()
    }

    private companion object {
        const val TAG = "FitPathBilling"
    }
}
