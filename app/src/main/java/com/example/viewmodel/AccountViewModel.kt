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
            )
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

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun dismissCheckoutOrder() {
        _activeCheckoutOrder.value = null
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
        viewModelScope.launch {
            commerceRepository.createPendingSubscription(account, plan, config)
                .onSuccess { record ->
                    if (config.razorpayKeyId.isNotBlank()) {
                        _activeCheckoutOrder.value = record
                    } else {
                        _actionMessage.value =
                            "Order ${record.subscriptionId} created (Pending). Configure Razorpay Key ID in Admin Panel to launch live checkout, or verify directly in Admin Panel."
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Unable to create subscription order."
                }
        }
    }

    fun onRazorpayPaymentCaptured(subscriptionId: String, paymentId: String) {
        _activeCheckoutOrder.value = null
        viewModelScope.launch {
            commerceRepository.attachRazorpayPaymentId(subscriptionId, paymentId)
                .onSuccess {
                    _actionMessage.value =
                        "Payment $paymentId recorded for $subscriptionId. Verification is Pending; use Report Issue if delayed."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Payment captured ($paymentId); sync pending."
                }
        }
    }

    fun onRazorpayPaymentError(reason: String) {
        _activeCheckoutOrder.value = null
        _actionMessage.value = "Checkout not completed: $reason. Your Pending order is saved in Subscription History."
    }

    fun applyReferralCode(rawCode: String) {
        val account = (accountState.value as? AccountUiState.Success)?.account ?: return
        viewModelScope.launch {
            commerceRepository.applyReferralCode(account, rawCode)
                .onSuccess {
                    _actionMessage.value =
                        "Referral code applied! ₹5 welcome bonus is In Process — complete a 5-day consecutive streak to unlock."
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
