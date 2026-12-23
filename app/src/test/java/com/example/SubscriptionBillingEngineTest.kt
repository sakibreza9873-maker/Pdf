package com.example

import com.example.data.billing.BillingConfig
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.RazorpayOrderClient
import com.example.data.billing.SubscriptionBillingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SubscriptionBillingEngineTest {

    @Test
    fun calculatesDynamicBillingWithGstSavingsAndProcessingFee() {
        val plan30d = BillingConfig.DEFAULT_PLANS.first { it.planId == "plan_30d" }
        val breakdown = SubscriptionBillingEngine.calculateBreakdown(
            plan = plan30d,
            gstPercent = 18.0,
            processingFeeInr = 5.0,
        )
        assertEquals(149.0, breakdown.baseAmountInr, 0.001)
        assertEquals(25, breakdown.discountPercent)
        assertEquals(26.82, breakdown.gstAmountInr, 0.001)
        assertEquals(5.0, breakdown.processingFeeInr, 0.001)
        assertEquals(180.82, breakdown.totalPayableInr, 0.001)
        assertEquals(18082L, breakdown.totalPaise)
    }

    @Test
    fun queuesNextSubscriptionCleanlyAfterCurrentExpiration() {
        val now = 1_700_000_000_000L
        val activeExpiry = now + 5L * 86_400_000L
        val queued = SubscriptionBillingEngine.computeQueuedWindow(
            currentExpiresAtMs = activeExpiry,
            durationDays = 30,
            nowMs = now,
        )
        assertTrue(queued.isQueued)
        assertEquals(activeExpiry, queued.startsAtMs)
        assertEquals(activeExpiry + 30L * 86_400_000L, queued.expiresAtMs)

        val immediate = SubscriptionBillingEngine.computeQueuedWindow(
            currentExpiresAtMs = 0L,
            durationDays = 7,
            nowMs = now,
        )
        assertFalse(immediate.isQueued)
        assertEquals(now, immediate.startsAtMs)
        assertEquals(now + 7L * 86_400_000L, immediate.expiresAtMs)
    }

    @Test
    fun generatesValidFsqSubscriptionIdAndCountdown() {
        val subId = SubscriptionBillingEngine.generateSubscriptionId(
            nowMs = 1_795_824_000_000L,
            random = Random(42),
        )
        assertTrue(subId.startsWith("FSQSUB-"))
        assertTrue(subId.matches(Regex("^FSQSUB-[0-9]{8}-[A-Z0-9]{6}$")))

        val countdown = SubscriptionBillingEngine.formatCountdown(
            expiresAtMs = 1_000_000L + 90_061_000L,
            nowMs = 1_000_000L,
        )
        assertEquals("1d 01h 01m 01s", countdown)
    }

    @Test
    fun validatesPublicKeyIdModeMatchKillSwitchAndSecretConfigured() {
        assertTrue(RazorpayCheckoutHelper.isValidPublicKeyId("rzp_test_AbCdEf12345678"))
        assertTrue(RazorpayCheckoutHelper.isValidPublicKeyId("rzp_live_ZyXwVu98765432"))
        assertFalse(RazorpayCheckoutHelper.isValidPublicKeyId("rzp_test_xxxxxxxxxxxx"))
        assertFalse(RazorpayCheckoutHelper.isValidPublicKeyId("rzp_test_short"))
        assertFalse(RazorpayCheckoutHelper.isValidPublicKeyId(""))

        assertTrue(
            RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = "rzp_test_AbCdEf12345678",
                paymentMode = "TEST",
                amountPaise = 2900L,
                subscriptionEnabled = true,
                secretConfigured = true,
            ).isSuccess,
        )
        assertTrue(
            RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = "rzp_test_AbCdEf12345678",
                paymentMode = "TEST",
                amountPaise = 2900L,
                subscriptionEnabled = true,
                secretConfigured = false,
            ).isSuccess,
        )
        assertTrue(
            RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = "rzp_test_AbCdEf12345678",
                paymentMode = "LIVE",
                amountPaise = 2900L,
                subscriptionEnabled = true,
            ).isFailure,
        )
        assertTrue(
            RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = "rzp_live_ZyXwVu98765432",
                paymentMode = "LIVE",
                amountPaise = 2900L,
                subscriptionEnabled = false,
            ).isFailure,
        )
        assertTrue(
            RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = "rzp_test_AbCdEf12345678",
                paymentMode = "TEST",
                amountPaise = 50L,
                subscriptionEnabled = true,
            ).isFailure,
        )
        assertTrue(
            RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = "rzp_test_AbCdEf12345678",
                paymentMode = "TEST",
                amountPaise = 100_000_001L,
                subscriptionEnabled = true,
            ).isFailure,
        )
    }

    @Test
    fun validatesHttpsOrderBackendUrlsStrictly() {
        assertTrue(RazorpayOrderClient.isValidBackendUrl("https://us-central1-fasynq.cloudfunctions.net/razorpayApi"))
        assertFalse(RazorpayOrderClient.isValidBackendUrl("http://insecure.example.com/razorpayApi"))
        assertFalse(RazorpayOrderClient.isValidBackendUrl(""))
        assertFalse(RazorpayOrderClient.isValidBackendUrl("https://a"))
    }

    @Test
    fun sanitizesRazorpayPrefillContactCleanly() {
        assertEquals("+919876543210", RazorpayCheckoutHelper.sanitizeContact("+91 98765-43210"))
        assertEquals("9876543210", RazorpayCheckoutHelper.sanitizeContact("98765 43210"))
        assertEquals("", RazorpayCheckoutHelper.sanitizeContact("not-a-phone"))
    }
}
