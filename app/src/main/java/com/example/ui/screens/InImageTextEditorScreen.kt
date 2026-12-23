package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.RuntimeSafetyGuard
import com.example.data.model.ProcessingPrivacy
import com.example.engine.DetectedTextRegion
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.InImageTextEngine
import com.example.engine.TextDetectionGranularity
import com.example.engine.TextEditFontFamily
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.NextActionChainSection
import com.example.ui.components.NextChainAction
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * In-Image Text Editor (Exact Word / Character Replacement).
 * Detects text boxes locally via ML Kit, inpaints background around replaced text,
 * matches font/size/style/color, and provides One-Tap Original Ink Color Picker,
 * Font Size fine controls, and Fine X/Y Arrow Nudge.
 */
@Composable
fun InImageTextEditorScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onChainToTool: (String) -> Unit = {},
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val rewardedGate = rememberRewardedInputGate()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var editedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var granularity by remember { mutableStateOf(TextDetectionGranularity.WORDS) }
    var regions by remember { mutableStateOf<List<DetectedTextRegion>>(emptyList()) }
    var selectedRegionId by remember { mutableStateOf<String?>(null) }
    var showOriginal by remember { mutableStateOf(false) }
    var nudgeStepPx by remember { mutableIntStateOf(1) }

    var isDetecting by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEasyShareSheet by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(context, maxAgeMs = 15L * 60_000L)
        }
    }

    fun loadAndDetect(uri: Uri) {
        scope.launch {
            isDetecting = true
            errorMessage = null
            statusBanner = null
            exportedFile = null
            try {
                val safeDim = RuntimeSafetyGuard.recommendedPreviewMaxDim(context, 1400)
                val decoded = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = safeDim)
                sourceBitmap = decoded
                editedBitmap = decoded
                val detected = InImageTextEngine.detectTextRegions(decoded, granularity)
                regions = detected
                selectedRegionId = detected.firstOrNull()?.id
                statusBanner = if (detected.isEmpty()) {
                    "No text detected in this image. Try a sharper photo or screenshot."
                } else {
                    "Detected ${detected.size} editable text ${if (granularity == TextDetectionGranularity.WORDS) "word(s)" else "line(s)"} on-device."
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Failed to load or analyze image. Please try another photo."
            } finally {
                isDetecting = false
            }
        }
    }

    fun redetectForGranularity(newGranularity: TextDetectionGranularity) {
        granularity = newGranularity
        val bmp = sourceBitmap ?: return
        scope.launch {
            isDetecting = true
            errorMessage = null
            try {
                val detected = InImageTextEngine.detectTextRegions(bmp, newGranularity)
                regions = detected
                selectedRegionId = detected.firstOrNull()?.id
                editedBitmap = bmp
                exportedFile = null
                statusBanner = "Detected ${detected.size} ${if (newGranularity == TextDetectionGranularity.WORDS) "word(s)" else "line(s)"}."
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Text detection failed."
            } finally {
                isDetecting = false
            }
        }
    }

    fun updateSelectedRegion(transform: (DetectedTextRegion) -> DetectedTextRegion) {
        val targetId = selectedRegionId ?: return
        regions = regions.map { r -> if (r.id == targetId) transform(r) else r }
        exportedFile = null
    }

    // Re-render live preview whenever regions change
    LaunchedEffect(sourceBitmap, regions) {
        val bmp = sourceBitmap ?: return@LaunchedEffect
        try {
            if (regions.any { it.isModified }) {
                editedBitmap = InImageTextEngine.renderEditedBitmap(bmp, regions)
            } else {
                editedBitmap = bmp
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            errorMessage = t.localizedMessage ?: "Could not render live preview."
        }
    }

    fun ensureExportedFile(onReady: (File) -> Unit) {
        val bmp = editedBitmap ?: sourceBitmap ?: return
        scope.launch {
            isExporting = true
            try {
                val file = withContext(Dispatchers.IO) {
                    val out = FileExportHelper.createTempFile(context, "fasynq_text_edit", "png")
                    FileOutputStream(out).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    out
                }
                exportedFile = file
                onReady(file)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Export failed. Please try again."
            } finally {
                isExporting = false
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            haptics.performLightTick()
            loadAndDetect(uri)
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            haptics.performLightTick()
            loadAndDetect(uri)
        }
    }

    if (showEasyShareSheet && exportedFile != null) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = exportedFile!!,
                mimeType = "image/png",
                displayName = exportedFile!!.name,
                summary = "Edited Image · ${FileExportHelper.formatFileSize(exportedFile!!.length())}",
            ),
            onDismiss = { showEasyShareSheet = false },
        )
    }

    val selectedRegion = regions.firstOrNull { it.id == selectedRegionId }
    val modifiedCount = regions.count { it.isModified }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("in_image_text_editor_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.ScreenVertical),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                // Unified GlassmorphicTopBar
                GlassmorphicTopBar(
                    title = "In-Image Text Editor",
                    subtitle = "Exact word replacement, inpaint & X/Y fine nudge",
                    useSecondaryAccent = true,
                    onBack = onBack,
                    backButtonTestTag = "in_image_text_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    favoriteContentDescription = if (isFavorite) "Remove saved" else "Save tool",
                )

                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "Text Editor Notice",
                        message = errorMessage!!,
                        onRetry = {
                            com.example.core.SafePickerLaunchers.launch(
                                launcher = photoPicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                context = context,
                                fallbackErrorMessage = "No image picker available on this device.",
                                onError = { errorMessage = it },
                                onFallback = { filePicker.launch(arrayOf("image/*")) },
                            )
                        },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                if (sourceBitmap == null) {
                    // Empty upload state
                    Surface(
                        shape = StudioGrid.ShapeXl,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(StudioGrid.ShapeXl)
                            .clickable {
                                rewardedGate.runGatedSelection {
                                    com.example.core.SafePickerLaunchers.launch(
                                        launcher = photoPicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        fallbackErrorMessage = "No image picker available on this device.",
                                        onError = { errorMessage = it },
                                        onFallback = { filePicker.launch(arrayOf("image/*")) },
                                    )
                                }
                            }
                            .testTag("in_image_text_pick_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioGlass.cardBrush(accentHighlight = true))
                                .padding(StudioGrid.Space24),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(StudioGrid.ShapeMd)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = "In-Image Text Editor",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            Text(
                                text = "Select Image to Edit Text",
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Automatically detects words & lines on-device, cleans the background, matches original ink color & font size, and lets you nudge exact X/Y placement.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            ) {
                                Button(
                                    onClick = {
                                        rewardedGate.runGatedSelection {
                                            com.example.core.SafePickerLaunchers.launch(
                                                launcher = photoPicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                context = context,
                                                fallbackErrorMessage = "No image picker available on this device.",
                                                onError = { errorMessage = it },
                                                onFallback = { filePicker.launch(arrayOf("image/*")) },
                                            )
                                        }
                                    },
                                    shape = StudioGrid.ShapeSm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(StudioGrid.PrimaryButtonHeight)
                                        .testTag("in_image_text_gallery_btn"),
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(StudioGrid.Space4))
                                    Text("Gallery", maxLines = 1)
                                    if (rewardedGate.requiresAd) {
                                        Spacer(Modifier.width(StudioGrid.Space4))
                                        RewardedWatchAdPill(
                                            visible = true,
                                            isLoading = rewardedGate.isLoadingAd,
                                            onPrimaryContainer = true,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        rewardedGate.runGatedSelection {
                                            com.example.core.SafePickerLaunchers.launch(
                                                launcher = filePicker,
                                                input = arrayOf("image/*"),
                                                context = context,
                                                fallbackErrorMessage = "No file picker available on this device.",
                                                onError = { errorMessage = it },
                                            )
                                        }
                                    },
                                    shape = StudioGrid.ShapeSm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(StudioGrid.PrimaryButtonHeight)
                                        .testTag("in_image_text_files_btn"),
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(StudioGrid.Space8))
                                    Text("Files")
                                }
                            }
                        }
                    }
                } else {
                    val bmp = sourceBitmap!!
                    val displayBmp = if (showOriginal) bmp else (editedBitmap ?: bmp)
                    var showTextEditorFullPreview by remember { mutableStateOf(false) }

                    if (showTextEditorFullPreview) {
                        FullScreenImagePreviewModal(
                            title = "In-Image Text Edit Preview",
                            primaryBitmap = editedBitmap ?: bmp,
                            originalBitmap = bmp,
                            primaryLabel = "Edited ($modifiedCount edits)",
                            originalLabel = "Original Photo",
                            subtitleMeta = "${bmp.width} × ${bmp.height} px",
                            onDismiss = { showTextEditorFullPreview = false },
                        )
                    }

                    // Granularity + Before/After + Full Preview Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextDetectionGranularity.entries.forEach { mode ->
                            FilterChip(
                                selected = granularity == mode,
                                onClick = {
                                    if (granularity != mode) {
                                        haptics.performLightTick()
                                        redetectForGranularity(mode)
                                    }
                                },
                                label = { Text(mode.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("text_granularity_${mode.name.lowercase()}"),
                            )
                        }
                        FilterChip(
                            selected = showOriginal,
                            onClick = { showOriginal = !showOriginal },
                            label = { Text(if (showOriginal) "Original" else "After", maxLines = 1) },
                            modifier = Modifier.testTag("in_image_text_compare_toggle"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tap any highlighted text box to edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FullPreviewActionPill(
                            onClick = { showTextEditorFullPreview = true },
                            testTag = "in_image_text_full_preview_btn",
                        )
                    }

                    // Interactive Image Preview with Tap-to-Select Detected Bounding Boxes
                    val aspect = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.65f, 1.85f)
                    Surface(
                        shape = StudioGrid.ShapeLg,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = StudioGlass.cardBorder(highlighted = true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(regions, bmp) {
                                    detectTapGestures { tap ->
                                        val scale = min(
                                            size.width.toFloat() / bmp.width.toFloat(),
                                            size.height.toFloat() / bmp.height.toFloat(),
                                        )
                                        val drawW = bmp.width * scale
                                        val drawH = bmp.height * scale
                                        val ox = (size.width - drawW) / 2f
                                        val oy = (size.height - drawH) / 2f
                                        val imgX = ((tap.x - ox) / scale).roundToInt()
                                        val imgY = ((tap.y - oy) / scale).roundToInt()
                                        val hit = regions.firstOrNull { r ->
                                            val b = r.boundingBox
                                            imgX in (b.left - 8)..(b.right + 8) &&
                                                imgY in (b.top - 8)..(b.bottom + 8)
                                        }
                                        if (hit != null) {
                                            selectedRegionId = hit.id
                                            haptics.performLightTick()
                                        }
                                    }
                                },
                        ) {
                            Image(
                                bitmap = displayBmp.asImageBitmap(),
                                contentDescription = "Image with detected text",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (!showOriginal && regions.isNotEmpty()) {
                                val highlightColor = MaterialTheme.colorScheme.primary
                                val subtleBoxColor = MaterialTheme.colorScheme.secondary
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val scale = min(
                                        size.width / bmp.width.toFloat(),
                                        size.height / bmp.height.toFloat(),
                                    )
                                    val drawW = bmp.width * scale
                                    val drawH = bmp.height * scale
                                    val ox = (size.width - drawW) / 2f
                                    val oy = (size.height - drawH) / 2f

                                    regions.forEach { region ->
                                        val isSelected = region.id == selectedRegionId
                                        val b = region.boundingBox
                                        val left = ox + b.left * scale
                                        val top = oy + b.top * scale
                                        val w = b.width() * scale
                                        val h = b.height() * scale
                                        drawRect(
                                            color = if (isSelected) highlightColor else subtleBoxColor.copy(alpha = 0.55f),
                                            topLeft = Offset(left, top),
                                            size = Size(w, h),
                                            style = Stroke(width = if (isSelected) 3.5f else 1.5f),
                                        )
                                    }
                                }
                            }

                            if (isDetecting) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = Color.White)
                                        Spacer(Modifier.height(8.dp))
                                        Text("Detecting text areas…", color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // Detected Regions Selector Strip
                    if (regions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Tap any detected text (${regions.size}) · $modifiedCount edited",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = photoPicker,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            context = context,
                                            fallbackErrorMessage = "No image picker available on this device.",
                                            onError = { errorMessage = it },
                                            onFallback = { filePicker.launch(arrayOf("image/*")) },
                                        )
                                    },
                                ) {
                                    Text("Change Photo")
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                items(regions, key = { it.id }) { region ->
                                    val isSel = region.id == selectedRegionId
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            selectedRegionId = region.id
                                            haptics.performLightTick()
                                        },
                                        label = {
                                            Text(
                                                text = if (region.isModified) "${region.replacementText.ifBlank { "[Erased]" }} *" else region.originalText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    // Active Region Exact Replacement & Manual Fine-Tune Card
                    if (selectedRegion != null) {
                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("in_image_text_editor_panel"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(StudioGlass.cardBrush(accentHighlight = true))
                                    .padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Replace: \"${selectedRegion.originalText}\"",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            updateSelectedRegion {
                                                it.copy(
                                                    replacementText = it.originalText,
                                                    customInkColor = it.originalInkColor,
                                                    customTextSizePx = it.estimatedTextSizePx,
                                                    nudgeX = 0,
                                                    nudgeY = 0,
                                                    isModified = false,
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset")
                                    }
                                }

                                OutlinedTextField(
                                    value = selectedRegion.replacementText,
                                    onValueChange = { newText ->
                                        updateSelectedRegion {
                                            it.copy(replacementText = newText, isModified = true)
                                        }
                                    },
                                    label = { Text("Replacement Text (leave empty to erase cleanly)") },
                                    trailingIcon = {
                                        com.example.ui.components.VoiceToTextMicButton(
                                            onResult = { spoken ->
                                                updateSelectedRegion {
                                                    it.copy(replacementText = spoken, isModified = true)
                                                }
                                            },
                                            testTag = "in_image_text_replacement_mic_btn",
                                            prompt = "Speak replacement text…",
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("in_image_text_replacement_input"),
                                )

                                // One-Tap Color Picker from Original Text + Curated Swatches
                                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Text Color & Original Ink Picker",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val sampled = InImageTextEngine.sampleOriginalInkColor(bmp, selectedRegion.boundingBox)
                                                updateSelectedRegion {
                                                    it.copy(customInkColor = sampled, isModified = true)
                                                }
                                                haptics.performLightTick()
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.testTag("in_image_one_tap_color_picker"),
                                        ) {
                                            Icon(Icons.Rounded.Colorize, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Match Original")
                                        }
                                    }
                                    val palette = remember(selectedRegion.originalInkColor) {
                                        listOf(
                                            selectedRegion.originalInkColor,
                                            AndroidColor.rgb(20, 24, 32),
                                            AndroidColor.WHITE,
                                            AndroidColor.rgb(37, 99, 235),
                                            AndroidColor.rgb(220, 38, 38),
                                            AndroidColor.rgb(16, 185, 129),
                                            AndroidColor.rgb(217, 119, 6),
                                            AndroidColor.rgb(107, 114, 128),
                                        ).distinct()
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                        items(palette) { argb ->
                                            val isPicked = selectedRegion.customInkColor == argb
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(argb))
                                                    .border(
                                                        width = if (isPicked) 3.dp else 1.dp,
                                                        color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                        shape = CircleShape,
                                                    )
                                                    .clickable {
                                                        updateSelectedRegion {
                                                            it.copy(customInkColor = argb, isModified = true)
                                                        }
                                                        haptics.performLightTick()
                                                    },
                                            )
                                        }
                                    }
                                }

                                // Font Size & Style Controls
                                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Font Size",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    updateSelectedRegion {
                                                        it.copy(
                                                            customTextSizePx = (it.customTextSizePx - 1f).coerceAtLeast(8f),
                                                            isModified = true,
                                                        )
                                                    }
                                                },
                                                shape = StudioGrid.ShapeSm,
                                            ) { Text("-1") }
                                            Text(
                                                text = "${selectedRegion.customTextSizePx.roundToInt()} px",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    updateSelectedRegion {
                                                        it.copy(
                                                            customTextSizePx = (it.customTextSizePx + 1f).coerceAtMost(200f),
                                                            isModified = true,
                                                        )
                                                    }
                                                },
                                                shape = StudioGrid.ShapeSm,
                                            ) { Text("+1") }
                                        }
                                    }
                                    Slider(
                                        value = selectedRegion.customTextSizePx.coerceIn(10f, 160f),
                                        onValueChange = { sz ->
                                            updateSelectedRegion {
                                                it.copy(customTextSizePx = sz, isModified = true)
                                            }
                                        },
                                        valueRange = 10f..160f,
                                        modifier = Modifier.testTag("in_image_font_size_slider"),
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                        item {
                                            FilterChip(
                                                selected = selectedRegion.isBold,
                                                onClick = {
                                                    updateSelectedRegion { it.copy(isBold = !it.isBold, isModified = true) }
                                                },
                                                label = { Text("Bold") },
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = selectedRegion.isItalic,
                                                onClick = {
                                                    updateSelectedRegion { it.copy(isItalic = !it.isItalic, isModified = true) }
                                                },
                                                label = { Text("Italic") },
                                            )
                                        }
                                        items(TextEditFontFamily.entries) { fam ->
                                            FilterChip(
                                                selected = selectedRegion.fontFamily == fam,
                                                onClick = {
                                                    updateSelectedRegion { it.copy(fontFamily = fam, isModified = true) }
                                                },
                                                label = { Text(fam.label) },
                                            )
                                        }
                                    }
                                }

                                // Fine X / Y Arrow Nudge Pad
                                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Fine X / Y Arrow Nudge",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "X:${selectedRegion.nudgeX}  Y:${selectedRegion.nudgeY}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            FilterChip(
                                                selected = nudgeStepPx == 1,
                                                onClick = { nudgeStepPx = 1 },
                                                label = { Text("1px") },
                                            )
                                            FilterChip(
                                                selected = nudgeStepPx == 3,
                                                onClick = { nudgeStepPx = 3 },
                                                label = { Text("3px") },
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                updateSelectedRegion { it.copy(nudgeX = it.nudgeX - nudgeStepPx, isModified = true) }
                                                haptics.performLightTick()
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.testTag("nudge_left_btn"),
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Nudge left")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                updateSelectedRegion { it.copy(nudgeY = it.nudgeY - nudgeStepPx, isModified = true) }
                                                haptics.performLightTick()
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.testTag("nudge_up_btn"),
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Nudge up")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                updateSelectedRegion { it.copy(nudgeY = it.nudgeY + nudgeStepPx, isModified = true) }
                                                haptics.performLightTick()
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.testTag("nudge_down_btn"),
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Nudge down")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                updateSelectedRegion { it.copy(nudgeX = it.nudgeX + nudgeStepPx, isModified = true) }
                                                haptics.performLightTick()
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.testTag("nudge_right_btn"),
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Nudge right")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!statusBanner.isNullOrBlank()) {
                        Surface(
                            shape = StudioGrid.ShapeSm,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(StudioGrid.Space12),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(statusBanner!!, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Export & Easy Share Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Button(
                            onClick = {
                                ensureExportedFile { file ->
                                    scope.launch {
                                        val saved = withContext(Dispatchers.IO) {
                                            FileExportHelper.saveFileToDevice(context, file, "image/png", file.name)
                                        }
                                        saved.onSuccess { msg ->
                                            haptics.performProcessingComplete()
                                            statusBanner = msg
                                        }.onFailure { err ->
                                            errorMessage = err.localizedMessage ?: "Failed to save image."
                                        }
                                    }
                                }
                            },
                            enabled = !isExporting && !isDetecting,
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(StudioGrid.PrimaryButtonHeight)
                                .testTag("in_image_text_save_btn"),
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text(if (isExporting) "Saving…" else "Save HD PNG")
                        }
                        EasyShareActionButton(
                            onClick = {
                                ensureExportedFile {
                                    showEasyShareSheet = true
                                }
                            },
                            enabled = !isExporting && !isDetecting,
                            modifier = Modifier.weight(1f),
                            testTag = "in_image_text_easy_share_btn",
                        )
                    }

                    // Next-Action Chaining
                    NextActionChainSection(
                        actions = listOf(
                            NextChainAction("image_compressor", "Compress Image", "Reduce KB size", Icons.Rounded.Compress),
                            NextChainAction("exam_photo_resizer", "Exam Resizer", "Exact KB & px", Icons.Rounded.PhotoSizeSelectLarge),
                            NextChainAction("jpg_to_pdf", "Image to PDF", "Convert to A4", Icons.Rounded.PictureAsPdf),
                            NextChainAction("pg_remover", "BG Remover", "Cutout background", Icons.Rounded.AutoFixHigh),
                        ),
                        onSelectTool = onChainToTool,
                    )
                }

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}
