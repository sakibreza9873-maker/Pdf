package com.example

import android.app.Application
import com.example.ads.FasynqAdManager
import com.example.data.local.OfflineActivityQueueRepository

/**
 * Application entry point for Fasynq (A Minesaf.in Product).
 * Initializes Google Mobile Ads SDK asynchronously at startup so App Open and Rewarded Ads
 * preload smoothly without stalling cold launch, and boots the Room-backed offline activity
 * queue + ConnectivityManager sync watcher.
 */
class FasynqApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        OfflineActivityQueueRepository.initialize(this)
        FasynqAdManager.initialize(this)
    }
}
