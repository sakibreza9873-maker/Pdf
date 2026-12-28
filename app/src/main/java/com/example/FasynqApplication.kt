package com.example

import android.app.Application
import android.util.Log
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
        runCatching {
            OfflineActivityQueueRepository.initialize(this)
        }.onFailure { err ->
            Log.e("FasynqApplication", "OfflineActivityQueue init skipped: ${err.message}", err)
        }
        runCatching {
            FasynqAdManager.initialize(this)
        }.onFailure { err ->
            Log.e("FasynqApplication", "FasynqAdManager init skipped: ${err.message}", err)
        }
    }
}
