package com.example.core

import android.content.Context
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import com.example.ads.FasynqAdManager

/**
 * Crash-safe ActivityResultLauncher helpers for all Fasynq tools.
 *
 * Ensures:
 * 1. [FasynqAdManager.markExternalPickerLaunched] is always called before leaving the Activity so
 *    returning from Photo Picker / SAF / Camera / Speech Recognizer never fires an App Open Ad.
 * 2. [ActivityResultLauncher.launch] never crashes with [android.content.ActivityNotFoundException]
 *    or [SecurityException] (which would restart the Activity on Home and look like a back-kick).
 * 3. Optional [onFallback] executes cleanly if the primary system picker is unavailable on a device.
 */
object SafePickerLaunchers {

    fun <I> launch(
        launcher: ActivityResultLauncher<I>,
        input: I,
        context: Context? = null,
        fallbackErrorMessage: String = "No compatible picker or app is available on this device.",
        onError: ((String) -> Unit)? = null,
        onFallback: (() -> Unit)? = null,
    ): Boolean {
        FasynqAdManager.markExternalPickerLaunched()
        return try {
            launcher.launch(input)
            true
        } catch (t: Throwable) {
            if (onFallback != null) {
                return try {
                    FasynqAdManager.markExternalPickerLaunched()
                    onFallback()
                    true
                } catch (fallbackErr: Throwable) {
                    val msg = fallbackErr.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackErrorMessage
                    reportError(context, msg, onError)
                    false
                }
            }
            val msg = t.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackErrorMessage
            reportError(context, msg, onError)
            false
        }
    }

    private fun reportError(
        context: Context?,
        message: String,
        onError: ((String) -> Unit)?,
    ) {
        onError?.invoke(message)
        if (onError == null && context != null) {
            runCatching {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun <I> ActivityResultLauncher<I>.safeLaunch(
    input: I,
    context: Context? = null,
    fallbackErrorMessage: String = "No compatible picker or app is available on this device.",
    onError: ((String) -> Unit)? = null,
    onFallback: (() -> Unit)? = null,
): Boolean = SafePickerLaunchers.launch(
    launcher = this,
    input = input,
    context = context,
    fallbackErrorMessage = fallbackErrorMessage,
    onError = onError,
    onFallback = onFallback,
)
