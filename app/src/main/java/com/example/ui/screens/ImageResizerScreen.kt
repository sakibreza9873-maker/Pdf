package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.engine.FileExportHelper
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.viewmodel.ImageResizerUiState
import com.example.viewmodel.ImageResizerViewModel
import com.example.viewmodel.ResizeFitMode
import com.example.viewmodel.ResizeInputMode

/**
 * Interactive local-first ImageResizer component.
 * Supports custom pixel dimension entry with aspect-ratio lock & swap, quick scale factors,
 * predefined social/HD aspect ratio presets, live frame preview, and background on-device export.
 */
@Composable
fun ImageResizer(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    resizerViewModel: ImageResizerViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by resizerViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    var showOriginalPreview by remember { mutableStateOf(false) }

    fun triggerHaptic() {
        haptics.performLightTick()
    }

    DisposableEffect(Unit) {
        onDispose {
            resizerViewModel.cleanupTempFiles(context)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            showOriginalPreview = false
            resizerViewModel.loadImage(context, uri)
            triggerHaptic()
        }
    }

    BackHandler {
        if (uiState.isResizing) {
            resizerViewModel.cancelResizing()
        } else {
            onBack()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("image_resizer_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Unified GlassmorphicTopBar
                GlassmorphicTopBar(
                    title = stringResource(R.string.resizer_title),
                    subtitle = stringResource(R.string.resizer_subtitle),
                    useSecondaryAccent = true,
                    onBack = {
                        if (uiState.isResizing) resizerViewModel.cancelResizing()
                        onBack()
                    },
                    backButtonTestTag = "resizer_back_button",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            triggerHaptic()
                            toggle()
                        }
                    },
                    favoriteContentDescription = if (isFavorite) {
                        stringResource(R.string.home_tools_grid_favorite_remove)
                    } else {
                        stringResource(R.string.home_tools_grid_favorite_add)
                    },
                    favoriteButtonTestTag = "resizer_favorite_button",
                )

                // Local-first privacy badge + Change Photo action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.sourceBitmap != null) {
                        OutlinedButton(
                            onClick = {
                                triggerHaptic()
                                rewardedGate.runGatedSelection {
                                    com.example.core.SafePickerLaunchers.launch(
                                        launcher = photoPickerLauncher,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        fallbackErrorMessage = "No image picker available on this device.",
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("resizer_change_image_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change Photo", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Empty State vs Active Resizer Workspace
                if (uiState.sourceBitmap == null) {
                    ResizerEmptyPickerCard(
                        isLoading = uiState.isLoadingImage,
                        requiresAd = rewardedGate.requiresAd,
                        isLoadingAd = rewardedGate.isLoadingAd,
                        onPickImage = {
                            triggerHaptic()
                            rewardedGate.runGatedSelection {
                                com.example.core.SafePickerLaunchers.launch(
                                    launcher = photoPickerLauncher,
                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    context = context,
                                    fallbackErrorMessage = "No image picker available on this device.",
                                )
                            }
                        },
                        onTrySample = {
                            triggerHaptic()
                            resizerViewModel.loadSampleImage(context)
                        },
                    )
                } else {
                    ResizerPreviewStageCard(
                        uiState = uiState,
                        showOriginalPreview = showOriginalPreview,
                        onTogglePreview = { showOrig ->
                            triggerHaptic()
                            showOriginalPreview = showOrig
                        },
                    )

                    DimensionsTelemetryStrip(uiState = uiState)

                    ResizerModeTabs(
                        activeMode = uiState.inputMode,
                        onSelectMode = { mode ->
                            triggerHaptic()
                            resizerViewModel.setInputMode(mode)
                        },
                    )

                    AnimatedContent(
                        targetState = uiState.inputMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "resizer_mode_panel",
                    ) { mode ->
                        when (mode) {
                            ResizeInputMode.CUSTOM_PIXELS -> {
                                CustomPixelDimensionsCard(
                                    uiState = uiState,
                                    onWidthChanged = resizerViewModel::onWidthInputChanged,
                                    onHeightChanged = resizerViewModel::onHeightInputChanged,
                                    onToggleLock = {
                                        triggerHaptic()
                                        resizerViewModel.toggleAspectRatioLock()
                                    },
                                    onSwapDimensions = {
                                        triggerHaptic()
                                        resizerViewModel.swapDimensions()
                                    },
                                    onSelectScalePercent = { pct ->
                                        triggerHaptic()
                                        resizerViewModel.applyScalePercent(pct)
                                    },
                                    onResetOriginal = {
                                        triggerHaptic()
                                        resizerViewModel.resetToOriginalDimensions()
                                    },
                                )
                            }

                            ResizeInputMode.ASPECT_PRESETS -> {
                                AspectRatioPresetsCard(
                                    uiState = uiState,
                                    onSelectPreset = { preset ->
                                        triggerHaptic()
                                        resizerViewModel.selectAspectPreset(preset)
                                    },
                                    onSelectScalePercent = { pct ->
                                        triggerHaptic()
                                        resizerViewModel.applyScalePercent(pct)
                                    },
                                )
                            }
                        }
                    }

                    FitAndFormatOptionsCard(
                        uiState = uiState,
                        onSelectFitMode = { fit ->
                            triggerHaptic()
                            resizerViewModel.setFitMode(fit)
                        },
                        onSelectFormat = { fmt ->
                            triggerHaptic()
                            resizerViewModel.setOutputFormat(fmt)
                        },
                    )

                    // Primary Resize Action
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            showOriginalPreview = false
                            resizerViewModel.resizeImage(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                        enabled = !uiState.isResizing && uiState.hasValidTargetDimensions,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("resizer_run_button"),
                    ) {
                        if (uiState.isResizing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Resizing locally…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.hasValidTargetDimensions) {
                                    "${stringResource(R.string.resizer_run_cta)} (${uiState.targetWidth}×${uiState.targetHeight})"
                                } else {
                                    stringResource(R.string.resizer_run_cta)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Export Actions once resized
                    if (uiState.resizedFile != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.performButtonPress()
                                    resizerViewModel.saveResizedToGallery(
                                        context = context,
                                        onSuccessHaptic = haptics::performProcessingComplete,
                                        onErrorHaptic = haptics::performError,
                                    )
                                },
                                enabled = !uiState.isSaving,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("resizer_save_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isSaving) "Saving…" else stringResource(R.string.resizer_save_cta),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    resizerViewModel.shareResizedImage(context)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .height(50.dp)
                                    .testTag("resizer_share_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.resizer_share_cta),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    if (uiState.saveSuccessMessage != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resizer_save_success_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = uiState.saveSuccessMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                if (uiState.errorMessage != null) {
                    StandardErrorCard(
                        message = uiState.errorMessage ?: "An error occurred.",
                        onRetry = {
                            resizerViewModel.clearError()
                            if (uiState.sourceBitmap != null) {
                                resizerViewModel.resizeImage(context)
                            }
                        },
                        onBack = onBack,
                        onReportIssue = onReportIssue,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Alias matching the screen naming convention used across the Image workspace.
 */
@Composable
fun ImageResizerScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    resizerViewModel: ImageResizerViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    ImageResizer(
        hapticEnabled = hapticEnabled,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack,
        onReportIssue = onReportIssue,
        resizerViewModel = resizerViewModel,
        modifier = modifier,
    )
}

@Composable
private fun ResizerEmptyPickerCard(
    isLoading: Boolean,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onPickImage: () -> Unit,
    onTrySample: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            Text(
                text = "Resize to Exact Pixels or Presets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Choose any photo from your gallery to set custom pixel dimensions or snap to 1:1, 4:5, 9:16, 16:9, and HD presets completely offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onPickImage,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("resizer_pick_image_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.resizer_pick_image),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (requiresAd) {
                    Spacer(modifier = Modifier.width(8.dp))
                    RewardedWatchAdPill(
                        visible = true,
                        isLoading = isLoadingAd,
                        onPrimaryContainer = true,
                    )
                }
            }

            OutlinedButton(
                onClick = onTrySample,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("resizer_sample_button"),
            ) {
                Text(
                    text = stringResource(R.string.resizer_try_sample),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun ResizerPreviewStageCard(
    uiState: ImageResizerUiState,
    showOriginalPreview: Boolean,
    onTogglePreview: (Boolean) -> Unit,
) {
    val activeBitmap = if (showOriginalPreview || uiState.resizedBitmap == null) {
        uiState.sourceBitmap
    } else {
        uiState.resizedBitmap
    }
    val hasResult = uiState.resizedBitmap != null
    val primaryColor = MaterialTheme.colorScheme.primary
    var showFullPreview by remember { mutableStateOf(false) }

    val primaryFullBmp = uiState.resizedBitmap ?: uiState.sourceBitmap
    if (showFullPreview && primaryFullBmp != null) {
        com.example.ui.components.FullScreenImagePreviewModal(
            title = "Image Resizer · Full Preview",
            primaryBitmap = primaryFullBmp,
            originalBitmap = if (uiState.resizedBitmap != null) uiState.sourceBitmap else null,
            primaryLabel = if (uiState.resizedBitmap != null) "Resized Output" else "Original Photo",
            originalLabel = "Original Photo",
            subtitleMeta = "${primaryFullBmp.width} × ${primaryFullBmp.height} px",
            onDismiss = { showFullPreview = false },
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                if (activeBitmap != null) {
                    Image(
                        bitmap = activeBitmap.asImageBitmap(),
                        contentDescription = if (hasResult && !showOriginalPreview) {
                            "Resized image preview"
                        } else {
                            "Original image preview"
                        },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { showFullPreview = true },
                    )
                }

                // Live target aspect-ratio framing overlay before resize is executed
                if (!hasResult && uiState.hasValidTargetDimensions && uiState.isAspectRatioChanged) {
                    val targetRatio = uiState.targetAspectRatio
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasRatio = size.width / size.height
                        val (frameW, frameH) = if (targetRatio > canvasRatio) {
                            size.width * 0.88f to (size.width * 0.88f) / targetRatio
                        } else {
                            (size.height * 0.88f) * targetRatio to size.height * 0.88f
                        }
                        val left = (size.width - frameW) / 2f
                        val top = (size.height - frameH) / 2f

                        drawRect(
                            color = primaryColor,
                            topLeft = Offset(left, top),
                            size = Size(frameW, frameH),
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                            ),
                        )
                    }
                }

                // Top-left status pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                ) {
                    Text(
                        text = when {
                            hasResult && !showOriginalPreview ->
                                "Resized · ${uiState.outputWidth}×${uiState.outputHeight}"
                            uiState.hasValidTargetDimensions ->
                                "Target · ${uiState.targetWidth}×${uiState.targetHeight} (${uiState.fitMode.label})"
                            else -> "Original · ${uiState.originalWidth}×${uiState.originalHeight}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                // Top-right Full Preview pill
                if (primaryFullBmp != null) {
                    com.example.ui.components.FullPreviewActionPill(
                        onClick = { showFullPreview = true },
                        label = "Full Preview",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        testTag = "resizer_full_preview_btn",
                    )
                }

                // Original / Resized quick switch once resized
                if (hasResult) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.7f),
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf(false to "Resized", true to "Original").forEach { (isOrig, label) ->
                                val selected = showOriginalPreview == isOrig
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onTogglePreview(isOrig) }
                                        .testTag(
                                            if (isOrig) {
                                                "resizer_preview_original"
                                            } else {
                                                "resizer_preview_resized"
                                            },
                                        ),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) primaryColor else Color.Transparent,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.Black else Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionsTelemetryStrip(uiState: ImageResizerUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ORIGINAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${uiState.originalWidth} × ${uiState.originalHeight} px",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = FileExportHelper.formatFileSize(uiState.originalBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = if (uiState.resizedBytes != null) "OUTPUT (${uiState.outputFormat.label})" else "TARGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (uiState.hasValidTargetDimensions) {
                        "${uiState.targetWidth} × ${uiState.targetHeight} px"
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = uiState.resizedBytes?.let { FileExportHelper.formatFileSize(it) }
                        ?: uiState.selectedPreset.ratioLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
