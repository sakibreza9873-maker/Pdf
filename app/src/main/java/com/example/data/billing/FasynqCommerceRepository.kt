package com.example.data.billing

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.account.UserAccount
import com.example.data.referral.ReferralStreakEngine
import com.example.data.referral.WithdrawalValidationResult
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val subscriptionId: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val userEmail: String = "",
    val planId: String = "",
    val planName: String = "",
    val durationDays: Int = 30,
    val baseAmountInr: Double = 0.0,
    val discountPercent: Double = 0.0,
    val gstPercent: Double = 18.0,
    val gstAmountInr: Double = 0.0,
    val processingFeeInr: Double = 0.0,
    val totalPayableInr: Double = 0.0,
    val currency: String = "INR",
    val paymentMode: String = "TEST",
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val razorpaySignature: String = "",
    val status: String = "PENDING",
    val failureReason: String = "",
    val startsAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerFsqId: String = "",
    val referrerName: String = "",
    val referredUid: String = "",
    val referredFsqId: String = "",
    val referredName: String = "",
    val referredEmail: String = "",
    val referralCode: String = "",
    val commissionPercent: Double = 10.0,
    val purchaseCount: Int = 0,
    val lastSubscriptionId: String = "",
    val lastPlanName: String = "",
    val lastCommissionInr: Double = 0.0,
    val signupBonusInr: Double = 0.0,
    val signupBonusStatus: String = "IN_PROCESS",
    val streakDays: Int = 0,
    val streakStatus: String = "IN_PROGRESS",
    val subscriptionCommissionInr: Double = 0.0,
    val eligibilityStartsAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val userEmail: String = "",
    val method: String = "GIFT_VOUCHER",
    val amountInr: Double = 0.0,
    val voucherBrand: String = "",
    val upiId: String = "",
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val accountHolderName: String = "",
    val status: String = "IN_PROCESS",
    val voucherCode: String = "",
    val voucherExpiryDate: String = "",
    val voucherPin: String = "",
    val utrNumber: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val audience: String = "ALL",
    val targetUserId: String = "",
    val targetFsqId: String = "",
    val createdByUid: String = "",
    val scheduledAtMs: Long = 0L,
    val campaignTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppLegalPage(
    @DocumentId val id: String = "",
    val pageId: String = "",
    val title: String = "",
    val content: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

class FasynqCommerceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val withdrawalInFlight = java.util.concurrent.atomic.AtomicBoolean(false)

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun Any?.asDoubleOrNull(): Double? = when (this) {
        is Number -> this.toDouble()
        is String -> this.trim().replace("₹", "").replace(",", "").toDoubleOrNull()
        else -> null
    }

    private fun Any?.asIntOrNull(): Int? = when (this) {
        is Number -> this.toInt()
        is String -> this.trim().replace(",", "").toDoubleOrNull()?.toInt()
        else -> null
    }

    private fun Any?.asLongOrNull(): Long? = when (this) {
        is Number -> this.toLong()
        is String -> this.trim().replace(",", "").toDoubleOrNull()?.toLong()
        else -> null
    }

    private fun Any?.asBooleanOrNull(): Boolean? = when (this) {
        is Boolean -> this
        is String -> when (this.trim().lowercase(Locale.US)) {
            "true", "1", "yes", "on" -> true
            "false", "0", "no", "off" -> false
            else -> null
        }
        else -> null
    }

    fun observeBillingConfig(): Flow<BillingConfig> = flow {
        requireUserId()
        emitAll(
            db.collection("app_config").document("billing")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) return@map BillingConfig()
                    val defaults = BillingConfig()
                    val rawPlans = snap.get("plans") as? List<*>
                    val parsedPlans = rawPlans?.mapNotNull { entry ->
                        val map = entry as? Map<*, *> ?: return@mapNotNull null
                        val planId = (map["planId"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: planId
                        val durationDays = map["durationDays"].asIntOrNull() ?: 30
                        val baseAmount = map["baseAmountInr"].asDoubleOrNull()
                            ?: map["priceInr"].asDoubleOrNull()
                            ?: map["amountInr"].asDoubleOrNull()
                            ?: 0.0
                        val refAmount = map["referenceAmountInr"].asDoubleOrNull() ?: baseAmount
                        val featured = map["isFeatured"].asBooleanOrNull() ?: false
                        val badge = (map["badgeText"] as? String)?.trim().orEmpty()
                        val enabled = map["isEnabled"].asBooleanOrNull() ?: true
                        SubscriptionPlan(
                            planId = planId,
                            name = name,
                            durationDays = durationDays.coerceAtLeast(1),
                            baseAmountInr = baseAmount.coerceAtLeast(0.0),
                            referenceAmountInr = refAmount.coerceAtLeast(baseAmount),
                            isFeatured = featured,
                            badgeText = badge,
                            isEnabled = enabled,
                        )
                    }?.filter { it.isEnabled }.orEmpty()

                    BillingConfig(
                        plans = parsedPlans.ifEmpty { defaults.plans },
                        subscriptionEnabled = snap.get("subscriptionEnabled").asBooleanOrNull() ?: defaults.subscriptionEnabled,
                        storeEnabled = snap.get("storeEnabled").asBooleanOrNull() ?: defaults.storeEnabled,
                        gstPercent = snap.get("gstPercent").asDoubleOrNull() ?: defaults.gstPercent,
                        processingFeeInr = snap.get("processingFeeInr").asDoubleOrNull() ?: defaults.processingFeeInr,
                        razorpayEnabled = snap.get("razorpayEnabled").asBooleanOrNull() ?: defaults.razorpayEnabled,
                        razorpayMode = (snap.getString("razorpayMode")?.takeIf { it in setOf("TEST", "LIVE") }) ?: defaults.razorpayMode,
                        razorpayKeyId = snap.getString("razorpayKeyId").orEmpty(),
                        razorpaySecretConfigured = snap.get("razorpaySecretConfigured").asBooleanOrNull() ?: true,
                        razorpayBackendUrl = snap.getString("razorpayBackendUrl").orEmpty(),
                        playBillingEnabled = snap.get("playBillingEnabled").asBooleanOrNull() ?: defaults.playBillingEnabled,
                        playProductId30d = snap.getString("playProductId30d").orEmpty().trim(),
                        playProductId3m = snap.getString("playProductId3m").orEmpty().trim(),
                        playProductId1y = snap.getString("playProductId1y").orEmpty().trim(),
                        playProductIdStoreDefault = snap.getString("playProductIdStoreDefault").orEmpty().trim(),
                        googlePayEnabled = snap.get("googlePayEnabled").asBooleanOrNull() ?: defaults.googlePayEnabled,
                        googlePayUpiId = snap.getString("googlePayUpiId").orEmpty().trim(),
                        googlePayMerchantName = snap.getString("googlePayMerchantName")?.trim()?.takeIf { it.isNotBlank() } ?: defaults.googlePayMerchantName,
                        videoBgStudioEnabled = snap.get("videoBgStudioEnabled").asBooleanOrNull() ?: defaults.videoBgStudioEnabled,
                        supportEmail = snap.getString("supportEmail")?.takeIf { it.isNotBlank() } ?: defaults.supportEmail,
                        officialShareUrl = snap.getString("officialShareUrl")?.takeIf { it.isNotBlank() } ?: defaults.officialShareUrl,
                        referralCommissionPercent = snap.get("referralCommissionPercent").asDoubleOrNull() ?: defaults.referralCommissionPercent,
                        referralEnabled = snap.get("referralEnabled").asBooleanOrNull() ?: defaults.referralEnabled,
                        signupBonusInr = snap.get("signupBonusInr").asDoubleOrNull() ?: defaults.signupBonusInr,
                        commission30dInr = snap.get("commission30dInr").asDoubleOrNull() ?: defaults.commission30dInr,
                        commission3mInr = snap.get("commission3mInr").asDoubleOrNull() ?: defaults.commission3mInr,
                        commission1yInr = snap.get("commission1yInr").asDoubleOrNull() ?: defaults.commission1yInr,
                        minVoucherInr = snap.get("minVoucherInr").asDoubleOrNull() ?: defaults.minVoucherInr,
                        minBankUpiInr = snap.get("minBankUpiInr").asDoubleOrNull() ?: defaults.minBankUpiInr,
                        minUsageDaysForWithdrawal = snap.get("minUsageDaysForWithdrawal").asIntOrNull()
                            ?: defaults.minUsageDaysForWithdrawal,
                        withdrawalStartDay = (snap.get("withdrawalStartDay").asIntOrNull() ?: defaults.withdrawalStartDay).coerceIn(1, 31),
                        withdrawalEndDay = (snap.get("withdrawalEndDay").asIntOrNull() ?: defaults.withdrawalEndDay).coerceIn(1, 31),
                        withdrawalAllowedDays = snap.getString("withdrawalAllowedDays")?.trim() ?: defaults.withdrawalAllowedDays,
                        adsEnabled = snap.get("adsEnabled").asBooleanOrNull() ?: defaults.adsEnabled,
                        appOpenAdsEnabled = snap.get("appOpenAdsEnabled").asBooleanOrNull() ?: defaults.appOpenAdsEnabled,
                        rewardedAdsEnabled = snap.get("rewardedAdsEnabled").asBooleanOrNull() ?: defaults.rewardedAdsEnabled,
                        bannerAdsEnabled = snap.get("bannerAdsEnabled").asBooleanOrNull() ?: defaults.bannerAdsEnabled,
                        interstitialAdsEnabled = snap.get("interstitialAdsEnabled").asBooleanOrNull() ?: defaults.interstitialAdsEnabled,
                        nativeAdsEnabled = snap.get("nativeAdsEnabled").asBooleanOrNull() ?: defaults.nativeAdsEnabled,
                        admobMode = (snap.getString("admobMode")?.takeIf { it in setOf("TEST", "LIVE") }) ?: defaults.admobMode,
                        admobAppOpenId = snap.getString("admobAppOpenId")?.takeIf { it.isNotBlank() } ?: defaults.admobAppOpenId,
                        admobRewardedId = snap.getString("admobRewardedId")?.takeIf { it.isNotBlank() } ?: defaults.admobRewardedId,
                        admobBannerId = snap.getString("admobBannerId").orEmpty(),
                        admobInterstitialId = snap.getString("admobInterstitialId").orEmpty(),
                        admobNativeId = snap.getString("admobNativeId").orEmpty(),
                        rewardedGraceWindowMs = (
                            snap.get("rewardedGraceWindowMs").asLongOrNull()
                                ?: snap.get("rewardedGraceWindowSec").asLongOrNull()?.times(1000L)
                                ?: defaults.rewardedGraceWindowMs
                            ).coerceIn(10_000L, 3_600_000L),
                        interstitialFrequencyClicks = snap.get("interstitialFrequencyClicks").asIntOrNull()?.coerceIn(1, 20)
                            ?: defaults.interstitialFrequencyClicks,
                        interstitialCooldownSec = snap.get("interstitialCooldownSec").asIntOrNull()?.coerceIn(15, 600)
                            ?: defaults.interstitialCooldownSec,
                        adDensityMode = (snap.getString("adDensityMode")?.uppercase(Locale.US)?.takeIf { it in setOf("LOW", "BALANCED", "HIGH") })
                            ?: defaults.adDensityMode,
                        fcmSenderId = snap.getString("fcmSenderId")?.takeIf { it.isNotBlank() } ?: defaults.fcmSenderId,
                        notificationApiAppId = snap.getString("notificationApiAppId").orEmpty(),
                        promoCodes = (snap.get("promoCodes") as? List<*>)?.mapNotNull { entry ->
                            val m = entry as? Map<*, *> ?: return@mapNotNull null
                            val code = (m["code"] as? String)?.trim()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            PromoCodeConfig(
                                code = code,
                                discountType = (m["discountType"] as? String)?.uppercase(Locale.US)?.takeIf { it in setOf("PERCENT", "FLAT") } ?: "PERCENT",
                                discountValue = m["discountValue"].asDoubleOrNull() ?: 0.0,
                                minOrderInr = (m["minOrderInr"] ?: m["minAmountInr"]).asDoubleOrNull() ?: 0.0,
                                expiresAtMs = m["expiresAtMs"].asLongOrNull() ?: 0L,
                                isEnabled = m["isEnabled"].asBooleanOrNull() ?: true,
                                label = ((m["label"] as? String) ?: (m["description"] as? String))?.trim().orEmpty(),
                                occasionTheme = (m["occasionTheme"] as? String)?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { "DEFAULT" },
                                bannerTitle = (m["bannerTitle"] as? String)?.trim().orEmpty(),
                                promoPurpose = (m["promoPurpose"] as? String)?.trim().orEmpty(),
                                bannerImageUrl = com.example.data.store.StoreUrlSanitizer
                                    .safeBannerImageSource(m["bannerImageUrl"] as? String)
                                    .orEmpty(),
                            )
                        }.orEmpty(),
                        flashSale = (snap.get("flashSale") as? Map<*, *>)?.let { fm ->
                            FlashSaleConfig(
                                enabled = fm["enabled"].asBooleanOrNull() ?: false,
                                title = (fm["title"] as? String)?.trim().orEmpty(),
                                subtitle = (fm["subtitle"] as? String)?.trim().orEmpty(),
                                promoCode = (fm["promoCode"] as? String)?.trim()?.uppercase(Locale.US).orEmpty(),
                                badgeText = (fm["badgeText"] as? String)?.trim()?.ifBlank { "FLASH SALE" } ?: "FLASH SALE",
                                endsAtMs = fm["endsAtMs"].asLongOrNull() ?: 0L,
                                occasionTheme = (fm["occasionTheme"] as? String)?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { "FLASH_SALE" },
                                promoPurpose = (fm["promoPurpose"] as? String)?.trim().orEmpty(),
                                bannerImageUrl = com.example.data.store.StoreUrlSanitizer
                                    .safeBannerImageSource(fm["bannerImageUrl"] as? String)
                                    .orEmpty(),
                            )
                        } ?: defaults.flashSale,
                        referralMilestones = (snap.get("referralMilestones") as? List<*>)?.mapNotNull { entry ->
                            val m = entry as? Map<*, *> ?: return@mapNotNull null
                            val target = m["targetReferrals"].asIntOrNull()?.coerceAtLeast(1) ?: return@mapNotNull null
                            val bonus = m["bonusInr"].asDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            val label = (m["label"] as? String)?.trim().orEmpty().ifBlank { "$target Referrals" }
                            ReferralMilestoneTier(target, bonus, label)
                        }?.takeIf { it.isNotEmpty() } ?: defaults.referralMilestones,
                        referralLeaderboard = (snap.get("referralLeaderboard") as? List<*>)?.mapIndexedNotNull { idx, entry ->
                            val m = entry as? Map<*, *> ?: return@mapIndexedNotNull null
                            val name = (m["displayName"] as? String)?.trim()?.ifBlank { "Partner" } ?: return@mapIndexedNotNull null
                            ReferralLeaderboardEntry(
                                rank = m["rank"].asIntOrNull() ?: (idx + 1),
                                displayName = name,
                                fsqId = (m["fsqId"] as? String)?.trim().orEmpty(),
                                paidReferrals = m["paidReferrals"].asIntOrNull() ?: 0,
                                earnedInr = m["earnedInr"].asDoubleOrNull() ?: 0.0,
                            )
                        }.orEmpty(),
                    )
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    (err as? Exception)?.let { handleFirestoreError(it, OperationType.GET, "app_config/billing") }
                    emit(BillingConfig())
                },
        )
    }

    fun observeAppPages(): Flow<Map<String, AppLegalPage>> = flow {
        requireUserId()
        emitAll(
            db.collection("app_pages")
                .snapshots()
                .map { snap ->
                    val merged = DEFAULT_LEGAL_PAGES.toMutableMap()
                    snap.toObjects(
                        AppLegalPage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).forEach { page ->
                        val key = page.pageId.ifBlank { page.id }
                        if (key.isNotBlank() && page.content.isNotBlank()) {
                            merged[key] = page.copy(pageId = key)
                        }
                    }
                    merged.toMap()
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    (err as? Exception)?.let { handleFirestoreError(it, OperationType.LIST, "app_pages") }
                    emit(DEFAULT_LEGAL_PAGES)
                },
        )
    }

    fun observeUserSubscriptions(userId: String): Flow<List<SubscriptionRecord>> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        emitAll(
            db.collection("subscriptions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SubscriptionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    (fsErr ?: err as? Exception)?.let { handleFirestoreError(it, OperationType.LIST, "subscriptions") }
                    emit(emptyList())
                },
        )
    }

    /**
     * Automatically deletes expired or inactive subscription receipts older than 40 days
     * from Firestore `/subscriptions/{subscriptionId}` while preserving active multi-month plans.
     */
    suspend fun purgeExpiredReceiptsOlderThan40Days(
        subscriptions: List<SubscriptionRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        val uid = auth.currentUser?.uid ?: return 0
        val toPurge = subscriptions.filter { sub ->
            sub.userId == uid && SubscriptionBillingEngine.canPurgeExpiredReceiptFromCloud(sub, nowMs)
        }
        if (toPurge.isEmpty()) return 0
        var deletedCount = 0
        for (sub in toPurge) {
            val docId = sub.subscriptionId.ifBlank { sub.id }
            if (docId.isBlank()) continue
            runCatching {
                db.collection("subscriptions").document(docId).delete().await()
                deletedCount++
            }
        }
        return deletedCount
    }

    fun observeUserReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReferralRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    (err as? Exception)?.let { handleFirestoreError(it, OperationType.LIST, "referrals") }
                    emit(emptyList())
                },
        )
    }

    fun observeMyReferralClaim(userId: String): Flow<ReferralRecord?> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        emitAll(
            db.collection("referrals").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            ReferralRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    emit(null)
                },
        )
    }

    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WithdrawalRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    (err as? Exception)?.let { handleFirestoreError(it, OperationType.LIST, "withdrawals") }
                    emit(emptyList())
                },
        )
    }

    fun observeNotifications(
        userId: String,
        isAdFree: Boolean,
        isExpiringPro: Boolean = false,
        isTopReferrer: Boolean = false,
    ): Flow<List<AppNotification>> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        val allowedBroadcast = buildList {
            add("ALL")
            add(if (isAdFree) "PAID" else "FREE")
            if (isExpiringPro) add("EXPIRING_PRO")
            if (isTopReferrer) add("TOP_REFERRERS")
        }
        val broadcastFlow = db.collection("notifications")
            .whereIn("audience", allowedBroadcast)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        val directFlow = db.collection("notifications")
            .whereEqualTo("audience", "SPECIFIC")
            .whereEqualTo("targetUserId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        emitAll(
            combine(broadcastFlow, directFlow) { broadcasts, directs ->
                val nowMs = System.currentTimeMillis()
                (broadcasts + directs)
                    .filter { it.scheduledAtMs == 0L || it.scheduledAtMs <= nowMs }
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            },
        )
    }

    suspend fun createPendingSubscription(
        account: UserAccount,
        plan: SubscriptionPlan,
        config: BillingConfig,
        subscriptionIdOverride: String = "",
        razorpayOrderId: String = "",
        appliedPromo: PromoCodeConfig? = null,
    ): Result<SubscriptionRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val subId = subscriptionIdOverride.trim().ifBlank { SubscriptionBillingEngine.generateSubscriptionId() }
        val breakdown = SubscriptionBillingEngine.calculateBreakdown(plan, config.gstPercent, config.processingFeeInr, appliedPromo)
        if (breakdown.totalPayableInr < 1.0) {
            return Result.failure(IllegalArgumentException("Plan amount must be at least ₹1.00."))
        }
        val path = "subscriptions/$subId"
        val resolvedFsqId = account.fsqId.trim().ifBlank { "FSQ" + uid.take(6).uppercase(Locale.US) }.take(24)
        return try {
            val nowMs = System.currentTimeMillis()
            val existingSnap = db.collection("subscriptions")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val existingSubs = existingSnap.toObjects(
                SubscriptionRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).filter { it.id != subId && it.subscriptionId != subId }
            val slots = SubscriptionBillingEngine.resolvePlanSlots(existingSubs, nowMs)
            if (!slots.canPurchaseAnotherPlan) {
                return Result.failure(
                    IllegalStateException(
                        "Security Limit: You can hold a maximum of 2 plans (1 Active Plan + 1 Backup Plan). New plan purchases unlock once your Active Plan completes."
                    )
                )
            }

            val payload = mapOf(
                "subscriptionId" to subId,
                "userId" to uid,
                "fsqId" to resolvedFsqId,
                "userEmail" to account.email.take(120),
                "planId" to plan.planId.take(40),
                "planName" to plan.name.take(60),
                "durationDays" to plan.durationDays,
                "baseAmountInr" to breakdown.baseAmountInr,
                "discountPercent" to breakdown.discountPercent.toDouble(),
                "gstPercent" to breakdown.gstPercent,
                "gstAmountInr" to breakdown.gstAmountInr,
                "processingFeeInr" to breakdown.processingFeeInr,
                "totalPayableInr" to breakdown.totalPayableInr,
                "currency" to "INR",
                "paymentMode" to config.razorpayMode,
                "razorpayOrderId" to razorpayOrderId.trim().take(80),
                "razorpayPaymentId" to "",
                "razorpaySignature" to "",
                "status" to "PENDING",
                "failureReason" to "",
                "startsAtMs" to 0L,
                "expiresAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("subscriptions").document(subId).set(payload).await()
            logUserActivity(
                uid = uid,
                fsqId = resolvedFsqId,
                userEmail = account.email,
                actionType = "PAYMENT_ATTEMPT",
                details = "$subId · ${plan.name} · ${SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr)} (${config.razorpayMode})",
            )
            com.example.core.FasynqEventLogger.info(
                "FasynqBilling",
                "Created PENDING sub=$subId plan=${plan.planId} inr=${breakdown.totalPayableInr} order=${razorpayOrderId.ifBlank { "none" }}",
            )
            Result.success(
                SubscriptionRecord(
                    id = subId,
                    subscriptionId = subId,
                    userId = uid,
                    fsqId = resolvedFsqId,
                    userEmail = account.email,
                    planId = plan.planId,
                    planName = plan.name,
                    durationDays = plan.durationDays,
                    baseAmountInr = breakdown.baseAmountInr,
                    discountPercent = breakdown.discountPercent.toDouble(),
                    gstPercent = breakdown.gstPercent,
                    gstAmountInr = breakdown.gstAmountInr,
                    processingFeeInr = breakdown.processingFeeInr,
                    totalPayableInr = breakdown.totalPayableInr,
                    currency = "INR",
                    paymentMode = config.razorpayMode,
                    razorpayOrderId = razorpayOrderId.trim().take(80),
                    status = "PENDING",
                    failureReason = "",
                    startsAtMs = 0L,
                    expiresAtMs = 0L,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun attachRazorpayPaymentId(
        subscriptionId: String,
        paymentId: String,
        orderId: String = "",
        signature: String = "",
        fsqId: String = "",
        userEmail: String = "",
        fallbackPlan: SubscriptionPlan? = null,
        fallbackConfig: BillingConfig? = null,
    ): Result<SubscriptionRecord> {
        val cleanPaymentId = paymentId.trim().take(80)
        if (!cleanPaymentId.matches(Regex("^pay_[A-Za-z0-9_]{6,40}$"))) {
            return Result.failure(IllegalArgumentException("Invalid Razorpay payment reference ($cleanPaymentId)"))
        }
        val cleanOrderId = orderId.trim().take(80)
        val cleanSignature = signature.trim().take(160)
        val path = "subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId()
            val nowMs = System.currentTimeMillis()
            val userDocRef = db.collection("users").document(uid)
            val subDocRef = db.collection("subscriptions").document(subscriptionId)
            val userDoc = runCatching { userDocRef.get().await() }.getOrNull()
            val subDoc = runCatching { subDocRef.get().await() }.getOrNull()

            // Verify existing active/backup slots to enforce strict 2-plan limit
            val existingSnap = db.collection("subscriptions")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val otherSubs = existingSnap.toObjects(
                SubscriptionRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).filter { it.id != subscriptionId && it.subscriptionId != subscriptionId }
            val slots = SubscriptionBillingEngine.resolvePlanSlots(otherSubs, nowMs)
            if (!slots.canPurchaseAnotherPlan) {
                return Result.failure(
                    IllegalStateException(
                        "Security Limit: Maximum 2 plans allowed (1 Active Plan + 1 Backup Plan)."
                    )
                )
            }

            val effectivePlan = fallbackPlan ?: BillingConfig.DEFAULT_PLANS.first()
            val effectiveConfig = fallbackConfig ?: BillingConfig()
            val fallbackBreakdown = SubscriptionBillingEngine.calculateBreakdown(
                plan = effectivePlan,
                gstPercent = effectiveConfig.gstPercent,
                processingFeeInr = effectiveConfig.processingFeeInr,
            )

            val durationDays = (subDoc?.get("durationDays").asIntOrNull() ?: effectivePlan.durationDays).coerceAtLeast(1)
            val userExp = userDoc?.get("subscriptionExpiresAtMs").asLongOrNull() ?: 0L
            val maxExistingSlotExpiry = slots.unexpiredPlans.maxOfOrNull { it.expiresAtMs } ?: 0L
            val currentExp = maxOf(userExp, maxExistingSlotExpiry)
            val isBackupSlot = slots.unexpiredPlans.isNotEmpty() || currentExp > nowMs
            val startsAtMs = if (currentExp > nowMs) currentExp else nowMs
            val expiresAtMs = startsAtMs + durationDays.toLong() * 86_400_000L
            val nextStatus = if (isBackupSlot) "QUEUED" else "ACTIVE"
            val resolvedPlanId = (subDoc?.getString("planId")?.takeIf { it.isNotBlank() } ?: effectivePlan.planId).take(40)
            val resolvedPlanName = (subDoc?.getString("planName")?.takeIf { it.isNotBlank() } ?: effectivePlan.name).take(60)
            val resolvedFsqId = (userDoc?.getString("fsqId")?.takeIf { it.isNotBlank() }
                ?: fsqId.takeIf { it.isNotBlank() }
                ?: ("FSQ" + uid.take(6).uppercase(Locale.US))).take(24)

            val resolvedBaseInr = subDoc?.get("baseAmountInr").asDoubleOrNull() ?: fallbackBreakdown.baseAmountInr.coerceAtLeast(1.0)
            val resolvedDiscountPct = subDoc?.get("discountPercent").asDoubleOrNull() ?: fallbackBreakdown.discountPercent.toDouble()
            val resolvedGstPct = subDoc?.get("gstPercent").asDoubleOrNull() ?: fallbackBreakdown.gstPercent
            val resolvedGstInr = subDoc?.get("gstAmountInr").asDoubleOrNull() ?: fallbackBreakdown.gstAmountInr
            val resolvedFeeInr = subDoc?.get("processingFeeInr").asDoubleOrNull() ?: fallbackBreakdown.processingFeeInr
            val resolvedTotalInr = subDoc?.get("totalPayableInr").asDoubleOrNull() ?: fallbackBreakdown.totalPayableInr.coerceAtLeast(1.0)
            val resolvedPaymentMode = subDoc?.getString("paymentMode")?.takeIf { it.isNotBlank() }
                ?: (effectiveConfig.razorpayMode.takeIf { it in setOf("TEST", "LIVE") } ?: "TEST")

            if (subDoc != null && subDoc.exists()) {
                val updates = buildMap<String, Any> {
                    put("razorpayPaymentId", cleanPaymentId)
                    if (cleanOrderId.isNotEmpty()) put("razorpayOrderId", cleanOrderId)
                    if (cleanSignature.isNotEmpty()) put("razorpaySignature", cleanSignature)
                    put("status", nextStatus)
                    put("startsAtMs", startsAtMs)
                    put("expiresAtMs", expiresAtMs)
                    put("failureReason", "")
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                subDocRef.update(updates).await()
            } else {
                val createPayload = mapOf(
                    "subscriptionId" to subscriptionId,
                    "userId" to uid,
                    "fsqId" to resolvedFsqId,
                    "userEmail" to userEmail.take(120),
                    "planId" to resolvedPlanId,
                    "planName" to resolvedPlanName,
                    "durationDays" to durationDays,
                    "baseAmountInr" to resolvedBaseInr,
                    "discountPercent" to resolvedDiscountPct,
                    "gstPercent" to resolvedGstPct,
                    "gstAmountInr" to resolvedGstInr,
                    "processingFeeInr" to resolvedFeeInr,
                    "totalPayableInr" to resolvedTotalInr,
                    "currency" to "INR",
                    "paymentMode" to resolvedPaymentMode,
                    "razorpayOrderId" to cleanOrderId,
                    "razorpayPaymentId" to cleanPaymentId,
                    "razorpaySignature" to cleanSignature,
                    "status" to nextStatus,
                    "failureReason" to "",
                    "startsAtMs" to startsAtMs,
                    "expiresAtMs" to expiresAtMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                subDocRef.set(createPayload).await()
            }

            // Immediately activate user's Ad-Free Pro subscription on users/{uid}
            runCatching {
                userDocRef.update(
                    mapOf(
                        "isAdFree" to true,
                        "planTier" to "PRO",
                        "subscriptionExpiresAtMs" to expiresAtMs,
                        "activeSubscriptionId" to subscriptionId,
                        "activePlanId" to resolvedPlanId,
                        "activePlanName" to resolvedPlanName,
                        "subscriptionCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }.onFailure { err ->
                com.example.core.FasynqEventLogger.warn(
                    "FasynqBilling",
                    "User profile Pro activation update warning for $uid",
                    err,
                )
            }

            // Credit referrer recurring percentage commission (default 10%, editable from Admin Panel) immediately upon subscription purchase
            runCatching {
                val referredByUid = userDoc?.getString("referredByUid").orEmpty()
                val referredByCode = userDoc?.getString("referredByCode").orEmpty()
                val referredByName = userDoc?.getString("referredByName").orEmpty()
                val myDisplayName = userDoc?.getString("displayName").orEmpty().ifBlank { "Fasynq User" }
                val myEmail = userDoc?.getString("email").orEmpty().ifBlank { userEmail }
                if (referredByUid.isNotBlank() && referredByUid != uid) {
                    val configDoc = db.collection("app_config").document("billing").get().await()
                    val referralEnabled = configDoc.getBoolean("referralEnabled") ?: true
                    if (referralEnabled) {
                        val referrerDoc = runCatching { db.collection("users").document(referredByUid).get().await() }.getOrNull()
                        val referrerBlocked = referrerDoc?.getBoolean("referralBlocked") == true
                        val referrerDisplayName = referrerDoc?.getString("displayName")?.takeIf { it.isNotBlank() }
                            ?: referredByName.ifBlank { referredByCode }
                        val referrerFsq = referrerDoc?.getString("fsqId")?.takeIf { it.isNotBlank() } ?: referredByCode
                        if (!referrerBlocked) {
                            val totalPaid = resolvedTotalInr
                            val commissionPct = configDoc.get("referralCommissionPercent").asDoubleOrNull() ?: 10.0
                            val commissionInr = ReferralStreakEngine.calculatePercentageCommission(totalPaid, commissionPct)
                            if (commissionInr > 0.0) {
                                db.collection("referrals").document(uid).update(
                                    mapOf(
                                        "signupBonusStatus" to "CREDITED",
                                        "streakStatus" to "COMPLETED",
                                        "commissionPercent" to commissionPct,
                                        "purchaseCount" to FieldValue.increment(1),
                                        "lastSubscriptionId" to subscriptionId,
                                        "lastPlanName" to resolvedPlanName,
                                        "lastCommissionInr" to commissionInr,
                                        "subscriptionCommissionInr" to FieldValue.increment(commissionInr),
                                        "updatedAt" to FieldValue.serverTimestamp(),
                                    ),
                                ).await()
                                db.collection("users").document(referredByUid).update(
                                    mapOf(
                                        "walletAvailableInr" to FieldValue.increment(commissionInr),
                                        "updatedAt" to FieldValue.serverTimestamp(),
                                    ),
                                ).await()
                                db.collection("referralEarnings").add(
                                    mapOf(
                                        "referrerUid" to referredByUid,
                                        "referrerFsqId" to referrerFsq.take(24),
                                        "referrerName" to referrerDisplayName.take(60),
                                        "referredUid" to uid,
                                        "referredFsqId" to resolvedFsqId.take(24),
                                        "referredName" to myDisplayName.take(60),
                                        "referredEmail" to myEmail.take(120),
                                        "referralCode" to referredByCode.ifBlank { referrerFsq }.take(24),
                                        "subscriptionId" to subscriptionId,
                                        "planId" to resolvedPlanId,
                                        "planName" to resolvedPlanName,
                                        "paidAmountInr" to totalPaid,
                                        "amountInr" to commissionInr,
                                        "commissionPercent" to commissionPct,
                                        "createdAt" to FieldValue.serverTimestamp(),
                                    ),
                                ).await()
                            }
                        }
                    }
                }
            }
            logUserActivity(
                uid = uid,
                fsqId = resolvedFsqId,
                userEmail = userEmail,
                actionType = "PAYMENT_CAPTURED",
                details = "$subscriptionId · $cleanPaymentId ($nextStatus)" + if (cleanOrderId.isNotEmpty()) " ($cleanOrderId)" else "",
            )
            com.example.core.FasynqEventLogger.info(
                "FasynqBilling",
                "Activated subscription=$subscriptionId status=$nextStatus paymentId=$cleanPaymentId hasOrder=${cleanOrderId.isNotEmpty()} hasSig=${cleanSignature.isNotEmpty()}",
            )
            val activatedRecord = SubscriptionRecord(
                id = subscriptionId,
                subscriptionId = subscriptionId,
                userId = uid,
                fsqId = resolvedFsqId,
                userEmail = userEmail,
                planId = resolvedPlanId,
                planName = resolvedPlanName,
                durationDays = durationDays,
                baseAmountInr = resolvedBaseInr,
                discountPercent = resolvedDiscountPct,
                gstPercent = resolvedGstPct,
                gstAmountInr = resolvedGstInr,
                processingFeeInr = resolvedFeeInr,
                totalPayableInr = resolvedTotalInr,
                currency = "INR",
                paymentMode = resolvedPaymentMode,
                razorpayOrderId = cleanOrderId,
                razorpayPaymentId = cleanPaymentId,
                razorpaySignature = cleanSignature,
                status = nextStatus,
                failureReason = "",
                startsAtMs = startsAtMs,
                expiresAtMs = expiresAtMs,
                createdAt = subDoc?.getTimestamp("createdAt") ?: Timestamp.now(),
                updatedAt = Timestamp.now(),
            )
            Result.success(activatedRecord)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncUserProStatusFromActiveSubscription(
        activeSub: SubscriptionRecord,
        totalActiveOrCompletedCount: Int,
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (activeSub.userId != uid || activeSub.subscriptionId.isBlank()) return
        runCatching {
            db.collection("users").document(uid).update(
                mapOf(
                    "isAdFree" to true,
                    "planTier" to "PRO",
                    "subscriptionExpiresAtMs" to activeSub.expiresAtMs,
                    "activeSubscriptionId" to activeSub.subscriptionId,
                    "activePlanId" to activeSub.planId.take(64),
                    "activePlanName" to activeSub.planName.take(80),
                    "subscriptionCount" to totalActiveOrCompletedCount.coerceAtLeast(1),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    suspend fun markSubscriptionAttemptClosed(
        subscriptionId: String,
        status: String,
        reason: String,
        fsqId: String = "",
        userEmail: String = "",
        paymentId: String = "",
        orderId: String = "",
        signature: String = "",
    ): Result<Unit> {
        val cleanStatus = when (status.uppercase(Locale.US)) {
            "CANCELLED" -> "CANCELLED"
            "INVALID" -> "INVALID"
            "PENDING_VERIFICATION" -> "PENDING_VERIFICATION"
            else -> "FAILED"
        }
        val cleanReason = reason.trim().ifBlank {
            when (cleanStatus) {
                "CANCELLED" -> "Cancelled by user"
                "INVALID" -> "Invalid payment or order parameters"
                "PENDING_VERIFICATION" -> "Awaiting trusted server payment verification"
                else -> "Payment did not complete"
            }
        }.take(240)
        val path = "subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId()
            val updateMap = buildMap<String, Any> {
                put("status", cleanStatus)
                put("failureReason", cleanReason)
                put("updatedAt", FieldValue.serverTimestamp())
                if (paymentId.isNotBlank()) put("razorpayPaymentId", paymentId.trim().take(80))
                if (orderId.isNotBlank()) put("razorpayOrderId", orderId.trim().take(80))
                if (signature.isNotBlank()) put("razorpaySignature", signature.trim().take(160))
            }
            db.collection("subscriptions").document(subscriptionId).update(updateMap).await()
            logUserActivity(
                uid = uid,
                fsqId = fsqId,
                userEmail = userEmail,
                actionType = when (cleanStatus) {
                    "CANCELLED" -> "PAYMENT_CANCELLED"
                    "INVALID" -> "PAYMENT_INVALID"
                    "PENDING_VERIFICATION" -> "PAYMENT_PENDING_VERIFICATION"
                    else -> "PAYMENT_FAILED"
                },
                details = "$subscriptionId · $cleanReason".take(300),
            )
            com.example.core.FasynqEventLogger.warn(
                "FasynqBilling",
                "Subscription attempt closed sub=$subscriptionId status=$cleanStatus reason=$cleanReason",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(
        myAccount: UserAccount,
        rawCode: String,
        signupBonusInr: Double = 0.0,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        if (myAccount.referralBlocked) {
            return Result.failure(IllegalStateException("Your account is restricted from using the referral feature."))
        }
        val configSnap = db.collection("app_config").document("billing").get().await()
        val referralEnabled = configSnap.getBoolean("referralEnabled") ?: true
        if (!referralEnabled) {
            return Result.failure(IllegalStateException("Referral system is currently turned off by admin."))
        }
        val commissionPct = (configSnap.get("referralCommissionPercent") as? Number)?.toDouble() ?: 10.0
        val code = rawCode.trim().uppercase(Locale.US)
        if (!code.matches(Regex("^FSQ[A-Z0-9]{3,21}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid FSQ referral code (e.g. FSQNOV9826)."))
        }
        if (myAccount.referredByUid.isNotBlank() || myAccount.referredByCode.isNotBlank()) {
            return Result.failure(IllegalStateException("A referral code (${myAccount.referredByCode.ifBlank { "locked" }}) is already applied and permanently locked on your account."))
        }
        if (myAccount.referralCode.equals(code, ignoreCase = true) || myAccount.fsqId.equals(code, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("You cannot apply your own referral code (self-referral is blocked)."))
        }
        val safeBonus = signupBonusInr.coerceIn(0.0, 100.0)
        val path = "referralCodes/$code"
        return try {
            val codeSnap = db.collection("referralCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code $code was not found."))
            }
            val referrerUid = codeSnap.getString("ownerUid").orEmpty()
            if (referrerUid.isBlank() || referrerUid == uid) {
                return Result.failure(IllegalArgumentException("Invalid referral code owner."))
            }
            val referrerDoc = runCatching { db.collection("users").document(referrerUid).get().await() }.getOrNull()
            if (referrerDoc?.getBoolean("referralBlocked") == true) {
                return Result.failure(IllegalArgumentException("This referral code is currently restricted by admin."))
            }
            if (referrerDoc?.getString("referredByUid") == uid) {
                return Result.failure(IllegalArgumentException("Reverse referral is blocked: this user was already referred by you."))
            }

            // Block cross / reverse usage via referrals collection
            val reverseCheck = db.collection("referrals")
                .whereEqualTo("referrerUid", uid)
                .whereEqualTo("referredUid", referrerUid)
                .get()
                .await()
            if (!reverseCheck.isEmpty) {
                return Result.failure(IllegalArgumentException("Reverse referral is blocked: you already referred this user."))
            }

            // Build brief referrer details (name + masked email or FSQ code)
            val codeOwnerName = codeSnap.getString("ownerName").orEmpty().trim()
            val codeEmailHint = codeSnap.getString("ownerEmailHint").orEmpty().trim()
            val docOwnerName = referrerDoc?.getString("displayName").orEmpty().trim()
            val resolvedName = docOwnerName.ifBlank { codeOwnerName }.ifBlank { "Fasynq Member" }
            val briefReferrerDetails = if (codeEmailHint.isNotBlank()) {
                "$resolvedName ($codeEmailHint · $code)"
            } else {
                "$resolvedName ($code)"
            }.take(80)

            val nowMs = System.currentTimeMillis()
            val today = ReferralStreakEngine.utcDayKey(nowMs)

            // Create deterministic referral record (one per referred user)
            db.collection("referrals").document(uid).set(
                mapOf(
                    "referrerUid" to referrerUid,
                    "referrerFsqId" to code,
                    "referrerName" to resolvedName.take(60),
                    "referredUid" to uid,
                    "referredFsqId" to myAccount.fsqId.take(24),
                    "referredName" to myAccount.displayName.ifBlank { "Fasynq User" }.take(60),
                    "referredEmail" to myAccount.email.take(120),
                    "referralCode" to code,
                    "commissionPercent" to commissionPct,
                    "purchaseCount" to 0,
                    "lastSubscriptionId" to "",
                    "lastPlanName" to "",
                    "lastCommissionInr" to 0.0,
                    "signupBonusInr" to safeBonus,
                    "signupBonusStatus" to "IN_PROCESS",
                    "streakDays" to 1,
                    "streakStatus" to "IN_PROGRESS",
                    "subscriptionCommissionInr" to 0.0,
                    "eligibilityStartsAtMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            // Increment referrer's totalReferrals count safely
            runCatching {
                db.collection("users").document(referrerUid).update(
                    mapOf(
                        "totalReferrals" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }

            // Permanently lock referral code and brief referrer info on own user profile
            db.collection("users").document(uid).update(
                mapOf(
                    "referredByUid" to referrerUid,
                    "referredByCode" to code,
                    "referredByName" to briefReferrerDetails,
                    "referralJoinedAtMs" to nowMs,
                    "streakCount" to 1,
                    "streakLastOpenDay" to today,
                    "streakStartAtMs" to nowMs,
                    "streakStatus" to "IN_PROGRESS",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            logUserActivity(
                uid = uid,
                fsqId = myAccount.fsqId,
                userEmail = myAccount.email,
                actionType = "REFERRAL_APPLIED",
                details = "Applied referral code $code ($briefReferrerDetails)",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDailyStreakCheckIn(account: UserAccount): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (account.referredByUid.isBlank() && account.streakStatus == "NONE") {
            return Result.success(Unit)
        }
        val eval = ReferralStreakEngine.evaluateDailyStreak(
            currentCount = account.streakCount,
            lastOpenDay = account.streakLastOpenDay,
            streakStartAtMs = account.streakStartAtMs,
            currentStatus = account.streakStatus,
        )
        if (!eval.changed) return Result.success(Unit)
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "streakCount" to eval.streakCount,
                    "streakLastOpenDay" to eval.lastOpenDay,
                    "streakStartAtMs" to eval.streakStartAtMs,
                    "streakStatus" to eval.streakStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            if (account.referredByUid.isNotBlank()) {
                runCatching {
                    val referralUpdates = buildMap<String, Any> {
                        put("streakDays", eval.streakCount)
                        put("streakStatus", eval.streakStatus)
                        if (eval.streakStatus == "EXPIRED") {
                            put("signupBonusStatus", "EXPIRED")
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    db.collection("referrals").document(uid).update(referralUpdates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawalRequest(
        account: UserAccount,
        method: String,
        amountInr: Double,
        voucherBrand: String,
        upiId: String,
        bankAccountNumber: String,
        bankIfsc: String,
        accountHolderName: String,
        config: BillingConfig,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        if (account.referralBlocked) {
            return Result.failure(IllegalStateException("Your account is restricted from using referral and withdrawal features."))
        }
        if (!withdrawalInFlight.compareAndSet(false, true)) {
            return Result.failure(IllegalStateException("A withdrawal request is already being processed. Please wait."))
        }
        try {
            val joinedMs = account.referralJoinedAtMs.takeIf { it > 0L }
                ?: (account.createdAt?.toDate()?.time ?: 0L)
            val daysRemaining = ReferralStreakEngine.daysRemainingForWithdrawalEligibility(
                accountCreatedAtMs = joinedMs,
                minUsageDays = config.minUsageDaysForWithdrawal,
            )
            val validation = ReferralStreakEngine.validateWithdrawal(
                method = method,
                amountInr = amountInr,
                availableBalanceInr = account.walletAvailableInr,
                voucherBrand = voucherBrand,
                upiId = upiId,
                bankAccountNumber = bankAccountNumber,
                bankIfsc = bankIfsc,
                accountHolderName = accountHolderName,
                daysRemainingEligibility = daysRemaining,
                config = config,
                enforceDateWindow = true,
            )
            if (validation is WithdrawalValidationResult.Invalid) {
                return Result.failure(IllegalArgumentException(validation.reason))
            }

            val docRef = db.collection("withdrawals").document()
            val userRef = db.collection("users").document(uid)
            val path = docRef.path
            return try {
                db.runTransaction { tx ->
                    val freshUserSnap = tx.get(userRef)
                    if (freshUserSnap.getBoolean("referralBlocked") == true) {
                        throw IllegalStateException("Your account is restricted from referral withdrawals.")
                    }
                    val currentWallet = freshUserSnap.getDouble("walletAvailableInr") ?: 0.0
                    if (currentWallet < amountInr) {
                        throw IllegalStateException("Insufficient available balance in your referral wallet.")
                    }
                    val newBalance = kotlin.math.round((currentWallet - amountInr).coerceAtLeast(0.0) * 100.0) / 100.0
                    tx.update(
                        userRef,
                        mapOf(
                            "walletAvailableInr" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    val payload = buildMap<String, Any> {
                        put("userId", uid)
                        put("fsqId", account.fsqId.take(24))
                        put("userEmail", account.email.take(120))
                        put("method", method)
                        put("amountInr", amountInr)
                        put("voucherBrand", if (method == "GIFT_VOUCHER") voucherBrand else "")
                        put("upiId", if (method == "UPI") upiId.trim().take(100) else "")
                        put("bankAccountNumber", if (method == "BANK") bankAccountNumber.trim().take(34) else "")
                        put("bankIfsc", if (method == "BANK") bankIfsc.trim().uppercase(Locale.US).take(20) else "")
                        put("accountHolderName", accountHolderName.trim().take(80))
                        put("status", "IN_PROCESS")
                        put("voucherCode", "")
                        put("voucherExpiryDate", "")
                        put("voucherPin", "")
                        put("utrNumber", "")
                        put("adminNote", "")
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.set(docRef, payload)
                }.await()
                logUserActivity(
                    uid = uid,
                    fsqId = account.fsqId,
                    userEmail = account.email,
                    actionType = "WITHDRAWAL_REQUESTED",
                    details = "$method · ${SubscriptionBillingEngine.formatInr(amountInr)}",
                )
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        } finally {
            withdrawalInFlight.set(false)
        }
    }

    private fun logUserActivity(
        uid: String,
        fsqId: String,
        userEmail: String,
        actionType: String,
        details: String,
    ) {
        runCatching {
            com.example.data.local.OfflineActivityQueueRepository.enqueueEvent(
                actionType = actionType,
                details = details,
                uid = uid,
                fsqId = fsqId,
                userEmail = userEmail,
            )
        }.onFailure {
            runCatching {
                val docId = "act_${uid.take(12)}_${System.currentTimeMillis()}"
                db.collection("user_activity").document(docId).set(
                    mapOf(
                        "userId" to uid,
                        "fsqId" to fsqId.take(24),
                        "userEmail" to userEmail.take(120),
                        "actionType" to actionType,
                        "details" to details.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
        }
    }

    companion object {
        val LEGAL_PAGE_ORDER: List<Pair<String, String>> = listOf(
            "about" to "About Fasynq",
            "terms" to "Terms & Conditions",
            "disclaimer" to "Disclaimer",
            "subscription_policy" to "Subscription Policy",
            "privacy_policy" to "Privacy Policy",
            "support_team" to "Support Team",
            "contact" to "Contact Us",
        )

        val DEFAULT_LEGAL_PAGES: Map<String, AppLegalPage> = mapOf(
            "about" to AppLegalPage(
                id = "about",
                pageId = "about",
                title = "About Fasynq",
                content = "Fasynq (A Minesaf.in Product, package in.minesaf.everytool) is a privacy-first on-device PDF and Image studio designed for students, professionals, and creators across India. All core PDF compression, merging, splitting, OCR scanning, and background removal workflows run directly on your device.",
            ),
            "terms" to AppLegalPage(
                id = "terms",
                pageId = "terms",
                title = "Terms & Conditions",
                content = "By using Fasynq, you retain 100% ownership of all documents and images you process locally. Subscriptions unlock ad-free usage for the selected plan duration. Misuse of referral streaks, duplicate accounts, or fraudulent payment claims may lead to account suspension.",
            ),
            "disclaimer" to AppLegalPage(
                id = "disclaimer",
                pageId = "disclaimer",
                title = "Disclaimer",
                content = "Fasynq provides document and image utilities on an 'as-is' basis. Always keep backup copies of critical original documents before applying irreversible compression or editing operations.",
            ),
            "subscription_policy" to AppLegalPage(
                id = "subscription_policy",
                pageId = "subscription_policy",
                title = "Subscription Policy",
                content = "Paid plans (7 Days, 30 Days, 3 Months, and 1 Year) include applicable GST and processing charges clearly itemized before checkout. Purchasing a new plan before your active plan expires automatically queues and extends your ad-free validity. If a payment remains Pending, use the Report Issue button in your Subscription History to email our verification desk with your payment screenshot.",
            ),
            "privacy_policy" to AppLegalPage(
                id = "privacy_policy",
                pageId = "privacy_policy",
                title = "Privacy Policy",
                content = "Fasynq never uploads your PDFs or images to our servers. Cloud sync stores only your account profile, preferences, subscription history, referral streak progress, and withdrawal records inside Google Firebase with owner-isolated security rules.",
            ),
            "support_team" to AppLegalPage(
                id = "support_team",
                pageId = "support_team",
                title = "Support Team",
                content = "Minesaf.in Fasynq Operations & Billing Support Desk\nHours: Monday to Saturday, 10:00 AM - 7:00 PM IST\nAverage resolution time for pending payments and payout verifications: within 24 hours.",
            ),
            "contact" to AppLegalPage(
                id = "contact",
                pageId = "contact",
                title = "Contact Us",
                content = "Email: support@minesaf.in\nWebsite: https://minesaf.in\nBrand: Fasynq — A Minesaf.in Product\nInclude your FSQ User ID and Subscription ID for faster assistance.",
            ),
        )
    }
}
