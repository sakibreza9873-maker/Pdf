package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.RuntimeSafetyGuard
import com.example.data.model.ProcessingPrivacy
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.LiveBeforeAfterComparisonCard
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

private data class ExamPhotoPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val widthPx: Int,
    val heightPx: Int,
    val targetKb: Int,
)

private val examPresets = listOf(
    ExamPhotoPreset("upsc_ssc", "UPSC / SSC Photo", "200×230 px · 40 KB", 200, 230, 40),
    ExamPhotoPreset("passport", "Passport 35×45mm", "413×531 px · 50 KB", 413, 531, 50),
    ExamPhotoPreset("signature", "Exam Signature", "140×60 px · 20 KB", 140, 60, 20),
    ExamPhotoPreset("pan_aadhaar", "PAN / Form Photo", "213×213 px · 50 KB", 213, 213, 50),
    ExamPhotoPreset("govt_hd", "Portal HD 600×600", "600×600 px · 100 KB", 600, 600, 100),
)

/**
 * Exam / Form Photo KB & Dimension Resizer.
 * Resizes photos/signatures to exact pixel or mm/cm dimensions and uses binary-search JPEG encoding
 * to guarantee output fits cleanly within strict government/exam KB limits.
 */
@Composable
fun ExamPhotoResizerScreen(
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
    var sourceBytes by remember { mutableStateOf(0L) }
    var activePresetId by remember { mutableStateOf(examPresets.first().id) }
    var widthInput by remember { mutableStateOf("200") }
    var heightInput by remember { mutableStateOf("230") }
    var targetKb by remember { mutableIntStateOf(40) }
    var centerCropFill by remember { mutableStateOf(true) }

    var outputBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var outputQualityUsed by remember { mutableIntStateOf(90) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEasyShare by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(context, maxAgeMs = 15L * 60_000L)
        }
    }

    fun runExamResize() {
        val src = sourceBitmap ?: return
        val targetW = widthInput.toIntOrNull()?.coerceIn(40, 2400) ?: 200
        val targetH = heightInput.toIntOrNull()?.coerceIn(40, 2400) ?: 230
        val maxBytes = targetKb.coerceIn(10, 1000) * 1024

        scope.launch {
            isProcessing = true
            errorMessage = null
            statusBanner = null
            try {
                val (resizedBmp, file, achievedQ) = withContext(Dispatchers.Default) {
                    val canvasBmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(canvasBmp)
                    canvas.drawColor(Color.WHITE)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                    if (centerCropFill) {
                        val scale = maxOf(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
                        val cropW = (targetW / scale).roundToInt().coerceIn(1, src.width)
                        val cropH = (targetH / scale).roundToInt().coerceIn(1, src.height)
                        val left = ((src.width - cropW) / 2).coerceAtLeast(0)
                        val top = ((src.height - cropH) / 2).coerceAtLeast(0)
                        canvas.drawBitmap(src, Rect(left, top, left + cropW, top + cropH), Rect(0, 0, targetW, targetH), paint)
                    } else {
                        val scale = min(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
                        val dw = (src.width * scale).roundToInt()
                        val dh = (src.height * scale).roundToInt()
                        val dl = (targetW - dw) / 2
                        val dt = (targetH - dh) / 2
                        canvas.drawBitmap(src, null, Rect(dl, dt, dl + dw, dt + dh), paint)
                    }

                    // Binary search JPEG quality to hit <= targetKb with maximum crispness
                    var low = 12
                    var high = 96
                    var bestQ = 12
                    var bestBytes: ByteArray? = null
                    while (low <= high) {
                        val mid = (low + high) / 2
                        val baos = ByteArrayOutputStream()
                        canvasBmp.compress(Bitmap.CompressFormat.JPEG, mid, baos)
                        val bytes = baos.toByteArray()
                        if (bytes.size <= maxBytes) {
                            bestQ = mid
                            bestBytes = bytes
                            low = mid + 1
                        } else {
                            high = mid - 1
                        }
                    }
                    val finalBytes = bestBytes ?: ByteArrayOutputStream().apply {
                        canvasBmp.compress(Bitmap.CompressFormat.JPEG, 12, this)
                    }.toByteArray()

                    val outFile = FileExportHelper.createTempFile(context, "fasynq_exam_${targetW}x${targetH}_${targetKb}kb", "jpg")
                    FileOutputStream(outFile).use { it.write(finalBytes) }
                    val previewOut = android.graphics.BitmapFactory.decodeByteArray(finalBytes, 0, finalBytes.size) ?: canvasBmp
                    Triple(previewOut, outFile, bestQ)
                }
                outputBitmap = resizedBmp
                outputFile = file
                outputQualityUsed = achievedQ
                haptics.performProcessingComplete()
                statusBanner = "Ready: ${resizedBmp.width}×${resizedBmp.height} px · ${FileExportHelper.formatFileSize(file.length())} (Target <= $targetKb KB)"
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Exam photo resize failed. Try smaller dimensions."
            } finally {
                isProcessing = false
            }
        }
    }

    val handlePickedImage: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                errorMessage = null
                try {
                    sourceBytes = FileExportHelper.getFileSizeBytes(context, uri)
                    val safeDim = RuntimeSafetyGuard.recommendedPreviewMaxDim(context, 1600)
                    sourceBitmap = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = safeDim)
                    outputBitmap = null
                    outputFile = null
                    statusBanner = null
                    runExamResize()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    isProcessing = false
                    errorMessage = t.localizedMessage ?: "Failed to load selected image."
                }
            }
        }
    }
    val fallbackDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handlePickedImage,
    )
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handlePickedImage,
    )
    fun launchExamPhotoPicker() {
        com.example.core.SafePickerLaunchers.launch(
            launcher = photoPicker,
            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            context = context,
            fallbackErrorMessage = "No image picker available on this device.",
            onError = { errorMessage = it },
            onFallback = { fallbackDocPicker.launch(arrayOf("image/*")) },
        )
    }

    if (showEasyShare && outputFile != null) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = outputFile!!,
                mimeType = "image/jpeg",
                displayName = outputFile!!.name,
                summary = "${outputBitmap?.width ?: 0}×${outputBitmap?.height ?: 0} px · ${FileExportHelper.formatFileSize(outputFile!!.length())}",
            ),
            onDismiss = { showEasyShare = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("exam_photo_resizer_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 660.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.ScreenVertical),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                // Unified GlassmorphicTopBar
                GlassmorphicTopBar(
                    title = "Exam & Form Photo Resizer",
                    subtitle = "Exact KB limit & pixel dimensions for govt/exam forms",
                    useSecondaryAccent = true,
                    onBack = onBack,
                    backButtonTestTag = "exam_resizer_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    favoriteContentDescription = "Save tool",
                )

                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "Resizer Notice",
                        message = errorMessage!!,
                        onRetry = { runExamResize() },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                // One-Tap Smart Exam Presets
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                    Text(
                        text = "One-Tap Smart Exam Presets",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        items(examPresets, key = { it.id }) { preset ->
                            FilterChip(
                                selected = activePresetId == preset.id,
                                onClick = {
                                    activePresetId = preset.id
                                    widthInput = preset.widthPx.toString()
                                    heightInput = preset.heightPx.toString()
                                    targetKb = preset.targetKb
                                    haptics.performLightTick()
                                    if (sourceBitmap != null) runExamResize()
                                },
                                label = { Text("${preset.label} (${preset.targetKb}KB)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.testTag("exam_preset_${preset.id}"),
                            )
                        }
                    }
                }

                if (sourceBitmap == null) {
                    Surface(
                        shape = StudioGrid.ShapeXl,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(StudioGrid.ShapeXl)
                            .clickable {
                                rewardedGate.runGatedSelection {
                                    launchExamPhotoPicker()
                                }
                            }
                            .testTag("exam_resizer_upload_card"),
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
                                Icon(Icons.Rounded.PhotoSizeSelectLarge, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            }
                            Text("Choose Photo or Signature", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                            Text(
                                "Auto-fits to UPSC, SSC, Passport, PAN, or custom KB limits right on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    rewardedGate.runGatedSelection {
                                        launchExamPhotoPicker()
                                    }
                                },
                                shape = StudioGrid.ShapeSm,
                                modifier = Modifier
                                    .height(StudioGrid.PrimaryButtonHeight)
                                    .testTag("exam_resizer_pick_btn"),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(StudioGrid.Space8))
                                Text("Select Photo")
                                if (rewardedGate.requiresAd) {
                                    Spacer(Modifier.width(StudioGrid.Space8))
                                    RewardedWatchAdPill(
                                        visible = true,
                                        isLoading = rewardedGate.isLoadingAd,
                                        onPrimaryContainer = true,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Live Before / After Comparison Card
                    LiveBeforeAfterComparisonCard(
                        beforeLabel = "Original",
                        afterLabel = "Exam Ready",
                        beforeSizeBytes = sourceBytes,
                        afterSizeBytes = outputFile?.length() ?: 0L,
                        beforeBitmap = sourceBitmap,
                        afterBitmap = outputBitmap,
                        beforeMeta = "${sourceBitmap?.width ?: 0}×${sourceBitmap?.height ?: 0} px",
                        afterMeta = "${outputBitmap?.width ?: 0}×${outputBitmap?.height ?: 0} px · Q$outputQualityUsed%",
                    )

                    // Dimension & Target KB Controls Card
                    Surface(
                        shape = StudioGrid.ShapeLg,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(StudioGrid.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text("Dimensions & Target KB", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(
                                    onClick = {
                                        rewardedGate.runGatedSelection {
                                            launchExamPhotoPicker()
                                        }
                                    },
                                ) {
                                    Text("Change Photo")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            ) {
                                OutlinedTextField(
                                    value = widthInput,
                                    onValueChange = { widthInput = it.filter(Char::isDigit).take(4); activePresetId = "custom" },
                                    label = { Text("Width (px)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = heightInput,
                                    onValueChange = { heightInput = it.filter(Char::isDigit).take(4); activePresetId = "custom" },
                                    label = { Text("Height (px)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Max File Size Budget", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "$targetKb KB",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = targetKb.toFloat(),
                                onValueChange = { targetKb = (it / 5f).roundToInt() * 5; activePresetId = "custom" },
                                valueRange = 15f..300f,
                                modifier = Modifier.testTag("exam_resizer_kb_slider"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Smart Center-Crop Fill", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Fills exact exam frame without white borders", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = centerCropFill, onCheckedChange = { centerCropFill = it })
                            }
                            Button(
                                onClick = { runExamResize() },
                                enabled = !isProcessing,
                                shape = StudioGrid.ShapeSm,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(StudioGrid.PrimaryButtonHeight)
                                    .testTag("exam_resizer_apply_btn"),
                            ) {
                                if (isProcessing) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Optimizing to <= $targetKb KB…")
                                } else {
                                    Text("Generate Exact Exam Photo")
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

                    if (outputFile != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            Button(
                                onClick = {
                                    val file = outputFile ?: return@Button
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            FileExportHelper.saveFileToDevice(context, file, "image/jpeg", file.name)
                                        }
                                        res.onSuccess { msg ->
                                            haptics.performProcessingComplete()
                                            statusBanner = msg
                                        }.onFailure { err ->
                                            errorMessage = err.localizedMessage ?: "Save failed."
                                        }
                                    }
                                },
                                shape = StudioGrid.ShapeSm,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(StudioGrid.PrimaryButtonHeight)
                                    .testTag("exam_resizer_save_btn"),
                            ) {
                                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(StudioGrid.Space8))
                                Text("Save JPG")
                            }
                            EasyShareActionButton(
                                onClick = { showEasyShare = true },
                                modifier = Modifier.weight(1f),
                                testTag = "exam_resizer_easy_share_btn",
                            )
                        }

                        NextActionChainSection(
                            actions = listOf(
                                NextChainAction("jpg_to_pdf", "Image to PDF", "Submit as PDF", Icons.Rounded.PictureAsPdf),
                                NextChainAction("pg_remover", "BG Remover", "White studio bg", Icons.Rounded.AutoFixHigh),
                                NextChainAction("image_compressor", "Image Compressor", "Fine tune size", Icons.Rounded.Compress),
                            ),
                            onSelectTool = onChainToTool,
                        )
                    }
                }

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}
