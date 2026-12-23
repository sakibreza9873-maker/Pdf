package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.FasynqEventLogger
import com.razorpay.Checkout
import org.json.JSONObject

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native Razorpay Android SDK (com.razorpay:checkout:1.6.41) & Pending Subscription Email Report helper.
 *
 * Security boundary:
 * - Uses ONLY the public Razorpay Key ID (rzp_test_... or rzp_live_...) configured in Admin Panel.
 * - Razorpay Key Secret lives strictly inside Admin-only Firestore vault (`admin_vault/razorpay`)
 *   and/or optional HTTPS backend; it is NEVER bundled in the APK or exposed to normal users.
 */
object RazorpayCheckoutHelper {

    private const val TAG = "FasynqCheckout"
    private val KEY_PATTERN = Regex("^rzp_(test|live)_[A-Za-z0-9]{10,40}$")
    private val ORDER_ID_PATTERN = Regex("^order_[A-Za-z0-9]{6,40}$")
    private val EMAIL_PATTERN = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val CONTACT_PATTERN = Regex("^(\\+?91)?[6-9][0-9]{9}$")
    private const val MAX_AMOUNT_PAISE = 100_000_000L // ₹10,00,000 ceiling
    private val preloadedOnce = AtomicBoolean(false)

    fun preloadIfNeeded(context: Context) {
        if (!preloadedOnce.compareAndSet(false, true)) return
        runCatching {
            Checkout.preload(context.applicationContext)
            FasynqEventLogger.info(TAG, "Preloaded Razorpay Checkout WebView assets.")
        }.onFailure { err ->
            preloadedOnce.set(false)
            FasynqEventLogger.warn(TAG, "Razorpay preload skipped", err)
        }
    }

    fun clearStaleSession(context: Context) {
        preloadedOnce.set(false)
        runCatching {
            Checkout.clearUserData(context.applicationContext)
            FasynqEventLogger.info(TAG, "Cleared cached Razorpay Checkout session state.")
        }.onFailure { err ->
            FasynqEventLogger.warn(TAG, "Razorpay clearUserData skipped", err)
        }
    }

    fun isValidPublicKeyId(keyId: String): Boolean {
        val trimmed = keyId.trim()
        if (!KEY_PATTERN.matches(trimmed)) return false
        val lower = trimmed.lowercase()
        if (lower.contains("xxxx") || lower.contains("example") || lower.contains("sample") || lower.contains("your_key")) {
            return false
        }
        return true
    }

    fun sanitizeContact(rawContact: String): String {
        val digitsOnly = rawContact.trim().replace(Regex("[\\s()-]"), "")
        if (digitsOnly.isEmpty()) return ""
        return digitsOnly.takeIf { CONTACT_PATTERN.matches(it) }.orEmpty()
    }

    fun validateCheckoutReady(
        razorpayKeyId: String,
        paymentMode: String,
        amountPaise: Long,
        subscriptionEnabled: Boolean,
        @Suppress("UNUSED_PARAMETER") secretConfigured: Boolean = true,
    ): Result<String> {
        if (!subscriptionEnabled) {
            return Result.failure(
                IllegalStateException("Subscriptions are currently turned OFF by the admin. Continue using Fasynq free with ads."),
            )
        }
        val cleanKey = razorpayKeyId.trim()
        if (!isValidPublicKeyId(cleanKey)) {
            FasynqEventLogger.warn(TAG, "Checkout blocked: missing or malformed public Razorpay Key ID.")
            return Result.failure(
                IllegalArgumentException(
                    "Payments are temporarily unavailable. Please try again later or contact support.",
                ),
            )
        }
        if (paymentMode == "LIVE" && cleanKey.startsWith("rzp_test_")) {
            FasynqEventLogger.warn(TAG, "Checkout blocked: LIVE mode mismatch with configured Key ID.")
            return Result.failure(
                IllegalArgumentException(
                    "Payments are temporarily unavailable. Please try again later or contact support.",
                ),
            )
        }
        if (paymentMode == "TEST" && cleanKey.startsWith("rzp_live_")) {
            FasynqEventLogger.warn(TAG, "Checkout blocked: mode mismatch with configured Key ID.")
            return Result.failure(
                IllegalArgumentException(
                    "Payments are temporarily unavailable. Please try again later or contact support.",
                ),
            )
        }
        if (amountPaise < 100L || amountPaise > MAX_AMOUNT_PAISE) {
            return Result.failure(
                IllegalArgumentException("Order total must be between ₹1.00 and ₹10,00,000 for Razorpay checkout."),
            )
        }
        return Result.success(cleanKey)
    }

    fun buildCheckoutOptions(
        keyId: String,
        paymentMode: String,
        amountPaise: Long,
        subscriptionId: String,
        planId: String,
        planName: String,
        userName: String,
        userEmail: String,
        fsqId: String,
        userContact: String = "",
        razorpayOrderId: String = "",
    ): JSONObject {
        val safeAmount = amountPaise.coerceIn(100L, MAX_AMOUNT_PAISE)
        val cleanPlanName = planName.trim().ifBlank { "Fasynq Pro Plan" }.take(60)
        val cleanSubId = subscriptionId.trim().ifBlank { "FSQSUB" }.take(40)
        val cleanName = userName.trim().replace(Regex("[\\r\\n]"), " ").take(50)
        val cleanEmail = userEmail.trim().take(120).takeIf { EMAIL_PATTERN.matches(it) }.orEmpty()
        val cleanContact = sanitizeContact(userContact)
        val cleanOrderId = razorpayOrderId.trim().takeIf { ORDER_ID_PATTERN.matches(it) }.orEmpty()

        return JSONObject().apply {
            put("key", keyId.trim())
            put("name", "Fasynq")
            put("description", "$cleanPlanName ($cleanSubId)")
            put("currency", "INR")
            put("amount", safeAmount)
            if (cleanOrderId.isNotEmpty()) {
                put("order_id", cleanOrderId)
            }
            if (cleanName.isNotEmpty() || cleanEmail.isNotEmpty() || cleanContact.isNotEmpty()) {
                put(
                    "prefill",
                    JSONObject().apply {
                        if (cleanName.isNotEmpty()) put("name", cleanName)
                        if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                        if (cleanContact.isNotEmpty()) put("contact", cleanContact)
                    },
                )
            }
            put(
                "notes",
                JSONObject().apply {
                    put("subscription_id", cleanSubId)
                    put("plan_id", planId.trim().ifBlank { "plan" }.take(40))
                    put("plan_name", cleanPlanName)
                    if (fsqId.isNotBlank()) put("fsq_id", fsqId.trim().take(24))
                    put("payment_mode", paymentMode.trim().ifBlank { "TEST" })
                },
            )
            put("send_sms_hash", false)
            put(
                "retry",
                JSONObject().apply {
                    put("enabled", true)
                    put("max_count", 3)
                },
            )
            put(
                "theme",
                JSONObject().apply {
                    put("color", "#14B8A6")
                },
            )
        }
    }

    fun openNativeCheckout(
        activity: Activity,
        razorpayKeyId: String,
        paymentMode: String,
        amountPaise: Long,
        subscriptionId: String,
        planId: String,
        planName: String,
        userName: String,
        userEmail: String,
        fsqId: String,
        userContact: String = "",
        razorpayOrderId: String = "",
        secretConfigured: Boolean = true,
    ): Result<Unit> {
        val cleanKey = validateCheckoutReady(
            razorpayKeyId = razorpayKeyId,
            paymentMode = paymentMode,
            amountPaise = amountPaise,
            subscriptionEnabled = true,
            secretConfigured = secretConfigured,
        ).getOrElse { err ->
            FasynqEventLogger.warn(TAG, "Checkout blocked by validation for $subscriptionId: ${err.message}")
            return Result.failure(err)
        }

        if (activity.isFinishing || activity.isDestroyed) {
            FasynqEventLogger.warn(TAG, "Checkout aborted: host Activity is finishing/destroyed.")
            return Result.failure(IllegalStateException("Screen is closing. Please reopen and retry payment."))
        }
        return runCatching {
            // Always create a fresh Checkout instance per transaction (official Razorpay SDK pattern).
            // Omit adaptive-icon XML setImage() so Base64 drawable decoding never corrupts WebView options.
            val checkout = Checkout()
            checkout.setKeyID(cleanKey)
            checkout.setFullScreenDisable(false)
            val options = buildCheckoutOptions(
                keyId = cleanKey,
                paymentMode = paymentMode,
                amountPaise = amountPaise,
                subscriptionId = subscriptionId,
                planId = planId,
                planName = planName,
                userName = userName,
                userEmail = userEmail,
                fsqId = fsqId,
                userContact = userContact,
                razorpayOrderId = razorpayOrderId,
            )
            FasynqEventLogger.info(
                TAG,
                "Opening native Checkout sub=$subscriptionId mode=$paymentMode key=${FasynqEventLogger.maskKey(cleanKey)} paise=$amountPaise hasOrder=${options.has("order_id")}",
            )
            checkout.open(activity, options)
        }.onFailure { err ->
            FasynqEventLogger.error(TAG, "checkout.open threw exception for $subscriptionId", err)
        }
    }

    fun extractReadableError(code: Int, rawResponse: String?): String {
        val readable = when (code) {
            Checkout.PAYMENT_CANCELED ->
                "Payment cancelled before completion. Tap Retry to try again."
            Checkout.NETWORK_ERROR ->
                "Network error during Razorpay checkout. Check your internet connection and tap Retry."
            Checkout.INVALID_OPTIONS ->
                "Unable to open payment sheet right now. Please try again or contact support."
            Checkout.TLS_ERROR ->
                "Secure connection (TLS) is required for payment. Please update WebView/Android System and retry."
            Checkout.WEBVIEW_CREATION_FAILED ->
                "Could not open in-app payment sheet. Ensure Android System WebView is enabled and retry."
            else -> {
                val parsedDesc = rawResponse
                    ?.trim()
                    ?.takeIf { it.startsWith("{") }
                    ?.let { jsonStr ->
                        runCatching {
                            val root = JSONObject(jsonStr)
                            val err = root.optJSONObject("error")
                            err?.optString("description")?.takeIf { it.isNotBlank() }
                                ?: err?.optString("reason")?.takeIf { it.isNotBlank() }
                                ?: root.optString("description").takeIf { it.isNotBlank() }
                        }.getOrNull()
                    }
                parsedDesc
                    ?: rawResponse?.takeIf { it.isNotBlank() }?.take(160)
                    ?: "Payment did not complete (code $code). Please retry."
            }
        }
        FasynqEventLogger.warn(TAG, "Razorpay error code=$code detail=$readable raw=${rawResponse?.take(180).orEmpty()}")
        return readable
    }

    fun buildPendingIssueEmailIntent(
        supportEmail: String,
        subscriptionId: String,
        fsqId: String,
        userUid: String,
        userEmail: String,
        planName: String,
        totalPayableInr: Double,
    ): Intent {
        val safeSupportEmail = supportEmail.trim().ifBlank { "support@minesaf.in" }
        val subject = "Fasynq Pending Subscription Report - $subscriptionId"
        val body = buildString {
            appendLine("Hello Fasynq Support Team,")
            appendLine()
            appendLine("My subscription payment is currently showing as Pending. Please review and verify it.")
            appendLine()
            appendLine("Subscription ID: $subscriptionId")
            appendLine("Fasynq User ID: ${fsqId.ifBlank { "Not assigned" }}")
            appendLine("Account UID: $userUid")
            appendLine("User Email: ${userEmail.ifBlank { "Not provided" }}")
            appendLine("Plan: $planName (${SubscriptionBillingEngine.formatInr(totalPayableInr)})")
            appendLine()
            appendLine("IMPORTANT: I have attached my bank / UPI payment screenshot to this email for verification.")
        }

        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(safeSupportEmail)}" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}",
        )
        return Intent(Intent.ACTION_SENDTO, mailtoUri)
    }

    fun launchPendingIssueEmail(
        context: Context,
        supportEmail: String,
        subscriptionId: String,
        fsqId: String,
        userUid: String,
        userEmail: String,
        planName: String,
        totalPayableInr: Double,
    ): Boolean {
        val intent = buildPendingIssueEmailIntent(
            supportEmail = supportEmail,
            subscriptionId = subscriptionId,
            fsqId = fsqId,
            userUid = userUid,
            userEmail = userEmail,
            planName = planName,
            totalPayableInr = totalPayableInr,
        )
        return runCatching {
            context.startActivity(Intent.createChooser(intent, "Send Payment Issue Report"))
            true
        }.getOrDefault(false)
    }
}
