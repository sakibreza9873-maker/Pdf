package com.example.ads

/**
 * Centralized Google AdMob identifiers and timing constants for Fasynq (A Minesaf.in Product).
 * Strictly limited to App Open Ads and Rewarded Ads (no banner or native ads).
 */
object AdMobConfig {
    const val APP_ID: String = "ca-app-pub-6456074893794695~7747107896"
    const val REWARDED_AD_UNIT_ID: String = "ca-app-pub-6456074893794695/5529952753"
    const val APP_OPEN_AD_UNIT_ID: String = "ca-app-pub-6456074893794695/5915151479"

    /** Official Google AdMob Test Ad Unit IDs used for testing/debug builds and TEST mode. */
    const val TEST_APP_OPEN_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_REWARDED_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/5224354917"

    /** 2-minute (120,000 ms) Rewarded Pass granting unlimited tool & input selection access. */
    const val REWARDED_PASS_DURATION_MS: Long = 120_000L

    /** Cooldown preventing back-to-back App Open Ads or firing right after a Rewarded Ad. */
    const val APP_OPEN_COOLDOWN_MS: Long = 30_000L

    /** Minimum time the app must stay in background before a resume triggers an App Open Ad. */
    const val MIN_BACKGROUND_DURATION_FOR_APP_OPEN_MS: Long = 4_000L

    /** Google AdMob recommended maximum cache lifetime for App Open Ads (4 hours). */
    const val APP_OPEN_MAX_CACHE_AGE_MS: Long = 4L * 60L * 60L * 1000L

    /** Bounded wait when a user taps Select Input while a Rewarded Ad is still loading. */
    const val REWARDED_LOAD_WAIT_TIMEOUT_MS: Long = 5_500L
}
