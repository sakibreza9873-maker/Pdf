package com.example.ads

/**
 * Immutable snapshot of centralized AdMob gating, format toggles & subscription access state.
 */
data class AdAccessSnapshot(
    val isAdFree: Boolean = false,
    val subscriptionEnabled: Boolean = true,
    val remoteAdsEnabled: Boolean = true,
    val appOpenAdsEnabled: Boolean = true,
    val rewardedAdsEnabled: Boolean = true,
    val bannerAdsEnabled: Boolean = true,
    val interstitialAdsEnabled: Boolean = true,
    val nativeAdsEnabled: Boolean = true,
    val bannerAdUnitId: String = AdMobConfig.DEFAULT_BANNER_AD_UNIT_ID,
    val nativeAdUnitId: String = AdMobConfig.DEFAULT_NATIVE_AD_UNIT_ID,
    val adDensityMode: String = AdMobConfig.DEFAULT_AD_DENSITY_MODE,
    val rewardedPassExpiresAt: Long = 0L,
    val isRewardedLoading: Boolean = false,
    val isRewardedReady: Boolean = false,
    val isInterstitialReady: Boolean = false,
    val isShowingFullscreenAd: Boolean = false,
) {
    /** True when the user does not need to watch a Rewarded Ad to unlock input selection. */
    fun hasUnlockedInputAccess(nowMs: Long): Boolean =
        isAdFree || !remoteAdsEnabled || !rewardedAdsEnabled || nowMs < rewardedPassExpiresAt

    /** Remaining milliseconds on the active Rewarded Pass (0 when expired or ad-free). */
    fun remainingPassMs(nowMs: Long): Long =
        if (isAdFree || !remoteAdsEnabled || !rewardedAdsEnabled) 0L
        else (rewardedPassExpiresAt - nowMs).coerceAtLeast(0L)

    /** True when a live anchored/adaptive Banner Ad unit can be rendered cleanly. */
    fun canDisplayBanner(): Boolean =
        !isAdFree && remoteAdsEnabled && bannerAdsEnabled && bannerAdUnitId.isNotBlank()

    /** True when an inline Native/Medium-Rectangle ad card can be rendered cleanly. */
    fun canDisplayInlineNative(highDensityOnly: Boolean = false): Boolean {
        if (isAdFree || !remoteAdsEnabled || !nativeAdsEnabled) return false
        val unitId = nativeAdUnitId.ifBlank { bannerAdUnitId }
        if (unitId.isBlank()) return false
        return when (adDensityMode) {
            "LOW" -> false
            "BALANCED" -> !highDensityOnly
            else -> true // HIGH
        }
    }

    /** Effective AdMob unit ID for inline native/rectangle containers. */
    fun effectiveInlineUnitId(): String = nativeAdUnitId.ifBlank { bannerAdUnitId }
}

/**
 * Pure, deterministic policy engine governing:
 * - Subscription hook (`isAdFree`)
 * - Configurable Rewarded Pass (`rewardedPassExpiresAt = now + rewardedPassDurationMs`)
 * - App Open Ad cooldown, background-duration, and external-picker suppression guards
 * - Interstitial click-frequency & cooldown pacing for Update 1.0 ads-heavy monetization.
 */
class AdAccessPolicy(
    private var rewardedPassDurationMs: Long = AdMobConfig.REWARDED_PASS_DURATION_MS,
    private val appOpenCooldownMs: Long = AdMobConfig.APP_OPEN_COOLDOWN_MS,
    private val minBackgroundDurationMs: Long = AdMobConfig.MIN_BACKGROUND_DURATION_FOR_APP_OPEN_MS,
    private var interstitialFrequencyClicks: Int = AdMobConfig.DEFAULT_INTERSTITIAL_FREQUENCY_CLICKS,
    private var interstitialCooldownMs: Long = AdMobConfig.DEFAULT_INTERSTITIAL_COOLDOWN_SEC * 1000L,
) {
    var isAdFree: Boolean = false
        private set

    var rewardedPassExpiresAt: Long = 0L
        private set

    var lastFullscreenAdDismissedAt: Long = 0L
        private set

    var lastBackgroundedAt: Long = 0L
        private set

    var suppressNextAppOpenOnForeground: Boolean = false
        private set

    var startupAppOpenHandled: Boolean = false
        private set

    var transitionClicksSinceInterstitial: Int = 0
        private set

    var lastInterstitialShownAt: Long = 0L
        private set

    fun setAdFree(adFree: Boolean) {
        isAdFree = adFree
    }

    fun setRewardedPassDurationMs(durationMs: Long) {
        rewardedPassDurationMs = durationMs.coerceIn(10_000L, 3_600_000L)
    }

    fun setInterstitialPacing(frequencyClicks: Int, cooldownSec: Int) {
        interstitialFrequencyClicks = frequencyClicks.coerceIn(1, 20)
        interstitialCooldownMs = cooldownSec.coerceIn(15, 600) * 1000L
    }

    fun activateRewardedPass(nowMs: Long): Long {
        val expiresAt = nowMs + rewardedPassDurationMs
        rewardedPassExpiresAt = maxOf(rewardedPassExpiresAt, expiresAt)
        return rewardedPassExpiresAt
    }

    fun hasActiveRewardedPass(nowMs: Long): Boolean =
        isAdFree || nowMs < rewardedPassExpiresAt

    fun onFullscreenAdDismissed(nowMs: Long) {
        lastFullscreenAdDismissedAt = nowMs
    }

    fun markExternalFlowLaunched() {
        suppressNextAppOpenOnForeground = true
    }

    fun onAppBackgrounded(nowMs: Long) {
        lastBackgroundedAt = nowMs
    }

    fun canShowStartupAppOpenAd(
        nowMs: Long,
        splashCompleted: Boolean,
        isShowingFullscreenAd: Boolean,
    ): Boolean {
        if (isAdFree || !splashCompleted || startupAppOpenHandled || isShowingFullscreenAd) {
            return false
        }
        if (suppressNextAppOpenOnForeground) {
            return false
        }
        if (lastFullscreenAdDismissedAt > 0L && (nowMs - lastFullscreenAdDismissedAt) < appOpenCooldownMs) {
            return false
        }
        return true
    }

    fun markStartupAppOpenHandled() {
        startupAppOpenHandled = true
    }

    /**
     * Evaluates whether returning to foreground from background should trigger an App Open Ad.
     * Always clears the one-shot external-picker suppression flag upon foreground return.
     */
    fun shouldShowAppOpenOnForeground(
        nowMs: Long,
        splashCompleted: Boolean,
        isShowingFullscreenAd: Boolean,
    ): Boolean {
        val wasSuppressed = suppressNextAppOpenOnForeground
        suppressNextAppOpenOnForeground = false

        if (isAdFree || !splashCompleted || isShowingFullscreenAd || wasSuppressed) {
            return false
        }
        if (lastBackgroundedAt <= 0L) {
            return false
        }
        val backgroundDuration = nowMs - lastBackgroundedAt
        if (backgroundDuration < minBackgroundDurationMs) {
            return false
        }
        if (lastFullscreenAdDismissedAt > 0L && (nowMs - lastFullscreenAdDismissedAt) < appOpenCooldownMs) {
            return false
        }
        return true
    }

    /**
     * Tracks a tool navigation / transition event and returns true when an Interstitial Ad
     * is eligible to show under the configured click-frequency and cooldown limits.
     */
    fun recordTransitionAndCanShowInterstitial(
        nowMs: Long,
        isShowingFullscreenAd: Boolean,
    ): Boolean {
        if (isAdFree || isShowingFullscreenAd) return false
        transitionClicksSinceInterstitial += 1
        if (transitionClicksSinceInterstitial < interstitialFrequencyClicks) {
            return false
        }
        if (lastInterstitialShownAt > 0L && (nowMs - lastInterstitialShownAt) < interstitialCooldownMs) {
            return false
        }
        if (lastFullscreenAdDismissedAt > 0L && (nowMs - lastFullscreenAdDismissedAt) < 15_000L) {
            return false
        }
        return true
    }

    fun onInterstitialShown(nowMs: Long) {
        transitionClicksSinceInterstitial = 0
        lastInterstitialShownAt = nowMs
    }

    fun resetForTesting() {
        isAdFree = false
        rewardedPassExpiresAt = 0L
        lastFullscreenAdDismissedAt = 0L
        lastBackgroundedAt = 0L
        suppressNextAppOpenOnForeground = false
        startupAppOpenHandled = false
        transitionClicksSinceInterstitial = 0
        lastInterstitialShownAt = 0L
    }
}
