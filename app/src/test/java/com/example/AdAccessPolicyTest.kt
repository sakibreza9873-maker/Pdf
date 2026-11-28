package com.example

import com.example.ads.AdAccessPolicy
import com.example.ads.AdAccessSnapshot
import com.example.ads.AdMobConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdAccessPolicyTest {

    @Test
    fun configuredAdMobIdsMatchProductionUnits() {
        assertEquals("ca-app-pub-6456074893794695~7747107896", AdMobConfig.APP_ID)
        assertEquals("ca-app-pub-6456074893794695/5529952753", AdMobConfig.REWARDED_AD_UNIT_ID)
        assertEquals("ca-app-pub-6456074893794695/5915151479", AdMobConfig.APP_OPEN_AD_UNIT_ID)
        assertEquals(120_000L, AdMobConfig.REWARDED_PASS_DURATION_MS)
    }

    @Test
    fun rewardedPassUnlocksForExactTwoMinutesThenExpires() {
        val policy = AdAccessPolicy()
        val start = 1_000_000L

        assertFalse(policy.hasActiveRewardedPass(start))

        val expiresAt = policy.activateRewardedPass(start)
        assertEquals(start + 120_000L, expiresAt)

        // Immediately active & stays active throughout the 2-minute window
        assertTrue(policy.hasActiveRewardedPass(start))
        assertTrue(policy.hasActiveRewardedPass(start + 60_000L))
        assertTrue(policy.hasActiveRewardedPass(start + 119_999L))

        // Expires once now >= rewardedPassExpiresAt
        assertFalse(policy.hasActiveRewardedPass(start + 120_000L))
        assertFalse(policy.hasActiveRewardedPass(start + 180_000L))
    }

    @Test
    fun isAdFreeBypassesRewardedAndAppOpenAdsCompletely() {
        val policy = AdAccessPolicy()
        policy.setAdFree(true)

        assertTrue(policy.hasActiveRewardedPass(nowMs = 50_000L))
        assertFalse(
            policy.canShowStartupAppOpenAd(
                nowMs = 50_000L,
                splashCompleted = true,
                isShowingFullscreenAd = false,
            ),
        )
        policy.onAppBackgrounded(50_000L)
        assertFalse(
            policy.shouldShowAppOpenOnForeground(
                nowMs = 120_000L,
                splashCompleted = true,
                isShowingFullscreenAd = false,
            ),
        )

        val snapshot = AdAccessSnapshot(isAdFree = true, rewardedPassExpiresAt = 0L)
        assertTrue(snapshot.hasUnlockedInputAccess(nowMs = 999_999L))
    }

    @Test
    fun appOpenAdRespectsSplashGuardCooldownAndPickerSuppression() {
        val policy = AdAccessPolicy()

        // Never fires while splash is still visible
        assertFalse(
            policy.canShowStartupAppOpenAd(
                nowMs = 10_000L,
                splashCompleted = false,
                isShowingFullscreenAd = false,
            ),
        )

        // Fires cleanly once splash finishes
        assertTrue(
            policy.canShowStartupAppOpenAd(
                nowMs = 10_000L,
                splashCompleted = true,
                isShowingFullscreenAd = false,
            ),
        )
        policy.markStartupAppOpenHandled()
        policy.onFullscreenAdDismissed(15_000L)

        // Cooldown blocks immediate App Open after backgrounding briefly
        policy.onAppBackgrounded(20_000L)
        assertFalse(
            policy.shouldShowAppOpenOnForeground(
                nowMs = 30_000L,
                splashCompleted = true,
                isShowingFullscreenAd = false,
            ),
        )

        // External picker launch suppresses foreground App Open even after cooldown
        policy.markExternalFlowLaunched()
        policy.onAppBackgrounded(60_000L)
        assertFalse(
            policy.shouldShowAppOpenOnForeground(
                nowMs = 80_000L,
                splashCompleted = true,
                isShowingFullscreenAd = false,
            ),
        )

        // Genuine background -> foreground after cooldown & without picker suppression shows App Open
        policy.onAppBackgrounded(100_000L)
        assertTrue(
            policy.shouldShowAppOpenOnForeground(
                nowMs = 110_000L,
                splashCompleted = true,
                isShowingFullscreenAd = false,
            ),
        )
    }
}
