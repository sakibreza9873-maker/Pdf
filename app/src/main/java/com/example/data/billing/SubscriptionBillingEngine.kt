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

data class PromoCodeConfig(
    val code: String,
    val discountType: String = "PERCENT", // "PERCENT" or "FLAT"
    val discountValue: Double = 0.0,
    val minOrderInr: Double = 0.0,
    val expiresAtMs: Long = 0L,
    val isEnabled: Boolean = true,
    val label: String = "",
    val occasionTheme: String = "DEFAULT",
    val bannerTitle: String = "",
    val promoPurpose: String = "",
    val bannerImageUrl: String = "",
) {
    fun formatFullOfferLabel(): String {
        val core = if (discountType.equals("FLAT", ignoreCase = true)) {
            "${SubscriptionBillingEngine.formatInr(discountValue)} FLAT OFF"
        } else {
            val pct = if (discountValue % 1.0 == 0.0) discountValue.toInt().toString() else String.format(Locale.US, "%.1f", discountValue)
            "$pct% OFF"
        }
        return buildString {
            append(core)
            append(" on Subscriptions")
            if (minOrderInr > 0.0) {
                append(" above ${SubscriptionBillingEngine.formatInr(minOrderInr)}")
            }
        }
    }
}

data class FlashSaleConfig(
    val enabled: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val promoCode: String = "",
    val badgeText: String = "FLASH SALE",
    val endsAtMs: Long = 0L,
    val occasionTheme: String = "FLASH_SALE",
    val promoPurpose: String = "",
    val bannerImageUrl: String = "",
)

data class ReferralMilestoneTier(
    val targetReferrals: Int,
    val bonusInr: Double,
    val label: String,
)

data class ReferralLeaderboardEntry(
    val rank: Int,
    val displayName: String,
    val fsqId: String,
    val paidReferrals: Int,
    val earnedInr: Double,
)

data class BillingConfig(
    val plans: List<SubscriptionPlan> = DEFAULT_PLANS,
    val subscriptionEnabled: Boolean = true,
    val storeEnabled: Boolean = true,
    val gstPercent: Double = 18.0,
    val processingFeeInr: Double = 0.0,
    val razorpayEnabled: Boolean = true,
    val razorpayMode: String = "TEST",
    val razorpayKeyId: String = "",
    val razorpaySecretConfigured: Boolean = true,
    val razorpayBackendUrl: String = "",
    val playBillingEnabled: Boolean = true,
    val playProductId30d: String = "",
    val playProductId3m: String = "",
    val playProductId1y: String = "",
    val playProductIdStoreDefault: String = "",
    val googlePayEnabled: Boolean = true,
    val googlePayUpiId: String = "",
    val googlePayMerchantName: String = "Fasynq",
    val videoBgStudioEnabled: Boolean = true,
    val supportEmail: String = "support@minesaf.in",
    val officialShareUrl: String = "https://minesaf.in/fasynq",
    val referralCommissionPercent: Double = 10.0,
    val referralEnabled: Boolean = true,
    val signupBonusInr: Double = 0.0,
    val commission30dInr: Double = 39.0,
    val commission3mInr: Double = 99.0,
    val commission1yInr: Double = 159.0,
    val minVoucherInr: Double = 51.0,
    val minBankUpiInr: Double = 100.0,
    val minUsageDaysForWithdrawal: Int = 0,
    val withdrawalStartDay: Int = 25,
    val withdrawalEndDay: Int = 29,
    val withdrawalAllowedDays: String = "25,26,27,28,29",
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
    val promoCodes: List<PromoCodeConfig> = emptyList(),
    val flashSale: FlashSaleConfig = FlashSaleConfig(),
    val referralMilestones: List<ReferralMilestoneTier> = DEFAULT_MILESTONES,
    val referralLeaderboard: List<ReferralLeaderboardEntry> = emptyList(),
) {
    companion object {
        val DEFAULT_MILESTONES: List<ReferralMilestoneTier> = listOf(
            ReferralMilestoneTier(targetReferrals = 3, bonusInr = 25.0, label = "Rising Partner"),
            ReferralMilestoneTier(targetReferrals = 5, bonusInr = 50.0, label = "Pro Ambassador"),
            ReferralMilestoneTier(targetReferrals = 10, bonusInr = 150.0, label = "Elite Creator"),
        )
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
    val promoDiscountInr: Double = 0.0,
    val appliedPromoCode: String = "",
)

data class QueuedSubscriptionWindow(
    val startsAtMs: Long,
    val expiresAtMs: Long,
    val isQueued: Boolean,
)

object SubscriptionBillingEngine {

    private const val DAY_MS = 86_400_000L
    private const val ID_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun validatePromoCode(
        rawCode: String,
        plan: SubscriptionPlan,
        config: BillingConfig,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<PromoCodeConfig> {
        val normalized = rawCode.trim().uppercase(Locale.US)
        if (normalized.isEmpty()) return Result.failure(IllegalArgumentException("Enter a promo code."))
        val match = config.promoCodes.firstOrNull { it.code.equals(normalized, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Promo code \"$normalized\" not found."))
        if (!match.isEnabled) {
            return Result.failure(IllegalArgumentException("Promo code \"$normalized\" is currently inactive."))
        }
        if (match.expiresAtMs > 0L && match.expiresAtMs <= nowMs) {
            return Result.failure(IllegalArgumentException("Promo code \"$normalized\" has expired."))
        }
        if (plan.baseAmountInr < match.minOrderInr) {
            return Result.failure(IllegalArgumentException("Minimum plan amount ${formatInr(match.minOrderInr)} required for $normalized."))
        }
        return Result.success(match)
    }

    fun calculateBreakdown(
        plan: SubscriptionPlan,
        gstPercent: Double,
        processingFeeInr: Double,
        promoCode: PromoCodeConfig? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): BillingBreakdown {
        val rawBase = round2(plan.baseAmountInr.coerceAtLeast(0.0))
        val validPromo = promoCode?.takeIf {
            it.isEnabled && (it.expiresAtMs == 0L || it.expiresAtMs > nowMs) && rawBase >= it.minOrderInr
        }
        val promoDiscount = if (validPromo != null) {
            val rawOff = if (validPromo.discountType.equals("FLAT", ignoreCase = true)) {
                validPromo.discountValue
            } else {
                rawBase * (validPromo.discountValue.coerceIn(0.0, 95.0) / 100.0)
            }
            round2(rawOff.coerceIn(0.0, (rawBase - 1.0).coerceAtLeast(0.0)))
        } else {
            0.0
        }
        val base = round2((rawBase - promoDiscount).coerceAtLeast(1.0))
        val reference = round2(max(plan.referenceAmountInr, rawBase))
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
            promoDiscountInr = promoDiscount,
            appliedPromoCode = if (promoDiscount > 0.0) validPromo?.code.orEmpty() else "",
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

    const val MAX_ALLOWED_PLANS_PER_USER = 2

    data class UserPlanSlotStatus(
        val activePlan: SubscriptionRecord?,
        val backupPlan: SubscriptionRecord?,
        val unexpiredPlans: List<SubscriptionRecord>,
        val maxAllowed: Int = MAX_ALLOWED_PLANS_PER_USER
    ) {
        val usedSlots: Int get() = unexpiredPlans.size.coerceAtMost(maxAllowed)
        val canPurchaseAnotherPlan: Boolean get() = unexpiredPlans.size < maxAllowed
        val nextPurchaseSlotLabel: String
            get() = when {
                activePlan == null -> "Slot 1 · Active Plan"
                backupPlan == null -> "Slot 2 · Backup Plan"
                else -> "Limit Reached (2/2 Plans)"
            }

        fun slotLabelFor(subscriptionId: String): String? {
            if (subscriptionId.isBlank()) return null
            val activeId = activePlan?.subscriptionId?.ifBlank { activePlan.id }
            val backupId = backupPlan?.subscriptionId?.ifBlank { backupPlan.id }
            return when (subscriptionId) {
                activeId, activePlan?.id -> "SLOT 1 · ACTIVE PLAN"
                backupId, backupPlan?.id -> "SLOT 2 · BACKUP PLAN"
                else -> null
            }
        }
    }

    /**
     * Enforces the strict 2-plan security rule per user:
     * - Slot 1: Active Plan (currently running unexpired plan)
     * - Slot 2: Backup Plan (queued or secondary unexpired plan that starts after Slot 1)
     */
    fun resolvePlanSlots(
        subscriptions: List<SubscriptionRecord>,
        nowMs: Long = System.currentTimeMillis()
    ): UserPlanSlotStatus {
        val validStatuses = setOf("ACTIVE", "GRANTED", "QUEUED", "SUCCESS", "SUCCESSFUL")
        val unexpired = subscriptions
            .filter { sub ->
                sub.status.uppercase(Locale.US) in validStatuses &&
                    (sub.expiresAtMs == 0L || sub.expiresAtMs > nowMs)
            }
            .sortedWith(
                compareBy<SubscriptionRecord> {
                    if (it.startsAtMs > 0L) it.startsAtMs else (it.createdAt?.toDate()?.time ?: 0L)
                }.thenBy { it.expiresAtMs }
            )

        val slot1 = unexpired.getOrNull(0)
        val slot2 = unexpired.getOrNull(1)
        return UserPlanSlotStatus(
            activePlan = slot1,
            backupPlan = slot2,
            unexpiredPlans = unexpired,
            maxAllowed = MAX_ALLOWED_PLANS_PER_USER
        )
    }

    const val RECEIPT_RETENTION_DAYS = 40L
    const val RECEIPT_RETENTION_MS = RECEIPT_RETENTION_DAYS * DAY_MS

    fun recordTimestampMs(sub: SubscriptionRecord): Long {
        val createdMs = sub.createdAt?.toDate()?.time ?: 0L
        return when {
            createdMs > 0L -> createdMs
            sub.startsAtMs > 0L -> sub.startsAtMs
            else -> 0L
        }
    }

    fun isReceiptWithin40Days(
        sub: SubscriptionRecord,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        val ts = recordTimestampMs(sub)
        if (ts <= 0L) return true
        return (nowMs - ts) < RECEIPT_RETENTION_MS
    }

    fun daysUntilReceiptAutoDelete(
        sub: SubscriptionRecord,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        val ts = recordTimestampMs(sub)
        if (ts <= 0L) return RECEIPT_RETENTION_DAYS.toInt()
        val elapsedMs = (nowMs - ts).coerceAtLeast(0L)
        val remainingMs = (RECEIPT_RETENTION_MS - elapsedMs).coerceAtLeast(0L)
        return ((remainingMs + DAY_MS - 1L) / DAY_MS).toInt().coerceIn(0, RECEIPT_RETENTION_DAYS.toInt())
    }

    fun filterReceiptsWithin40Days(
        subscriptions: List<SubscriptionRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<SubscriptionRecord> = subscriptions.filter { isReceiptWithin40Days(it, nowMs) }

    fun canPurgeExpiredReceiptFromCloud(
        sub: SubscriptionRecord,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (isReceiptWithin40Days(sub, nowMs)) return false
        val inactiveStatus = sub.status.uppercase(Locale.US) in setOf("PENDING", "CANCELLED", "FAILED", "INVALID")
        val expiredPlan = sub.expiresAtMs in 1L until nowMs
        return inactiveStatus || expiredPlan
    }

    fun formatEpochDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        return runCatching {
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
            sdf.format(java.util.Date(epochMs))
        }.getOrDefault("—")
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
