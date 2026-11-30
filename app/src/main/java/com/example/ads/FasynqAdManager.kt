package com.example.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Outcome returned to [RewardedAccessGate] when a user taps a gated `Select Input` button.
 */
sealed interface RewardedGateOutcome {
    /** User unlocked access (via ad-free flag, active Rewarded Pass, or completed Rewarded Ad). */
    data object Unlocked : RewardedGateOutcome

    /** User dismissed the Rewarded Ad before earning the reward. */
    data object DismissedBeforeReward : RewardedGateOutcome

    /** Ad failed to load or failed to display (offline, no fill, timeout, or SDK error). */
    data class Unavailable(val reason: String) : RewardedGateOutcome
}

/**
 * Centralized Google AdMob manager for Fasynq (A Minesaf.in Product) — Update 1.0 Ads-Heavy Monetization.
 *
 * Manages:
 * - Asynchronous Mobile Ads SDK initialization (zero main-thread startup freeze)
 * - Subscription hook (`isAdFree`)
 * - Configurable Rewarded Pass (`rewardedPassExpiresAt`)
 * - Preloaded Rewarded Ads attached to `Select Input` buttons
 * - Preloaded App Open Ads triggered cleanly after Splash and on genuine background resumes
 * - Preloaded Interstitial Ads paced by live click-frequency & cooldown controls
 * - Live Banner & Native/Inline Ad unit IDs and density controls synced from Admin Panel (`app_config/billing`).
 */
object FasynqAdManager : Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private const val TAG = "FasynqAdManager"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val initialized = AtomicBoolean(false)
    private val sdkReady = AtomicBoolean(false)

    private val policy = AdAccessPolicy()

    private val _state = MutableStateFlow(AdAccessSnapshot())
    val state: StateFlow<AdAccessSnapshot> = _state.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var currentActivityRef: WeakReference<Activity>? = null

    @Volatile
    private var splashCompleted: Boolean = false

    @Volatile
    private var remoteSubscriptionEnabled: Boolean = true

    @Volatile
    private var remoteAdsEnabled: Boolean = true

    @Volatile
    private var appOpenAdsEnabled: Boolean = true

    @Volatile
    private var rewardedAdsEnabled: Boolean = true

    @Volatile
    private var bannerAdsEnabled: Boolean = true

    @Volatile
    private var interstitialAdsEnabled: Boolean = true

    @Volatile
    private var nativeAdsEnabled: Boolean = true

    @Volatile
    private var adDensityMode: String = AdMobConfig.DEFAULT_AD_DENSITY_MODE

    @Volatile
    private var activeAppOpenUnitId: String = AdMobConfig.APP_OPEN_AD_UNIT_ID

    @Volatile
    private var activeRewardedUnitId: String = AdMobConfig.REWARDED_AD_UNIT_ID

    @Volatile
    private var activeBannerUnitId: String = AdMobConfig.DEFAULT_BANNER_AD_UNIT_ID

    @Volatile
    private var activeInterstitialUnitId: String = AdMobConfig.DEFAULT_INTERSTITIAL_AD_UNIT_ID

    @Volatile
    private var activeNativeUnitId: String = AdMobConfig.DEFAULT_NATIVE_AD_UNIT_ID

    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadTimeMs: Long = 0L
    private var isLoadingAppOpen: Boolean = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded: Boolean = false
    private var pendingRewardedRequest: PendingRewardedRequest? = null
    private var pendingRewardedTimeoutJob: Job? = null

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial: Boolean = false

    private data class PendingRewardedRequest(
        val activityRef: WeakReference<Activity>,
        val onOutcome: (RewardedGateOutcome) -> Unit,
    )

    /**
     * Initializes Google Mobile Ads SDK off the main thread and registers process + activity
     * lifecycle observers once per app process. Safe to call repeatedly.
     */
    fun initialize(application: Application) {
        if (!initialized.compareAndSet(false, true)) return
        appContext = application.applicationContext

        runCatching {
            application.registerActivityLifecycleCallbacks(this)
            ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        }.onFailure { err ->
            Log.w(TAG, "Lifecycle observer registration skipped: ${err.message}")
        }

        // Initialize Google Mobile Ads off the main thread so cold launch stays responsive.
        scope.launch(Dispatchers.IO) {
            runCatching {
                MobileAds.initialize(application.applicationContext) {
                    sdkReady.set(true)
                    mainHandler.post {
                        if (!policy.isAdFree && remoteAdsEnabled) {
                            if (appOpenAdsEnabled) preloadAppOpenAd()
                            if (rewardedAdsEnabled) preloadRewardedAd()
                            if (interstitialAdsEnabled) preloadInterstitialAd()
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds initialization skipped: ${err.message}")
            }
        }
    }

    /**
     * Subscription hook: when `adFree == true`, all ads across the entire app are bypassed.
     */
    fun setAdFree(adFree: Boolean) {
        policy.setAdFree(adFree)
        if (adFree) {
            appOpenAd = null
            rewardedAd = null
            interstitialAd = null
            cancelPendingRewardedWait()
        } else if (sdkReady.get() && remoteAdsEnabled) {
            if (appOpenAdsEnabled) preloadAppOpenAd()
            if (rewardedAdsEnabled) preloadRewardedAd()
            if (interstitialAdsEnabled) preloadInterstitialAd()
        }
        publishState()
    }

    /**
     * Applies live AdMob configuration synced from Firestore Admin Panel (`app_config/billing`).
     * Supports live toggles, ad unit IDs, grace windows, interstitial pacing, and ad density mode.
     */
    fun applyRemoteAdConfig(
        adsEnabled: Boolean,
        @Suppress("UNUSED_PARAMETER") admobMode: String,
        liveAppOpenId: String,
        liveRewardedId: String,
        rewardedGraceWindowMs: Long = AdMobConfig.REWARDED_PASS_DURATION_MS,
        appOpenEnabled: Boolean = true,
        rewardedEnabled: Boolean = true,
        bannerEnabled: Boolean = true,
        interstitialEnabled: Boolean = true,
        nativeEnabled: Boolean = true,
        liveBannerId: String = AdMobConfig.DEFAULT_BANNER_AD_UNIT_ID,
        liveInterstitialId: String = AdMobConfig.DEFAULT_INTERSTITIAL_AD_UNIT_ID,
        liveNativeId: String = AdMobConfig.DEFAULT_NATIVE_AD_UNIT_ID,
        interstitialFrequencyClicks: Int = AdMobConfig.DEFAULT_INTERSTITIAL_FREQUENCY_CLICKS,
        interstitialCooldownSec: Int = AdMobConfig.DEFAULT_INTERSTITIAL_COOLDOWN_SEC,
        densityMode: String = AdMobConfig.DEFAULT_AD_DENSITY_MODE,
        subscriptionEnabled: Boolean = true,
    ) {
        policy.setRewardedPassDurationMs(rewardedGraceWindowMs)
        policy.setInterstitialPacing(interstitialFrequencyClicks, interstitialCooldownSec)
        remoteSubscriptionEnabled = subscriptionEnabled

        val nextAppOpen = liveAppOpenId.trim().ifBlank { AdMobConfig.APP_OPEN_AD_UNIT_ID }
        val nextRewarded = liveRewardedId.trim().ifBlank { AdMobConfig.REWARDED_AD_UNIT_ID }
        val nextBanner = liveBannerId.trim()
        val nextInterstitial = liveInterstitialId.trim()
        val nextNative = liveNativeId.trim()
        val nextDensity = densityMode.uppercase().takeIf { it in setOf("LOW", "BALANCED", "HIGH") }
            ?: AdMobConfig.DEFAULT_AD_DENSITY_MODE

        val appOpenChanged = activeAppOpenUnitId != nextAppOpen || appOpenAdsEnabled != appOpenEnabled
        val rewardedChanged = activeRewardedUnitId != nextRewarded || rewardedAdsEnabled != rewardedEnabled
        val interstitialChanged = activeInterstitialUnitId != nextInterstitial || interstitialAdsEnabled != interstitialEnabled
        val masterChanged = remoteAdsEnabled != adsEnabled

        remoteAdsEnabled = adsEnabled
        appOpenAdsEnabled = appOpenEnabled
        rewardedAdsEnabled = rewardedEnabled
        bannerAdsEnabled = bannerEnabled
        interstitialAdsEnabled = interstitialEnabled
        nativeAdsEnabled = nativeEnabled
        adDensityMode = nextDensity
        activeAppOpenUnitId = nextAppOpen
        activeRewardedUnitId = nextRewarded
        activeBannerUnitId = nextBanner
        activeInterstitialUnitId = nextInterstitial
        activeNativeUnitId = nextNative

        if (!adsEnabled) {
            appOpenAd = null
            rewardedAd = null
            interstitialAd = null
            cancelPendingRewardedWait()
            publishState()
            return
        }

        if (!policy.isAdFree && sdkReady.get()) {
            if (masterChanged || appOpenChanged) {
                appOpenAd = null
                if (appOpenAdsEnabled) preloadAppOpenAd()
            }
            if (masterChanged || rewardedChanged) {
                rewardedAd = null
                if (rewardedAdsEnabled) preloadRewardedAd()
            }
            if (masterChanged || interstitialChanged) {
                interstitialAd = null
                if (interstitialAdsEnabled && activeInterstitialUnitId.isNotBlank()) preloadInterstitialAd()
            }
        }
        publishState()
    }

    val isAdFree: Boolean
        get() = policy.isAdFree || !remoteAdsEnabled

    fun hasActiveRewardedPass(nowMs: Long = System.currentTimeMillis()): Boolean =
        !remoteAdsEnabled || !rewardedAdsEnabled || policy.hasActiveRewardedPass(nowMs)

    /**
     * Marks that the user is about to leave the app briefly for an Android system picker
     * (Photo Picker, SAF OpenDocument, Camera, or Share sheet) so returning does not fire
     * an App Open Ad.
     */
    fun markExternalPickerLaunched() {
        policy.markExternalFlowLaunched()
    }

    /**
     * Called once the Branded Splash Screen completes so the startup App Open Ad only shows
     * over live app content (never over Splash or a black frame).
     */
    fun onSplashCompleted(activity: Activity?) {
        if (splashCompleted) return
        splashCompleted = true
        if (activity != null) {
            currentActivityRef = WeakReference(activity)
        }
        mainHandler.post {
            maybeShowStartupAppOpenAd()
        }
    }

    // -------------------------------------------------------------------------
    // Interstitial Ad (Tool Transition / Export Monetization Slot)
    // -------------------------------------------------------------------------

    fun preloadInterstitialAd() {
        val ctx = appContext ?: return
        if (policy.isAdFree || !remoteAdsEnabled || !interstitialAdsEnabled || !sdkReady.get()) return
        if (activeInterstitialUnitId.isBlank()) return
        if (interstitialAd != null || isLoadingInterstitial) return

        isLoadingInterstitial = true
        runCatching {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                ctx,
                activeInterstitialUnitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoadingInterstitial = false
                        interstitialAd = ad
                        publishState()
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isLoadingInterstitial = false
                        interstitialAd = null
                        publishState()
                        Log.w(TAG, "Interstitial ad failed to load: ${loadAdError.message}")
                    }
                },
            )
        }.onFailure { err ->
            isLoadingInterstitial = false
            interstitialAd = null
            publishState()
            Log.w(TAG, "Interstitial ad load threw: ${err.message}")
        }
    }

    /**
     * Non-blocking transition hook invoked when navigating into or returning from tools.
     * Shows a preloaded Interstitial Ad only when enabled, unit ID is configured, and Admin pacing allows.
     * Always invokes [onContinue] so tool navigation is never blocked.
     */
    fun maybeShowInterstitialOnTransition(
        activity: Activity?,
        onContinue: () -> Unit,
    ) {
        if (policy.isAdFree || !remoteAdsEnabled || !interstitialAdsEnabled || activeInterstitialUnitId.isBlank()) {
            onContinue()
            return
        }
        val now = System.currentTimeMillis()
        if (!policy.recordTransitionAndCanShowInterstitial(now, _state.value.isShowingFullscreenAd)) {
            if (interstitialAd == null) preloadInterstitialAd()
            onContinue()
            return
        }
        val resolvedActivity = activity ?: currentActivityRef?.get()
        val readyAd = interstitialAd
        if (resolvedActivity == null || resolvedActivity.isFinishing || resolvedActivity.isDestroyed || readyAd == null) {
            preloadInterstitialAd()
            onContinue()
            return
        }

        interstitialAd = null
        policy.onInterstitialShown(now)
        var delivered = false
        fun continueOnce() {
            if (delivered) return
            delivered = true
            mainHandler.post { onContinue() }
        }

        _state.update { it.copy(isShowingFullscreenAd = true, isInterstitialReady = false) }
        readyAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _state.update { it.copy(isShowingFullscreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                policy.onFullscreenAdDismissed(System.currentTimeMillis())
                _state.update { it.copy(isShowingFullscreenAd = false) }
                preloadInterstitialAd()
                continueOnce()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Interstitial failed to show: ${adError.message}")
                policy.onFullscreenAdDismissed(System.currentTimeMillis())
                _state.update { it.copy(isShowingFullscreenAd = false) }
                preloadInterstitialAd()
                continueOnce()
            }
        }

        runCatching {
            readyAd.show(resolvedActivity)
        }.onFailure { err ->
            Log.w(TAG, "Interstitial show threw: ${err.message}")
            _state.update { it.copy(isShowingFullscreenAd = false) }
            preloadInterstitialAd()
            continueOnce()
        }
    }

    // -------------------------------------------------------------------------
    // Rewarded Ad & Configurable Grace Pass Gate
    // -------------------------------------------------------------------------

    fun preloadRewardedAd() {
        val ctx = appContext ?: return
        if (policy.isAdFree || !remoteAdsEnabled || !rewardedAdsEnabled || !sdkReady.get()) return
        if (rewardedAd != null || isLoadingRewarded) return

        isLoadingRewarded = true
        publishState()

        runCatching {
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                ctx,
                activeRewardedUnitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoadingRewarded = false
                        rewardedAd = ad
                        publishState()

                        val pending = consumePendingRewardedRequest()
                        if (pending != null) {
                            val act = pending.activityRef.get()
                            if (act != null && !act.isFinishing && !act.isDestroyed) {
                                showLoadedRewardedAd(act, ad, pending.onOutcome)
                            } else {
                                pending.onOutcome(RewardedGateOutcome.Unavailable("Screen unavailable"))
                            }
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isLoadingRewarded = false
                        rewardedAd = null
                        publishState()
                        Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")

                        val pending = consumePendingRewardedRequest()
                        pending?.onOutcome(
                            RewardedGateOutcome.Unavailable(
                                "Ad could not load right now. Check your connection or retry.",
                            ),
                        )
                    }
                },
            )
        }.onFailure { err ->
            isLoadingRewarded = false
            rewardedAd = null
            publishState()
            val pending = consumePendingRewardedRequest()
            pending?.onOutcome(
                RewardedGateOutcome.Unavailable(err.localizedMessage ?: "Ad service unavailable"),
            )
        }
    }

    /**
     * Core gate invoked when tapping a `Select Input` button.
     * - If `isAdFree == true`, rewarded ads disabled, or the Rewarded Pass is active, unlocks immediately.
     * - Otherwise shows a loaded Rewarded Ad, or briefly waits for one to finish loading.
     */
    fun requestRewardedInputAccess(
        activity: Activity?,
        onOutcome: (RewardedGateOutcome) -> Unit,
    ) {
        val now = System.currentTimeMillis()
        if (!remoteAdsEnabled || !rewardedAdsEnabled || policy.hasActiveRewardedPass(now)) {
            policy.markExternalFlowLaunched()
            onOutcome(RewardedGateOutcome.Unlocked)
            return
        }

        val resolvedActivity = activity ?: currentActivityRef?.get()
        if (resolvedActivity == null || resolvedActivity.isFinishing || resolvedActivity.isDestroyed) {
            policy.markExternalFlowLaunched()
            onOutcome(RewardedGateOutcome.Unlocked)
            return
        }

        if (_state.value.isShowingFullscreenAd) {
            return
        }

        val readyAd = rewardedAd
        if (readyAd != null) {
            showLoadedRewardedAd(resolvedActivity, readyAd, onOutcome)
            return
        }

        cancelPendingRewardedWait()
        pendingRewardedRequest = PendingRewardedRequest(
            activityRef = WeakReference(resolvedActivity),
            onOutcome = onOutcome,
        )

        if (!sdkReady.get()) {
            appContext = resolvedActivity.applicationContext
            scope.launch(Dispatchers.IO) {
                runCatching {
                    MobileAds.initialize(resolvedActivity.applicationContext) {
                        sdkReady.set(true)
                        mainHandler.post { preloadRewardedAd() }
                    }
                }.onFailure {
                    mainHandler.post {
                        val pending = consumePendingRewardedRequest()
                        pending?.onOutcome(
                            RewardedGateOutcome.Unavailable("Ad service is currently unavailable."),
                        )
                    }
                }
            }
        } else {
            preloadRewardedAd()
        }

        publishState()

        pendingRewardedTimeoutJob = scope.launch {
            delay(AdMobConfig.REWARDED_LOAD_WAIT_TIMEOUT_MS)
            val timedOut = consumePendingRewardedRequest()
            if (timedOut != null) {
                publishState()
                timedOut.onOutcome(
                    RewardedGateOutcome.Unavailable(
                        "Ad is taking longer than expected. You can retry or continue offline.",
                    ),
                )
            }
        }
    }

    private fun showLoadedRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        onOutcome: (RewardedGateOutcome) -> Unit,
    ) {
        rewardedAd = null
        var rewardEarned = false
        var outcomeDelivered = false

        fun deliverOnce(outcome: RewardedGateOutcome) {
            if (outcomeDelivered) return
            outcomeDelivered = true
            mainHandler.post { onOutcome(outcome) }
        }

        _state.update { it.copy(isShowingFullscreenAd = true, isRewardedReady = false) }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _state.update { it.copy(isShowingFullscreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                val now = System.currentTimeMillis()
                policy.onFullscreenAdDismissed(now)
                _state.update { it.copy(isShowingFullscreenAd = false) }
                preloadRewardedAd()

                if (rewardEarned) {
                    policy.markExternalFlowLaunched()
                    deliverOnce(RewardedGateOutcome.Unlocked)
                } else {
                    deliverOnce(RewardedGateOutcome.DismissedBeforeReward)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                policy.onFullscreenAdDismissed(System.currentTimeMillis())
                _state.update { it.copy(isShowingFullscreenAd = false) }
                preloadRewardedAd()
                deliverOnce(
                    RewardedGateOutcome.Unavailable(
                        "Unable to display ad right now. You can retry or continue.",
                    ),
                )
            }
        }

        runCatching {
            ad.show(activity) {
                rewardEarned = true
                policy.activateRewardedPass(System.currentTimeMillis())
                publishState()
            }
        }.onFailure { err ->
            Log.w(TAG, "Rewarded ad show threw: ${err.message}")
            _state.update { it.copy(isShowingFullscreenAd = false) }
            preloadRewardedAd()
            deliverOnce(
                RewardedGateOutcome.Unavailable(err.localizedMessage ?: "Unable to display ad."),
            )
        }
    }

    private fun consumePendingRewardedRequest(): PendingRewardedRequest? {
        pendingRewardedTimeoutJob?.cancel()
        pendingRewardedTimeoutJob = null
        val req = pendingRewardedRequest
        pendingRewardedRequest = null
        return req
    }

    private fun cancelPendingRewardedWait() {
        pendingRewardedTimeoutJob?.cancel()
        pendingRewardedTimeoutJob = null
        pendingRewardedRequest = null
    }

    // -------------------------------------------------------------------------
    // App Open Ad (Startup after Splash + Genuine Foreground Resumes)
    // -------------------------------------------------------------------------

    fun preloadAppOpenAd() {
        val ctx = appContext ?: return
        if (policy.isAdFree || !remoteAdsEnabled || !appOpenAdsEnabled || !sdkReady.get()) return
        if (isAppOpenAdAvailable() || isLoadingAppOpen) return

        isLoadingAppOpen = true
        runCatching {
            val request = AdRequest.Builder().build()
            AppOpenAd.load(
                ctx,
                activeAppOpenUnitId,
                request,
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        isLoadingAppOpen = false
                        appOpenAd = ad
                        appOpenLoadTimeMs = System.currentTimeMillis()
                        if (splashCompleted && !policy.startupAppOpenHandled) {
                            maybeShowStartupAppOpenAd()
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isLoadingAppOpen = false
                        appOpenAd = null
                        Log.w(TAG, "App Open ad failed to load: ${loadAdError.message}")
                    }
                },
            )
        }.onFailure { err ->
            isLoadingAppOpen = false
            appOpenAd = null
            Log.w(TAG, "App Open ad load threw: ${err.message}")
        }
    }

    private fun isAppOpenAdAvailable(): Boolean {
        if (appOpenAd == null) return false
        val ageMs = System.currentTimeMillis() - appOpenLoadTimeMs
        if (ageMs >= AdMobConfig.APP_OPEN_MAX_CACHE_AGE_MS) {
            appOpenAd = null
            return false
        }
        return true
    }

    private fun maybeShowStartupAppOpenAd() {
        if (!remoteAdsEnabled || !appOpenAdsEnabled) return
        val now = System.currentTimeMillis()
        if (!policy.canShowStartupAppOpenAd(now, splashCompleted, _state.value.isShowingFullscreenAd)) {
            return
        }
        val activity = currentActivityRef?.get() ?: return
        if (activity.isFinishing || activity.isDestroyed) return

        if (isAppOpenAdAvailable()) {
            policy.markStartupAppOpenHandled()
            showAppOpenAd(activity)
        } else {
            preloadAppOpenAd()
        }
    }

    private fun showAppOpenAd(activity: Activity) {
        val ad = appOpenAd ?: return
        if (_state.value.isShowingFullscreenAd || isAdFree || !appOpenAdsEnabled) return

        appOpenAd = null
        _state.update { it.copy(isShowingFullscreenAd = true) }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _state.update { it.copy(isShowingFullscreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                policy.onFullscreenAdDismissed(System.currentTimeMillis())
                _state.update { it.copy(isShowingFullscreenAd = false) }
                preloadAppOpenAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "App Open ad failed to show: ${adError.message}")
                policy.onFullscreenAdDismissed(System.currentTimeMillis())
                _state.update { it.copy(isShowingFullscreenAd = false) }
                preloadAppOpenAd()
            }
        }

        runCatching {
            ad.show(activity)
        }.onFailure { err ->
            Log.w(TAG, "App Open ad show threw: ${err.message}")
            _state.update { it.copy(isShowingFullscreenAd = false) }
            preloadAppOpenAd()
        }
    }

    // -------------------------------------------------------------------------
    // ProcessLifecycleOwner callbacks (Background <-> Foreground detection)
    // -------------------------------------------------------------------------

    override fun onStop(owner: LifecycleOwner) {
        policy.onAppBackgrounded(System.currentTimeMillis())
    }

    override fun onStart(owner: LifecycleOwner) {
        if (!remoteAdsEnabled || !appOpenAdsEnabled) return
        val now = System.currentTimeMillis()
        val shouldShow = policy.shouldShowAppOpenOnForeground(
            nowMs = now,
            splashCompleted = splashCompleted,
            isShowingFullscreenAd = _state.value.isShowingFullscreenAd,
        )
        if (!shouldShow) return

        mainHandler.post {
            val activity = currentActivityRef?.get()
            if (activity != null && !activity.isFinishing && !activity.isDestroyed && isAppOpenAdAvailable()) {
                policy.markStartupAppOpenHandled()
                showAppOpenAd(activity)
            } else {
                preloadAppOpenAd()
            }
        }
    }

    // -------------------------------------------------------------------------
    // ActivityLifecycleCallbacks (Tracks foreground host Activity safely)
    // -------------------------------------------------------------------------

    override fun onActivityStarted(activity: Activity) {
        if (!_state.value.isShowingFullscreenAd && activity.javaClass.name.startsWith("com.example")) {
            currentActivityRef = WeakReference(activity)
        }
    }

    override fun onActivityResumed(activity: Activity) {
        if (!_state.value.isShowingFullscreenAd && activity.javaClass.name.startsWith("com.example")) {
            currentActivityRef = WeakReference(activity)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivityRef?.get() === activity) {
            currentActivityRef = null
        }
    }

    private fun publishState() {
        _state.update { current ->
            current.copy(
                isAdFree = policy.isAdFree,
                subscriptionEnabled = remoteSubscriptionEnabled,
                remoteAdsEnabled = remoteAdsEnabled,
                appOpenAdsEnabled = appOpenAdsEnabled,
                rewardedAdsEnabled = rewardedAdsEnabled,
                bannerAdsEnabled = bannerAdsEnabled,
                interstitialAdsEnabled = interstitialAdsEnabled,
                nativeAdsEnabled = nativeAdsEnabled,
                bannerAdUnitId = activeBannerUnitId,
                nativeAdUnitId = activeNativeUnitId,
                adDensityMode = adDensityMode,
                rewardedPassExpiresAt = policy.rewardedPassExpiresAt,
                isRewardedLoading = isLoadingRewarded || pendingRewardedRequest != null,
                isRewardedReady = rewardedAd != null,
                isInterstitialReady = interstitialAd != null,
            )
        }
    }
}
