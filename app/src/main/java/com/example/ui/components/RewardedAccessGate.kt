package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.FasynqAdManager
import com.example.ads.RewardedGateOutcome
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.delay

/**
 * Shared Compose controller returned by [rememberRewardedInputGate].
 * Attach [runGatedSelection] to the `Select Input` section selection/upload buttons across tools.
 */
@Stable
class RewardedInputGateState internal constructor(
    val requiresAd: Boolean,
    val isLoadingAd: Boolean,
    private val onRunGated: (() -> Unit) -> Unit,
) {
    /**
     * Runs [onSelectInput] immediately when `isAdFree == true` or the 2-minute Rewarded Pass is
     * active; otherwise presents the Rewarded Ad first, activates the 2-minute pass upon reward,
     * and invokes [onSelectInput] immediately afterward.
     */
    fun runGatedSelection(onSelectInput: () -> Unit) {
        onRunGated(onSelectInput)
    }
}

private data class GateFeedbackDialogState(
    val isDismissedEarly: Boolean,
    val message: String,
    val pendingAction: () -> Unit,
)

/**
 * Remembers the shared [RewardedInputGateState] for a tool screen and renders sleek glassmorphic
 * loading and retry/fallback dialogs automatically when needed.
 */
@Composable
fun rememberRewardedInputGate(): RewardedInputGateState {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val adState by FasynqAdManager.state.collectAsStateWithLifecycle()

    // Wake up cleanly the moment the 2-minute pass expires so the "Watch Ad" indicator updates live
    var clockTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(adState.rewardedPassExpiresAt, adState.isAdFree) {
        val now = System.currentTimeMillis()
        clockTickMs = now
        val remaining = adState.rewardedPassExpiresAt - now
        if (!adState.isAdFree && remaining > 0L) {
            delay(remaining + 60L)
            clockTickMs = System.currentTimeMillis()
        }
    }

    var isAwaitingGateAd by remember { mutableStateOf(false) }
    var dialogState by remember { mutableStateOf<GateFeedbackDialogState?>(null) }

    val requiresAd = !adState.hasUnlockedInputAccess(clockTickMs)

    fun triggerGate(onSelectInput: () -> Unit) {
        if (FasynqAdManager.hasActiveRewardedPass()) {
            FasynqAdManager.markExternalPickerLaunched()
            onSelectInput()
            return
        }
        dialogState = null
        isAwaitingGateAd = true
        FasynqAdManager.requestRewardedInputAccess(activity = activity) { outcome ->
            isAwaitingGateAd = false
            clockTickMs = System.currentTimeMillis()
            when (outcome) {
                RewardedGateOutcome.Unlocked -> {
                    onSelectInput()
                }
                RewardedGateOutcome.DismissedBeforeReward -> {
                    dialogState = GateFeedbackDialogState(
                        isDismissedEarly = true,
                        message = "Watch the full short ad to unlock 2 minutes of unlimited input selection across all tools.",
                        pendingAction = onSelectInput,
                    )
                }
                is RewardedGateOutcome.Unavailable -> {
                    dialogState = GateFeedbackDialogState(
                        isDismissedEarly = false,
                        message = outcome.reason,
                        pendingAction = onSelectInput,
                    )
                }
            }
        }
    }

    // Brief non-blocking glass loading dialog when tapping Select Input while Rewarded Ad loads
    if (isAwaitingGateAd && !adState.isShowingFullscreenAd) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        ) {
            GlassCard(
                highlighted = true,
                shape = StudioGrid.ShapeLg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rewarded_ad_loading_dialog"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(StudioGrid.Space24),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.8.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                    ) {
                        Text(
                            text = "Preparing Rewarded Ad",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Unlocks 2 minutes of uninterrupted tool access",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    // Graceful retry / safe fallback dialog for early dismissals or offline/no-fill failures
    dialogState?.let { feedback ->
        Dialog(
            onDismissRequest = { dialogState = null },
        ) {
            GlassCard(
                highlighted = true,
                shape = StudioGrid.ShapeLg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rewarded_ad_feedback_dialog"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(StudioGrid.Space24),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        LuminousGlassIconBadge(
                            imageVector = if (feedback.isDismissedEarly) {
                                Icons.Rounded.PlayCircle
                            } else {
                                Icons.Rounded.WifiOff
                            },
                            contentDescription = null,
                            boxSize = StudioGrid.IconBoxMd,
                            iconSize = 22.dp,
                            shape = CircleShape,
                            active = true,
                        )
                        Text(
                            text = if (feedback.isDismissedEarly) {
                                "Ad Closed Early"
                            } else {
                                "Ad Temporarily Unavailable"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Text(
                        text = feedback.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (feedback.isDismissedEarly) {
                            TextButton(
                                onClick = { dialogState = null },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rewarded_ad_cancel_btn"),
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    val action = feedback.pendingAction
                                    dialogState = null
                                    triggerGate(action)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rewarded_ad_retry_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(StudioGrid.Space4))
                                Text("Watch Ad")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val action = feedback.pendingAction
                                    dialogState = null
                                    FasynqAdManager.markExternalPickerLaunched()
                                    action()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rewarded_ad_continue_btn"),
                            ) {
                                Text("Continue")
                            }
                            Button(
                                onClick = {
                                    val action = feedback.pendingAction
                                    dialogState = null
                                    triggerGate(action)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rewarded_ad_retry_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(StudioGrid.Space4))
                                Text("Retry Ad")
                            }
                        }
                    }
                }
            }
        }
    }

    return remember(requiresAd, isAwaitingGateAd) {
        RewardedInputGateState(
            requiresAd = requiresAd,
            isLoadingAd = isAwaitingGateAd,
            onRunGated = ::triggerGate,
        )
    }
}

/**
 * Clean, zero-emoji inline "Watch Ad" pill badge designed to sit neatly inside `Select Input`
 * buttons without cluttering existing glass cards or buttons. Automatically hides while the
 * 2-minute Rewarded Pass is active or `isAdFree == true`.
 */
@Composable
fun RewardedWatchAdPill(
    visible: Boolean,
    isLoading: Boolean = false,
    onPrimaryContainer: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val glass = FasynqTheme.glass
    val bgColor = if (onPrimaryContainer) {
        Color.Black.copy(alpha = 0.22f)
    } else if (glass.isDark) {
        glass.accentPrimary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    }
    val borderColor = if (onPrimaryContainer) {
        Color.White.copy(alpha = 0.34f)
    } else {
        glass.accentPrimary.copy(alpha = 0.45f)
    }
    val contentColor = if (onPrimaryContainer) {
        Color.White
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier.testTag("rewarded_watch_ad_pill"),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(11.dp),
                    strokeWidth = 1.6.dp,
                    color = contentColor,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = "Watch ad to unlock selection",
                    modifier = Modifier.size(13.dp),
                    tint = contentColor,
                )
            }
            Text(
                text = if (isLoading) "Ad" else "Watch Ad",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
