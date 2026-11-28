package com.example.ui.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView

import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.audio.MicroClickSoundManager

/**
 * Centralized tactile & subtle audio feedback controller for Fasynq's Image and PDF workspaces.
 * Uses Android's zero-permission View.performHapticFeedback API together with the copyright-free
 * MicroClickSoundManager while independently honoring the user's Haptic and Sound toggles.
 */
@Stable
class HapticFeedbackManager(
    private val view: View?,
    private val isEnabledProvider: () -> Boolean,
    private val soundManager: MicroClickSoundManager? = null,
) {
    /**
     * Crisp confirmation for primary button presses, tool launches, and export taps.
     */
    fun performButtonPress() {
        soundManager?.playClick()
        if (!isEnabledProvider()) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        view?.performHapticFeedback(constant)
    }

    /**
     * Subtle tactile tick for filter chips, aspect ratio presets, favorites, and toggles.
     */
    fun performLightTick() {
        soundManager?.playSoftTick()
        if (!isEnabledProvider()) return
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /**
     * Distinct celebratory confirmation when PDF/Image processing, cutout removal,
     * compression, resizing, cropping, or gallery export completes successfully.
     */
    fun performProcessingComplete() {
        soundManager?.playSavedTick()
        if (!isEnabledProvider()) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view?.performHapticFeedback(constant)
    }

    /**
     * Distinct rejection pulse when processing or saving fails.
     */
    fun performError() {
        if (!isEnabledProvider()) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view?.performHapticFeedback(constant)
    }

    /**
     * Stronger tactile cue for major actions such as clearing history or resetting edits.
     */
    fun performHeavyAction() {
        soundManager?.playClick()
        if (!isEnabledProvider()) return
        view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

val LocalHapticFeedbackManager = compositionLocalOf {
    HapticFeedbackManager(view = null, isEnabledProvider = { false })
}

@Composable
fun rememberHapticFeedbackManager(
    enabled: Boolean = true,
    soundManager: MicroClickSoundManager? = LocalSoundEffectManager.current,
): HapticFeedbackManager {
    val view = LocalView.current
    val enabledState by rememberUpdatedState(enabled)
    return remember(view, soundManager) {
        HapticFeedbackManager(
            view = view,
            isEnabledProvider = { enabledState },
            soundManager = soundManager,
        )
    }
}
