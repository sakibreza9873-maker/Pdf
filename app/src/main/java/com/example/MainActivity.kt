package com.example

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.roundToInt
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.createSavedStateHandle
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
import com.example.data.billing.PromoCodeConfig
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
import com.example.data.model.ToolExecutionKind
import com.example.engine.FileExportHelper
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.audio.rememberMicroClickSoundManager
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.FasynqFloatingGlassBottomBar
import com.example.ui.components.FasynqGlassNavRail
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.RazorpayConnectingDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AiDocumentAssistantScreen
import com.example.ui.screens.AudioVideoMediaToolsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BatchFileProcessorScreen
import com.example.ui.screens.BrandedSplashScreen
import com.example.ui.screens.DevWebToolsScreen
import com.example.ui.screens.DocumentScannerProScreen
import com.example.ui.screens.ExamPhotoResizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageCompressorScreen
import com.example.ui.screens.ImageCropperTool
import com.example.ui.screens.ImageResizer
import com.example.ui.screens.ImageWorkspaceScreen
import com.example.ui.screens.InImageTextEditorScreen
import com.example.ui.screens.InstantCopyOcrScreen
import com.example.ui.screens.TextCaseWordCounterScreen
import com.example.ui.screens.PassportSheetMakerScreen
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
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.SubscriptionSectionScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.ToolExecutionScreen
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.screens.WorkflowStudioScreen
import com.example.widget.FasynqQuickWidgetProvider
import com.example.ui.navigation.DeepLinkDestination
import com.example.ui.navigation.DeepLinkRouter
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.rememberReducedMotion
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

    private val mainHandler = Handler(Looper.getMainLooper())
    private var staleCheckoutResetRunnable: Runnable? = null

    private var pendingRazorpaySubscriptionId: String? = null
    private var lastRegisteredSubscriptionId: String? = null
    private var onRazorpayPaymentSuccessCallback: ((subscriptionId: String, paymentId: String, orderId: String, signature: String) -> Unit)? = null
    private var lastRegisteredSuccessCallback: ((subscriptionId: String, paymentId: String, orderId: String, signature: String) -> Unit)? = null
    private var onRazorpayPaymentErrorCallback: ((subscriptionId: String, reason: String) -> Unit)? = null
    private var onRazorpayPaymentDismissCallback: ((subscriptionId: String) -> Unit)? = null
    private var onRazorpayCheckoutForegroundedCallback: ((subscriptionId: String) -> Unit)? = null

    fun registerRazorpayCallbacks(
        subscriptionId: String,
        onSuccess: (subscriptionId: String, paymentId: String, orderId: String, signature: String) -> Unit,
        onError: (subscriptionId: String, reason: String) -> Unit,
        onDismiss: (subscriptionId: String) -> Unit,
        onForegrounded: (subscriptionId: String) -> Unit = {},
    ) {
        staleCheckoutResetRunnable?.let { mainHandler.removeCallbacks(it) }
        staleCheckoutResetRunnable = null
        pendingRazorpaySubscriptionId = subscriptionId
        lastRegisteredSubscriptionId = subscriptionId
        onRazorpayPaymentSuccessCallback = onSuccess
        lastRegisteredSuccessCallback = onSuccess
        onRazorpayPaymentErrorCallback = onError
        onRazorpayPaymentDismissCallback = onDismiss
        onRazorpayCheckoutForegroundedCallback = onForegrounded
    }

    fun clearRazorpayCallbacks(subscriptionId: String? = null) {
        if (subscriptionId == null || pendingRazorpaySubscriptionId == subscriptionId) {
            staleCheckoutResetRunnable?.let { mainHandler.removeCallbacks(it) }
            staleCheckoutResetRunnable = null
            pendingRazorpaySubscriptionId = null
            onRazorpayPaymentSuccessCallback = null
            onRazorpayPaymentErrorCallback = null
            onRazorpayPaymentDismissCallback = null
            onRazorpayCheckoutForegroundedCallback = null
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val subId = pendingRazorpaySubscriptionId ?: lastRegisteredSubscriptionId
        val callback = onRazorpayPaymentSuccessCallback ?: lastRegisteredSuccessCallback
        clearRazorpayCallbacks()
        lastRegisteredSubscriptionId = null
        lastRegisteredSuccessCallback = null
        if (subId != null && callback != null) {
            val resolvedPaymentId = razorpayPaymentId?.trim().takeUnless { it.isNullOrEmpty() }
                ?: paymentData?.paymentId?.trim().orEmpty()
            val resolvedOrderId = paymentData?.orderId?.trim().orEmpty()
            val resolvedSignature = paymentData?.signature?.trim().orEmpty()
            com.example.core.FasynqEventLogger.info(
                "FasynqCheckout",
                "onPaymentSuccess sub=$subId payId=$resolvedPaymentId orderId=${resolvedOrderId.ifBlank { "none" }} hasSig=${resolvedSignature.isNotEmpty()}",
            )
            runOnUiThread { callback(subId, resolvedPaymentId, resolvedOrderId, resolvedSignature) }
        }
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        val subId = pendingRazorpaySubscriptionId.orEmpty()
        val errorCallback = onRazorpayPaymentErrorCallback
        val dismissCallback = onRazorpayPaymentDismissCallback
        clearRazorpayCallbacks()
        if (code != Checkout.PAYMENT_CANCELED) {
            RazorpayCheckoutHelper.clearStaleSession(applicationContext)
        }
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
        runCatching { configureAppCheck(this, intent) }

        // STEP 2: Off-main-thread stale temp file sweep so startup stays fast and cache stays bounded
        runCatching { RuntimeSafetyGuard.sweepStaleTempFilesAsync(applicationContext) }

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

    override fun onPause() {
        super.onPause()
        val activeSubId = pendingRazorpaySubscriptionId
        if (activeSubId != null) {
            onRazorpayCheckoutForegroundedCallback?.invoke(activeSubId)
        }
    }

    override fun onResume() {
        super.onResume()
        val activeSubId = pendingRazorpaySubscriptionId
        if (activeSubId != null) {
            staleCheckoutResetRunnable?.let { mainHandler.removeCallbacks(it) }
            val watchdog = Runnable {
                if (pendingRazorpaySubscriptionId == activeSubId) {
                    val dismissCallback = onRazorpayPaymentDismissCallback
                    clearRazorpayCallbacks(activeSubId)
                    dismissCallback?.invoke(activeSubId)
                }
            }
            staleCheckoutResetRunnable = watchdog
            // Allow 6 seconds for Razorpay's 3-second "Payment Successful - redirecting" screen to finish
            mainHandler.postDelayed(watchdog, 6000L)
        }
    }

    override fun onDestroy() {
        staleCheckoutResetRunnable?.let { mainHandler.removeCallbacks(it) }
        staleCheckoutResetRunnable = null
        super.onDestroy()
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
                AppViewModel(
                    localPrefsRepo = LocalPreferencesRepository(app.applicationContext),
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        },
    )

    val localPrefs by appViewModel.localPrefs.collectAsStateWithLifecycle()
    val themeMode = when (localPrefs.themeMode) {
        "DARK" -> AppThemeMode.DARK
        "AMOLED" -> AppThemeMode.AMOLED
        "SYSTEM" -> AppThemeMode.SYSTEM
        else -> AppThemeMode.LIGHT
    }

    val rootContext = LocalContext.current
    val firebaseAuth = remember(rootContext) { com.example.core.safeFirebaseAuthOrNull(rootContext) }
    val currentUser by (firebaseAuth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf<FirebaseUser?>(null))
        .collectAsStateWithLifecycle(
            initialValue = firebaseAuth?.currentUser,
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
        firebaseAuth == null -> RootStage.HOME_OFFLINE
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

    val colorTheme = com.example.data.model.AppColorTheme.fromId(localPrefs.colorTheme)

    FasynqTheme(themeMode = themeMode, colorTheme = colorTheme) {
        CompositionLocalProvider(
            LocalSoundEffectManager provides soundManager,
            LocalHapticFeedbackManager provides hapticManager,
        ) {
            // Always paint a solid full-bleed theme surface underneath so startup, resume,
            // route crossfades, and back navigation can never reveal a black window frame or pink tint.
            val rootSurfaceColor = SplashAuthColors.current.surface
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = rootSurfaceColor,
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
                                    pendingReferralCode = localPrefs.pendingReferralCode,
                                    onSavePendingReferralCode = appViewModel::setPendingReferralCode,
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
                                pendingReferralCode = localPrefs.pendingReferralCode,
                                onSavePendingReferralCode = appViewModel::setPendingReferralCode,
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
    val isPaymentInProgress by accountViewModel.isPaymentInProgress.collectAsStateWithLifecycle()
    val checkoutConnectingState by accountViewModel.checkoutConnectingState.collectAsStateWithLifecycle()
    val lastPaymentAttempt by accountViewModel.lastPaymentAttempt.collectAsStateWithLifecycle()
    val paymentSuccessNavEvent by accountViewModel.paymentSuccessNavEvent.collectAsStateWithLifecycle()
    val latestCompletedReceipt by accountViewModel.latestCompletedReceipt.collectAsStateWithLifecycle()
    val appliedPromoCode by accountViewModel.appliedPromoCode.collectAsStateWithLifecycle()
    val actionMessage by accountViewModel.actionMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val integrityReport = remember(context) {
        com.example.core.FasynqIntegrityGuard.verifyAppIntegrity(context)
    }
    LaunchedEffect(integrityReport.isGenuine) {
        if (!integrityReport.isGenuine) {
            appViewModel.showFeedback(
                false,
                "Security Alert: ${integrityReport.violationReason ?: "Unofficial/Modified APK detected. Billing & wallet actions are protected."}"
            )
        }
    }

    var lastNotifiedReceiptKey by remember { mutableStateOf("") }
    LaunchedEffect(latestCompletedReceipt?.subscriptionId, latestCompletedReceipt?.razorpayPaymentId, latestCompletedReceipt?.expiresAtMs) {
        val receipt = latestCompletedReceipt ?: return@LaunchedEffect
        val key = "${receipt.subscriptionId}_${receipt.razorpayPaymentId}"
        if (receipt.subscriptionId.isNotBlank() && key != lastNotifiedReceiptKey) {
            lastNotifiedReceiptKey = key
            val slots = com.example.data.billing.SubscriptionBillingEngine.resolvePlanSlots(subscriptions)
            val slotLabel = slots.slotLabelFor(receipt.subscriptionId)
                ?: if (receipt.status == "QUEUED") "SLOT 2 · BACKUP PLAN" else "SLOT 1 · ACTIVE PLAN"
            com.example.core.FasynqIntegrityGuard.postSubscriptionSuccessNotification(
                context = context,
                subscription = receipt,
                slotLabel = slotLabel,
            )
        }
    }

    LaunchedEffect(paymentSuccessNavEvent?.id) {
        val event = paymentSuccessNavEvent ?: return@LaunchedEffect
        appViewModel.selectTab(MainTab.SUBSCRIPTION)
        appViewModel.showFeedback(true, event.message)
        accountViewModel.consumePaymentSuccessNavEvent(event.id)
    }

    latestCompletedReceipt?.let { receipt ->
        val slots = remember(subscriptions) {
            com.example.data.billing.SubscriptionBillingEngine.resolvePlanSlots(subscriptions)
        }
        val slotLabel = slots.slotLabelFor(receipt.subscriptionId)
            ?: if (receipt.status == "QUEUED") "SLOT 2 · BACKUP PLAN" else "SLOT 1 · ACTIVE PLAN"
        com.example.ui.components.SubscriptionReceiptDetailsDialog(
            subscription = receipt,
            slotLabel = slotLabel,
            onDismiss = accountViewModel::dismissCompletedReceipt,
        )
    }

    checkoutConnectingState?.let { connectingState ->
        RazorpayConnectingDialog(state = connectingState)
    }

    val storeViewModel: com.example.viewmodel.StoreViewModel = viewModel(key = "store_${firebaseUser.uid}")
    val storeUiState by storeViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(firebaseUser.uid) {
        accountViewModel.ensureProvisioned(firebaseUser, localPrefs)
        storeViewModel.bindUser(firebaseUser.uid)
    }

    val syncedAccount = (accountState as? AccountUiState.Success)?.account
    var hydratedOnce by remember(firebaseUser.uid) { mutableStateOf(false) }
    var referralAutoApplied by remember(firebaseUser.uid) { mutableStateOf(false) }
    LaunchedEffect(syncedAccount) {
        if (syncedAccount != null) {
            com.example.data.local.OfflineActivityQueueRepository.onAuthenticatedAccountReady(
                uid = firebaseUser.uid,
                fsqId = syncedAccount.fsqId,
                userEmail = syncedAccount.email.ifBlank { firebaseUser.email.orEmpty() },
            )
            if (!hydratedOnce) {
                hydratedOnce = true
                appViewModel.applyCloudPreferences(
                    themeMode = syncedAccount.themeMode,
                    colorTheme = syncedAccount.colorTheme,
                    language = syncedAccount.language,
                    hapticFeedback = syncedAccount.hapticFeedback,
                    notificationsEnabled = syncedAccount.notificationsEnabled,
                    defaultPdfQuality = syncedAccount.defaultPdfQuality,
                    defaultImageFormat = syncedAccount.defaultImageFormat,
                )
            }
            val pendingRef = localPrefs.pendingReferralCode.trim()
            if (
                !referralAutoApplied &&
                pendingRef.isNotBlank() &&
                syncedAccount.referredByCode.isBlank() &&
                syncedAccount.referredByUid.isBlank()
            ) {
                referralAutoApplied = true
                accountViewModel.applyReferralCode(pendingRef)
                appViewModel.setPendingReferralCode("")
            }
        }
    }

    val hostActivity = LocalActivity.current as? MainActivity
    val checkoutOrder = activeCheckoutOrder
    DisposableEffect(hostActivity) {
        onDispose {
            hostActivity?.clearRazorpayCallbacks()
        }
    }
    val pendingSubGPayOrder = remember { androidx.compose.runtime.mutableStateOf<com.example.data.billing.SubscriptionRecord?>(null) }
    val pendingStoreGPayLaunch = remember { androidx.compose.runtime.mutableStateOf<com.example.viewmodel.StoreCheckoutLaunch?>(null) }
    val subGooglePayLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val order = pendingSubGPayOrder.value
        pendingSubGPayOrder.value = null
        if (order == null) return@rememberLauncherForActivityResult
        when (val parsed = RazorpayCheckoutHelper.parseGooglePayUpiResult(result.resultCode, result.data)) {
            is com.example.data.billing.GooglePayUpiResult.Success -> {
                accountViewModel.onRazorpayPaymentCaptured(
                    subscriptionId = order.subscriptionId,
                    paymentId = parsed.paymentId,
                    orderId = order.razorpayOrderId,
                    signature = "",
                )
            }
            is com.example.data.billing.GooglePayUpiResult.Cancelled -> {
                accountViewModel.onRazorpayPaymentCancelled(order.subscriptionId)
            }
            is com.example.data.billing.GooglePayUpiResult.Failed -> {
                accountViewModel.onRazorpayPaymentError(order.subscriptionId, parsed.reason)
            }
        }
    }
    val storeGooglePayLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val launch = pendingStoreGPayLaunch.value
        pendingStoreGPayLaunch.value = null
        if (launch == null) return@rememberLauncherForActivityResult
        when (val parsed = RazorpayCheckoutHelper.parseGooglePayUpiResult(result.resultCode, result.data)) {
            is com.example.data.billing.GooglePayUpiResult.Success -> {
                storeViewModel.onRazorpayStoreSuccess(
                    launch = launch,
                    paymentId = parsed.paymentId,
                    razorpayOrderId = launch.order.razorpayOrderId,
                    signature = "",
                    profile = syncedAccount,
                )
            }
            is com.example.data.billing.GooglePayUpiResult.Cancelled -> {
                storeViewModel.onRazorpayStoreDismissed(launch = launch)
            }
            is com.example.data.billing.GooglePayUpiResult.Failed -> {
                storeViewModel.onRazorpayStoreError(launch = launch, code = -1, reason = parsed.reason)
            }
        }
    }

    LaunchedEffect(checkoutOrder?.subscriptionId) {
        val order = checkoutOrder ?: return@LaunchedEffect
        val activity = hostActivity
        if (activity == null) {
            accountViewModel.onRazorpayPaymentError(
                subscriptionId = order.subscriptionId,
                reason = "Unable to open payment checkout right now. Please try again.",
            )
            return@LaunchedEffect
        }
        val selectedMethod = com.example.data.billing.FasynqPaymentMethodState.selected
        val amountPaise = kotlin.math.round(order.totalPayableInr * 100.0).toLong()
        val preferGooglePay = selectedMethod == com.example.data.billing.FasynqPaymentMethod.GOOGLE_PAY
        if (preferGooglePay && billingConfig.playBillingEnabled) {
            val matchedPlan = billingConfig.plans.firstOrNull { it.planId == order.planId }
            val playProductId = if (matchedPlan != null) {
                com.example.data.billing.PlayBillingManager.resolveProductIdForPlan(billingConfig, matchedPlan)
            } else {
                billingConfig.playProductId30d
            }
            if (playProductId.isNotBlank()) {
                FasynqAdManager.markExternalPickerLaunched()
                accountViewModel.onRazorpayCheckoutOpened(order.subscriptionId)
                com.example.data.billing.PlayBillingManager.launchPurchase(
                    activity = activity,
                    productId = playProductId,
                    isSubscription = true,
                    accountId = syncedAccount?.userId.orEmpty().ifBlank { firebaseUser.uid },
                ) { outcome ->
                    when (outcome) {
                        is com.example.data.billing.PlayBillingOutcome.Success -> {
                            accountViewModel.onRazorpayPaymentCaptured(
                                subscriptionId = order.subscriptionId,
                                paymentId = outcome.paymentId,
                                orderId = "",
                                signature = "",
                            )
                        }
                        is com.example.data.billing.PlayBillingOutcome.Cancelled -> {
                            accountViewModel.onRazorpayPaymentCancelled(order.subscriptionId)
                        }
                        is com.example.data.billing.PlayBillingOutcome.Pending -> {
                            accountViewModel.onRazorpayPaymentError(order.subscriptionId, outcome.message)
                        }
                        is com.example.data.billing.PlayBillingOutcome.Failed -> {
                            accountViewModel.onRazorpayPaymentError(order.subscriptionId, outcome.reason)
                        }
                    }
                }
                return@LaunchedEffect
            }
        }
        if (preferGooglePay &&
            billingConfig.googlePayEnabled &&
            RazorpayCheckoutHelper.isValidUpiId(billingConfig.googlePayUpiId)
        ) {
            val gpayIntent = RazorpayCheckoutHelper.buildGooglePayUpiIntent(
                context = activity,
                upiId = billingConfig.googlePayUpiId,
                merchantName = billingConfig.googlePayMerchantName,
                amountPaise = amountPaise,
                transactionRef = order.subscriptionId,
                transactionNote = order.planName,
            )
            if (gpayIntent != null) {
                pendingSubGPayOrder.value = order
                FasynqAdManager.markExternalPickerLaunched()
                accountViewModel.onRazorpayCheckoutOpened(order.subscriptionId)
                runCatching { subGooglePayLauncher.launch(gpayIntent) }.onFailure {
                    pendingSubGPayOrder.value = null
                    accountViewModel.onRazorpayPaymentError(
                        subscriptionId = order.subscriptionId,
                        reason = "Google Pay could not be opened on this phone. Please try Razorpay instead.",
                    )
                }
                return@LaunchedEffect
            }
        }
        val readyCheck = RazorpayCheckoutHelper.validateCheckoutReady(
            razorpayKeyId = billingConfig.razorpayKeyId,
            paymentMode = billingConfig.razorpayMode,
            amountPaise = amountPaise,
            subscriptionEnabled = billingConfig.subscriptionEnabled,
            secretConfigured = billingConfig.razorpaySecretConfigured,
        )
        if (readyCheck.isFailure) {
            accountViewModel.onRazorpayPaymentError(
                subscriptionId = order.subscriptionId,
                reason = "Payments are temporarily unavailable. Please try again soon.",
            )
            return@LaunchedEffect
        }
        // Sub-0.1s instant handoff to Razorpay payment gateway Checkout.
        kotlinx.coroutines.delay(30L)
        activity.registerRazorpayCallbacks(
            subscriptionId = order.subscriptionId,
            onSuccess = { subId, paymentId, orderId, signature ->
                accountViewModel.onRazorpayPaymentCaptured(subId, paymentId, orderId, signature)
            },
            onError = { subId, reason ->
                accountViewModel.onRazorpayPaymentError(subId, reason)
            },
            onDismiss = { subId ->
                accountViewModel.onRazorpayPaymentCancelled(subId)
            },
            onForegrounded = { subId ->
                accountViewModel.onRazorpayCheckoutForegrounded(subId)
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
            razorpayOrderId = order.razorpayOrderId,
            secretConfigured = billingConfig.razorpaySecretConfigured,
            preferGooglePay = preferGooglePay,
        )
        launchRes.onSuccess {
            accountViewModel.onRazorpayCheckoutOpened(order.subscriptionId)
        }.onFailure { err ->
            activity.clearRazorpayCallbacks(order.subscriptionId)
            accountViewModel.onRazorpayPaymentError(
                subscriptionId = order.subscriptionId,
                reason = err.localizedMessage ?: "Failed to launch payment checkout.",
            )
        }
    }

    val storeCheckoutLaunch = storeUiState.activeCheckoutLaunch
    LaunchedEffect(storeCheckoutLaunch?.order?.orderId) {
        val launch = storeCheckoutLaunch ?: return@LaunchedEffect
        val activity = hostActivity
        if (activity == null) {
            storeViewModel.onRazorpayStoreError(
                launch = launch,
                code = -1,
                reason = "Unable to open payment checkout right now. Please try again.",
            )
            return@LaunchedEffect
        }
        val preferGooglePay =
            com.example.data.billing.FasynqPaymentMethodState.selected == com.example.data.billing.FasynqPaymentMethod.GOOGLE_PAY
        if (preferGooglePay &&
            billingConfig.playBillingEnabled &&
            billingConfig.playProductIdStoreDefault.isNotBlank()
        ) {
            FasynqAdManager.markExternalPickerLaunched()
            com.example.data.billing.PlayBillingManager.launchPurchase(
                activity = activity,
                productId = billingConfig.playProductIdStoreDefault,
                isSubscription = false,
                accountId = syncedAccount?.userId.orEmpty().ifBlank { firebaseUser.uid },
            ) { outcome ->
                when (outcome) {
                    is com.example.data.billing.PlayBillingOutcome.Success -> {
                        storeViewModel.onRazorpayStoreSuccess(
                            launch = launch,
                            paymentId = outcome.paymentId,
                            razorpayOrderId = launch.order.razorpayOrderId,
                            signature = "",
                            profile = syncedAccount,
                        )
                    }
                    is com.example.data.billing.PlayBillingOutcome.Cancelled -> {
                        storeViewModel.onRazorpayStoreDismissed(launch = launch)
                    }
                    is com.example.data.billing.PlayBillingOutcome.Pending -> {
                        storeViewModel.onRazorpayStoreError(launch = launch, code = -1, reason = outcome.message)
                    }
                    is com.example.data.billing.PlayBillingOutcome.Failed -> {
                        storeViewModel.onRazorpayStoreError(launch = launch, code = -1, reason = outcome.reason)
                    }
                }
            }
            return@LaunchedEffect
        }
        if (preferGooglePay &&
            billingConfig.googlePayEnabled &&
            RazorpayCheckoutHelper.isValidUpiId(billingConfig.googlePayUpiId)
        ) {
            val gpayIntent = RazorpayCheckoutHelper.buildGooglePayUpiIntent(
                context = activity,
                upiId = billingConfig.googlePayUpiId,
                merchantName = billingConfig.googlePayMerchantName,
                amountPaise = launch.amountPaise.toLong(),
                transactionRef = launch.order.orderId,
                transactionNote = launch.description,
            )
            if (gpayIntent != null) {
                pendingStoreGPayLaunch.value = launch
                FasynqAdManager.markExternalPickerLaunched()
                runCatching { storeGooglePayLauncher.launch(gpayIntent) }.onFailure {
                    pendingStoreGPayLaunch.value = null
                    storeViewModel.onRazorpayStoreError(
                        launch = launch,
                        code = -1,
                        reason = "Google Pay could not be opened on this phone. Please try Razorpay instead.",
                    )
                }
                return@LaunchedEffect
            }
        }
        kotlinx.coroutines.delay(30L)
        activity.registerRazorpayCallbacks(
            subscriptionId = launch.order.orderId,
            onSuccess = { _, paymentId, rzpOrderId, signature ->
                storeViewModel.onRazorpayStoreSuccess(
                    launch = launch,
                    paymentId = paymentId,
                    razorpayOrderId = rzpOrderId,
                    signature = signature,
                    profile = syncedAccount,
                )
            },
            onError = { _, reason ->
                storeViewModel.onRazorpayStoreError(launch = launch, code = -1, reason = reason)
            },
            onDismiss = { _ ->
                storeViewModel.onRazorpayStoreDismissed(launch = launch)
            },
            onForegrounded = { _ -> },
        )
        FasynqAdManager.markExternalPickerLaunched()
        val launchRes = RazorpayCheckoutHelper.openNativeCheckout(
            activity = activity,
            razorpayKeyId = launch.razorpayKeyId,
            paymentMode = launch.razorpayMode,
            amountPaise = launch.amountPaise.toLong(),
            subscriptionId = launch.order.orderId,
            planId = "store_order",
            planName = launch.description,
            userName = launch.prefillName,
            userEmail = launch.prefillEmail.ifBlank { firebaseUser.email.orEmpty() },
            fsqId = syncedAccount?.fsqId.orEmpty(),
            razorpayOrderId = launch.order.razorpayOrderId,
            secretConfigured = billingConfig.razorpaySecretConfigured,
            preferGooglePay = preferGooglePay,
        )
        launchRes.onFailure { err ->
            activity.clearRazorpayCallbacks(launch.order.orderId)
            storeViewModel.onRazorpayStoreError(
                launch = launch,
                code = -1,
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
        storeViewModel = storeViewModel,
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
        latestCompletedReceipt = latestCompletedReceipt,
        lastPaymentAttempt = lastPaymentAttempt,
        isPaymentInProgress = isPaymentInProgress,
        inFlightSubscriptionId = activeCheckoutOrder?.subscriptionId,
        onPurchasePlan = accountViewModel::startSubscriptionPurchase,
        onRetryPayment = accountViewModel::retryLastSubscriptionPurchase,
        onDismissPaymentFeedback = accountViewModel::dismissPaymentAttemptFeedback,
        onApplyReferralCode = accountViewModel::applyReferralCode,
        onSubmitWithdrawal = accountViewModel::submitWithdrawal,
        appliedPromo = appliedPromoCode,
        onApplyPromo = accountViewModel::applyPromoCode,
        onApplyPromoByCode = accountViewModel::applyPromoCodeByString,
        onClearPromo = accountViewModel::clearPromoCode,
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
    storeViewModel: com.example.viewmodel.StoreViewModel? = null,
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
    latestCompletedReceipt: SubscriptionRecord? = null,
    lastPaymentAttempt: PaymentAttemptFeedback? = null,
    isPaymentInProgress: Boolean = false,
    inFlightSubscriptionId: String? = null,
    onPurchasePlan: (SubscriptionPlan) -> Unit = {},
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    onApplyReferralCode: (String) -> Unit = {},
    onSubmitWithdrawal: (String, Double, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    appliedPromo: PromoCodeConfig? = null,
    onApplyPromo: (PromoCodeConfig) -> Unit = {},
    onApplyPromoByCode: (String) -> Unit = {},
    onClearPromo: () -> Unit = {},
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
    val aiAssistantSeedText by appViewModel.aiAssistantSeedText.collectAsStateWithLifecycle()
    val firstVisitGuideCompleted by appViewModel.firstVisitGuideCompleted.collectAsStateWithLifecycle()
    val showVisitorGuide by appViewModel.showVisitorGuide.collectAsStateWithLifecycle()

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

    LaunchedEffect(
        firstVisitGuideCompleted,
        navState.isPgRemoverOpen,
        navState.activeTool,
        navState.isDiagnosticsOpen,
    ) {
        if (
            firstVisitGuideCompleted == false &&
            !navState.isPgRemoverOpen &&
            navState.activeTool == null &&
            !navState.isDiagnosticsOpen
        ) {
            appViewModel.openVisitorGuide()
        }
    }

    // Full-screen studios: PG Remover OR active Tool Execution
    if (navState.isPgRemoverOpen) {
        PgRemoverFlowScreen(
            onboardingCompleted = localPrefs.pgOnboardingCompleted,
            hapticEnabled = localPrefs.hapticFeedback,
            onMarkOnboardingComplete = appViewModel::markPgOnboardingComplete,
            onChainToTool = chainToTool,
            onClose = appViewModel::closeActiveTool,
            videoBgStudioEnabled = billingConfig.videoBgStudioEnabled,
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
        if (activeTool.id in setOf("exam_photo_resizer", "exam_signature_resizer")) {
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
        if (activeTool.id in setOf("qr_barcode_studio", "upi_wifi_qr_generator")) {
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
        if (activeTool.id == "text_case_word_counter") {
            TextCaseWordCounterScreen(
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
        if (activeTool.id == "workflow_studio") {
            WorkflowStudioScreen(
                workflows = localPrefs.customWorkflows,
                onSaveWorkflow = appViewModel::saveCustomWorkflow,
                onTogglePinWorkflow = appViewModel::togglePinWorkflow,
                onDeleteWorkflow = appViewModel::deleteCustomWorkflow,
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.id == "passport_sheet_maker") {
            PassportSheetMakerScreen(
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.id == "doc_scanner_pro") {
            DocumentScannerProScreen(
                onOpenAiAssistantWithText = appViewModel::openAiAssistantWithText,
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.id == "ai_doc_assistant") {
            AiDocumentAssistantScreen(
                initialDocumentText = aiAssistantSeedText,
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.id == "batch_file_processor") {
            BatchFileProcessorScreen(
                onBack = appViewModel::closeActiveTool,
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
        if (activeTool.executionKind == ToolExecutionKind.DEV_WEB_TOOL) {
            DevWebToolsScreen(
                tool = activeTool,
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.executionKind == ToolExecutionKind.VIRAL_STUDIO_TOOL) {
            com.example.ui.screens.ViralStudioToolsScreen(
                tool = activeTool,
                prefs = localPrefs,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (com.example.engine.ProSuite50Engine.handles(activeTool.id)) {
            com.example.ui.screens.ProSuite50ToolsScreen(
                tool = activeTool,
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
            )
            return
        }
        if (activeTool.executionKind == ToolExecutionKind.AV_DAILY_TOOL) {
            AudioVideoMediaToolsScreen(
                tool = activeTool,
                hapticEnabled = localPrefs.hapticFeedback,
                isFavorite = activeTool.id in localPrefs.favoriteToolIds,
                onToggleFavorite = { toggleFavoriteWithSound(activeTool.id) },
                onBack = appViewModel::closeActiveTool,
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
        enabled = showVisitorGuide || navState.showPrivacyCenter || navState.showWhatsNew || navState.selectedTab != MainTab.HOME,
    ) {
        when {
            showVisitorGuide -> appViewModel.dismissVisitorGuide(markCompleted = true)
            navState.showPrivacyCenter -> appViewModel.setShowPrivacyCenter(false)
            navState.showWhatsNew -> appViewModel.setShowWhatsNew(false)
            navState.selectedTab != MainTab.HOME -> appViewModel.selectTab(MainTab.HOME)
        }
    }

    // Dynamic 1-click Admin Kill-Switches: immediately hide Store or Plans tabs in real time
    val visibleTabs = remember(billingConfig.storeEnabled, billingConfig.subscriptionEnabled) {
        buildList {
            add(MainTab.HOME)
            if (billingConfig.storeEnabled) add(MainTab.STORE)
            add(MainTab.TOOLS)
            if (billingConfig.subscriptionEnabled) add(MainTab.SUBSCRIPTION)
            add(MainTab.ACCOUNT)
        }
    }

    LaunchedEffect(billingConfig.storeEnabled, billingConfig.subscriptionEnabled, navState.selectedTab) {
        if (!billingConfig.storeEnabled && navState.selectedTab == MainTab.STORE) {
            appViewModel.selectTab(MainTab.HOME)
        } else if (!billingConfig.subscriptionEnabled && navState.selectedTab == MainTab.SUBSCRIPTION) {
            appViewModel.selectTab(MainTab.HOME)
        }
    }

    // Core Navigation Sections: Home | Store | Tools | Plans | Account
    val tabLabels = remember(isHindi) {
        mapOf(
            MainTab.HOME to if (isHindi) "होम" else "Home",
            MainTab.STORE to if (isHindi) "स्टोर" else "Store",
            MainTab.TOOLS to if (isHindi) "टूल्स" else "Tools",
            MainTab.SUBSCRIPTION to if (isHindi) "प्लान्स" else "Plans",
            MainTab.ACCOUNT to if (isHindi) "अकाउंट" else "Account",
        )
    }

    val homeListState = rememberLazyListState()
    val storeListState = rememberLazyListState()
    val toolsGridState = rememberLazyGridState()
    val planListState = rememberLazyListState()
    val accountListState = rememberLazyListState()
    val reducedMotion = rememberReducedMotion()
    var showGhostSkeleton by remember(firebaseUser?.uid) { mutableStateOf(!reducedMotion) }
    LaunchedEffect(reducedMotion, firebaseUser?.uid) {
        if (!reducedMotion && showGhostSkeleton) {
            kotlinx.coroutines.delay(240L)
            showGhostSkeleton = false
        } else {
            showGhostSkeleton = false
        }
    }
    var requestedToolsFilterId by remember { mutableStateOf(com.example.ui.screens.ToolHubFilter.ALL.id) }
    var requestedToolsFilterNonce by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(
                modifier = contentModifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                    Crossfade(
                        targetState = showGhostSkeleton,
                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 150),
                        label = "ghost_bento_crossfade",
                    ) { isGhostVisible ->
                        if (isGhostVisible) {
                            val ghostGlass = com.example.ui.theme.FasynqTheme.glass
                            com.example.ui.theme.GhostBentoFrameSkeleton(
                                isDark = ghostGlass.isDark,
                                primaryAccent = ghostGlass.accentPrimary,
                                surfaceColor = ghostGlass.surfaceCardContainer,
                                borderColor = ghostGlass.borderSubtle,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space16),
                            )
                        } else {
                            AnimatedContent(
                                targetState = navState.selectedTab,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    } else {
                                        val fromIdx = visibleTabs.indexOf(initialState).takeIf { it >= 0 } ?: 0
                                        val toIdx = visibleTabs.indexOf(targetState).takeIf { it >= 0 } ?: 0
                                        val dir = if (toIdx >= fromIdx) 1 else -1
                                        (fadeIn(tween(FasynqMotion.TabTransitionMs, easing = FasynqMotion.EaseOut)) +
                                            slideInHorizontally(tween(FasynqMotion.TabTransitionMs, easing = FasynqMotion.EaseOut)) { width ->
                                                (width * 0.05f * dir).roundToInt()
                                            }) togetherWith
                                            (fadeOut(tween(FasynqMotion.IconTransitionMs)) +
                                                slideOutHorizontally(tween(FasynqMotion.IconTransitionMs)) { width ->
                                                    (-width * 0.04f * dir).roundToInt()
                                                })
                                    }
                                },
                                label = "fasynq_main_tab_transition",
                            ) { activeTab ->
                        when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                displayName = displayName,
                            isSignedIn = firebaseUser != null,
                            prefs = localPrefs,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            isRefreshing = isHomeRefreshing,
                            refreshTick = dashboardRefreshTick,
                            billingConfig = billingConfig,
                            isAdFreeActive = userAccount?.isAdFree == true || subscriptions.any {
                                it.status in setOf("ACTIVE", "GRANTED", "QUEUED") && it.expiresAtMs > System.currentTimeMillis()
                            },
                            subscriptionExpiresAtMs = maxOf(
                                userAccount?.subscriptionExpiresAtMs ?: 0L,
                                subscriptions.filter { it.status in setOf("ACTIVE", "GRANTED", "QUEUED", "EXPIRED") }.maxOfOrNull { it.expiresAtMs } ?: 0L,
                            ),
                            activePlanName = userAccount?.activePlanName?.takeIf { it.isNotBlank() }
                                ?: subscriptions.firstOrNull()?.planName
                                ?: "Pro",
                            onClaimFlashSale = { code ->
                                soundManager.playClick()
                                if (code.isNotBlank()) {
                                    onApplyPromoByCode(code)
                                }
                                appViewModel.selectTab(MainTab.SUBSCRIPTION)
                            },
                            onPinHomeWidget = {
                                soundManager.playClick()
                                val pinned = FasynqQuickWidgetProvider.requestPinWidget(context)
                                appViewModel.showFeedback(
                                    pinned,
                                    if (pinned) "Widget prompt opened! Tap Add on your Home Screen." else "Long-press your Home Screen → Widgets → Fasynq Quick Tools.",
                                )
                            },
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
                                requestedToolsFilterId = com.example.ui.screens.ToolHubFilter.PDF_ALL.id
                                requestedToolsFilterNonce += 1
                                appViewModel.selectTab(MainTab.TOOLS)
                            },
                            onOpenImageWorkspace = {
                                soundManager.playClick()
                                requestedToolsFilterId = com.example.ui.screens.ToolHubFilter.IMAGE_STUDIO.id
                                requestedToolsFilterNonce += 1
                                appViewModel.selectTab(MainTab.TOOLS)
                            },
                            onOpenToolsHub = {
                                soundManager.playClick()
                                requestedToolsFilterId = com.example.ui.screens.ToolHubFilter.ALL.id
                                requestedToolsFilterNonce += 1
                                appViewModel.selectTab(MainTab.TOOLS)
                            },
                            onOpenAccountTab = {
                                soundManager.playClick()
                                appViewModel.selectTab(MainTab.ACCOUNT)
                            },
                            onOpenSubscriptionTab = {
                                soundManager.playClick()
                                appViewModel.selectTab(MainTab.SUBSCRIPTION)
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
                                    "SCAN_DOC" -> openToolIdWithAdPacing("doc_scanner_pro")
                                    "EASY_SHARE" -> showQuickEasyShare = true
                                }
                            },
                            onToggleFavorite = toggleFavoriteWithSound,
                            onToggleCustomHomeTool = { toolId ->
                                soundManager.playSoftTick()
                                appViewModel.toggleCustomHomeTool(toolId)
                            },
                            onResetCustomHomeTools = {
                                soundManager.playSoftTick()
                                appViewModel.resetCustomHomeTools()
                            },
                            onOpenPrivacyCenter = {
                                soundManager.playClick()
                                appViewModel.setShowPrivacyCenter(true)
                            },
                            onOpenWhatsNew = {
                                soundManager.playClick()
                                appViewModel.setShowWhatsNew(true)
                            },
                            onOpenVisitorGuide = {
                                soundManager.playClick()
                                appViewModel.openVisitorGuide()
                            },
                            onUpdateColorTheme = { themeId ->
                                soundManager.playSoftTick()
                                appViewModel.setColorTheme(themeId)
                                onSyncPrefsToCloud(localPrefs.copy(colorTheme = themeId))
                            },
                            onUpdateThemeMode = { mode ->
                                soundManager.playSoftTick()
                                appViewModel.setThemeMode(mode)
                                onSyncPrefsToCloud(localPrefs.copy(themeMode = mode))
                            },
                            listState = homeListState,
                        )

                        MainTab.STORE -> if (storeViewModel != null && billingConfig.storeEnabled) {
                            com.example.ui.screens.StoreScreen(
                                storeViewModel = storeViewModel,
                                billingConfig = billingConfig,
                                userProfile = userAccount,
                                isHindi = isHindi,
                                listState = storeListState,
                            )
                        } else {
                            ToolsScreen(
                                prefs = localPrefs,
                                onOpenTool = { tool ->
                                    soundManager.playClick()
                                    openToolWithAdPacing(tool)
                                },
                                onToggleFavorite = toggleFavoriteWithSound,
                                gridState = toolsGridState,
                            )
                        }

                        MainTab.TOOLS -> ToolsScreen(
                            prefs = localPrefs,
                            onOpenTool = { tool ->
                                soundManager.playClick()
                                openToolWithAdPacing(tool)
                            },
                            onToggleFavorite = toggleFavoriteWithSound,
                            externalFilterId = requestedToolsFilterId,
                            externalFilterNonce = requestedToolsFilterNonce,
                            gridState = toolsGridState,
                        )

                        MainTab.SUBSCRIPTION -> SubscriptionSectionScreen(
                            firebaseUser = firebaseUser,
                            userAccount = userAccount,
                            billingConfig = billingConfig,
                            subscriptions = subscriptions,
                            referrals = referrals,
                            withdrawals = withdrawals,
                            latestCompletedReceipt = latestCompletedReceipt,
                            lastPaymentAttempt = lastPaymentAttempt,
                            isPaymentInProgress = isPaymentInProgress,
                            inFlightSubscriptionId = inFlightSubscriptionId,
                            onPurchasePlan = onPurchasePlan,
                            onRetryPayment = onRetryPayment,
                            onDismissPaymentFeedback = onDismissPaymentFeedback,
                            onApplyReferralCode = onApplyReferralCode,
                            onSubmitWithdrawal = onSubmitWithdrawal,
                            appliedPromo = appliedPromo,
                            onApplyPromo = onApplyPromo,
                            onClearPromo = onClearPromo,
                            onLocalFeedback = { msg: String -> appViewModel.showFeedback(true, msg) },
                            listState = planListState,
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
                            onUpdateColorTheme = { themeId ->
                                soundManager.playSoftTick()
                                appViewModel.setColorTheme(themeId)
                                onSyncPrefsToCloud(localPrefs.copy(colorTheme = themeId))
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
                            onOpenVisitorGuide = { appViewModel.openVisitorGuide() },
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
                            isPaymentInProgress = isPaymentInProgress,
                            inFlightSubscriptionId = inFlightSubscriptionId,
                            onPurchasePlan = onPurchasePlan,
                            onRetryPayment = onRetryPayment,
                            onDismissPaymentFeedback = onDismissPaymentFeedback,
                            onApplyReferralCode = onApplyReferralCode,
                            onSubmitWithdrawal = onSubmitWithdrawal,
                            listState = accountListState,
                        )
                        }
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
            }
        }

        val shellSurfaceColor = SplashAuthColors.current.surface

        if (useNavRail) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = shellSurfaceColor,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    FasynqGlassNavRail(
                        selectedTab = navState.selectedTab,
                        tabLabels = tabLabels,
                        visibleTabs = visibleTabs,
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
                containerColor = shellSurfaceColor,
                bottomBar = {
                    FasynqFloatingGlassBottomBar(
                        selectedTab = navState.selectedTab,
                        tabLabels = tabLabels,
                        visibleTabs = visibleTabs,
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

    if (showVisitorGuide) {
        com.example.ui.components.FirstTimeVisitorGuideDialog(
            displayName = displayName,
            isHindi = isHindi,
            onDismiss = { appViewModel.dismissVisitorGuide(markCompleted = true) },
            onTryBgRemover = {
                appViewModel.dismissVisitorGuide(markCompleted = true)
                openToolIdWithAdPacing("pg_remover")
            },
        )
    }
}
