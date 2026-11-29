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

    fun preload(context: Context) {
        runCatching {
            Checkout.preload(context.applicationContext)
        }
    }

    fun isValidPublicKeyId(keyId: String): Boolean {
        val trimmed = keyId.trim()
        return (trimmed.startsWith("rzp_test_") || trimmed.startsWith("rzp_live_")) && trimmed.length >= 14
    }

    fun buildCheckoutOptions(
        paymentMode: String,
        amountPaise: Long,
        subscriptionId: String,
        planName: String,
        userName: String,
        userEmail: String,
        fsqId: String,
    ): JSONObject {
        val safeAmount = amountPaise.coerceAtLeast(100L)
        return JSONObject().apply {
            put("name", "Fasynq · Minesaf.in")
            put("description", "$planName ($subscriptionId)")
            put("currency", "INR")
            put("amount", safeAmount)
            put("send_sms_hash", true)
            put(
                "prefill",
                JSONObject().apply {
                    val cleanName = userName.trim().take(60)
                    val cleanEmail = userEmail.trim().take(120)
                    if (cleanName.isNotEmpty()) put("name", cleanName)
                    if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                },
            )
            put(
                "notes",
                JSONObject().apply {
                    put("subscription_id", subscriptionId)
                    put("fsq_id", fsqId)
                    put("payment_mode", paymentMode)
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
        planName: String,
        userName: String,
        userEmail: String,
        fsqId: String,
    ): Result<Unit> {
        val cleanKey = razorpayKeyId.trim()
        if (!isValidPublicKeyId(cleanKey)) {
            return Result.failure(
                IllegalArgumentException(
                    "Invalid Razorpay Public Key ID. Set a valid rzp_test_... or rzp_live_... Key ID in the Admin Panel.",
                ),
            )
        }
        return runCatching {
            val checkout = Checkout()
            checkout.setKeyID(cleanKey)
            val options = buildCheckoutOptions(
                paymentMode = paymentMode,
                amountPaise = amountPaise,
                subscriptionId = subscriptionId,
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
            return "Payment cancelled. Your pending order ($code) remains in Subscription History if you need support."
        }
        if (code == Checkout.NETWORK_ERROR) {
            return "Network error during Razorpay checkout. Please check your internet connection and retry."
        }
        if (code == Checkout.INVALID_OPTIONS) {
            return "Razorpay checkout options are invalid. Verify the public Key ID in Admin Panel."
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
            ?: "Payment did not complete (code $code)."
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
