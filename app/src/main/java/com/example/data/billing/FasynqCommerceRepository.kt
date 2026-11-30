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
    val referredUid: String = "",
    val referredFsqId: String = "",
    val referralCode: String = "",
    val signupBonusInr: Double = 10.0,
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
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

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
                        val planId = (map["planId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val name = (map["name"] as? String)?.takeIf { it.isNotBlank() } ?: planId
                        val durationDays = (map["durationDays"] as? Number)?.toInt() ?: 30
                        val baseAmount = (map["baseAmountInr"] as? Number)?.toDouble() ?: 0.0
                        val refAmount = (map["referenceAmountInr"] as? Number)?.toDouble() ?: baseAmount
                        val featured = (map["isFeatured"] as? Boolean) ?: false
                        val badge = (map["badgeText"] as? String).orEmpty()
                        val enabled = (map["isEnabled"] as? Boolean) ?: true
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
                        subscriptionEnabled = (snap.get("subscriptionEnabled") as? Boolean) ?: defaults.subscriptionEnabled,
                        gstPercent = (snap.get("gstPercent") as? Number)?.toDouble() ?: defaults.gstPercent,
                        processingFeeInr = (snap.get("processingFeeInr") as? Number)?.toDouble() ?: defaults.processingFeeInr,
                        razorpayMode = (snap.getString("razorpayMode")?.takeIf { it in setOf("TEST", "LIVE") }) ?: defaults.razorpayMode,
                        razorpayKeyId = snap.getString("razorpayKeyId").orEmpty(),
                        supportEmail = snap.getString("supportEmail")?.takeIf { it.isNotBlank() } ?: defaults.supportEmail,
                        officialShareUrl = snap.getString("officialShareUrl")?.takeIf { it.isNotBlank() } ?: defaults.officialShareUrl,
                        signupBonusInr = (snap.get("signupBonusInr") as? Number)?.toDouble() ?: defaults.signupBonusInr,
                        commission30dInr = (snap.get("commission30dInr") as? Number)?.toDouble() ?: defaults.commission30dInr,
                        commission3mInr = (snap.get("commission3mInr") as? Number)?.toDouble() ?: defaults.commission3mInr,
                        commission1yInr = (snap.get("commission1yInr") as? Number)?.toDouble() ?: defaults.commission1yInr,
                        minVoucherInr = (snap.get("minVoucherInr") as? Number)?.toDouble() ?: defaults.minVoucherInr,
                        minBankUpiInr = (snap.get("minBankUpiInr") as? Number)?.toDouble() ?: defaults.minBankUpiInr,
                        minUsageDaysForWithdrawal = (snap.get("minUsageDaysForWithdrawal") as? Number)?.toInt()
                            ?: defaults.minUsageDaysForWithdrawal,
                        adsEnabled = (snap.get("adsEnabled") as? Boolean) ?: defaults.adsEnabled,
                        appOpenAdsEnabled = (snap.get("appOpenAdsEnabled") as? Boolean) ?: defaults.appOpenAdsEnabled,
                        rewardedAdsEnabled = (snap.get("rewardedAdsEnabled") as? Boolean) ?: defaults.rewardedAdsEnabled,
                        bannerAdsEnabled = (snap.get("bannerAdsEnabled") as? Boolean) ?: defaults.bannerAdsEnabled,
                        interstitialAdsEnabled = (snap.get("interstitialAdsEnabled") as? Boolean) ?: defaults.interstitialAdsEnabled,
                        nativeAdsEnabled = (snap.get("nativeAdsEnabled") as? Boolean) ?: defaults.nativeAdsEnabled,
                        admobMode = (snap.getString("admobMode")?.takeIf { it in setOf("TEST", "LIVE") }) ?: defaults.admobMode,
                        admobAppOpenId = snap.getString("admobAppOpenId")?.takeIf { it.isNotBlank() } ?: defaults.admobAppOpenId,
                        admobRewardedId = snap.getString("admobRewardedId")?.takeIf { it.isNotBlank() } ?: defaults.admobRewardedId,
                        admobBannerId = snap.getString("admobBannerId").orEmpty(),
                        admobInterstitialId = snap.getString("admobInterstitialId").orEmpty(),
                        admobNativeId = snap.getString("admobNativeId").orEmpty(),
                        rewardedGraceWindowMs = (
                            (snap.get("rewardedGraceWindowMs") as? Number)?.toLong()
                                ?: (snap.get("rewardedGraceWindowSec") as? Number)?.toLong()?.times(1000L)
                                ?: defaults.rewardedGraceWindowMs
                            ).coerceIn(10_000L, 3_600_000L),
                        interstitialFrequencyClicks = (snap.get("interstitialFrequencyClicks") as? Number)?.toInt()?.coerceIn(1, 20)
                            ?: defaults.interstitialFrequencyClicks,
                        interstitialCooldownSec = (snap.get("interstitialCooldownSec") as? Number)?.toInt()?.coerceIn(15, 600)
                            ?: defaults.interstitialCooldownSec,
                        adDensityMode = (snap.getString("adDensityMode")?.uppercase(Locale.US)?.takeIf { it in setOf("LOW", "BALANCED", "HIGH") })
                            ?: defaults.adDensityMode,
                        fcmSenderId = snap.getString("fcmSenderId")?.takeIf { it.isNotBlank() } ?: defaults.fcmSenderId,
                        notificationApiAppId = snap.getString("notificationApiAppId").orEmpty(),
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

    fun observeNotifications(userId: String, isAdFree: Boolean): Flow<List<AppNotification>> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        val allowedBroadcast = if (isAdFree) listOf("ALL", "PAID") else listOf("ALL", "FREE")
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
                (broadcasts + directs)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            },
        )
    }

    suspend fun createPendingSubscription(
        account: UserAccount,
        plan: SubscriptionPlan,
        config: BillingConfig,
    ): Result<SubscriptionRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val subId = SubscriptionBillingEngine.generateSubscriptionId()
        val breakdown = SubscriptionBillingEngine.calculateBreakdown(plan, config.gstPercent, config.processingFeeInr)
        val queuedWindow = SubscriptionBillingEngine.computeQueuedWindow(
            currentExpiresAtMs = account.subscriptionExpiresAtMs,
            durationDays = plan.durationDays,
        )
        val path = "subscriptions/$subId"
        return try {
            val payload = mapOf(
                "subscriptionId" to subId,
                "userId" to uid,
                "fsqId" to account.fsqId.take(24),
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
                "razorpayOrderId" to "",
                "razorpayPaymentId" to "",
                "status" to "PENDING",
                "failureReason" to "",
                "startsAtMs" to queuedWindow.startsAtMs,
                "expiresAtMs" to queuedWindow.expiresAtMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("subscriptions").document(subId).set(payload).await()
            Result.success(
                SubscriptionRecord(
                    id = subId,
                    subscriptionId = subId,
                    userId = uid,
                    fsqId = account.fsqId,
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
                    status = "PENDING",
                    failureReason = "",
                    startsAtMs = queuedWindow.startsAtMs,
                    expiresAtMs = queuedWindow.expiresAtMs,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun attachRazorpayPaymentId(subscriptionId: String, paymentId: String): Result<Unit> {
        val cleanPaymentId = paymentId.trim().take(80)
        if (cleanPaymentId.length < 8) {
            return Result.failure(IllegalArgumentException("Invalid Razorpay payment reference"))
        }
        val path = "subscriptions/$subscriptionId"
        return try {
            requireUserId()
            db.collection("subscriptions").document(subscriptionId).update(
                mapOf(
                    "razorpayPaymentId" to cleanPaymentId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markSubscriptionAttemptClosed(
        subscriptionId: String,
        status: String,
        reason: String,
    ): Result<Unit> {
        val cleanStatus = if (status == "CANCELLED") "CANCELLED" else "FAILED"
        val cleanReason = reason.trim().ifBlank {
            if (cleanStatus == "CANCELLED") "Cancelled by user" else "Payment did not complete"
        }.take(240)
        val path = "subscriptions/$subscriptionId"
        return try {
            requireUserId()
            db.collection("subscriptions").document(subscriptionId).update(
                mapOf(
                    "status" to cleanStatus,
                    "failureReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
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
        signupBonusInr: Double = 10.0,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val code = rawCode.trim().uppercase(Locale.US)
        if (!code.matches(Regex("^FSQ[A-Z0-9]{3,21}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid FSQ referral code (e.g. FSQNOV9826)."))
        }
        if (myAccount.referredByUid.isNotBlank()) {
            return Result.failure(IllegalStateException("A referral code has already been applied to your account."))
        }
        if (myAccount.referralCode.equals(code, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("You cannot apply your own referral code."))
        }
        val safeBonus = signupBonusInr.coerceIn(0.0, 50.0)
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
            val nowMs = System.currentTimeMillis()
            val today = ReferralStreakEngine.utcDayKey(nowMs)

            // Create deterministic referral record (one per referred user; ₹10 tracked for both users)
            db.collection("referrals").document(uid).set(
                mapOf(
                    "referrerUid" to referrerUid,
                    "referrerFsqId" to code,
                    "referredUid" to uid,
                    "referredFsqId" to myAccount.fsqId.take(24),
                    "referralCode" to code,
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

            // Attach referrer & Day 1 streak on own user profile
            db.collection("users").document(uid).update(
                mapOf(
                    "referredByUid" to referrerUid,
                    "referredByCode" to code,
                    "referralJoinedAtMs" to nowMs,
                    "streakCount" to 1,
                    "streakLastOpenDay" to today,
                    "streakStartAtMs" to nowMs,
                    "streakStatus" to "IN_PROGRESS",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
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
        )
        if (validation is WithdrawalValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }

        val docRef = db.collection("withdrawals").document()
        val path = docRef.path
        return try {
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
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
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
