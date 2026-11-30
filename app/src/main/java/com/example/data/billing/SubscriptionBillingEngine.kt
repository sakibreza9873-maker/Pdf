package com.example.data.billing

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

data class SubscriptionPlan(
    val planId: String,
    val name: String,
    val durationDays: Int,
    val baseAmountInr: Double,
    val referenceAmountInr: Double,
    val isFeatured: Boolean = false,
    val badgeText: String = "",
    val isEnabled: Boolean = true,
)

data class BillingConfig(
    val plans: List<SubscriptionPlan> = DEFAULT_PLANS,
    val subscriptionEnabled: Boolean = true,
    val gstPercent: Double = 18.0,
    val processingFeeInr: Double = 0.0,
    val razorpayMode: String = "TEST",
    val razorpayKeyId: String = "",
    val supportEmail: String = "support@minesaf.in",
    val officialShareUrl: String = "https://minesaf.in/fasynq",
    val signupBonusInr: Double = 10.0,
    val commission30dInr: Double = 39.0,
    val commission3mInr: Double = 99.0,
    val commission1yInr: Double = 159.0,
    val minVoucherInr: Double = 51.0,
    val minBankUpiInr: Double = 301.0,
    val minUsageDaysForWithdrawal: Int = 15,
    val adsEnabled: Boolean = true,
    val appOpenAdsEnabled: Boolean = true,
    val rewardedAdsEnabled: Boolean = true,
    val bannerAdsEnabled: Boolean = true,
    val interstitialAdsEnabled: Boolean = true,
    val nativeAdsEnabled: Boolean = true,
    val admobMode: String = "LIVE",
    val admobAppOpenId: String = "ca-app-pub-6456074893794695/5915151479",
    val admobRewardedId: String = "ca-app-pub-6456074893794695/5529952753",
    val admobBannerId: String = "",
    val admobInterstitialId: String = "",
    val admobNativeId: String = "",
    val rewardedGraceWindowMs: Long = 120_000L,
    val interstitialFrequencyClicks: Int = 2,
    val interstitialCooldownSec: Int = 45,
    val adDensityMode: String = "HIGH",
    val fcmSenderId: String = "1085136311581",
    val notificationApiAppId: String = "",
) {
    companion object {
        val DEFAULT_PLANS: List<SubscriptionPlan> = listOf(
            SubscriptionPlan(
                planId = "plan_7d",
                name = "7 Days Pass",
                durationDays = 7,
                baseAmountInr = 29.0,
                referenceAmountInr = 49.0,
                isFeatured = false,
                badgeText = "Starter",
            ),
            SubscriptionPlan(
                planId = "plan_30d",
                name = "30 Days Pro",
                durationDays = 30,
                baseAmountInr = 149.0,
                referenceAmountInr = 199.0,
                isFeatured = false,
                badgeText = "Popular",
            ),
            SubscriptionPlan(
                planId = "plan_90d",
                name = "3 Months Pro",
                durationDays = 90,
                baseAmountInr = 349.0,
                referenceAmountInr = 597.0,
                isFeatured = true,
                badgeText = "Most Chosen",
            ),
            SubscriptionPlan(
                planId = "plan_365d",
                name = "1 Year Pro",
                durationDays = 365,
                baseAmountInr = 999.0,
                referenceAmountInr = 1788.0,
                isFeatured = false,
                badgeText = "Best Value",
            ),
        )
    }
}

data class BillingBreakdown(
    val baseAmountInr: Double,
    val referenceAmountInr: Double,
    val discountPercent: Int,
    val savingsAmountInr: Double,
    val gstPercent: Double,
    val gstAmountInr: Double,
    val processingFeeInr: Double,
    val totalPayableInr: Double,
    val totalPaise: Long,
)

data class QueuedSubscriptionWindow(
    val startsAtMs: Long,
    val expiresAtMs: Long,
    val isQueued: Boolean,
)

object SubscriptionBillingEngine {

    private const val DAY_MS = 86_400_000L
    private const val ID_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun calculateBreakdown(
        plan: SubscriptionPlan,
        gstPercent: Double,
        processingFeeInr: Double,
    ): BillingBreakdown {
        val base = round2(plan.baseAmountInr.coerceAtLeast(0.0))
        val reference = round2(max(plan.referenceAmountInr, base))
        val savings = round2((reference - base).coerceAtLeast(0.0))
        val discountPct = if (reference > 0.0 && savings > 0.0) {
            ((savings / reference) * 100.0).roundToInt().coerceIn(0, 99)
        } else {
            0
        }
        val safeGstPct = gstPercent.coerceIn(0.0, 100.0)
        val gstAmount = round2(base * (safeGstPct / 100.0))
        val fee = round2(processingFeeInr.coerceAtLeast(0.0))
        val total = round2(base + gstAmount + fee)
        val totalPaise = (total * 100.0).roundToLong()

        return BillingBreakdown(
            baseAmountInr = base,
            referenceAmountInr = reference,
            discountPercent = discountPct,
            savingsAmountInr = savings,
            gstPercent = safeGstPct,
            gstAmountInr = gstAmount,
            processingFeeInr = fee,
            totalPayableInr = total,
            totalPaise = totalPaise,
        )
    }

    fun generateSubscriptionId(
        nowMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): String {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateStamp = formatter.format(Date(nowMs))
        val suffix = buildString(6) {
            repeat(6) {
                append(ID_ALPHABET[random.nextInt(ID_ALPHABET.length)])
            }
        }
        return "FSQSUB-$dateStamp-$suffix"
    }

    fun computeQueuedWindow(
        currentExpiresAtMs: Long,
        durationDays: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): QueuedSubscriptionWindow {
        val safeDays = durationDays.coerceAtLeast(1)
        val isQueued = currentExpiresAtMs > nowMs
        val startsAt = if (isQueued) currentExpiresAtMs else nowMs
        val expiresAt = startsAt + safeDays * DAY_MS
        return QueuedSubscriptionWindow(
            startsAtMs = startsAt,
            expiresAtMs = expiresAt,
            isQueued = isQueued,
        )
    }

    fun isSubscriptionActive(
        isAdFreeFlag: Boolean,
        subscriptionExpiresAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        return isAdFreeFlag && (subscriptionExpiresAtMs == 0L || subscriptionExpiresAtMs > nowMs)
    }

    fun formatCountdown(
        expiresAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val remaining = expiresAtMs - nowMs
        if (remaining <= 0L) return "Expired"
        val totalSeconds = remaining / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0) {
            String.format(Locale.US, "%dd %02dh %02dm %02ds", days, hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
        }
    }

    fun formatInr(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale.US, "₹%.0f", amount)
        } else {
            String.format(Locale.US, "₹%.2f", amount)
        }
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
