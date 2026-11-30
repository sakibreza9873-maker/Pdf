package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.FasynqAdManager
import com.example.data.account.AccountRepository
import com.example.data.account.SupportTicket
import com.example.data.account.UserAccount
import com.example.data.billing.AppLegalPage
import com.example.data.billing.AppNotification
import com.example.data.billing.BillingConfig
import com.example.data.billing.FasynqCommerceRepository
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.data.billing.WithdrawalRequest
import com.example.data.model.AppLocalPreferences
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModel(
    private val repository: AccountRepository,
    private val commerceRepository: FasynqCommerceRepository,
    private val currentUserId: String,
) : ViewModel() {

    private var streakCheckedThisSession = false

    val accountState: StateFlow<AccountUiState> = repository.observeAccount(currentUserId)
        .onEach { account ->
            val adFreeActive = account != null && SubscriptionBillingEngine.isSubscriptionActive(
                isAdFreeFlag = account.isAdFree,
                subscriptionExpiresAtMs = account.subscriptionExpiresAtMs,
            )
            FasynqAdManager.setAdFree(adFreeActive)
            if (account != null && !streakCheckedThisSession) {
                streakCheckedThisSession = true
                viewModelScope.launch {
                    commerceRepository.recordDailyStreakCheckIn(account)
                }
            }
        }
        .map<UserAccount?, AccountUiState> { AccountUiState.Success(it) }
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

    val subscriptions: StateFlow<List<SubscriptionRecord>> =
        commerceRepository.observeUserSubscriptions(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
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
            acc != null && SubscriptionBillingEngine.isSubscriptionActive(acc.isAdFree, acc.subscriptionExpiresAtMs)
        }
        .distinctUntilChanged()
        .flatMapLatest { isAdFree ->
            commerceRepository.observeNotifications(currentUserId, isAdFree)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    private val _activeCheckoutOrder = MutableStateFlow<SubscriptionRecord?>(null)
    val activeCheckoutOrder: StateFlow<SubscriptionRecord?> = _activeCheckoutOrder.asStateFlow()

    private val _lastPaymentAttempt = MutableStateFlow<PaymentAttemptFeedback?>(null)
    val lastPaymentAttempt: StateFlow<PaymentAttemptFeedback?> = _lastPaymentAttempt.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun dismissPaymentAttemptFeedback() {
        _lastPaymentAttempt.value = null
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
        val config = billingConfig.value
        val breakdown = SubscriptionBillingEngine.calculateBreakdown(
            plan = plan,
            gstPercent = config.gstPercent,
            processingFeeInr = config.processingFeeInr,
        )
        val validation = RazorpayCheckoutHelper.validateCheckoutReady(
            razorpayKeyId = config.razorpayKeyId,
            paymentMode = config.razorpayMode,
            amountPaise = breakdown.totalPaise,
            subscriptionEnabled = config.subscriptionEnabled,
        )
        if (validation.isFailure) {
            _actionMessage.value = validation.exceptionOrNull()?.localizedMessage
                ?: "Subscriptions are currently unavailable."
            return
        }

        _lastPaymentAttempt.value = null
        viewModelScope.launch {
            commerceRepository.createPendingSubscription(account, plan, config)
                .onSuccess { record ->
                    _activeCheckoutOrder.value = record
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Unable to create subscription order."
                }
        }
    }

    fun retryLastSubscriptionPurchase() {
        val attempt = _lastPaymentAttempt.value ?: return
        startSubscriptionPurchase(attempt.plan)
    }

    fun onRazorpayPaymentCaptured(subscriptionId: String, paymentId: String) {
        val currentOrder = _activeCheckoutOrder.value
        _activeCheckoutOrder.value = null
        _lastPaymentAttempt.value = null
        val cleanId = paymentId.trim()
        if (cleanId.length < 8) {
            onRazorpayPaymentError(subscriptionId, "Missing valid Razorpay payment ID. Please retry.")
            return
        }
        viewModelScope.launch {
            commerceRepository.attachRazorpayPaymentId(subscriptionId, cleanId)
                .onSuccess {
                    _actionMessage.value =
                        "Payment $cleanId received for $subscriptionId. Verification is Pending; your plan activates once verified."
                }
                .onFailure { err ->
                    val plan = billingConfig.value.plans.firstOrNull { it.planId == currentOrder?.planId }
                        ?: BillingConfig.DEFAULT_PLANS.first()
                    _lastPaymentAttempt.value = PaymentAttemptFeedback(
                        plan = plan,
                        subscriptionId = subscriptionId,
                        isCancelled = false,
                        message = err.localizedMessage ?: "Payment reference sync failed ($cleanId).",
                    )
                    _actionMessage.value = err.localizedMessage ?: "Payment captured ($cleanId); sync pending."
                }
        }
    }

    fun onRazorpayPaymentCancelled(subscriptionId: String) {
        val currentOrder = _activeCheckoutOrder.value
        _activeCheckoutOrder.value = null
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
            viewModelScope.launch {
                commerceRepository.markSubscriptionAttemptClosed(
                    subscriptionId = subscriptionId,
                    status = "CANCELLED",
                    reason = "Cancelled by user",
                )
            }
        }
    }

    fun onRazorpayPaymentError(subscriptionId: String, reason: String) {
        val currentOrder = _activeCheckoutOrder.value
        _activeCheckoutOrder.value = null
        val matchedPlan = billingConfig.value.plans.firstOrNull { it.planId == currentOrder?.planId }
            ?: BillingConfig.DEFAULT_PLANS.first()
        val cleanReason = reason.trim().ifBlank { "Payment did not complete." }
        _lastPaymentAttempt.value = PaymentAttemptFeedback(
            plan = matchedPlan,
            subscriptionId = subscriptionId,
            isCancelled = false,
            message = cleanReason,
        )
        _actionMessage.value = "Payment failed: $cleanReason"
        if (subscriptionId.isNotBlank()) {
            viewModelScope.launch {
                commerceRepository.markSubscriptionAttemptClosed(
                    subscriptionId = subscriptionId,
                    status = "FAILED",
                    reason = cleanReason,
                )
            }
        }
    }

    fun applyReferralCode(rawCode: String) {
        val account = (accountState.value as? AccountUiState.Success)?.account ?: return
        val bonus = billingConfig.value.signupBonusInr
        viewModelScope.launch {
            commerceRepository.applyReferralCode(account, rawCode, signupBonusInr = bonus)
                .onSuccess {
                    _actionMessage.value =
                        "Referral applied! Both you & your referrer have ₹${bonus.toInt()} In Process — complete a 7-day consecutive streak within 15 days to unlock."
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
