package com.example.data.billing

import com.example.core.FasynqEventLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ServerRazorpayOrder(
    val orderId: String,
    val amountPaise: Long,
    val currency: String = "INR",
)

data class ServerPaymentVerification(
    val verified: Boolean,
    val status: String,
    val message: String,
)

/**
 * Optional HTTPS Order & Signature Verification client for deployments where the Admin
 * configures a Cloud Function / Node verification backend URL in the Admin Console.
 *
 * Security boundary:
 * - Authenticates every request with the user's short-lived Firebase Auth ID Token.
 * - Razorpay Key Secret stays strictly on the server / Admin-only vault and NEVER touches the APK.
 */
object RazorpayOrderClient {

    private const val TAG = "FasynqOrderClient"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000

    fun isValidBackendUrl(url: String): Boolean {
        val clean = url.trim()
        return clean.startsWith("https://", ignoreCase = true) && clean.length >= 12
    }

    suspend fun createServerOrder(
        backendUrl: String,
        firebaseIdToken: String,
        subscriptionId: String,
        planId: String,
        amountPaise: Long,
    ): Result<ServerRazorpayOrder> = withContext(Dispatchers.IO) {
        val baseUrl = backendUrl.trim().trimEnd('/')
        if (!isValidBackendUrl(baseUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Backend URL must use HTTPS."))
        }
        runCatching {
            val endpoint = URL("$baseUrl/createOrder")
            val body = JSONObject().apply {
                put("subscriptionId", subscriptionId)
                put("planId", planId)
                put("amountPaise", amountPaise)
                put("currency", "INR")
            }
            val responseJson = postJson(endpoint, firebaseIdToken, body)
            val orderId = responseJson.optString("orderId").ifBlank {
                responseJson.optString("razorpayOrderId")
            }.trim()
            if (!orderId.startsWith("order_")) {
                val errMsg = responseJson.optString("error").ifBlank {
                    "Server did not return a valid Razorpay order_id."
                }
                error(errMsg)
            }
            val verifiedPaise = responseJson.optLong("amountPaise", amountPaise).coerceAtLeast(100L)
            FasynqEventLogger.info(TAG, "Created server Razorpay order=$orderId amountPaise=$verifiedPaise")
            ServerRazorpayOrder(
                orderId = orderId,
                amountPaise = verifiedPaise,
                currency = responseJson.optString("currency", "INR").ifBlank { "INR" },
            )
        }.onFailure { err ->
            FasynqEventLogger.warn(TAG, "createServerOrder failed for $subscriptionId", err)
        }
    }

    suspend fun verifyServerPayment(
        backendUrl: String,
        firebaseIdToken: String,
        subscriptionId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
    ): Result<ServerPaymentVerification> = withContext(Dispatchers.IO) {
        val baseUrl = backendUrl.trim().trimEnd('/')
        if (!isValidBackendUrl(baseUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Backend URL must use HTTPS."))
        }
        runCatching {
            val endpoint = URL("$baseUrl/verifyPayment")
            val body = JSONObject().apply {
                put("subscriptionId", subscriptionId)
                put("razorpayOrderId", razorpayOrderId)
                put("razorpayPaymentId", razorpayPaymentId)
                put("razorpaySignature", razorpaySignature)
            }
            val responseJson = postJson(endpoint, firebaseIdToken, body)
            val verified = responseJson.optBoolean("verified", false)
            val status = responseJson.optString("status", if (verified) "ACTIVE" else "PENDING")
            val msg = responseJson.optString("message").ifBlank {
                if (verified) "Payment signature verified & subscription activated." else "Verification pending."
            }
            FasynqEventLogger.info(TAG, "verifyServerPayment sub=$subscriptionId verified=$verified status=$status")
            ServerPaymentVerification(verified = verified, status = status, message = msg)
        }.onFailure { err ->
            FasynqEventLogger.warn(TAG, "verifyServerPayment failed for $subscriptionId", err)
        }
    }

    private fun postJson(url: URL, bearerToken: String, payload: JSONObject): JSONObject {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            if (bearerToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()
            val parsed = runCatching {
                if (text.trim().startsWith("{")) JSONObject(text) else JSONObject().put("raw", text)
            }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = parsed.optString("error").ifBlank {
                    parsed.optString("message").ifBlank { "HTTP $code from payment server" }
                }
                throw IllegalStateException(msg)
            }
            parsed
        } finally {
            conn.disconnect()
        }
    }

    sealed interface PaymentVerificationOutcome {
        data class Verified(val message: String) : PaymentVerificationOutcome
        data class PendingVerification(val reason: String) : PaymentVerificationOutcome
        data class Rejected(val reason: String) : PaymentVerificationOutcome
        data object RequiresRepositoryConfirmation : PaymentVerificationOutcome
    }

    suspend fun verifyCapturedPaymentOutcome(
        backendUrl: String,
        firebaseIdToken: String,
        referenceId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        serverVerifier: suspend (
            backendUrl: String,
            firebaseIdToken: String,
            subscriptionId: String,
            razorpayOrderId: String,
            razorpayPaymentId: String,
            razorpaySignature: String,
        ) -> Result<ServerPaymentVerification> = ::verifyServerPayment,
    ): PaymentVerificationOutcome {
        val cleanPaymentId = razorpayPaymentId.trim().take(80)
        if (!cleanPaymentId.matches(Regex("^pay_[A-Za-z0-9_]{6,40}$"))) {
            return PaymentVerificationOutcome.Rejected("Invalid payment reference ($cleanPaymentId).")
        }
        val cleanOrderId = razorpayOrderId.trim().take(80)
        val cleanSignature = razorpaySignature.trim().take(160)
        if (!isValidBackendUrl(backendUrl)) {
            return PaymentVerificationOutcome.RequiresRepositoryConfirmation
        }
        if (cleanOrderId.isBlank() || cleanSignature.isBlank()) {
            return PaymentVerificationOutcome.PendingVerification(
                "Payment captured ($cleanPaymentId), awaiting server order and signature confirmation.",
            )
        }
        if (firebaseIdToken.isBlank()) {
            return PaymentVerificationOutcome.PendingVerification(
                "Session expired while verifying payment ($cleanPaymentId). Please sign in again and check Receipts.",
            )
        }
        val serverResult = serverVerifier(
            backendUrl,
            firebaseIdToken,
            referenceId,
            cleanOrderId,
            cleanPaymentId,
            cleanSignature,
        )
        return serverResult.fold(
            onSuccess = { res ->
                if (res.verified) {
                    PaymentVerificationOutcome.Verified(res.message)
                } else if (res.status.equals("FAILED", ignoreCase = true) ||
                    res.status.equals("INVALID", ignoreCase = true)
                ) {
                    PaymentVerificationOutcome.Rejected(res.message)
                } else {
                    PaymentVerificationOutcome.PendingVerification(res.message)
                }
            },
            onFailure = { err ->
                PaymentVerificationOutcome.PendingVerification(
                    err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Network error while verifying payment ($cleanPaymentId). Check connection or retry verification in Receipts.",
                )
            },
        )
    }
}

