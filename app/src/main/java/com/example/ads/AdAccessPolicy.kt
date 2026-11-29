package com.example.ads

/**
 * Immutable snapshot of centralized AdMob gating & subscription access state.
 */
data class AdAccessSnapshot(
    val isAdFree: Boolean = false,
    val rewardedPassExpiresAt: Long = 0L,
    val isRewardedLoading: Boolean = false,
    val isRewardedReady: Boolean = false,
    val isShowingFullscreenAd: Boolean = false,
) {
    /** True when the user does not need to watch a Rewarded Ad to unlock input selection. */
    fun hasUnlockedInputAccess(nowMs: Long): Boolean =
        isAdFree || nowMs < rewardedPassExpiresAt

    /** Remaining milliseconds on the active 2-minute Rewarded Pass (0 when expired or ad-free). */
    fun remainingPassMs(nowMs: Long): Long =
        if (isAdFree) 0L else (rewardedPassExpiresAt - nowMs).coerceAtLeast(0L)
}

/**
 * Pure, deterministic policy engine governing:
 * - Subscription hook (`isAdFree`)
 * - 2-minute (120,000 ms) Rewarded Pass (`rewardedPassExpiresAt = now + 120_000`)
 * - App Open Ad cooldown, background-duration, and external-picker suppression guards.
 */
class AdAccessPolicy(
    private var rewardedPassDurationMs: Long = AdMobConfig.REWARDED_PASS_DURATION_MS,
    private val appOpenCooldownMs: Long = AdMobConfig.APP_OPEN_COOLDOWN_MS,
    private val minBackgroundDurationMs: Long = AdMobConfig.MIN_BACKGROUND_DURATION_FOR_APP_OPEN_MS,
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

    fun setAdFree(adFree: Boolean) {
        isAdFree = adFree
    }

    fun setRewardedPassDurationMs(durationMs: Long) {
        rewardedPassDurationMs = durationMs.coerceIn(10_000L, 3_600_000L)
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

    fun resetForTesting() {
        isAdFree = false
        rewardedPassExpiresAt = 0L
        lastFullscreenAdDismissedAt = 0L
        lastBackgroundedAt = 0L
        suppressNextAppOpenOnForeground = false
        startupAppOpenHandled = false
    }
}
