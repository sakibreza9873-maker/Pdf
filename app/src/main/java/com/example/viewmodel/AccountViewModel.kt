package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.FasynqAdManager
import com.example.core.FasynqEventLogger
import com.example.core.FasynqIntegrityGuard
import com.example.data.account.AccountRepository
import com.example.data.account.SupportTicket
import com.example.data.account.UserAccount
import com.example.data.billing.AppLegalPage
import com.example.data.billing.AppNotification
import com.example.data.billing.BillingConfig
import com.example.data.billing.FasynqCommerceRepository
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.RazorpayOrderClient
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.data.billing.WithdrawalRequest
import com.example.data.model.AppLocalPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private const val ACCOUNT_VM_TAG = "AccountViewModel"

sealed interface AccountUiState {
    data object Loading : AccountUiState
    data class Success(val account: UserAccount?) : AccountUiState
    data class Error(val message: String) : AccountUiState
}

data class PaymentAttemptFeedback(
    val plan: SubscriptionPlan,
    val subscriptionId: String,
    val isCancelled: Boolean,
    val message: String,
)

data class PaymentSuccessNavigationEvent(
    val id: Long,
    val subscriptionId: String,
    val paymentId: String,
    val message: String,
)

data class CheckoutConnectingState(
    val subscriptionId: String,
    val planName: String,
    val totalPayableInr: Double,
    val statusMessage: String = "Connecting to payment...",
    val isVerifying: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModel(
    private val repository: AccountRepository,
    private val commerceRepository: FasynqCommerceRepository,
    private val currentUserId: String,
) : ViewModel() {

    private data class PendingCheckoutContext(
        val account: UserAccount,
        val plan: SubscriptionPlan,
        val config: BillingConfig,
        val subscriptionId: String,
        val serverOrderId: String,
        val appliedPromo: com.example.data.billing.PromoCodeConfig? = null,
    )

    private var streakCheckedThisSession = false
    private var lastAutoSyncedSubId: String = ""
    private var lastStartedPlan: SubscriptionPlan? = null
    private val checkoutStartLock = AtomicBoolean(false)
    private val navEventSequence = AtomicLong(0L)
    private val pendingCreateJobs = ConcurrentHashMap<String, Job>()
    private val pendingOrderContexts = ConcurrentHashMap<String, PendingCheckoutContext>()
    private val persistedSubscriptionIds = ConcurrentHashMap.newKeySet<String>()
    private val verifyingSubscriptionIds = ConcurrentHashMap.newKeySet<String>()
    private val autoPurgedReceiptIds = ConcurrentHashMap.newKeySet<String>()

    val subscriptions: StateFlow<List<SubscriptionRecord>> =
        commerceRepository.observeUserSubscriptions(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    val accountState: StateFlow<AccountUiState> = kotlinx.coroutines.flow.combine(
        repository.observeAccount(currentUserId),
        subscriptions,
    ) { account, userSubs ->
        val nowMs = System.currentTimeMillis()
        val staleReceipts = userSubs.filter { sub ->
            val docId = sub.subscriptionId.ifBlank { sub.id }
            docId.isNotBlank() &&
                !autoPurgedReceiptIds.contains(docId) &&
                SubscriptionBillingEngine.canPurgeExpiredReceiptFromCloud(sub, nowMs)
        }
        if (staleReceipts.isNotEmpty()) {
            staleReceipts.forEach { autoPurgedReceiptIds.add(it.subscriptionId.ifBlank { it.id }) }
            viewModelScope.launch {
                commerceRepository.purgeExpiredReceiptsOlderThan40Days(staleReceipts, nowMs)
            }
        }
        val activeStatuses = setOf("ACTIVE", "GRANTED", "QUEUED", "SUCCESS", "SUCCESSFUL")
        val latestActiveSub = userSubs
            .filter { it.status.uppercase() in activeStatuses && (it.expiresAtMs == 0L || it.expiresAtMs > nowMs) }
            .maxByOrNull { it.expiresAtMs }
        val totalCompletedSubs = userSubs.count { it.status.uppercase() in activeStatuses }

        val mergedAccount = if (account != null && latestActiveSub != null) {
            val resolvedExpiry = maxOf(account.subscriptionExpiresAtMs, latestActiveSub.expiresAtMs)
            val resolvedCount = maxOf(account.subscriptionCount, totalCompletedSubs)
            if (
                (!account.isAdFree || account.subscriptionExpiresAtMs < latestActiveSub.expiresAtMs) &&
                lastAutoSyncedSubId != "${latestActiveSub.subscriptionId}_${latestActiveSub.expiresAtMs}"
            ) {
                lastAutoSyncedSubId = "${latestActiveSub.subscriptionId}_${latestActiveSub.expiresAtMs}"
                viewModelScope.launch {
                    commerceRepository.syncUserProStatusFromActiveSubscription(
                        activeSub = latestActiveSub,
                        totalActiveOrCompletedCount = resolvedCount,
                    )
                }
            }
            account.copy(
                adFree = true,
                planTier = "PRO",
                subscriptionExpiresAtMs = resolvedExpiry,
                activeSubscriptionId = latestActiveSub.subscriptionId.ifBlank { account.activeSubscriptionId },
                activePlanId = latestActiveSub.planId.ifBlank { account.activePlanId },
                activePlanName = latestActiveSub.planName.ifBlank { account.activePlanName },
                subscriptionCount = resolvedCount,
            )
        } else {
            account
        }

        val verifiedPro = FasynqIntegrityGuard.verifyProEntitlement(
            account = mergedAccount,
            subscriptions = userSubs,
            nowMs = nowMs,
        )
        val adFreeActive = mergedAccount != null && verifiedPro && SubscriptionBillingEngine.isSubscriptionActive(
            isAdFreeFlag = mergedAccount.isAdFree,
            subscriptionExpiresAtMs = mergedAccount.subscriptionExpiresAtMs,
            nowMs = nowMs,
        )
        FasynqAdManager.setAdFree(adFreeActive)
        if (mergedAccount != null && !streakCheckedThisSession) {
            streakCheckedThisSession = true
            viewModelScope.launch {
                commerceRepository.recordDailyStreakCheckIn(mergedAccount)
            }
        }
        val finalAccount = if (mergedAccount != null && !verifiedPro && mergedAccount.isAdFree) {
            mergedAccount.copy(adFree = false, planTier = "FREE")
        } else {
            mergedAccount
        }
        AccountUiState.Success(finalAccount) as AccountUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(ACCOUNT_VM_TAG, "Error observing account", rootError)
            emit(AccountUiState.Error(rootError.localizedMessage ?: "Failed to sync account profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AccountUiState.Loading,
        )

    val ticketsState: StateFlow<List<SupportTicket>> = repository.observeSupportTickets(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(ACCOUNT_VM_TAG, "Error observing support tickets", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val billingConfig: StateFlow<BillingConfig> = commerceRepository.observeBillingConfig()
        .onEach { cfg ->
            FasynqAdManager.applyRemoteAdConfig(
                adsEnabled = cfg.adsEnabled,
                admobMode = cfg.admobMode,
                liveAppOpenId = cfg.admobAppOpenId,
                liveRewardedId = cfg.admobRewardedId,
                rewardedGraceWindowMs = cfg.rewardedGraceWindowMs,
                appOpenEnabled = cfg.appOpenAdsEnabled,
                rewardedEnabled = cfg.rewardedAdsEnabled,
                bannerEnabled = cfg.bannerAdsEnabled,
                interstitialEnabled = cfg.interstitialAdsEnabled,
                nativeEnabled = cfg.nativeAdsEnabled,
                liveBannerId = cfg.admobBannerId,
                liveInterstitialId = cfg.admobInterstitialId,
                liveNativeId = cfg.admobNativeId,
                interstitialFrequencyClicks = cfg.interstitialFrequencyClicks,
                interstitialCooldownSec = cfg.interstitialCooldownSec,
                densityMode = cfg.adDensityMode,
                subscriptionEnabled = cfg.subscriptionEnabled,
            )
            if (!cfg.subscriptionEnabled) {
                _activeCheckoutOrder.value = null
                _lastPaymentAttempt.value = null
                releaseCheckoutLock()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BillingConfig(),
        )

    val appPages: StateFlow<Map<String, AppLegalPage>> = commerceRepository.observeAppPages()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FasynqCommerceRepository.DEFAULT_LEGAL_PAGES,
        )

    val referrals: StateFlow<List<ReferralRecord>> =
        commerceRepository.observeUserReferrals(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    val myReferralClaim: StateFlow<ReferralRecord?> =
        commerceRepository.observeMyReferralClaim(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null,
            )

    val withdrawals: StateFlow<List<WithdrawalRequest>> =
        commerceRepository.observeUserWithdrawals(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    val notifications: StateFlow<List<AppNotification>> = accountState
        .map { state ->
            val acc = (state as? AccountUiState.Success)?.account
            val nowMs = System.currentTimeMillis()
            val isAdFree = acc != null && SubscriptionBillingEngine.isSubscriptionActive(acc.isAdFree, acc.subscriptionExpiresAtMs, nowMs)
            val isExpiring = isAdFree && acc != null && acc.subscriptionExpiresAtMs in (nowMs + 1L)..(nowMs + 3L * 86_400_000L)
            val isTopRef = (acc?.totalReferrals ?: 0) >= 3
            Triple(isAdFree, isExpiring, isTopRef)
        }
        .distinctUntilChanged()
        .flatMapLatest { (isAdFree, isExpiring, isTopRef) ->
            commerceRepository.observeNotifications(
                userId = currentUserId,
                isAdFree = isAdFree,
                isExpiringPro = isExpiring,
                isTopReferrer = isTopRef,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    private val _appliedPromoCode = MutableStateFlow<com.example.data.billing.PromoCodeConfig?>(null)
    val appliedPromoCode: StateFlow<com.example.data.billing.PromoCodeConfig?> = _appliedPromoCode.asStateFlow()

    fun applyPromoCode(promo: com.example.data.billing.PromoCodeConfig) {
        _appliedPromoCode.value = promo
        _actionMessage.value = "Promo code ${promo.code} applied to checkout!"
    }

    fun applyPromoCodeByString(rawCode: String) {
        val code = rawCode.trim()
        if (code.isBlank()) return
        val match = billingConfig.value.promoCodes.firstOrNull {
            it.code.equals(code, ignoreCase = true) && it.isEnabled
        }
        if (match != null) {
            _appliedPromoCode.value = match
            _actionMessage.value = "Offer code ${match.code} applied!"
        }
    }

    fun clearPromoCode() {
        _appliedPromoCode.value = null
    }

    private val _activeCheckoutOrder = MutableStateFlow<SubscriptionRecord?>(null)
    val activeCheckoutOrder: StateFlow<SubscriptionRecord?> = _activeCheckoutOrder.asStateFlow()

    private val _isPaymentInProgress = MutableStateFlow(false)
    val isPaymentInProgress: StateFlow<Boolean> = _isPaymentInProgress.asStateFlow()

    private val _checkoutConnectingState = MutableStateFlow<CheckoutConnectingState?>(null)
    val checkoutConnectingState: StateFlow<CheckoutConnectingState?> = _checkoutConnectingState.asStateFlow()

    private val _lastPaymentAttempt = MutableStateFlow<PaymentAttemptFeedback?>(null)
    val lastPaymentAttempt: StateFlow<PaymentAttemptFeedback?> = _lastPaymentAttempt.asStateFlow()

    private val _paymentSuccessNavEvent = MutableStateFlow<PaymentSuccessNavigationEvent?>(null)
    val paymentSuccessNavEvent: StateFlow<PaymentSuccessNavigationEvent?> = _paymentSuccessNavEvent.asStateFlow()

    private val _latestCompletedReceipt = MutableStateFlow<SubscriptionRecord?>(null)
    val latestCompletedReceipt: StateFlow<SubscriptionRecord?> = _latestCompletedReceipt.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private fun releaseCheckoutLock() {
        _checkoutConnectingState.value = null
        _isPaymentInProgress.value = false
        checkoutStartLock.set(false)
    }

    private fun ensurePendingRecordPersisted(subscriptionId: String): Boolean {
        val ctx = pendingOrderContexts.remove(subscriptionId)
        if (ctx != null) {
            persistedSubscriptionIds.add(subscriptionId)
            val createJob = viewModelScope.launch {
                commerceRepository.createPendingSubscription(
                    account = ctx.account,
                    plan = ctx.plan,
                    config = ctx.config,
                    subscriptionIdOverride = ctx.subscriptionId,
                    razorpayOrderId = ctx.serverOrderId,
                    appliedPromo = ctx.appliedPromo,
                ).onFailure { err ->
                    FasynqEventLogger.warn(ACCOUNT_VM_TAG, "Background PENDING sync failed for $subscriptionId", err)
                }
            }
            pendingCreateJobs[subscriptionId] = createJob
            createJob.invokeOnCompletion {
                pendingCreateJobs.remove(subscriptionId, createJob)
            }
            return true
        }
        return persistedSubscriptionIds.contains(subscriptionId) || pendingCreateJobs.containsKey(subscriptionId)
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun dismissPaymentAttemptFeedback() {
        _lastPaymentAttempt.value = null
    }

    fun dismissCompletedReceipt() {
        _latestCompletedReceipt.value = null
    }

    fun openReceiptDialog(record: SubscriptionRecord) {
        _latestCompletedReceipt.value = record
    }

    fun consumePaymentSuccessNavEvent(eventId: Long) {
        if (_paymentSuccessNavEvent.value?.id == eventId) {
            _paymentSuccessNavEvent.value = null
        }
    }

    fun dismissCheckoutOrder() {
        val current = _activeCheckoutOrder.value ?: return
        onRazorpayPaymentCancelled(current.subscriptionId)
    }

    fun ensureProvisioned(firebaseUser: FirebaseUser, localPrefs: AppLocalPreferences) {
        viewModelScope.launch {
            repository.ensureAccountExists(
                firebaseUser = firebaseUser,
                themeMode = localPrefs.themeMode,
                colorTheme = localPrefs.colorTheme,
                language = localPrefs.language,
                hapticFeedback = localPrefs.hapticFeedback,
                notificationsEnabled = localPrefs.notificationsEnabled,
                defaultPdfQuality = localPrefs.defaultPdfQuality,
                defaultImageFormat = localPrefs.defaultImageFormat,
            ).onFailure { err ->
                Log.w(ACCOUNT_VM_TAG, "ensureAccountExists failed", err)
            }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateProfile(newName)
                .onSuccess { _actionMessage.value = "Profile display name updated." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update profile." }
        }
    }

    fun syncPreferences(localPrefs: AppLocalPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(
                themeMode = localPrefs.themeMode,
                colorTheme = localPrefs.colorTheme,
                language = localPrefs.language,
                hapticFeedback = localPrefs.hapticFeedback,
                notificationsEnabled = localPrefs.notificationsEnabled,
                defaultPdfQuality = localPrefs.defaultPdfQuality,
                defaultImageFormat = localPrefs.defaultImageFormat,
            )
        }
    }

    fun startSubscriptionPurchase(plan: SubscriptionPlan) {
        val account = (accountState.value as? AccountUiState.Success)?.account
        if (account == null) {
            _actionMessage.value = "Account is still syncing. Please try again in a moment."
            return
        }
        if (account.isBlocked) {
            _actionMessage.value = "This account is currently restricted. Contact support@minesaf.in."
            return
        }

        // Strict 2-Plan Security Limit (1 Active Plan + 1 Backup Plan max)
        val slotStatus = SubscriptionBillingEngine.resolvePlanSlots(subscriptions.value)
        if (!slotStatus.canPurchaseAnotherPlan) {
            val activeName = slotStatus.activePlan?.planName ?: "Active Plan"
            val backupName = slotStatus.backupPlan?.planName ?: "Backup Plan"
            val limitMsg = "Security Limit: Maximum 2 plans allowed (Slot 1 Active: $activeName + Slot 2 Backup: $backupName). You can purchase a new plan after your Active Plan finishes."
            _actionMessage.value = limitMsg
            return
        }

        val config = billingConfig.value
        val activePromo = _appliedPromoCode.value
        val breakdown = SubscriptionBillingEngine.calculateBreakdown(
            plan = plan,
            gstPercent = config.gstPercent,
            processingFeeInr = config.processingFeeInr,
            promoCode = activePromo,
        )
        val playProductId = com.example.data.billing.PlayBillingManager.resolveProductIdForPlan(config, plan)
        val gpayOrPlayReady =
            com.example.data.billing.FasynqPaymentMethodState.selected == com.example.data.billing.FasynqPaymentMethod.GOOGLE_PAY &&
                config.subscriptionEnabled &&
                breakdown.totalPaise >= 100L &&
                ((config.playBillingEnabled && playProductId.isNotBlank()) ||
                    (config.googlePayEnabled && RazorpayCheckoutHelper.isValidUpiId(config.googlePayUpiId)))
        if (!gpayOrPlayReady) {
            if (!config.razorpayEnabled) {
                _actionMessage.value = "This payment option is currently turned off. Please use Google Pay / Play."
                return
            }
            val validation = RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = config.razorpayKeyId,
                paymentMode = config.razorpayMode,
                amountPaise = breakdown.totalPaise,
                subscriptionEnabled = config.subscriptionEnabled,
                secretConfigured = config.razorpaySecretConfigured,
            )
            if (validation.isFailure) {
                val msg = validation.exceptionOrNull()?.localizedMessage
                    ?: "Subscriptions are currently unavailable."
                FasynqEventLogger.warn(ACCOUNT_VM_TAG, "Purchase precheck blocked: $msg")
                _actionMessage.value = msg
                return
            }
        }

        if (_isPaymentInProgress.value || _activeCheckoutOrder.value != null || !checkoutStartLock.compareAndSet(false, true)) {
            FasynqEventLogger.info(ACCOUNT_VM_TAG, "Ignored duplicate pay tap while checkout is already active.")
            return
        }
        _isPaymentInProgress.value = true
        _lastPaymentAttempt.value = null
        _actionMessage.value = null
        lastStartedPlan = plan

        val subId = SubscriptionBillingEngine.generateSubscriptionId()
        _checkoutConnectingState.value = CheckoutConnectingState(
            subscriptionId = subId,
            planName = plan.name,
            totalPayableInr = breakdown.totalPayableInr,
            statusMessage = "Connecting to payment...",
        )

        fun buildLocalPendingRecord(serverOrderId: String): SubscriptionRecord = SubscriptionRecord(
            id = subId,
            subscriptionId = subId,
            userId = account.userId.ifBlank { currentUserId },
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
            razorpayOrderId = serverOrderId.trim().take(80),
            status = "PENDING",
            failureReason = "",
            startsAtMs = 0L,
            expiresAtMs = 0L,
        )

        if (!RazorpayOrderClient.isValidBackendUrl(config.razorpayBackendUrl)) {
            pendingOrderContexts[subId] = PendingCheckoutContext(
                account = account,
                plan = plan,
                config = config,
                subscriptionId = subId,
                serverOrderId = "",
                appliedPromo = activePromo,
            )
            ensurePendingRecordPersisted(subId)
            _activeCheckoutOrder.value = buildLocalPendingRecord(serverOrderId = "")
            return
        }

        // Optional HTTPS server-order path: fetch Razorpay order_id while connecting screen is visible,
        // then open Checkout and persist PENDING immediately.
        viewModelScope.launch {
            val idToken = runCatching {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
            }.getOrDefault("")
            if (idToken.isBlank()) {
                releaseCheckoutLock()
                _actionMessage.value = "Session expired. Please sign in with Google again."
                return@launch
            }
            val orderRes = RazorpayOrderClient.createServerOrder(
                backendUrl = config.razorpayBackendUrl,
                firebaseIdToken = idToken,
                subscriptionId = subId,
                planId = plan.planId,
                amountPaise = breakdown.totalPaise,
            )
            orderRes.onSuccess { created ->
                pendingOrderContexts[subId] = PendingCheckoutContext(
                    account = account,
                    plan = plan,
                    config = config,
                    subscriptionId = subId,
                    serverOrderId = created.orderId,
                    appliedPromo = activePromo,
                )
                ensurePendingRecordPersisted(subId)
                _activeCheckoutOrder.value = buildLocalPendingRecord(serverOrderId = created.orderId)
            }.onFailure { err ->
                releaseCheckoutLock()
                val reason = err.localizedMessage ?: "Failed to create secure Razorpay order."
                _actionMessage.value = reason
                _lastPaymentAttempt.value = PaymentAttemptFeedback(
                    plan = plan,
                    subscriptionId = subId,
                    isCancelled = false,
                    message = reason,
                )
            }
        }
    }

    fun onRazorpayCheckoutOpened(subscriptionId: String) {
        if (subscriptionId.isBlank()) return
        ensurePendingRecordPersisted(subscriptionId)
    }

    fun onRazorpayCheckoutForegrounded(subscriptionId: String) {
        val current = _checkoutConnectingState.value
        if (current != null && current.subscriptionId == subscriptionId && !current.isVerifying) {
            _checkoutConnectingState.value = null
        }
    }

    fun retryLastSubscriptionPurchase() {
        val attempt = _lastPaymentAttempt.value ?: return
        startSubscriptionPurchase(attempt.plan)
    }

    fun onRazorpayPaymentCaptured(
        subscriptionId: String,
        paymentId: String,
        orderId: String = "",
        signature: String = "",
    ) {
        val currentOrder = _activeCheckoutOrder.value
        val account = (accountState.value as? AccountUiState.Success)?.account
        val cleanId = paymentId.trim()
        if (!cleanId.matches(Regex("^pay_[A-Za-z0-9_]{6,40}$"))) {
            onRazorpayPaymentError(subscriptionId, "Invalid Razorpay payment ID ($cleanId).")
            return
        }
        if (subscriptionId.isBlank() || !verifyingSubscriptionIds.add(subscriptionId)) {
            FasynqEventLogger.info(ACCOUNT_VM_TAG, "Ignored duplicate payment callback for $subscriptionId")
            return
        }
        val configSnapshot = billingConfig.value
        val matchedPlan = configSnapshot.plans.firstOrNull { it.planId == currentOrder?.planId }
            ?: lastStartedPlan
            ?: BillingConfig.DEFAULT_PLANS.first()

        val breakdown = SubscriptionBillingEngine.calculateBreakdown(
            plan = matchedPlan,
            gstPercent = configSnapshot.gstPercent,
            processingFeeInr = configSnapshot.processingFeeInr,
            promoCode = _appliedPromoCode.value,
        )
        val resolvedOrderId = orderId.trim().ifBlank { currentOrder?.razorpayOrderId.orEmpty() }
        val resolvedSignature = signature.trim()

        // Keep checkout locked under an explicit verification state; never unlock Pro or emit success
        // solely from a client-side payment SDK callback.
        _activeCheckoutOrder.value = null
        _lastPaymentAttempt.value = null
        _isPaymentInProgress.value = true
        _checkoutConnectingState.value = CheckoutConnectingState(
            subscriptionId = subscriptionId,
            planName = matchedPlan.name,
            totalPayableInr = breakdown.totalPayableInr,
            statusMessage = "Verifying payment securely...",
            isVerifying = true,
        )

        viewModelScope.launch {
            try {
                val nowMs = System.currentTimeMillis()
                val existingSlots = SubscriptionBillingEngine.resolvePlanSlots(subscriptions.value, nowMs)
                val backendUrl = configSnapshot.razorpayBackendUrl
                val idToken = if (RazorpayOrderClient.isValidBackendUrl(backendUrl)) {
                    runCatching {
                        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                    }.getOrDefault("")
                } else {
                    ""
                }

                when (
                    val verification = RazorpayOrderClient.verifyCapturedPaymentOutcome(
                        backendUrl = backendUrl,
                        firebaseIdToken = idToken,
                        referenceId = subscriptionId,
                        razorpayOrderId = resolvedOrderId,
                        razorpayPaymentId = cleanId,
                        razorpaySignature = resolvedSignature,
                    )
                ) {
                    is RazorpayOrderClient.PaymentVerificationOutcome.PendingVerification -> {
                        ensurePendingRecordPersisted(subscriptionId)
                        pendingCreateJobs.remove(subscriptionId)?.join()
                        persistedSubscriptionIds.remove(subscriptionId)
                        commerceRepository.markSubscriptionAttemptClosed(
                            subscriptionId = subscriptionId,
                            status = "PENDING_VERIFICATION",
                            reason = verification.reason,
                            fsqId = account?.fsqId.orEmpty(),
                            userEmail = account?.email.orEmpty(),
                            paymentId = cleanId,
                            orderId = resolvedOrderId,
                            signature = resolvedSignature,
                        )
                        FasynqAdManager.setAdFree(existingSlots.unexpiredPlans.isNotEmpty())
                        _lastPaymentAttempt.value = PaymentAttemptFeedback(
                            plan = matchedPlan,
                            subscriptionId = subscriptionId,
                            isCancelled = false,
                            message = verification.reason,
                        )
                        _actionMessage.value = verification.reason
                        return@launch
                    }
                    is RazorpayOrderClient.PaymentVerificationOutcome.Rejected -> {
                        ensurePendingRecordPersisted(subscriptionId)
                        pendingCreateJobs.remove(subscriptionId)?.join()
                        persistedSubscriptionIds.remove(subscriptionId)
                        commerceRepository.markSubscriptionAttemptClosed(
                            subscriptionId = subscriptionId,
                            status = "FAILED",
                            reason = verification.reason,
                            fsqId = account?.fsqId.orEmpty(),
                            userEmail = account?.email.orEmpty(),
                            paymentId = cleanId,
                            orderId = resolvedOrderId,
                            signature = resolvedSignature,
                        )
                        FasynqAdManager.setAdFree(existingSlots.unexpiredPlans.isNotEmpty())
                        _lastPaymentAttempt.value = PaymentAttemptFeedback(
                            plan = matchedPlan,
                            subscriptionId = subscriptionId,
                            isCancelled = false,
                            message = verification.reason,
                        )
                        _actionMessage.value = "Payment verification failed: ${verification.reason}"
                        return@launch
                    }
                    is RazorpayOrderClient.PaymentVerificationOutcome.Verified,
                    RazorpayOrderClient.PaymentVerificationOutcome.RequiresRepositoryConfirmation -> Unit
                }

                // Guarantee the PENDING subscription document exists before attaching the verified payment reference.
                ensurePendingRecordPersisted(subscriptionId)
                pendingCreateJobs.remove(subscriptionId)?.join()
                persistedSubscriptionIds.remove(subscriptionId)

                commerceRepository.attachRazorpayPaymentId(
                    subscriptionId = subscriptionId,
                    paymentId = cleanId,
                    orderId = resolvedOrderId,
                    signature = resolvedSignature,
                    fsqId = account?.fsqId.orEmpty(),
                    userEmail = account?.email.orEmpty(),
                    fallbackPlan = matchedPlan,
                    fallbackConfig = configSnapshot,
                )
                    .onSuccess { activatedRecord ->
                        FasynqAdManager.setAdFree(true)
                        _latestCompletedReceipt.value = activatedRecord
                        val slotDesc = if (activatedRecord.status == "QUEUED") {
                            "Slot 2 · Backup Plan"
                        } else {
                            "Slot 1 · Active Plan"
                        }
                        val confirmedMsg =
                            "Subscription Confirmed! ID: $subscriptionId • Payment: $cleanId • Plan: ${matchedPlan.name} ($slotDesc)."
                        _actionMessage.value = confirmedMsg
                        _paymentSuccessNavEvent.value = PaymentSuccessNavigationEvent(
                            id = navEventSequence.incrementAndGet(),
                            subscriptionId = subscriptionId,
                            paymentId = cleanId,
                            message = confirmedMsg,
                        )
                    }
                    .onFailure { err ->
                        FasynqAdManager.setAdFree(existingSlots.unexpiredPlans.isNotEmpty())
                        val failMsg = err.localizedMessage ?: "Payment verification sync failed ($cleanId)."
                        _lastPaymentAttempt.value = PaymentAttemptFeedback(
                            plan = matchedPlan,
                            subscriptionId = subscriptionId,
                            isCancelled = false,
                            message = failMsg,
                        )
                        _actionMessage.value = failMsg
                    }
            } finally {
                verifyingSubscriptionIds.remove(subscriptionId)
                releaseCheckoutLock()
            }
        }
    }

    fun onRazorpayPaymentCancelled(subscriptionId: String) {
        val currentOrder = _activeCheckoutOrder.value
        val account = (accountState.value as? AccountUiState.Success)?.account
        _activeCheckoutOrder.value = null
        releaseCheckoutLock()
        val matchedPlan = billingConfig.value.plans.firstOrNull { it.planId == currentOrder?.planId }
            ?: BillingConfig.DEFAULT_PLANS.first()
        val msg = "Payment was cancelled before completion. No subscription access was granted."
        _lastPaymentAttempt.value = PaymentAttemptFeedback(
            plan = matchedPlan,
            subscriptionId = subscriptionId,
            isCancelled = true,
            message = msg,
        )
        _actionMessage.value = msg
        if (subscriptionId.isNotBlank()) {
            ensurePendingRecordPersisted(subscriptionId)
            viewModelScope.launch {
                pendingCreateJobs.remove(subscriptionId)?.join()
                persistedSubscriptionIds.remove(subscriptionId)
                commerceRepository.markSubscriptionAttemptClosed(
                    subscriptionId = subscriptionId,
                    status = "CANCELLED",
                    reason = "Cancelled by user",
                    fsqId = account?.fsqId.orEmpty(),
                    userEmail = account?.email.orEmpty(),
                )
            }
        }
    }

    fun onRazorpayPaymentError(subscriptionId: String, reason: String) {
        val currentOrder = _activeCheckoutOrder.value
        val account = (accountState.value as? AccountUiState.Success)?.account
        _activeCheckoutOrder.value = null
        releaseCheckoutLock()
        val matchedPlan = billingConfig.value.plans.firstOrNull { it.planId == currentOrder?.planId }
            ?: BillingConfig.DEFAULT_PLANS.first()
        val cleanReason = reason.trim().ifBlank { "Payment did not complete." }
        val isInvalid = cleanReason.contains("invalid", ignoreCase = true)
        _lastPaymentAttempt.value = PaymentAttemptFeedback(
            plan = matchedPlan,
            subscriptionId = subscriptionId,
            isCancelled = false,
            message = cleanReason,
        )
        _actionMessage.value = "Payment failed: $cleanReason"
        if (subscriptionId.isNotBlank()) {
            ensurePendingRecordPersisted(subscriptionId)
            viewModelScope.launch {
                pendingCreateJobs.remove(subscriptionId)?.join()
                persistedSubscriptionIds.remove(subscriptionId)
                commerceRepository.markSubscriptionAttemptClosed(
                    subscriptionId = subscriptionId,
                    status = if (isInvalid) "INVALID" else "FAILED",
                    reason = cleanReason,
                    fsqId = account?.fsqId.orEmpty(),
                    userEmail = account?.email.orEmpty(),
                )
            }
        }
    }

    fun applyReferralCode(rawCode: String) {
        val account = (accountState.value as? AccountUiState.Success)?.account ?: return
        val bonus = billingConfig.value.signupBonusInr
        val pct = billingConfig.value.referralCommissionPercent
        val pctLabel = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else "$pct%"
        viewModelScope.launch {
            commerceRepository.applyReferralCode(account, rawCode, signupBonusInr = bonus)
                .onSuccess {
                    _actionMessage.value =
                        "Referral code ${rawCode.trim().uppercase()} applied & permanently locked! Your referrer earns $pctLabel recurring commission on your subscription purchases."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not apply referral code."
                }
        }
    }

    fun submitWithdrawal(
        method: String,
        amountInr: Double,
        voucherBrand: String,
        upiId: String,
        bankAccountNumber: String,
        bankIfsc: String,
        accountHolderName: String,
        onDone: () -> Unit,
    ) {
        val account = (accountState.value as? AccountUiState.Success)?.account ?: return
        viewModelScope.launch {
            commerceRepository.submitWithdrawalRequest(
                account = account,
                method = method,
                amountInr = amountInr,
                voucherBrand = voucherBrand,
                upiId = upiId,
                bankAccountNumber = bankAccountNumber,
                bankIfsc = bankIfsc,
                accountHolderName = accountHolderName,
                config = billingConfig.value,
            ).onSuccess {
                _actionMessage.value = "Withdrawal request submitted (In Process). Track status below."
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not submit withdrawal request."
            }
        }
    }

    fun submitTicket(category: String, subject: String, message: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.submitSupportTicket(category, subject, message)
                .onSuccess {
                    _actionMessage.value = "Submitted to Fasynq Support. Thank you!"
                    onSuccess()
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Unable to submit support report."
                }
        }
    }

    fun deleteAccountCloudData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAccountData()
                .onSuccess {
                    FasynqAdManager.setAdFree(false)
                    _actionMessage.value = "Account profile data removed from server."
                    onDeleted()
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to remove account data."
                }
        }
    }
}
