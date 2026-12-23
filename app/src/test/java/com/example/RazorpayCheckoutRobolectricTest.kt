package com.example

import com.example.core.FasynqEventLogger
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.RazorpayOrderClient
import com.example.data.billing.ServerPaymentVerification
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RazorpayCheckoutRobolectricTest {

    @Test
    fun buildsCleanRazorpayCheckoutOptionsWithOptionalOrderIdAndZeroAdaptiveIconLeak() {
        val withOrder = RazorpayCheckoutHelper.buildCheckoutOptions(
            keyId = "rzp_live_ZyXwVu98765432",
            paymentMode = "LIVE",
            amountPaise = 17582L,
            subscriptionId = "FSQSUB-20261130-ABC123",
            planId = "plan_30d",
            planName = "30 Days Pro",
            userName = "Test User",
            userEmail = "user@minesaf.in",
            fsqId = "FSQNOV9826",
            userContact = "+91 98765 43210",
            razorpayOrderId = "order_Abc12345XYZ",
        )
        assertEquals("order_Abc12345XYZ", withOrder.getString("order_id"))
        assertEquals("INR", withOrder.getString("currency"))
        assertEquals(17582L, withOrder.getLong("amount"))
        assertEquals(false, withOrder.getBoolean("send_sms_hash"))
        assertFalse(withOrder.has("modal"))
        assertEquals("+919876543210", withOrder.getJSONObject("prefill").getString("contact"))

        val withoutOrder = RazorpayCheckoutHelper.buildCheckoutOptions(
            keyId = "rzp_test_AbCdEf12345678",
            paymentMode = "TEST",
            amountPaise = 2900L,
            subscriptionId = "FSQSUB-20261130-DEF456",
            planId = "plan_7d",
            planName = "7 Days Pass",
            userName = "Test User",
            userEmail = "user@minesaf.in",
            fsqId = "FSQNOV9826",
            razorpayOrderId = "invalid-order-id",
        )
        assertFalse(withoutOrder.has("order_id"))
    }

    @Test
    fun masksKeysAndRecordsStructuredDiagnosticEvents() {
        assertEquals("rzp_live_****5432", FasynqEventLogger.maskKey("rzp_live_ZyXwVu98765432"))
        assertEquals("(empty)", FasynqEventLogger.maskKey(""))

        FasynqEventLogger.info("FasynqTest", "Checkout initialized cleanly")
        val logs = FasynqEventLogger.recentLogs()
        assertTrue(logs.any { it.contains("FasynqTest") && it.contains("Checkout initialized cleanly") })
    }

    @Test
    fun verifyCapturedPaymentOutcomeEnforcesServerVerificationAndRejectsInvalidCaptures() = runBlocking {
        // 1. Invalid payment id format is rejected immediately
        val invalidId = RazorpayOrderClient.verifyCapturedPaymentOutcome(
            backendUrl = "https://verify.minesaf.in",
            firebaseIdToken = "token123",
            referenceId = "FSQSUB-1",
            razorpayOrderId = "order_123456",
            razorpayPaymentId = "invalid_pay_id",
            razorpaySignature = "sig_abc",
        )
        assertTrue(invalidId is RazorpayOrderClient.PaymentVerificationOutcome.Rejected)

        // 2. Without backend URL, delegates to atomic repository confirmation instead of trusting raw UI callback
        val noBackend = RazorpayOrderClient.verifyCapturedPaymentOutcome(
            backendUrl = "",
            firebaseIdToken = "token123",
            referenceId = "FSQSUB-1",
            razorpayOrderId = "",
            razorpayPaymentId = "pay_Abc1234567",
            razorpaySignature = "",
        )
        assertTrue(noBackend is RazorpayOrderClient.PaymentVerificationOutcome.RequiresRepositoryConfirmation)

        // 3. With HTTPS backend URL, missing order/signature stays pending verification (never unlocks immediately)
        val missingSignature = RazorpayOrderClient.verifyCapturedPaymentOutcome(
            backendUrl = "https://verify.minesaf.in",
            firebaseIdToken = "token123",
            referenceId = "FSQSUB-1",
            razorpayOrderId = "order_123456",
            razorpayPaymentId = "pay_Abc1234567",
            razorpaySignature = "",
        )
        assertTrue(missingSignature is RazorpayOrderClient.PaymentVerificationOutcome.PendingVerification)

        // 4. Server failure or network error stays PendingVerification
        val networkError = RazorpayOrderClient.verifyCapturedPaymentOutcome(
            backendUrl = "https://verify.minesaf.in",
            firebaseIdToken = "token123",
            referenceId = "FSQSUB-1",
            razorpayOrderId = "order_123456",
            razorpayPaymentId = "pay_Abc1234567",
            razorpaySignature = "sig_valid",
            serverVerifier = { _, _, _, _, _, _ -> Result.failure(IllegalStateException("timeout")) },
        )
        assertTrue(networkError is RazorpayOrderClient.PaymentVerificationOutcome.PendingVerification)

        // 5. Server returns verified=false with FAILED status -> Rejected
        val serverRejected = RazorpayOrderClient.verifyCapturedPaymentOutcome(
            backendUrl = "https://verify.minesaf.in",
            firebaseIdToken = "token123",
            referenceId = "FSQSUB-1",
            razorpayOrderId = "order_123456",
            razorpayPaymentId = "pay_Abc1234567",
            razorpaySignature = "sig_tampered",
            serverVerifier = { _, _, _, _, _, _ ->
                Result.success(ServerPaymentVerification(verified = false, status = "FAILED", message = "Signature mismatch"))
            },
        )
        assertTrue(serverRejected is RazorpayOrderClient.PaymentVerificationOutcome.Rejected)

        // 6. Server returns verified=true -> Verified
        val serverVerified = RazorpayOrderClient.verifyCapturedPaymentOutcome(
            backendUrl = "https://verify.minesaf.in",
            firebaseIdToken = "token123",
            referenceId = "FSQSUB-1",
            razorpayOrderId = "order_123456",
            razorpayPaymentId = "pay_Abc1234567",
            razorpaySignature = "sig_valid",
            serverVerifier = { _, _, _, _, _, _ ->
                Result.success(ServerPaymentVerification(verified = true, status = "ACTIVE", message = "Verified"))
            },
        )
        assertTrue(serverVerified is RazorpayOrderClient.PaymentVerificationOutcome.Verified)
    }
}
