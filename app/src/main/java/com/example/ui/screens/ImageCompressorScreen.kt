package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.ui.components.AdvancedOptionsPanel
import com.example.ui.components.DiscardDraftDialog
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.NextActionChainSection
import com.example.ui.components.NextChainAction
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.viewmodel.CompressionMode
import com.example.viewmodel.CompressorOutputFormat
import com.example.viewmodel.ImageCompressorViewModel
import kotlin.math.roundToInt

/**
 * Interactive on-device Image Compressor screen.
 * Allows picking any photo via zero-permission Android Photo Picker, choosing either a
 * Quality Percentage or Target File Size (KB), running compression on a background Coroutine,
 * inspecting Before/After size savings, and saving/sharing locally.
 */
@Composable
fun ImageCompressorScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onChainToTool: (String) -> Unit = {},
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    compressorViewModel: ImageCompressorViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by compressorViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    var showOriginalPreview by remember { mutableStateOf(false) }
    var showEasyShareSheet by remember { mutableStateOf(false) }

    fun triggerHaptic() {
        haptics.performLightTick()
    }

    DisposableEffect(Unit) {
        onDispose {
            compressorViewModel.cleanupTempFiles(context)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            showOriginalPreview = false
            compressorViewModel.loadImage(context, uri)
            triggerHaptic()
        }
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    val hasUnsavedOutput = uiState.compressedFile != null && uiState.saveSuccessMessage == null
    val requestBack = {
        when {
            uiState.isCompressing -> compressorViewModel.cancelCompression()
            hasUnsavedOutput -> showDiscardDialog = true
            else -> onBack()
        }
    }

    BackHandler {
        requestBack()
    }

    if (showDiscardDialog) {
        DiscardDraftDialog(
            title = "Discard compressed image?",
            message = "Your compressed image has not been saved yet. Leave without saving?",
            confirmLabel = "Discard",
            dismissLabel = "Keep Editing",
            onConfirmDiscard = {
                showDiscardDialog = false
                onBack()
            },
            onKeepEditing = { showDiscardDialog = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("image_compressor_screen"),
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
                // Unified Glassmorphic Top Bar
                GlassmorphicTopBar(
                    title = stringResource(R.string.compressor_title),
                    subtitle = stringResource(R.string.compressor_subtitle),
                    useSecondaryAccent = true,
                    onBack = requestBack,
                    backButtonTestTag = "compressor_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    favoriteContentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    favoriteButtonTestTag = "compressor_favorite_btn",
                    actions = {
                        if (uiState.sourceBitmap != null) {
                            TextButton(
                                onClick = {
                                    rewardedGate.runGatedSelection {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("compressor_change_image_btn"),
                            ) {
                                Text(stringResource(R.string.cropper_change_image))
                            }
                        }
                    },
                )

                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                if (!uiState.errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "Compression Notice",
                        message = uiState.errorMessage!!,
                        onRetry = {
                            if (uiState.sourceBitmap != null) {
                                compressorViewModel.compressImage(context, onCompleteHaptic = ::triggerHaptic)
                            } else {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                        },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                if (uiState.isLoadingImage) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Loading image locally…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (uiState.sourceBitmap == null) {
                    // Empty Upload State
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraLarge)
                            .clickable {
                                rewardedGate.runGatedSelection {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }
                            }
                            .testTag("compressor_upload_card"),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compress,
                                    contentDescription = stringResource(R.string.compressor_title),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            Text(
                                text = "Choose a Photo to Compress",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Shrink photos by quality percentage or exact KB target using fast background coroutines.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    rewardedGate.runGatedSelection {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("compressor_pick_image_btn"),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.compressor_pick_image))
                                if (rewardedGate.requiresAd) {
                                    Spacer(Modifier.width(8.dp))
                                    RewardedWatchAdPill(
                                        visible = true,
                                        isLoading = rewardedGate.isLoadingAd,
                                        onPrimaryContainer = true,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    showOriginalPreview = false
                                    compressorViewModel.loadSampleImage(context)
                                    triggerHaptic()
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("compressor_sample_btn"),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.compressor_try_sample))
                            }
                        }
                    }
                } else {
                    val srcBmp = uiState.sourceBitmap!!
                    val compressedBmp = uiState.compressedBitmap

                    // Image Preview Stage with Original / Compressed Comparison
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(256.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val activePreview = if (showOriginalPreview || compressedBmp == null) srcBmp else compressedBmp
                            AnimatedContent(
                                targetState = activePreview,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                                label = "compressor_preview_transition",
                            ) { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = if (showOriginalPreview) "Original image" else "Compressed preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                )
                            }

                            if (compressedBmp != null) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FilterChip(
                                        selected = !showOriginalPreview,
                                        onClick = { showOriginalPreview = false },
                                        label = { Text("Compressed") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                    FilterChip(
                                        selected = showOriginalPreview,
                                        onClick = { showOriginalPreview = true },
                                        label = { Text("Original") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    // Before / After File Size Telemetry Bar
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compressor_size_metrics"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "ORIGINAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = FileExportHelper.formatFileSize(uiState.originalBytes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${uiState.originalWidth}×${uiState.originalHeight}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            val savings = uiState.savingsPercent
                            if (savings != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = if (savings >= 0) "-$savings% saved" else "+${-savings}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "COMPRESSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = uiState.compressedBytes?.let { FileExportHelper.formatFileSize(it) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.compressedBytes != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                Text(
                                    text = if (uiState.outputWidth > 0) {
                                        "${uiState.outputWidth}×${uiState.outputHeight} · Q${uiState.achievedQuality ?: uiState.qualityPercent}%"
                                    } else {
                                        uiState.outputFormat.label
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Compression Mode + Controls Card
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = uiState.mode == CompressionMode.QUALITY_PERCENT,
                                    onClick = { compressorViewModel.selectMode(CompressionMode.QUALITY_PERCENT) },
                                    label = { Text(stringResource(R.string.compressor_mode_quality)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("compressor_mode_quality_chip"),
                                )
                                FilterChip(
                                    selected = uiState.mode == CompressionMode.TARGET_SIZE_KB,
                                    onClick = { compressorViewModel.selectMode(CompressionMode.TARGET_SIZE_KB) },
                                    label = { Text(stringResource(R.string.compressor_mode_target_size)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("compressor_mode_target_chip"),
                                )
                            }

                            when (uiState.mode) {
                                CompressionMode.QUALITY_PERCENT -> {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(85 to "High 85%", 70 to "Balanced 70%", 45 to "Compact 45%", 25 to "Tiny 25%")) { (q, lbl) ->
                                            FilterChip(
                                                selected = uiState.qualityPercent == q,
                                                onClick = { compressorViewModel.updateQualityPercent(q) },
                                                label = { Text(lbl) },
                                            )
                                        }
                                    }
                                }

                                CompressionMode.TARGET_SIZE_KB -> {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(100 to "100 KB", 250 to "250 KB", 500 to "500 KB", 1024 to "1 MB")) { (kb, lbl) ->
                                            FilterChip(
                                                selected = uiState.targetSizeKb == kb,
                                                onClick = { compressorViewModel.updateTargetSizeKb(kb) },
                                                label = { Text(lbl) },
                                            )
                                        }
                                    }
                                }
                            }

                            val advancedSummary = if (uiState.mode == CompressionMode.QUALITY_PERCENT) {
                                "Quality ${uiState.qualityPercent}% · ${uiState.outputFormat.label}"
                            } else {
                                val sizeLabel = if (uiState.targetSizeKb >= 1024) {
                                    String.format("%.1f MB", uiState.targetSizeKb / 1024f)
                                } else {
                                    "${uiState.targetSizeKb} KB"
                                }
                                "Target $sizeLabel · ${uiState.outputFormat.label}"
                            }
                            AdvancedOptionsPanel(
                                title = "Advanced Compression",
                                summary = advancedSummary,
                                testTag = "compressor_advanced_panel",
                            ) {
                                when (uiState.mode) {
                                    CompressionMode.QUALITY_PERCENT -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Quality Level",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${uiState.qualityPercent}%",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Slider(
                                            value = uiState.qualityPercent.toFloat(),
                                            onValueChange = { compressorViewModel.updateQualityPercent(it.roundToInt()) },
                                            valueRange = 10f..100f,
                                            enabled = !uiState.isCompressing,
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                            ),
                                            modifier = Modifier.testTag("compressor_quality_slider"),
                                        )
                                    }

                                    CompressionMode.TARGET_SIZE_KB -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Target File Size",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            val label = if (uiState.targetSizeKb >= 1024) {
                                                String.format("%.1f MB", uiState.targetSizeKb / 1024f)
                                            } else {
                                                "${uiState.targetSizeKb} KB"
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Slider(
                                            value = uiState.targetSizeKb.toFloat(),
                                            onValueChange = { compressorViewModel.updateTargetSizeKb(it.roundToInt()) },
                                            valueRange = 50f..2048f,
                                            enabled = !uiState.isCompressing,
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                            ),
                                            modifier = Modifier.testTag("compressor_target_slider"),
                                        )
                                    }
                                }

                                // Format Selector
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Output Format",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CompressorOutputFormat.entries.forEach { fmt ->
                                            FilterChip(
                                                selected = uiState.outputFormat == fmt,
                                                onClick = { compressorViewModel.selectOutputFormat(fmt) },
                                                label = { Text(fmt.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                                ),
                                                modifier = Modifier.testTag("compressor_format_${fmt.label}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Coroutine Progress Panel
                    if (uiState.isCompressing) {
                        val animProgress by animateFloatAsState(
                            targetValue = uiState.compressionProgress.coerceIn(0.05f, 1f),
                            animationSpec = tween(220),
                            label = "compressor_progress",
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compressor_progress_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = uiState.statusMessage.ifBlank { "Compressing in background…" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    TextButton(
                                        onClick = compressorViewModel::cancelCompression,
                                        modifier = Modifier.testTag("compressor_cancel_btn"),
                                    ) {
                                        Text(stringResource(R.string.compressor_cancel))
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { animProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }
                    }

                    if (!uiState.saveSuccessMessage.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compressor_save_success_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = uiState.saveSuccessMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    // Primary Compress Action
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            showOriginalPreview = false
                            compressorViewModel.compressImage(
                                context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                            )
                        },
                        enabled = !uiState.isCompressing && !uiState.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("compressor_run_btn"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (uiState.compressedFile != null) "Re-Compress Image"
                            else stringResource(R.string.compressor_run_cta),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }

                    // Save, Easy Share & Next-Action Chaining once a compressed file exists
                    val compressedOut = uiState.compressedFile
                    if (showEasyShareSheet && compressedOut != null && compressedOut.exists()) {
                        EasyShareModalSheet(
                            initialPayload = EasySharePayload(
                                file = compressedOut,
                                mimeType = uiState.outputFormat.mimeType,
                                displayName = compressedOut.name,
                                summary = "Compressed Image · ${FileExportHelper.formatFileSize(compressedOut.length())}",
                            ),
                            onDismiss = { showEasyShareSheet = false },
                        )
                    }
                    if (compressedOut != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    compressorViewModel.saveCompressedToGallery(
                                        context = context,
                                        onSuccessHaptic = haptics::performProcessingComplete,
                                    )
                                },
                                enabled = !uiState.isSaving && !uiState.isCompressing,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(50.dp)
                                    .testTag("compressor_save_btn"),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.compressor_save_cta),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            EasyShareActionButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    showEasyShareSheet = true
                                },
                                enabled = !uiState.isSaving && !uiState.isCompressing,
                                modifier = Modifier.weight(1f),
                                testTag = "compressor_easy_share_btn",
                            )
                        }

                        NextActionChainSection(
                            actions = listOf(
                                NextChainAction("jpg_to_pdf", "Image to PDF", "Convert to PDF", Icons.Rounded.PictureAsPdf),
                                NextChainAction("exam_photo_resizer", "Exam Resizer", "Exact KB & px", Icons.Rounded.PhotoSizeSelectLarge),
                                NextChainAction("pg_remover", "PG Remover", "Cutout studio", Icons.Rounded.AutoFixHigh),
                                NextChainAction("in_image_text_editor", "Edit Text", "Replace words", Icons.Rounded.TextFields),
                            ),
                            onSelectTool = onChainToTool,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Convenience composable entry point matching the 'ImageCompressor' name.
 */
@Composable
fun ImageCompressor(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onChainToTool: (String) -> Unit = {},
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    ImageCompressorScreen(
        hapticEnabled = hapticEnabled,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onChainToTool = onChainToTool,
        onBack = onBack,
        onReportIssue = onReportIssue,
        modifier = modifier,
    )
}
