package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Supported studio aspect ratios for the interactive Image Cropper.
 */
enum class CropAspectRatioPreset(
    val id: String,
    val label: String,
    val ratio: Float?, // width / height; null = freeform, -1f = image original ratio
) {
    FREE("FREE", "Free", null),
    ORIGINAL("ORIGINAL", "Original", -1f),
    SQUARE("1_1", "1:1", 1f),
    PORTRAIT_4_5("4_5", "4:5", 4f / 5f),
    STANDARD_4_3("4_3", "4:3", 4f / 3f),
    PORTRAIT_3_4("3_4", "3:4", 3f / 4f),
    WIDESCREEN_16_9("16_9", "16:9", 16f / 9f),
    STORY_9_16("9_16", "9:16", 9f / 16f),
}

/**
 * Normalized crop rectangle clamped inside [0f..1f] relative to the loaded image dimensions.
 */
@Immutable
data class NormalizedCropRect(
    val left: Float = 0.08f,
    val top: Float = 0.08f,
    val right: Float = 0.92f,
    val bottom: Float = 0.92f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
}

private enum class CropDragHandle {
    NONE,
    MOVE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
}

/**
 * Interactive on-device Image Cropper component for the Image tab.
 * Lets users load a photo via zero-permission Android Photo Picker, interactively drag/resize
 * a rectangular crop box with live aspect ratio presets & live preview, rotate 90°, and save/share locally.
 */
@Composable
fun ImageCropperTool(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val scope = rememberCoroutineScope()
    val rewardedGate = rememberRewardedInputGate()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf(CropAspectRatioPreset.FREE) }
    var cropRect by remember { mutableStateOf(NormalizedCropRect()) }
    var livePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var outputFormat by remember { mutableStateOf("PNG") }
    var isSaving by remember { mutableStateOf(false) }
    var saveSuccessMsg by remember { mutableStateOf<String?>(null) }
    var lastSavedFile by remember { mutableStateOf<File?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerHaptic() {
        haptics.performLightTick()
    }

    // Active bitmap reflecting any 90° rotations applied by the user
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(sourceBitmap, rotationDegrees) {
        val src = sourceBitmap
        if (src == null) {
            workingBitmap = null
            return@LaunchedEffect
        }
        workingBitmap = withContext(Dispatchers.Default) {
            if (rotationDegrees % 360 == 0) {
                src
            } else {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            }
        }
    }

    // Recompute live cropped preview bitmap whenever the image or crop rectangle changes
    LaunchedEffect(workingBitmap, cropRect) {
        val bmp = workingBitmap
        if (bmp == null) {
            livePreviewBitmap = null
            return@LaunchedEffect
        }
        livePreviewBitmap = withContext(Dispatchers.Default) {
            extractCroppedBitmap(bmp, cropRect, maxPreviewEdge = 480)
        }
    }

    fun applyAspectPreset(preset: CropAspectRatioPreset) {
        selectedPreset = preset
        saveSuccessMsg = null
        val bmp = workingBitmap ?: return
        val targetRatio = resolveTargetAspectRatio(preset, bmp.width, bmp.height)
        cropRect = if (targetRatio == null) {
            cropRect
        } else {
            fitCenteredAspectRect(
                imageWidth = bmp.width.toFloat(),
                imageHeight = bmp.height.toFloat(),
                targetRatio = targetRatio,
                margin = 0.06f,
            )
        }
        triggerHaptic()
    }

    fun loadImageFromUri(uri: Uri) {
        errorMessage = null
        saveSuccessMsg = null
        lastSavedFile = null
        scope.launch {
            runCatching {
                ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = 1600)
            }.onSuccess { decoded ->
                sourceBitmap = decoded
                rotationDegrees = 0
                selectedPreset = CropAspectRatioPreset.FREE
                cropRect = NormalizedCropRect(0.08f, 0.08f, 0.92f, 0.92f)
                triggerHaptic()
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Unable to decode selected image."
            }
        }
    }

    fun loadBundledSample() {
        errorMessage = null
        saveSuccessMsg = null
        lastSavedFile = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.img_pg_onboarding_cutout_1795492265192,
                    )
                }
            }.onSuccess { bmp ->
                if (bmp != null) {
                    sourceBitmap = bmp
                    rotationDegrees = 0
                    selectedPreset = CropAspectRatioPreset.SQUARE
                    cropRect = fitCenteredAspectRect(bmp.width.toFloat(), bmp.height.toFloat(), 1f, 0.08f)
                    triggerHaptic()
                }
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Unable to load sample image."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            loadImageFromUri(uri)
        }
    }

    BackHandler(onBack = onBack)

    var showCropFullPreview by remember { mutableStateOf(false) }
    val previewModalBmp = livePreviewBitmap
    if (showCropFullPreview && previewModalBmp != null) {
        FullScreenImagePreviewModal(
            title = stringResource(R.string.cropper_live_preview),
            primaryBitmap = previewModalBmp,
            originalBitmap = sourceBitmap,
            primaryLabel = "Cropped Result",
            originalLabel = "Original Photo",
            subtitleMeta = "${previewModalBmp.width} × ${previewModalBmp.height} px · ${selectedPreset.label}",
            onDismiss = { showCropFullPreview = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("image_cropper_screen"),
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
                    title = stringResource(R.string.cropper_title),
                    subtitle = stringResource(R.string.cropper_subtitle),
                    useSecondaryAccent = true,
                    onBack = onBack,
                    backButtonTestTag = "cropper_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    favoriteContentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    favoriteButtonTestTag = "cropper_favorite_btn",
                    actions = {
                        if (workingBitmap != null) {
                            TextButton(
                                onClick = {
                                    rewardedGate.runGatedSelection {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = photoPickerLauncher,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            context = context,
                                            fallbackErrorMessage = "No image picker available on this device.",
                                            onError = { errorMessage = it },
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("cropper_change_image_btn"),
                            ) {
                                Text(stringResource(R.string.cropper_change_image))
                            }
                        }
                    },
                )

                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "Image Cropper Error",
                        message = errorMessage!!,
                        onRetry = {
                            errorMessage = null
                            com.example.core.SafePickerLaunchers.launch(
                                launcher = photoPickerLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                context = context,
                                fallbackErrorMessage = "No image picker available on this device.",
                                onError = { errorMessage = it },
                            )
                        },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                val activeBmp = workingBitmap
                if (activeBmp == null) {
                    // Empty Upload State
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraLarge)
                            .clickable {
                                rewardedGate.runGatedSelection {
                                    com.example.core.SafePickerLaunchers.launch(
                                        launcher = photoPickerLauncher,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        fallbackErrorMessage = "No image picker available on this device.",
                                        onError = { errorMessage = it },
                                    )
                                }
                            }
                            .testTag("cropper_upload_card"),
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
                                    imageVector = Icons.Rounded.Crop,
                                    contentDescription = stringResource(R.string.cropper_title),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            Text(
                                text = "Load a Photo to Crop",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Adjust a rectangular crop frame freely or lock to studio aspect ratios (1:1, 4:5, 4:3, 16:9, 9:16).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    rewardedGate.runGatedSelection {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = photoPickerLauncher,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            context = context,
                                            fallbackErrorMessage = "No image picker available on this device.",
                                            onError = { errorMessage = it },
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cropper_pick_image_btn"),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.cropper_pick_image))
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
                                onClick = { loadBundledSample() },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cropper_sample_btn"),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.cropper_try_sample))
                            }
                        }
                    }
                } else {
                    val outW = (activeBmp.width * cropRect.width).roundToInt().coerceAtLeast(1)
                    val outH = (activeBmp.height * cropRect.height).roundToInt().coerceAtLeast(1)
                    val lockedRatio = resolveTargetAspectRatio(selectedPreset, activeBmp.width, activeBmp.height)

                    // Interactive Rectangular Crop Canvas
                    InteractiveCropCanvas(
                        bitmap = activeBmp,
                        cropRect = cropRect,
                        lockedAspectRatio = lockedRatio,
                        onCropRectChange = {
                            cropRect = it
                            saveSuccessMsg = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .testTag("cropper_canvas"),
                    )

                    // Quick Studio Controls Row (Dimensions pill + Rotate 90° + Reset)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "$outW × $outH px · ${selectedPreset.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    rotationDegrees = (rotationDegrees + 90) % 360
                                    cropRect = NormalizedCropRect(0.08f, 0.08f, 0.92f, 0.92f)
                                    selectedPreset = CropAspectRatioPreset.FREE
                                    saveSuccessMsg = null
                                    triggerHaptic()
                                },
                                modifier = Modifier.testTag("cropper_rotate_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RotateRight,
                                    contentDescription = stringResource(R.string.cropper_rotate_desc),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = {
                                    selectedPreset = CropAspectRatioPreset.FREE
                                    cropRect = NormalizedCropRect(0.08f, 0.08f, 0.92f, 0.92f)
                                    saveSuccessMsg = null
                                    triggerHaptic()
                                },
                                modifier = Modifier.testTag("cropper_reset_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cropper_reset_desc),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Aspect Ratio Presets Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.cropper_aspect_ratios),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("cropper_aspect_ratio_row"),
                        ) {
                            items(CropAspectRatioPreset.entries, key = { it.id }) { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = { applyAspectPreset(preset) },
                                    label = { Text(preset.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("cropper_ratio_${preset.id}"),
                                )
                            }
                        }
                    }

                    // Live Aspect-Ratio Cropped Preview Card
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cropper_live_preview"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                                    .clickable(enabled = livePreviewBitmap != null) {
                                        showCropFullPreview = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                val previewBmp = livePreviewBitmap
                                if (previewBmp != null) {
                                    Image(
                                        bitmap = previewBmp.asImageBitmap(),
                                        contentDescription = stringResource(R.string.cropper_live_preview),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.cropper_live_preview),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (livePreviewBitmap != null) {
                                        FullPreviewActionPill(
                                            onClick = { showCropFullPreview = true },
                                            testTag = "cropper_full_preview_btn",
                                        )
                                    }
                                }
                                Text(
                                    text = "Output: $outW × $outH px · ${selectedPreset.label} frame",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("PNG", "JPG").forEach { fmt ->
                                        FilterChip(
                                            selected = outputFormat == fmt,
                                            onClick = { outputFormat = fmt },
                                            label = { Text(fmt) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isSaving) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (!saveSuccessMsg.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cropper_save_success_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = saveSuccessMsg!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    // Save & Share Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                haptics.performButtonPress()
                                isSaving = true
                                errorMessage = null
                                saveSuccessMsg = null
                                scope.launch {
                                    runCatching {
                                        exportCroppedImageToDevice(
                                            context = context,
                                            bitmap = activeBmp,
                                            cropRect = cropRect,
                                            asPng = outputFormat == "PNG",
                                        )
                                    }.onSuccess { (file, msg) ->
                                        lastSavedFile = file
                                        saveSuccessMsg = msg
                                        haptics.performProcessingComplete()
                                    }.onFailure { err ->
                                        haptics.performError()
                                        errorMessage = err.localizedMessage ?: "Failed to save cropped image."
                                    }
                                    isSaving = false
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("cropper_save_btn"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.cropper_apply_save))
                        }

                        OutlinedButton(
                            onClick = {
                                haptics.performButtonPress()
                                scope.launch {
                                    val existing = lastSavedFile
                                    val mime = if (outputFormat == "PNG") "image/png" else "image/jpeg"
                                    if (existing != null && existing.exists()) {
                                        FileExportHelper.shareFile(context, existing, mime, "Share Cropped Image")
                                    } else {
                                        runCatching {
                                            writeCroppedTempFile(context, activeBmp, cropRect, outputFormat == "PNG")
                                        }.onSuccess { tempFile ->
                                            lastSavedFile = tempFile
                                            FileExportHelper.shareFile(context, tempFile, mime, "Share Cropped Image")
                                        }.onFailure { err ->
                                            haptics.performError()
                                            errorMessage = err.localizedMessage ?: "Unable to share cropped image."
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(0.85f)
                                .height(52.dp)
                                .testTag("cropper_share_btn"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.cropper_share))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InteractiveCropCanvas(
    bitmap: Bitmap,
    cropRect: NormalizedCropRect,
    lockedAspectRatio: Float?,
    onCropRectChange: (NormalizedCropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val teal = MaterialTheme.colorScheme.primary
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var activeHandle by remember { mutableStateOf(CropDragHandle.NONE) }
    var liveRect by remember(cropRect) { mutableStateOf(cropRect) }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraLarge)
            .onSizeChanged { canvasSize = it }
            .pointerInput(bitmap.width, bitmap.height, lockedAspectRatio) {
                fun imageBounds(): Rect {
                    val cw = canvasSize.width.coerceAtLeast(1).toFloat()
                    val ch = canvasSize.height.coerceAtLeast(1).toFloat()
                    val bw = bitmap.width.coerceAtLeast(1).toFloat()
                    val bh = bitmap.height.coerceAtLeast(1).toFloat()
                    val scale = min(cw / bw, ch / bh)
                    val imgW = bw * scale
                    val imgH = bh * scale
                    val left = (cw - imgW) / 2f
                    val top = (ch - imgH) / 2f
                    return Rect(left, top, left + imgW, top + imgH)
                }

                val handleRadiusPx = 32.dp.toPx()

                detectDragGestures(
                    onDragStart = { startOffset ->
                        val bounds = imageBounds()
                        val cropPx = Rect(
                            left = bounds.left + liveRect.left * bounds.width,
                            top = bounds.top + liveRect.top * bounds.height,
                            right = bounds.left + liveRect.right * bounds.width,
                            bottom = bounds.top + liveRect.bottom * bounds.height,
                        )
                        activeHandle = detectCropHandle(startOffset, cropPx, handleRadiusPx)
                    },
                    onDrag = { change, dragAmount ->
                        if (activeHandle == CropDragHandle.NONE) return@detectDragGestures
                        change.consume()
                        val bounds = imageBounds()
                        if (bounds.width <= 1f || bounds.height <= 1f) return@detectDragGestures

                        val dxNorm = dragAmount.x / bounds.width
                        val dyNorm = dragAmount.y / bounds.height
                        val updated = updateCropRectForDrag(
                            current = liveRect,
                            handle = activeHandle,
                            dxNorm = dxNorm,
                            dyNorm = dyNorm,
                            imageWidth = bitmap.width.toFloat(),
                            imageHeight = bitmap.height.toFloat(),
                            lockedRatio = lockedAspectRatio,
                        )
                        liveRect = updated
                        onCropRectChange(updated)
                    },
                    onDragEnd = { activeHandle = CropDragHandle.NONE },
                    onDragCancel = { activeHandle = CropDragHandle.NONE },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Image to crop",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Rectangular Crop Overlay: dark outside scrim, Vibrant Teal frame, corner brackets & rule of thirds
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bw = bitmap.width.coerceAtLeast(1).toFloat()
            val bh = bitmap.height.coerceAtLeast(1).toFloat()
            val scale = min(size.width / bw, size.height / bh)
            val imgW = bw * scale
            val imgH = bh * scale
            val imgLeft = (size.width - imgW) / 2f
            val imgTop = (size.height - imgH) / 2f

            val cLeft = imgLeft + liveRect.left * imgW
            val cTop = imgTop + liveRect.top * imgH
            val cRight = imgLeft + liveRect.right * imgW
            val cBottom = imgTop + liveRect.bottom * imgH
            val cW = (cRight - cLeft).coerceAtLeast(1f)
            val cH = (cBottom - cTop).coerceAtLeast(1f)

            val scrim = Color(0xAA0B0F17)
            // Top scrim
            drawRect(scrim, topLeft = Offset.Zero, size = Size(size.width, cTop.coerceAtLeast(0f)))
            // Bottom scrim
            drawRect(scrim, topLeft = Offset(0f, cBottom), size = Size(size.width, (size.height - cBottom).coerceAtLeast(0f)))
            // Left scrim
            drawRect(scrim, topLeft = Offset(0f, cTop), size = Size(cLeft.coerceAtLeast(0f), cH))
            // Right scrim
            drawRect(scrim, topLeft = Offset(cRight, cTop), size = Size((size.width - cRight).coerceAtLeast(0f), cH))

            // Rule of thirds subtle interior grid
            val gridColor = Color.White.copy(alpha = 0.28f)
            for (i in 1..2) {
                val gx = cLeft + cW * (i / 3f)
                val gy = cTop + cH * (i / 3f)
                drawLine(gridColor, Offset(gx, cTop), Offset(gx, cBottom), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(cLeft, gy), Offset(cRight, gy), strokeWidth = 1.dp.toPx())
            }

            // Outer Vibrant Teal crop frame
            drawRect(
                color = teal,
                topLeft = Offset(cLeft, cTop),
                size = Size(cW, cH),
                style = Stroke(width = 2.dp.toPx()),
            )

            // Studio L-shaped corner handles
            val arm = min(22.dp.toPx(), min(cW, cH) * 0.35f)
            val strokeW = 4.dp.toPx()
            // Top-Left
            drawLine(teal, Offset(cLeft, cTop), Offset(cLeft + arm, cTop), strokeW)
            drawLine(teal, Offset(cLeft, cTop), Offset(cLeft, cTop + arm), strokeW)
            // Top-Right
            drawLine(teal, Offset(cRight, cTop), Offset(cRight - arm, cTop), strokeW)
            drawLine(teal, Offset(cRight, cTop), Offset(cRight, cTop + arm), strokeW)
            // Bottom-Left
            drawLine(teal, Offset(cLeft, cBottom), Offset(cLeft + arm, cBottom), strokeW)
            drawLine(teal, Offset(cLeft, cBottom), Offset(cLeft, cBottom - arm), strokeW)
            // Bottom-Right
            drawLine(teal, Offset(cRight, cBottom), Offset(cRight - arm, cBottom), strokeW)
            drawLine(teal, Offset(cRight, cBottom), Offset(cRight, cBottom - arm), strokeW)
        }
    }
}

private fun resolveTargetAspectRatio(
    preset: CropAspectRatioPreset,
    imageWidth: Int,
    imageHeight: Int,
): Float? = when (preset.ratio) {
    null -> null
    -1f -> imageWidth.coerceAtLeast(1).toFloat() / imageHeight.coerceAtLeast(1).toFloat()
    else -> preset.ratio
}

private fun fitCenteredAspectRect(
    imageWidth: Float,
    imageHeight: Float,
    targetRatio: Float,
    margin: Float = 0.06f,
): NormalizedCropRect {
    val maxW = imageWidth * (1f - 2f * margin)
    val maxH = imageHeight * (1f - 2f * margin)
    val boxW: Float
    val boxH: Float
    if (maxW / maxH > targetRatio) {
        boxH = maxH
        boxW = boxH * targetRatio
    } else {
        boxW = maxW
        boxH = boxW / targetRatio
    }
    val normW = (boxW / imageWidth).coerceIn(0.12f, 1f)
    val normH = (boxH / imageHeight).coerceIn(0.12f, 1f)
    val left = ((1f - normW) / 2f).coerceIn(0f, 1f - normW)
    val top = ((1f - normH) / 2f).coerceIn(0f, 1f - normH)
    return NormalizedCropRect(left = left, top = top, right = left + normW, bottom = top + normH)
}

private fun detectCropHandle(pos: Offset, cropPx: Rect, radius: Float): CropDragHandle {
    fun near(x: Float, y: Float) = hypot((pos.x - x).toDouble(), (pos.y - y).toDouble()) <= radius
    return when {
        near(cropPx.left, cropPx.top) -> CropDragHandle.TOP_LEFT
        near(cropPx.right, cropPx.top) -> CropDragHandle.TOP_RIGHT
        near(cropPx.left, cropPx.bottom) -> CropDragHandle.BOTTOM_LEFT
        near(cropPx.right, cropPx.bottom) -> CropDragHandle.BOTTOM_RIGHT
        abs(pos.x - cropPx.left) <= radius * 0.7f && pos.y in cropPx.top..cropPx.bottom -> CropDragHandle.LEFT
        abs(pos.x - cropPx.right) <= radius * 0.7f && pos.y in cropPx.top..cropPx.bottom -> CropDragHandle.RIGHT
        abs(pos.y - cropPx.top) <= radius * 0.7f && pos.x in cropPx.left..cropPx.right -> CropDragHandle.TOP
        abs(pos.y - cropPx.bottom) <= radius * 0.7f && pos.x in cropPx.left..cropPx.right -> CropDragHandle.BOTTOM
        pos.x in cropPx.left..cropPx.right && pos.y in cropPx.top..cropPx.bottom -> CropDragHandle.MOVE
        else -> CropDragHandle.NONE
    }
}

private fun updateCropRectForDrag(
    current: NormalizedCropRect,
    handle: CropDragHandle,
    dxNorm: Float,
    dyNorm: Float,
    imageWidth: Float,
    imageHeight: Float,
    lockedRatio: Float?,
): NormalizedCropRect {
    val minSpan = 0.14f
    if (handle == CropDragHandle.MOVE) {
        val w = current.width
        val h = current.height
        val newLeft = (current.left + dxNorm).coerceIn(0f, 1f - w)
        val newTop = (current.top + dyNorm).coerceIn(0f, 1f - h)
        return NormalizedCropRect(newLeft, newTop, newLeft + w, newTop + h)
    }

    var l = current.left
    var t = current.top
    var r = current.right
    var b = current.bottom

    when (handle) {
        CropDragHandle.LEFT -> l = (l + dxNorm).coerceIn(0f, r - minSpan)
        CropDragHandle.RIGHT -> r = (r + dxNorm).coerceIn(l + minSpan, 1f)
        CropDragHandle.TOP -> t = (t + dyNorm).coerceIn(0f, b - minSpan)
        CropDragHandle.BOTTOM -> b = (b + dyNorm).coerceIn(t + minSpan, 1f)
        CropDragHandle.TOP_LEFT -> {
            l = (l + dxNorm).coerceIn(0f, r - minSpan)
            t = (t + dyNorm).coerceIn(0f, b - minSpan)
        }
        CropDragHandle.TOP_RIGHT -> {
            r = (r + dxNorm).coerceIn(l + minSpan, 1f)
            t = (t + dyNorm).coerceIn(0f, b - minSpan)
        }
        CropDragHandle.BOTTOM_LEFT -> {
            l = (l + dxNorm).coerceIn(0f, r - minSpan)
            b = (b + dyNorm).coerceIn(t + minSpan, 1f)
        }
        CropDragHandle.BOTTOM_RIGHT -> {
            r = (r + dxNorm).coerceIn(l + minSpan, 1f)
            b = (b + dyNorm).coerceIn(t + minSpan, 1f)
        }
        else -> Unit
    }

    if (lockedRatio == null) {
        return NormalizedCropRect(l, t, r, b)
    }

    // Enforce locked aspect ratio cleanly within image bounds
    val imgRatio = imageWidth / max(1f, imageHeight)
    // In normalized coordinates: (normW * imageWidth) / (normH * imageHeight) = lockedRatio
    // => normW / normH = lockedRatio / imgRatio
    val normRatio = lockedRatio / imgRatio
    val anchorRight = handle == CropDragHandle.TOP_LEFT || handle == CropDragHandle.BOTTOM_LEFT || handle == CropDragHandle.LEFT
    val anchorBottom = handle == CropDragHandle.TOP_LEFT || handle == CropDragHandle.TOP_RIGHT || handle == CropDragHandle.TOP

    var newW = (r - l).coerceAtLeast(minSpan)
    var newH = (newW / normRatio).coerceAtLeast(minSpan)
    if (handle == CropDragHandle.TOP || handle == CropDragHandle.BOTTOM) {
        newH = (b - t).coerceAtLeast(minSpan)
        newW = (newH * normRatio).coerceAtLeast(minSpan)
    }

    val maxAvailW = if (anchorRight) current.right else (1f - current.left)
    val maxAvailH = if (anchorBottom) current.bottom else (1f - current.top)

    if (newW > maxAvailW) {
        newW = maxAvailW
        newH = newW / normRatio
    }
    if (newH > maxAvailH) {
        newH = maxAvailH
        newW = newH * normRatio
    }
    if (newW < minSpan || newH < minSpan) {
        return current
    }

    val finalLeft = if (anchorRight) (current.right - newW).coerceIn(0f, 1f - newW) else current.left
    val finalTop = if (anchorBottom) (current.bottom - newH).coerceIn(0f, 1f - newH) else current.top
    return NormalizedCropRect(
        left = finalLeft,
        top = finalTop,
        right = (finalLeft + newW).coerceAtMost(1f),
        bottom = (finalTop + newH).coerceAtMost(1f),
    )
}

private fun extractCroppedBitmap(
    source: Bitmap,
    cropRect: NormalizedCropRect,
    maxPreviewEdge: Int? = null,
): Bitmap {
    val x = (cropRect.left * source.width).roundToInt().coerceIn(0, source.width - 1)
    val y = (cropRect.top * source.height).roundToInt().coerceIn(0, source.height - 1)
    val w = (cropRect.width * source.width).roundToInt().coerceIn(1, source.width - x)
    val h = (cropRect.height * source.height).roundToInt().coerceIn(1, source.height - y)
    val cropped = Bitmap.createBitmap(source, x, y, w, h)
    if (maxPreviewEdge != null && max(w, h) > maxPreviewEdge) {
        val scale = maxPreviewEdge.toFloat() / max(w, h).toFloat()
        val sw = max(1, (w * scale).roundToInt())
        val sh = max(1, (h * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(cropped, sw, sh, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }
    return cropped
}

private suspend fun writeCroppedTempFile(
    context: Context,
    bitmap: Bitmap,
    cropRect: NormalizedCropRect,
    asPng: Boolean,
): File = withContext(Dispatchers.IO) {
    val cropped = extractCroppedBitmap(bitmap, cropRect, maxPreviewEdge = null)
    val ext = if (asPng) "png" else "jpg"
    val outFile = FileExportHelper.createTempFile(context, "image_cropper", ext)
    FileOutputStream(outFile).use { stream ->
        val fmt = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        cropped.compress(fmt, 95, stream)
    }
    if (cropped !== bitmap) cropped.recycle()
    outFile
}

private suspend fun exportCroppedImageToDevice(
    context: Context,
    bitmap: Bitmap,
    cropRect: NormalizedCropRect,
    asPng: Boolean,
): Pair<File, String> {
    val file = writeCroppedTempFile(context, bitmap, cropRect, asPng)
    val mime = if (asPng) "image/png" else "image/jpeg"
    val message = FileExportHelper.saveFileToDevice(context, file, mime).getOrThrow()
    return file to message
}
