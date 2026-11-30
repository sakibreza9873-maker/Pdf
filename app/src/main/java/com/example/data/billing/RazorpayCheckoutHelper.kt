package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.razorpay.Checkout
import org.json.JSONObject

/**
 * Native Razorpay Android SDK (com.razorpay:checkout:1.6.41) & Pending Subscription Email Report helper.
 *
 * Security boundary:
 * - Uses ONLY the public Razorpay Key ID (rzp_test_... or rzp_live_...) configured in Admin Panel.
 * - Razorpay Secret Key is NEVER stored or referenced in Android or frontend code; payment
 *   signature HMAC-SHA256 verification happens strictly server-side / via Admin review.
 */
object RazorpayCheckoutHelper {

    private val KEY_PATTERN = Regex("^rzp_(test|live)_[A-Za-z0-9]{10,40}$")
    private val EMAIL_PATTERN = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun preload(context: Context) {
        runCatching {
            Checkout.preload(context.applicationContext)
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

    fun validateCheckoutReady(
        razorpayKeyId: String,
        paymentMode: String,
        amountPaise: Long,
        subscriptionEnabled: Boolean,
    ): Result<String> {
        if (!subscriptionEnabled) {
            return Result.failure(
                IllegalStateException("Subscriptions are currently turned OFF by the admin. Continue using Fasynq free with ads."),
            )
        }
        val cleanKey = razorpayKeyId.trim()
        if (!isValidPublicKeyId(cleanKey)) {
            return Result.failure(
                IllegalArgumentException(
                    "Invalid or missing Razorpay Key ID. Configure a valid rzp_test_... or rzp_live_... Key ID in the Admin Panel.",
                ),
            )
        }
        if (paymentMode == "LIVE" && cleanKey.startsWith("rzp_test_")) {
            return Result.failure(
                IllegalArgumentException(
                    "Razorpay Mode is LIVE but a Test Key ID (rzp_test_...) is configured. Switch Mode to TEST or enter your Live Key ID in Admin Panel.",
                ),
            )
        }
        if (paymentMode == "TEST" && cleanKey.startsWith("rzp_live_")) {
            return Result.failure(
                IllegalArgumentException(
                    "Razorpay Mode is TEST but a Live Key ID (rzp_live_...) is configured. Switch Mode to LIVE or enter your Test Key ID in Admin Panel.",
                ),
            )
        }
        if (amountPaise < 100L) {
            return Result.failure(
                IllegalArgumentException("Plan total must be at least ₹1.00 (100 paise) for Razorpay checkout."),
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
    ): JSONObject {
        val safeAmount = amountPaise.coerceAtLeast(100L)
        val cleanPlanName = planName.trim().ifBlank { "Fasynq Pro Plan" }.take(60)
        val cleanSubId = subscriptionId.trim().ifBlank { "FSQSUB" }.take(40)
        val cleanName = userName.trim().replace(Regex("[\\r\\n]"), " ").take(50)
        val cleanEmail = userEmail.trim().take(120).takeIf { EMAIL_PATTERN.matches(it) }.orEmpty()

        return JSONObject().apply {
            put("key", keyId.trim())
            put("name", "Fasynq")
            put("description", "$cleanPlanName ($cleanSubId)")
            put("currency", "INR")
            put("amount", safeAmount)
            if (cleanName.isNotEmpty() || cleanEmail.isNotEmpty()) {
                put(
                    "prefill",
                    JSONObject().apply {
                        if (cleanName.isNotEmpty()) put("name", cleanName)
                        if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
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
            put(
                "modal",
                JSONObject().apply {
                    put("confirm_close", true)
                    put("backdropclose", false)
                    put("escape", true)
                },
            )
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
    ): Result<Unit> {
        val cleanKey = validateCheckoutReady(
            razorpayKeyId = razorpayKeyId,
            paymentMode = paymentMode,
            amountPaise = amountPaise,
            subscriptionEnabled = true,
        ).getOrElse { return Result.failure(it) }

        if (activity.isFinishing || activity.isDestroyed) {
            return Result.failure(IllegalStateException("Screen is closing. Please reopen and retry payment."))
        }
        return runCatching {
            val checkout = Checkout.getInstance(activity.applicationContext)
            checkout.setKeyID(cleanKey)
            runCatching { checkout.setImage(com.example.R.mipmap.ic_launcher) }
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
            )
            checkout.open(activity, options)
        }
    }

    fun extractReadableError(code: Int, rawResponse: String?): String {
        if (code == Checkout.PAYMENT_CANCELED) {
            return "Payment cancelled before completion. Tap Retry to try again."
        }
        if (code == Checkout.NETWORK_ERROR) {
            return "Network error during Razorpay checkout. Check your internet connection and tap Retry."
        }
        if (code == Checkout.INVALID_OPTIONS) {
            return "Invalid Razorpay checkout options. Verify the Key ID and Mode in Admin Panel."
        }
        if (code == Checkout.TLS_ERROR) {
            return "Secure connection (TLS) is required for payment. Please update WebView/Android System and retry."
        }
        if (code == Checkout.WEBVIEW_CREATION_FAILED) {
            return "Could not open in-app payment sheet. Ensure Android System WebView is enabled and retry."
        }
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
        return parsedDesc
            ?: rawResponse?.takeIf { it.isNotBlank() }?.take(160)
            ?: "Payment did not complete (code $code). Please retry."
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
