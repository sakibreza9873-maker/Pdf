package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.FasynqAdManager
import com.example.core.RuntimeSafetyGuard
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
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
import com.razorpay.Checkout
import com.razorpay.ExternalWalletListener
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.MainTab
import com.example.engine.FileExportHelper
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.audio.rememberMicroClickSoundManager
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.FasynqFloatingGlassBottomBar
import com.example.ui.components.FasynqGlassNavRail
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrandedSplashScreen
import com.example.ui.screens.ExamPhotoResizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageCompressorScreen
import com.example.ui.screens.ImageCropperTool
import com.example.ui.screens.ImageResizer
import com.example.ui.screens.ImageWorkspaceScreen
import com.example.ui.screens.InImageTextEditorScreen
import com.example.ui.screens.InstantCopyOcrScreen
import com.example.diagnostics.BuildDiagnosticsScreen
import com.example.ocrscanner.OcrScannerScreen
import com.example.pdfcompressor.PdfCompressorScreen
import com.example.pdfmetadata.PdfMetadataScreen
import com.example.pdfwatermark.PdfWatermarkScreen
import com.example.ui.screens.PdfMergeScreen
import com.example.ui.screens.PdfSplitScreen
import com.example.ui.screens.PdfWorkspaceScreen
import com.example.ui.screens.PgRemoverFlowScreen
import com.example.ui.screens.PrivacyCenterDialog
import com.example.ui.screens.QrBarcodeStudioScreen
import com.example.ui.screens.QuickCalculatorScreen
import com.example.ui.screens.QuickNotesToPdfScreen
import com.example.ui.screens.ToolExecutionScreen
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.navigation.DeepLinkDestination
import com.example.ui.navigation.DeepLinkRouter
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.AccountViewModel
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.PaymentAttemptFeedback
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private data class PendingDeepLink(
    val id: Long,
    val destination: DeepLinkDestination,
)

class MainActivity : ComponentActivity(), PaymentResultWithDataListener, ExternalWalletListener {

    private val _pendingDeepLink = MutableStateFlow<PendingDeepLink?>(null)
    private var deepLinkSequence: Long = 0L

    private var pendingRazorpaySubscriptionId: String? = null
    private var onRazorpayPaymentSuccessCallback: ((subscriptionId: String, paymentId: String) -> Unit)? = null
    private var onRazorpayPaymentErrorCallback: ((subscriptionId: String, reason: String) -> Unit)? = null
    private var onRazorpayPaymentDismissCallback: ((subscriptionId: String) -> Unit)? = null

    fun registerRazorpayCallbacks(
        subscriptionId: String,
        onSuccess: (subscriptionId: String, paymentId: String) -> Unit,
        onError: (subscriptionId: String, reason: String) -> Unit,
        onDismiss: (subscriptionId: String) -> Unit,
    ) {
        pendingRazorpaySubscriptionId = subscriptionId
        onRazorpayPaymentSuccessCallback = onSuccess
        onRazorpayPaymentErrorCallback = onError
        onRazorpayPaymentDismissCallback = onDismiss
    }

    fun clearRazorpayCallbacks(subscriptionId: String? = null) {
        if (subscriptionId == null || pendingRazorpaySubscriptionId == subscriptionId) {
            pendingRazorpaySubscriptionId = null
            onRazorpayPaymentSuccessCallback = null
            onRazorpayPaymentErrorCallback = null
            onRazorpayPaymentDismissCallback = null
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val subId = pendingRazorpaySubscriptionId
        val callback = onRazorpayPaymentSuccessCallback
        clearRazorpayCallbacks()
        if (subId != null && callback != null) {
            val resolvedPaymentId = razorpayPaymentId?.trim().takeUnless { it.isNullOrEmpty() }
                ?: paymentData?.paymentId?.trim().orEmpty()
            runOnUiThread { callback(subId, resolvedPaymentId) }
        }
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        val subId = pendingRazorpaySubscriptionId.orEmpty()
        val errorCallback = onRazorpayPaymentErrorCallback
        val dismissCallback = onRazorpayPaymentDismissCallback
        clearRazorpayCallbacks()
        runOnUiThread {
            if (code == Checkout.PAYMENT_CANCELED) {
                dismissCallback?.invoke(subId)
            } else {
                errorCallback?.invoke(subId, RazorpayCheckoutHelper.extractReadableError(code, response))
            }
        }
    }

    override fun onExternalWalletSelected(walletName: String?, paymentData: PaymentData?) {
        val subId = pendingRazorpaySubscriptionId.orEmpty()
        val errorCallback = onRazorpayPaymentErrorCallback
        clearRazorpayCallbacks()
        val label = walletName?.trim()?.takeIf { it.isNotEmpty() } ?: "External wallet"
        runOnUiThread {
            errorCallback?.invoke(subId, "$label selected, but payment confirmation was not completed. Please retry.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Preload native Razorpay SDK assets safely off the critical path
        RazorpayCheckoutHelper.preload(applicationContext)

        // STEP 3: Off-main-thread stale temp file sweep so startup stays fast and cache stays bounded
        RuntimeSafetyGuard.sweepStaleTempFilesAsync(applicationContext)

        // STEP 4: Queue cold-launch fasynq:// deep link once (skip on configuration recreation)
        if (savedInstanceState == null) {
            enqueueDeepLinkIfPresent(intent)
        }

        enableEdgeToEdge()

        setContent {
            EveryToolRoot(
                pendingDeepLink = _pendingDeepLink.asStateFlow(),
                onConsumeDeepLink = ::consumePendingDeepLink,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Warm-launch deep link routing without recreating the Activity or stacking duplicates
        enqueueDeepLinkIfPresent(intent)
    }

    private fun enqueueDeepLinkIfPresent(intent: Intent?) {
        val destination = DeepLinkRouter.parseIntent(intent) ?: return
        _pendingDeepLink.value = PendingDeepLink(
            id = ++deepLinkSequence,
            destination = destination,
        )
    }

    private fun consumePendingDeepLink(id: Long) {
        if (_pendingDeepLink.value?.id == id) {
            _pendingDeepLink.value = null
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(
                context = applicationContext,
                maxAgeMs = 10L * 60L * 1000L,
            )
        }
    }
}

private enum class RootStage {
    SPLASH,
    AUTH,
    HOME_AUTHENTICATED,
    HOME_OFFLINE,
}

@Composable
private fun EveryToolRoot(
    pendingDeepLink: StateFlow<PendingDeepLink?>,
    onConsumeDeepLink: (Long) -> Unit,
) {
    val appViewModel: AppViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AppViewModel(LocalPreferencesRepository(app.applicationContext))
            }
        },
    )

    val localPrefs by appViewModel.localPrefs.collectAsStateWithLifecycle()
    val themeMode = when (localPrefs.themeMode) {
        "LIGHT" -> AppThemeMode.LIGHT
        "SYSTEM" -> AppThemeMode.SYSTEM
        else -> AppThemeMode.DARK
    }

    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser,
    )
    val queuedDeepLink by pendingDeepLink.collectAsStateWithLifecycle()
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var offlineGuestMode by rememberSaveable { mutableStateOf(false) }

    val soundManager = rememberMicroClickSoundManager(enabled = localPrefs.soundEnabled)
    val hapticManager = rememberHapticFeedbackManager(
        enabled = localPrefs.hapticFeedback,
        soundManager = soundManager,
    )

    val stage = when {
        !splashCompleted -> RootStage.SPLASH
        currentUser != null -> RootStage.HOME_AUTHENTICATED
        offlineGuestMode -> RootStage.HOME_OFFLINE
        else -> RootStage.AUTH
    }

    // Dispatch queued cold/warm deep links strictly after Splash and Auth/Session check complete
    LaunchedEffect(stage, queuedDeepLink?.id) {
        val pending = queuedDeepLink ?: return@LaunchedEffect
        if (stage == RootStage.HOME_AUTHENTICATED || stage == RootStage.HOME_OFFLINE) {
            appViewModel.applyDeepLink(pending.destination)
            onConsumeDeepLink(pending.id)
        }
    }

    FasynqTheme(themeMode = themeMode) {
        CompositionLocalProvider(
            LocalSoundEffectManager provides soundManager,
            LocalHapticFeedbackManager provides hapticManager,
        ) {
            // Always paint a solid full-bleed theme surface underneath so startup, resume,
            // route crossfades, and back navigation can never reveal a black window frame.
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Box(modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize())) {
                    Crossfade(
                        targetState = stage,
                        animationSpec = tween(durationMillis = 180),
                        label = "fasynq_root_stage",
                    ) { activeStage ->
                    when (activeStage) {
                        RootStage.SPLASH -> {
                            val splashActivity = LocalActivity.current
                            BrandedSplashScreen(
                                onReady = {
                                    splashCompleted = true
                                    FasynqAdManager.onSplashCompleted(splashActivity)
                                },
                            )
                        }
                        RootStage.HOME_AUTHENTICATED -> {
                            val signedInUser = currentUser
                            if (signedInUser != null) {
                                // Strictly auth-gated Firestore AccountViewModel keyed by UID
                                key(signedInUser.uid) {
                                    AuthenticatedEveryToolShell(
                                        firebaseUser = signedInUser,
                                        appViewModel = appViewModel,
                                        onSignedOut = { offlineGuestMode = false },
                                    )
                                }
                            } else {
                                AuthScreen(
                                    onAuthSuccess = { offlineGuestMode = false },
                                    onContinueOffline = { offlineGuestMode = true },
                                )
                            }
                        }
                        RootStage.HOME_OFFLINE -> {
                            // Pure local-only workspace — zero Firestore reads or listeners instantiated
                            EveryToolMainShell(
                                firebaseUser = null,
                                userAccount = null,
                                tickets = emptyList(),
                                accountActionMessage = null,
                                onClearAccountMessage = {},
                                appViewModel = appViewModel,
                                onSignedIn = { offlineGuestMode = false },
                                onSignedOut = { offlineGuestMode = false },
                                onUpdateDisplayName = {},
                                onSyncPrefsToCloud = {},
                                onSubmitSupportTicket = { _, _, _, _ -> },
                                onDeleteAccountData = { it() },
                            )
                        }
                        RootStage.AUTH -> {
                            AuthScreen(
                                onAuthSuccess = { offlineGuestMode = false },
                                onContinueOffline = { offlineGuestMode = true },
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}


@Composable
private fun AuthenticatedEveryToolShell(
    firebaseUser: FirebaseUser,
    appViewModel: AppViewModel,
    onSignedOut: () -> Unit,
) {
    val localPrefs by appViewModel.localPrefs.collectAsStateWithLifecycle()
    val accountViewModel: AccountViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AccountViewModel(
                    repository = AccountRepository(db),
                    commerceRepository = FasynqCommerceRepository(db),
                    currentUserId = firebaseUser.uid,
                )
            }
        },
    )

    val accountState by accountViewModel.accountState.collectAsStateWithLifecycle()
    val tickets by accountViewModel.ticketsState.collectAsStateWithLifecycle()
    val billingConfig by accountViewModel.billingConfig.collectAsStateWithLifecycle()
    val appPages by accountViewModel.appPages.collectAsStateWithLifecycle()
    val subscriptions by accountViewModel.subscriptions.collectAsStateWithLifecycle()
    val referrals by accountViewModel.referrals.collectAsStateWithLifecycle()
    val withdrawals by accountViewModel.withdrawals.collectAsStateWithLifecycle()
    val notifications by accountViewModel.notifications.collectAsStateWithLifecycle()
    val activeCheckoutOrder by accountViewModel.activeCheckoutOrder.collectAsStateWithLifecycle()
    val lastPaymentAttempt by accountViewModel.lastPaymentAttempt.collectAsStateWithLifecycle()
    val actionMessage by accountViewModel.actionMessage.collectAsStateWithLifecycle()

    LaunchedEffect(firebaseUser.uid) {
        accountViewModel.ensureProvisioned(firebaseUser, localPrefs)
    }

    val syncedAccount = (accountState as? AccountUiState.Success)?.account
    var hydratedOnce by remember(firebaseUser.uid) { mutableStateOf(false) }
    LaunchedEffect(syncedAccount) {
        if (syncedAccount != null && !hydratedOnce) {
            hydratedOnce = true
            appViewModel.applyCloudPreferences(
                themeMode = syncedAccount.themeMode,
                language = syncedAccount.language,
                hapticFeedback = syncedAccount.hapticFeedback,
                notificationsEnabled = syncedAccount.notificationsEnabled,
                defaultPdfQuality = syncedAccount.defaultPdfQuality,
                defaultImageFormat = syncedAccount.defaultImageFormat,
            )
        }
    }

    val hostActivity = LocalActivity.current as? MainActivity
    val checkoutOrder = activeCheckoutOrder
    DisposableEffect(hostActivity) {
        onDispose {
            hostActivity?.clearRazorpayCallbacks()
        }
    }
    LaunchedEffect(checkoutOrder?.subscriptionId) {
        val order = checkoutOrder ?: return@LaunchedEffect
        val activity = hostActivity
        if (activity == null) {
            accountViewModel.onRazorpayPaymentError(
                subscriptionId = order.subscriptionId,
                reason = "Unable to open Razorpay Checkout right now. Please try again.",
            )
            return@LaunchedEffect
        }
        val amountPaise = kotlin.math.round(order.totalPayableInr * 100.0).toLong()
        val readyCheck = RazorpayCheckoutHelper.validateCheckoutReady(
            razorpayKeyId = billingConfig.razorpayKeyId,
            paymentMode = billingConfig.razorpayMode,
            amountPaise = amountPaise,
            subscriptionEnabled = billingConfig.subscriptionEnabled,
        )
        if (readyCheck.isFailure) {
            accountViewModel.onRazorpayPaymentError(
                subscriptionId = order.subscriptionId,
                reason = readyCheck.exceptionOrNull()?.localizedMessage
                    ?: "Razorpay checkout is not configured yet.",
            )
            return@LaunchedEffect
        }
        activity.registerRazorpayCallbacks(
            subscriptionId = order.subscriptionId,
            onSuccess = { subId, paymentId ->
                accountViewModel.onRazorpayPaymentCaptured(subId, paymentId)
            },
            onError = { subId, reason ->
                accountViewModel.onRazorpayPaymentError(subId, reason)
            },
            onDismiss = { subId ->
                accountViewModel.onRazorpayPaymentCancelled(subId)
            },
        )
        // Suppress App Open ad while Razorpay's internal CheckoutActivity / UPI intent is foregrounded
        FasynqAdManager.markExternalPickerLaunched()
        val launchRes = RazorpayCheckoutHelper.openNativeCheckout(
            activity = activity,
            razorpayKeyId = billingConfig.razorpayKeyId,
            paymentMode = billingConfig.razorpayMode,
            amountPaise = amountPaise,
            subscriptionId = order.subscriptionId,
            planId = order.planId,
            planName = order.planName,
            userName = syncedAccount?.displayName ?: firebaseUser.displayName.orEmpty(),
            userEmail = syncedAccount?.email ?: firebaseUser.email.orEmpty(),
            fsqId = syncedAccount?.fsqId.orEmpty(),
        )
        launchRes.onFailure { err ->
            activity.clearRazorpayCallbacks(order.subscriptionId)
            accountViewModel.onRazorpayPaymentError(
                subscriptionId = order.subscriptionId,
                reason = err.localizedMessage ?: "Failed to launch Razorpay Checkout.",
            )
        }
    }

    EveryToolMainShell(
        firebaseUser = firebaseUser,
        userAccount = syncedAccount,
        tickets = tickets,
        accountActionMessage = actionMessage ?: (accountState as? AccountUiState.Error)?.message,
        onClearAccountMessage = accountViewModel::clearActionMessage,
        appViewModel = appViewModel,
        onSignedIn = {},
        onSignedOut = onSignedOut,
        onUpdateDisplayName = accountViewModel::updateDisplayName,
        onSyncPrefsToCloud = { updatedPrefs -> accountViewModel.syncPreferences(updatedPrefs) },
        onSubmitSupportTicket = accountViewModel::submitTicket,
        onDeleteAccountData = accountViewModel::deleteAccountCloudData,
        billingConfig = billingConfig,
        subscriptions = subscriptions,
        referrals = referrals,
        withdrawals = withdrawals,
        notifications = notifications,
        appPages = appPages,
        lastPaymentAttempt = lastPaymentAttempt,
        onPurchasePlan = accountViewModel::startSubscriptionPurchase,
        onRetryPayment = accountViewModel::retryLastSubscriptionPurchase,
        onDismissPaymentFeedback = accountViewModel::dismissPaymentAttemptFeedback,
        onApplyReferralCode = accountViewModel::applyReferralCode,
        onSubmitWithdrawal = accountViewModel::submitWithdrawal,
    )
}

@Composable
private fun EveryToolMainShell(
    firebaseUser: FirebaseUser?,
    userAccount: UserAccount?,
    tickets: List<SupportTicket>,
    accountActionMessage: String?,
    onClearAccountMessage: () -> Unit,
    appViewModel: AppViewModel,
    onSignedIn: () -> Unit,
    onSignedOut: () -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onSyncPrefsToCloud: (com.example.data.model.AppLocalPreferences) -> Unit,
    onSubmitSupportTicket: (String, String, String, () -> Unit) -> Unit,
    onDeleteAccountData: (() -> Unit) -> Unit,
    billingConfig: BillingConfig = BillingConfig(),
    subscriptions: List<SubscriptionRecord> = emptyList(),
    referrals: List<ReferralRecord> = emptyList(),
    withdrawals: List<WithdrawalRequest> = emptyList(),
    notifications: List<AppNotification> = emptyList(),
    appPages: Map<String, AppLegalPage> = FasynqCommerceRepository.DEFAULT_LEGAL_PAGES,
    lastPaymentAttempt: PaymentAttemptFeedback? = null,
    onPurchasePlan: (SubscriptionPlan) -> Unit = {},
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    onApplyReferralCode: (String) -> Unit = {},
    onSubmitWithdrawal: (String, Double, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    val soundManager = LocalSoundEffectManager.current
    val localPrefs by appViewModel.localPrefs.collectAsStateWithLifecycle()
    val navState by appViewModel.navState.collectAsStateWithLifecycle()
    val searchQuery by appViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by appViewModel.searchResults.collectAsStateWithLifecycle()
    val feedbackMessage by appViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isHomeRefreshing by appViewModel.isHomeRefreshing.collectAsStateWithLifecycle()
    val dashboardRefreshTick by appViewModel.dashboardRefreshTick.collectAsStateWithLifecycle()

    val hostActivity = LocalActivity.current

    val openToolWithAdPacing: (com.example.data.model.ToolDefinition) -> Unit = remember(hostActivity, appViewModel) {
        { tool ->
            FasynqAdManager.maybeShowInterstitialOnTransition(hostActivity) {
                appViewModel.openTool(tool)
            }
        }
    }

    val openToolIdWithAdPacing: (String) -> Unit = remember(hostActivity, appViewModel) {
        { toolId ->
            FasynqAdManager.maybeShowInterstitialOnTransition(hostActivity) {
                appViewModel.openToolById(toolId)
            }
        }
    }

    val toggleFavoriteWithSound: (String) -> Unit = remember(soundManager, appViewModel) {
        { toolId ->
            soundManager.playSavedTick()
            appViewModel.toggleFavorite(toolId)
        }
    }

    val chainToTool: (String) -> Unit = remember(soundManager, openToolIdWithAdPacing) {
        { toolId ->
            soundManager.playClick()
            openToolIdWithAdPacing(toolId)
        }
    }

    var showQuickEasyShare by remember { mutableStateOf(false) }

    val isHindi = localPrefs.language == "HI"
    val displayName = userAccount?.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "Creator"

    // Full-screen studios: PG Remover OR active Tool Execution
    if (navState.isPgRemoverOpen) {
        PgRemoverFlowScreen(
            onboardingCompleted = localPrefs.pgOnboardingCompleted,
            hapticEnabled = localPrefs.hapticFeedback,
            onMarkOnboardingComplete = appViewModel::markPgOnboardingComplete,
            onChainToTool = chainToTool,
            onClose = appViewModel::closeActiveTool,
            onReportIssue = {
                appViewModel.closeActiveTool()
                appViewModel.selectTab(MainTab.ACCOUNT)
            },
        )
        return
    }

    if (navState.isDiagnosticsOpen) {
        BuildDiagnosticsScreen(
            hapticEnabled = localPrefs.hapticFeedback,
            onBack = { appViewModel.setShowDiagnostics(false) },
        )
        return
    }

    val activeTool = navState.activeTool
    if (activeTool != null) {
        if (activeTool.id == "image_cropper") {
            ImageCropperTool(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "in_image_text_editor") {
            InImageTextEditorScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onChainToTool = chainToTool,
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "exam_photo_resizer") {
            ExamPhotoResizerScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onChainToTool = chainToTool,
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "qr_barcode_studio") {
            QrBarcodeStudioScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "instant_copy_ocr") {
            InstantCopyOcrScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onChainToTool = chainToTool,
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "quick_notes_pdf") {
            QuickNotesToPdfScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onChainToTool = chainToTool,
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "quick_calculator") {
            QuickCalculatorScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.id == "image_compressor") {
            ImageCompressorScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onChainToTool = chainToTool,
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "image_resizer") {
            ImageResizer(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "merge_pdf" || activeTool.id == "batch_merge_pdf") {
            PdfMergeScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id in setOf("split_pdf", "extract_pages", "split_by_range", "split_individual_pages")) {
            PdfSplitScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id in setOf("compress_pdf", "advanced_compression", "reduce_image_quality", "reduce_resolution", "optimize_for_web")) {
            PdfCompressorScreen(
                initialToolId = activeTool.id,
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onChainToTool = chainToTool,
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id == "add_watermark") {
            PdfWatermarkScreen(
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id in setOf("edit_metadata", "check_pdf_metadata", "remove_metadata", "remove_sensitive_metadata")) {
            PdfMetadataScreen(
                initialToolId = activeTool.id,
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        if (activeTool.id in setOf("ocr_scanner", "scan_to_pdf", "camera_to_pdf", "searchable_pdf", "image_to_text")) {
            OcrScannerScreen(
                initialToolId = activeTool.id,
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
                onReportIssue = {
                    appViewModel.closeActiveTool()
                    appViewModel.selectTab(MainTab.ACCOUNT)
                },
            )
            return
        }
        ToolExecutionScreen(
            tool = activeTool,
            prefs = localPrefs,
            isFavorite = activeTool.id in localPrefs.favoriteToolIds,
            onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
            onChainToTool = chainToTool,
            onBack = appViewModel::closeActiveTool,
            onReportIssue = {
                appViewModel.closeActiveTool()
                appViewModel.selectTab(MainTab.ACCOUNT)
            },
        )
        return
    }

    if (showQuickEasyShare) {
        EasyShareModalSheet(
            initialPayload = null,
            onDismiss = { showQuickEasyShare = false },
        )
    }

    // Clean Back navigation on main shell: dismiss open dialogs or return to Home tab cleanly
    BackHandler(
        enabled = navState.showPrivacyCenter || navState.showWhatsNew || navState.selectedTab != MainTab.HOME,
    ) {
        when {
            navState.showPrivacyCenter -> appViewModel.setShowPrivacyCenter(false)
            navState.showWhatsNew -> appViewModel.setShowWhatsNew(false)
            navState.selectedTab != MainTab.HOME -> appViewModel.selectTab(MainTab.HOME)
        }
    }

    // 4 Core Navigation Sections: Home | PDF | Image | Account
    val tabLabels = remember(isHindi) {
        mapOf(
            MainTab.HOME to if (isHindi) "होम" else "Home",
            MainTab.PDF to "PDF",
            MainTab.IMAGE to if (isHindi) "इमेज" else "Image",
            MainTab.ACCOUNT to if (isHindi) "अकाउंट" else "Account",
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(
                modifier = contentModifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                    when (navState.selectedTab) {
                        MainTab.HOME -> HomeScreen(
                            displayName = displayName,
                            isSignedIn = firebaseUser != null,
                            prefs = localPrefs,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            isRefreshing = isHomeRefreshing,
                            refreshTick = dashboardRefreshTick,
                            onRefresh = {
                                soundManager.playSoftTick()
                                appViewModel.refreshHomeDashboard {
                                    RuntimeSafetyGuard.sweepStaleTempFilesAsync(context.applicationContext)
                                }
                            },
                            onSearchQueryChange = appViewModel::updateSearchQuery,
                            onCommitSearch = appViewModel::commitSearchQuery,
                            onClearSearchHistory = {
                                soundManager.playClick()
                                appViewModel.clearSearchHistory()
                            },
                            onClearRecentHistory = {
                                soundManager.playClick()
                                appViewModel.clearUsageHistory()
                                appViewModel.showFeedback(true, "Cleared recent tools & search history")
                            },
                            onOpenPdfWorkspace = {
                                soundManager.playClick()
                                appViewModel.selectTab(MainTab.PDF)
                            },
                            onOpenImageWorkspace = {
                                soundManager.playClick()
                                appViewModel.selectTab(MainTab.IMAGE)
                            },
                            onOpenAccountTab = {
                                soundManager.playClick()
                                appViewModel.selectTab(MainTab.ACCOUNT)
                            },
                            onOpenTool = {
                                soundManager.playClick()
                                openToolWithAdPacing(it)
                            },
                            onQuickAction = { action ->
                                soundManager.playClick()
                                when (action) {
                                    "OPEN_PDF" -> openToolIdWithAdPacing("pdf_viewer")
                                    "SELECT_IMAGE" -> openToolIdWithAdPacing("pg_remover")
                                    "SCAN_DOC" -> openToolIdWithAdPacing("scan_to_pdf")
                                    "EASY_SHARE" -> showQuickEasyShare = true
                                }
                            },
                            onToggleFavorite = toggleFavoriteWithSound,
                            onOpenPrivacyCenter = {
                                soundManager.playClick()
                                appViewModel.setShowPrivacyCenter(true)
                            },
                            onOpenWhatsNew = {
                                soundManager.playClick()
                                appViewModel.setShowWhatsNew(true)
                            },
                        )

                        MainTab.PDF -> PdfWorkspaceScreen(
                            selectedCategory = navState.selectedPdfCategory,
                            prefs = localPrefs,
                            onSelectCategory = appViewModel::openPdfCategory,
                            onOpenTool = {
                                soundManager.playClick()
                                openToolWithAdPacing(it)
                            },
                            onToggleFavorite = toggleFavoriteWithSound,
                        )

                        MainTab.IMAGE -> ImageWorkspaceScreen(
                            prefs = localPrefs,
                            onLaunchPgRemover = {
                                soundManager.playClick()
                                openToolIdWithAdPacing("pg_remover")
                            },
                            onOpenTool = {
                                soundManager.playClick()
                                openToolWithAdPacing(it)
                            },
                            onToggleFavorite = toggleFavoriteWithSound,
                        )

                        MainTab.ACCOUNT -> AccountScreen(
                            firebaseUser = firebaseUser,
                            userAccount = userAccount,
                            tickets = tickets,
                            prefs = localPrefs,
                            statusMessage = accountActionMessage,
                            onClearStatusMessage = onClearAccountMessage,
                            onSignedIn = onSignedIn,
                            onSignedOut = onSignedOut,
                            onUpdateDisplayName = onUpdateDisplayName,
                            onUpdateTheme = { mode ->
                                soundManager.playSoftTick()
                                appViewModel.setThemeMode(mode)
                                onSyncPrefsToCloud(localPrefs.copy(themeMode = mode))
                            },
                            onUpdateDefaultSaveLocation = { locationId ->
                                soundManager.playSoftTick()
                                appViewModel.setDefaultSaveLocation(locationId)
                            },
                            onUpdateLanguage = { lang ->
                                soundManager.playSoftTick()
                                appViewModel.setLanguage(lang)
                                onSyncPrefsToCloud(localPrefs.copy(language = lang))
                            },
                            onUpdateHaptic = { enabled ->
                                soundManager.playSoftTick()
                                appViewModel.setHapticFeedback(enabled)
                                onSyncPrefsToCloud(localPrefs.copy(hapticFeedback = enabled))
                            },
                            onUpdateSound = { enabled ->
                                appViewModel.setSoundEnabled(enabled)
                            },
                            onUpdateNotifications = { enabled ->
                                soundManager.playSoftTick()
                                appViewModel.setNotificationsEnabled(enabled)
                                onSyncPrefsToCloud(localPrefs.copy(notificationsEnabled = enabled))
                            },
                            onUpdateDefaultPdfQuality = { quality ->
                                soundManager.playSoftTick()
                                appViewModel.setDefaultPdfQuality(quality)
                                onSyncPrefsToCloud(localPrefs.copy(defaultPdfQuality = quality))
                            },
                            onUpdateDefaultImageFormat = { fmt ->
                                soundManager.playSoftTick()
                                appViewModel.setDefaultImageFormat(fmt)
                                onSyncPrefsToCloud(localPrefs.copy(defaultImageFormat = fmt))
                            },
                            onOpenTool = { tool ->
                                openToolWithAdPacing(tool)
                            },
                            onRemoveSavedTool = toggleFavoriteWithSound,
                            onOpenSearchQuery = { query ->
                                appViewModel.updateSearchQuery(query)
                                appViewModel.selectTab(MainTab.HOME)
                            },
                            onOpenPrivacyCenter = { appViewModel.setShowPrivacyCenter(true) },
                            onOpenDiagnostics = { appViewModel.setShowDiagnostics(true) },
                            onClearLocalHistory = appViewModel::clearUsageHistory,
                            onSubmitSupportTicket = onSubmitSupportTicket,
                            onDeleteAccountData = onDeleteAccountData,
                            billingConfig = billingConfig,
                            subscriptions = subscriptions,
                            referrals = referrals,
                            withdrawals = withdrawals,
                            notifications = notifications,
                            appPages = appPages,
                            lastPaymentAttempt = lastPaymentAttempt,
                            onPurchasePlan = onPurchasePlan,
                            onRetryPayment = onRetryPayment,
                            onDismissPaymentFeedback = onDismissPaymentFeedback,
                            onApplyReferralCode = onApplyReferralCode,
                            onSubmitWithdrawal = onSubmitWithdrawal,
                        )
                    }

                    // Instant visual feedback pill when saving/removing tools or clearing history
                    AnimatedVisibility(
                        visible = feedbackMessage != null,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(180)),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
                    ) {
                        feedbackMessage?.let { (isPositive, msg) ->
                            Surface(
                                shape = CircleShape,
                                color = StudioGlass.modalContainerColor(),
                                tonalElevation = 4.dp,
                                border = StudioGlass.cardBorder(highlighted = isPositive),
                                modifier = Modifier.testTag("saved_feedback_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                ) {
                                    LuminousVectorIcon(
                                        imageVector = if (isPositive) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkRemove,
                                        contentDescription = null,
                                        size = 18.dp,
                                        active = isPositive,
                                    )
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (useNavRail) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = Color.Transparent,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    FasynqGlassNavRail(
                        selectedTab = navState.selectedTab,
                        tabLabels = tabLabels,
                        onSelectTab = { tab ->
                            soundManager.playClick()
                            appViewModel.selectTab(tab)
                        },
                    )
                    mainContent(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets.statusBars,
                containerColor = Color.Transparent,
                bottomBar = {
                    FasynqFloatingGlassBottomBar(
                        selectedTab = navState.selectedTab,
                        tabLabels = tabLabels,
                        onSelectTab = { tab ->
                            soundManager.playClick()
                            appViewModel.selectTab(tab)
                        },
                    )
                },
            ) { innerPadding ->
                mainContent(Modifier.padding(innerPadding))
            }
        }
    }

    if (navState.showPrivacyCenter) {
        var cacheBytes by remember { mutableStateOf(FileExportHelper.getTempCacheSizeBytes(context)) }
        PrivacyCenterDialog(
            tempCacheSizeText = FileExportHelper.formatFileSize(cacheBytes),
            onCleanupCache = {
                FileExportHelper.cleanupTempFiles(context)
                cacheBytes = FileExportHelper.getTempCacheSizeBytes(context)
            },
            onDismiss = { appViewModel.setShowPrivacyCenter(false) },
        )
    }

    if (navState.showWhatsNew) {
        WhatsNewDialog(onDismiss = { appViewModel.setShowWhatsNew(false) })
    }
}
