package com.example

import android.app.Application
import com.example.ads.FasynqAdManager

/**
 * Application entry point for Fasynq (A Minesaf.in Product).
 * Initializes Google Mobile Ads SDK asynchronously at startup so App Open and Rewarded Ads
 * preload smoothly without stalling cold launch.
 */
class FasynqApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FasynqAdManager.initialize(this)
    }
}
