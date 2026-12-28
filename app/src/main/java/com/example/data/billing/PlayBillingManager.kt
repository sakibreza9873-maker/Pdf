package com.example.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.example.core.FasynqEventLogger
import java.util.concurrent.atomic.AtomicReference

sealed interface PlayBillingOutcome {
    data class Success(val paymentId: String, val purchaseToken: String, val productId: String) : PlayBillingOutcome
    data object Cancelled : PlayBillingOutcome
    data class Pending(val message: String) : PlayBillingOutcome
    data class Failed(val reason: String) : PlayBillingOutcome
}

/**
 * Google Play Billing Library 9.2.1 integration manager.
 *
 * Reads live Product IDs directly from Admin Panel (`app_config/billing` in Firestore) so you
 * can create/update subscriptions or one-time products in Google Play Console and paste their
 * Product IDs remotely without rebuilding the app.
 */
object PlayBillingManager {

    private const val TAG = "FasynqPlayBilling"
    private val activeCallback = AtomicReference<((PlayBillingOutcome) -> Unit)?>(null)
    private var billingClient: BillingClient? = null

    fun resolveProductIdForPlan(config: BillingConfig, plan: SubscriptionPlan): String {
        val rawId = when {
            plan.planId.contains("year", true) || plan.planId.contains("1y", true) || plan.durationDays >= 300 ->
                config.playProductId1y
            plan.planId.contains("3m", true) || plan.planId.contains("quarter", true) || plan.durationDays in 60..150 ->
                config.playProductId3m
            else -> config.playProductId30d
        }
        return rawId.trim()
    }

    private fun getOrCreateClient(context: Context): BillingClient {
        val existing = billingClient
        if (existing != null) return existing
        val listener = PurchasesUpdatedListener { billingResult, purchases ->
            handlePurchasesUpdated(context.applicationContext, billingResult, purchases)
        }
        val created = BillingClient.newBuilder(context.applicationContext)
            .setListener(listener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build(),
            )
            .enableAutoServiceReconnection()
            .build()
        billingClient = created
        return created
    }

    fun launchPurchase(
        activity: Activity,
        productId: String,
        isSubscription: Boolean,
        accountId: String = "",
        onOutcome: (PlayBillingOutcome) -> Unit,
    ) {
        val cleanProductId = productId.trim()
        if (cleanProductId.isBlank()) {
            onOutcome(PlayBillingOutcome.Failed("Google Play purchase isn't set up for this plan yet. You can pay with Razorpay instead."))
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onOutcome(PlayBillingOutcome.Failed("Unable to open Google Play right now. Please try again."))
            return
        }

        val client = getOrCreateClient(activity)
        activeCallback.set(onOutcome)

        val proceedQuery = {
            val productType = if (isSubscription) {
                BillingClient.ProductType.SUBS
            } else {
                BillingClient.ProductType.INAPP
            }
            val queryParams = QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(cleanProductId)
                            .setProductType(productType)
                            .build(),
                    ),
                )
                .build()

            client.queryProductDetailsAsync(queryParams) { result, queryResult ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    emitOutcome(PlayBillingOutcome.Failed(userFriendlyError(result.responseCode)))
                    return@queryProductDetailsAsync
                }
                val details = queryResult.productDetailsList.firstOrNull()
                if (details == null) {
                    emitOutcome(
                        PlayBillingOutcome.Failed(
                            "This plan is currently unavailable on Google Play. Please try Razorpay or check again soon.",
                        ),
                    )
                    return@queryProductDetailsAsync
                }

                val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                if (isSubscription) {
                    val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                    if (offerToken.isNullOrBlank()) {
                        emitOutcome(
                            PlayBillingOutcome.Failed(
                                "This subscription plan has no active Google Play offer yet. Please try Razorpay.",
                            ),
                        )
                        return@queryProductDetailsAsync
                    }
                    productParamsBuilder.setOfferToken(offerToken)
                }

                val flowBuilder = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                if (accountId.isNotBlank()) {
                    flowBuilder.setObfuscatedAccountId(accountId.take(64))
                }

                activity.runOnUiThread {
                    val launchResult = client.launchBillingFlow(activity, flowBuilder.build())
                    if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                        emitOutcome(PlayBillingOutcome.Failed(userFriendlyError(launchResult.responseCode)))
                    }
                }
            }
        }

        if (client.isReady) {
            proceedQuery()
        } else {
            client.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            proceedQuery()
                        } else {
                            emitOutcome(PlayBillingOutcome.Failed(userFriendlyError(billingResult.responseCode)))
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        // enableAutoServiceReconnection() handles retries automatically
                        FasynqEventLogger.warn(TAG, "Play Billing service disconnected temporarily.")
                    }
                },
            )
        }
    }

    private fun handlePurchasesUpdated(
        appContext: Context,
        billingResult: BillingResult,
        purchases: List<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val purchase = purchases?.firstOrNull()
                if (purchase == null) {
                    emitOutcome(PlayBillingOutcome.Failed("No purchase details returned by Google Play."))
                    return
                }
                when (purchase.purchaseState) {
                    Purchase.PurchaseState.PURCHASED -> {
                        val rawRef = (purchase.orderId ?: purchase.purchaseToken)
                            .replace(Regex("[^A-Za-z0-9]"), "")
                            .take(28)
                            .ifBlank { System.currentTimeMillis().toString() }
                        val productId = purchase.products.firstOrNull().orEmpty()
                        val formattedPaymentId = "pay_gplay_$rawRef"
                        if (!purchase.isAcknowledged) {
                            val ackParams = AcknowledgePurchaseParams.newBuilder()
                                .setPurchaseToken(purchase.purchaseToken)
                                .build()
                            getOrCreateClient(appContext).acknowledgePurchase(ackParams) { ackRes ->
                                if (ackRes.responseCode != BillingClient.BillingResponseCode.OK) {
                                    FasynqEventLogger.warn(TAG, "Acknowledge warning: ${ackRes.debugMessage}")
                                }
                            }
                        }
                        emitOutcome(
                            PlayBillingOutcome.Success(
                                paymentId = formattedPaymentId,
                                purchaseToken = purchase.purchaseToken,
                                productId = productId,
                            ),
                        )
                    }
                    Purchase.PurchaseState.PENDING -> {
                        emitOutcome(
                            PlayBillingOutcome.Pending(
                                "Your Google Play payment is pending confirmation. Access unlocks automatically once approved.",
                            ),
                        )
                    }
                    else -> {
                        emitOutcome(PlayBillingOutcome.Cancelled)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                emitOutcome(PlayBillingOutcome.Cancelled)
            }
            else -> {
                emitOutcome(PlayBillingOutcome.Failed(userFriendlyError(billingResult.responseCode)))
            }
        }
    }

    private fun emitOutcome(outcome: PlayBillingOutcome) {
        activeCallback.getAndSet(null)?.invoke(outcome)
    }

    private fun userFriendlyError(code: Int): String = when (code) {
        BillingClient.BillingResponseCode.USER_CANCELED ->
            "Payment cancelled."
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
            "Google Play billing isn't available on this device. Please use Razorpay instead."
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.NETWORK_ERROR,
        -> "Couldn't reach Google Play. Check your internet connection and try again."
        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
            "This plan isn't available on Google Play right now. Please try Razorpay."
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED ->
            "You already own this item on Google Play."
        else ->
            "Payment couldn't be completed through Google Play. Please try Razorpay instead."
    }

    fun release() {
        activeCallback.set(null)
        runCatching { billingClient?.endConnection() }
        billingClient = null
    }
}
