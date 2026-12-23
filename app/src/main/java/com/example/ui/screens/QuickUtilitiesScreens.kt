package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.RuntimeSafetyGuard
import com.example.data.model.ProcessingPrivacy
import com.example.engine.CalculatorMath
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.PdfProcessingEngine
import com.example.engine.TextCaseMode
import com.example.engine.TextStats
import com.example.engine.TextUtilityEngine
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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DecimalFormat
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// =============================================================================
// 1. INSTANT COPY TEXT (OFFLINE ML KIT OCR)
// =============================================================================
@Composable
fun InstantCopyOcrScreen(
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

    var extractedText by remember { mutableStateOf("") }
    var scannedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var showFullSourcePreview by remember { mutableStateOf(false) }
    var isExtracting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var exportedMime by remember { mutableStateOf("application/pdf") }
    var showEasyShare by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(context, maxAgeMs = 15L * 60_000L)
        }
    }

    fun runOcr(uri: Uri) {
        scope.launch {
            isExtracting = true
            errorMessage = null
            statusBanner = null
            try {
                val safeDim = RuntimeSafetyGuard.recommendedPreviewMaxDim(context, 1600)
                val bmp = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = safeDim)
                scannedPreview = bmp
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val vision = suspendCancellableCoroutine { cont ->
                    recognizer.process(InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resumeWithException(it) }
                }
                extractedText = vision.text.trim()
                if (extractedText.isNotEmpty()) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Fasynq OCR", extractedText))
                    haptics.performProcessingComplete()
                    val stats = TextUtilityEngine.analyze(extractedText)
                    statusBanner = "Extracted ${stats.words} words (${stats.characters} chars) & auto-copied."
                } else {
                    statusBanner = "No readable text found. Try a clearer image."
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "OCR extraction failed. Try another photo."
            } finally {
                isExtracting = false
            }
        }
    }

    val fallbackImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runOcr(uri)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) runOcr(uri)
    }
    fun launchOcrPhotoPicker() {
        com.example.core.SafePickerLaunchers.launch(
            launcher = photoPicker,
            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            context = context,
            fallbackErrorMessage = "No image picker available on this device.",
            onError = { errorMessage = it },
            onFallback = { fallbackImagePicker.launch(arrayOf("image/*")) },
        )
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) runOcr(pendingCameraUri!!)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            runCatching {
                val tmp = FileExportHelper.createTempFile(context, "ocr_cam", "jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmp)
                pendingCameraUri = uri
                com.example.core.SafePickerLaunchers.launch(
                    launcher = cameraLauncher,
                    input = uri,
                    context = context,
                    fallbackErrorMessage = "No camera app available. Choose from Gallery instead.",
                    onError = { errorMessage = it },
                )
            }.onFailure { errorMessage = it.localizedMessage ?: "Unable to start camera." }
        } else {
            errorMessage = "Camera permission denied. Choose an image from Gallery instead."
        }
    }

    fun launchOcrCamera() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            runCatching {
                val tmp = FileExportHelper.createTempFile(context, "ocr_cam", "jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmp)
                pendingCameraUri = uri
                com.example.core.SafePickerLaunchers.launch(
                    launcher = cameraLauncher,
                    input = uri,
                    context = context,
                    fallbackErrorMessage = "No camera app available. Choose from Gallery instead.",
                    onError = { errorMessage = it },
                )
            }.onFailure { errorMessage = it.localizedMessage ?: "Unable to start camera." }
        } else {
            com.example.core.SafePickerLaunchers.launch(
                launcher = cameraPermissionLauncher,
                input = Manifest.permission.CAMERA,
                context = context,
                onError = { errorMessage = it },
            )
        }
    }

    if (showFullSourcePreview && scannedPreview != null) {
        FullScreenImagePreviewModal(
            title = "OCR Source Image",
            primaryBitmap = scannedPreview!!,
            subtitleMeta = "${scannedPreview!!.width} × ${scannedPreview!!.height} px",
            onDismiss = { showFullSourcePreview = false },
        )
    }

    if (showEasyShare && exportedFile != null) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = exportedFile!!,
                mimeType = exportedMime,
                displayName = exportedFile!!.name,
            ),
            onDismiss = { showEasyShare = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("instant_copy_ocr_screen"),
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
                UtilityHeader(
                    title = "Instant Copy Text (OCR)",
                    subtitle = "Extract text from photos, convert case & inspect counts offline",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onBack = onBack,
                )
                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "OCR Notice",
                        message = errorMessage!!,
                        onRetry = { launchOcrPhotoPicker() },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Button(
                        onClick = {
                            rewardedGate.runGatedSelection {
                                launchOcrPhotoPicker()
                            }
                        },
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier
                            .weight(1f)
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("instant_ocr_gallery_btn"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery", maxLines = 1)
                        if (rewardedGate.requiresAd) {
                            Spacer(Modifier.width(4.dp))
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
                                launchOcrCamera()
                            }
                        },
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier
                            .weight(1f)
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("instant_ocr_camera_btn"),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }
                }

                if (scannedPreview != null) {
                    Surface(
                        shape = StudioGrid.ShapeMd,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(StudioGrid.Space12),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Image(
                                bitmap = scannedPreview!!.asImageBitmap(),
                                contentDescription = "Scanned OCR source photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(StudioGrid.ShapeSm)
                                    .clickable { showFullSourcePreview = true },
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Scanned Source Photo",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${scannedPreview!!.width} × ${scannedPreview!!.height} px · Processed offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FullPreviewActionPill(
                                    onClick = { showFullSourcePreview = true },
                                    testTag = "instant_ocr_full_preview_btn",
                                )
                            }
                        }
                    }
                }

                if (isExtracting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Recognizing text on-device…")
                    }
                }

                OutlinedTextField(
                    value = extractedText,
                    onValueChange = { extractedText = it },
                    label = { Text("Extracted Text (Editable)") },
                    placeholder = { Text("Text extracted from your photo appears here automatically…") },
                    minLines = 6,
                    maxLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("instant_ocr_text_box"),
                )

                TextUtilityStatsAndCasePanel(
                    text = extractedText,
                    onTextTransformed = { updated, message ->
                        extractedText = updated
                        exportedFile = null
                        haptics.performLightTick()
                        statusBanner = message
                    },
                    testTagPrefix = "instant_ocr",
                )

                if (extractedText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Fasynq OCR", extractedText))
                                haptics.performLightTick()
                                statusBanner = "Copied all text to clipboard."
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1f)
                                .height(StudioGrid.PrimaryButtonHeight)
                                .testTag("instant_ocr_copy_btn"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy All")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    errorMessage = null
                                    try {
                                        val pdf = PdfProcessingEngine.textOrDocumentToPdf(
                                            context = context,
                                            toolId = "txt_to_pdf",
                                            title = "Extracted OCR Notes",
                                            rawText = extractedText,
                                            sourceUri = null,
                                        )
                                        val outPdf = pdf.outputFile ?: run {
                                            errorMessage = "PDF file could not be generated."
                                            return@launch
                                        }
                                        exportedFile = outPdf
                                        exportedMime = "application/pdf"
                                        val saved = withContext(Dispatchers.IO) {
                                            FileExportHelper.saveFileToDevice(context, outPdf, "application/pdf", outPdf.name)
                                        }
                                        statusBanner = saved.getOrElse { "PDF ready to share." }
                                        haptics.performProcessingComplete()
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (t: Throwable) {
                                        errorMessage = t.localizedMessage ?: "Failed to create PDF."
                                    }
                                }
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1f)
                                .height(StudioGrid.PrimaryButtonHeight)
                                .testTag("instant_ocr_export_pdf_btn"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                    }

                    EasyShareActionButton(
                        onClick = {
                            scope.launch {
                                val file = exportedFile ?: withContext(Dispatchers.IO) {
                                    val txt = FileExportHelper.createTempFile(context, "fasynq_ocr_text", "txt")
                                    txt.writeText(extractedText)
                                    txt
                                }
                                exportedFile = file
                                exportedMime = if (file.extension == "pdf") "application/pdf" else "text/plain"
                                showEasyShare = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "instant_ocr_easy_share_btn",
                    )

                    NextActionChainSection(
                        actions = listOf(
                            NextChainAction("text_case_word_counter", "Case & Words", "Full text utility", Icons.Rounded.Spellcheck),
                            NextChainAction("quick_notes_pdf", "Notes to PDF", "Format & export", Icons.Rounded.Description),
                            NextChainAction("in_image_text_editor", "Edit Text in Image", "Replace words", Icons.Rounded.DocumentScanner),
                        ),
                        onSelectTool = onChainToTool,
                    )
                }

                if (!statusBanner.isNullOrBlank()) {
                    StatusSuccessBanner(statusBanner!!)
                }
                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}

// =============================================================================
// 1B. TEXT CASE & WORD COUNTER (+ OPTIONAL OCR IMPORT)
// =============================================================================
@Composable
fun TextCaseWordCounterScreen(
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

    var inputText by remember { mutableStateOf("") }
    var scannedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var showFullSourcePreview by remember { mutableStateOf(false) }
    var isExtracting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var exportedMime by remember { mutableStateOf("text/plain") }
    var showEasyShare by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(context, maxAgeMs = 15L * 60_000L)
        }
    }

    fun runOcrImport(uri: Uri) {
        scope.launch {
            isExtracting = true
            errorMessage = null
            statusBanner = null
            try {
                val safeDim = RuntimeSafetyGuard.recommendedPreviewMaxDim(context, 1600)
                val bmp = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = safeDim)
                scannedPreview = bmp
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val vision = suspendCancellableCoroutine { cont ->
                    recognizer.process(InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resumeWithException(it) }
                }
                val extracted = vision.text.trim()
                if (extracted.isNotEmpty()) {
                    inputText = if (inputText.isBlank()) extracted else "${inputText.trimEnd()}\n\n$extracted"
                    exportedFile = null
                    val stats = TextUtilityEngine.analyze(inputText)
                    statusBanner = "Imported OCR text (${stats.words} total words)."
                    haptics.performProcessingComplete()
                } else {
                    statusBanner = "No readable text found in photo."
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "OCR extraction failed."
            } finally {
                isExtracting = false
            }
        }
    }

    val fallbackImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runOcrImport(uri)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) runOcrImport(uri)
    }
    fun launchTextCounterPhotoPicker() {
        com.example.core.SafePickerLaunchers.launch(
            launcher = photoPicker,
            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            context = context,
            fallbackErrorMessage = "No image picker available on this device.",
            onError = { errorMessage = it },
            onFallback = { fallbackImagePicker.launch(arrayOf("image/*")) },
        )
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) runOcrImport(pendingCameraUri!!)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            runCatching {
                val tmp = FileExportHelper.createTempFile(context, "text_ocr_cam", "jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmp)
                pendingCameraUri = uri
                com.example.core.SafePickerLaunchers.launch(
                    launcher = cameraLauncher,
                    input = uri,
                    context = context,
                    fallbackErrorMessage = "No camera app available. Choose a photo from Gallery instead.",
                    onError = { errorMessage = it },
                )
            }.onFailure { errorMessage = it.localizedMessage ?: "Unable to start camera." }
        } else {
            errorMessage = "Camera permission denied. Choose a photo from Gallery or paste text directly."
        }
    }

    fun launchCameraOcr() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            runCatching {
                val tmp = FileExportHelper.createTempFile(context, "text_ocr_cam", "jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmp)
                pendingCameraUri = uri
                com.example.core.SafePickerLaunchers.launch(
                    launcher = cameraLauncher,
                    input = uri,
                    context = context,
                    fallbackErrorMessage = "No camera app available. Choose a photo from Gallery instead.",
                    onError = { errorMessage = it },
                )
            }.onFailure { errorMessage = it.localizedMessage ?: "Unable to start camera." }
        } else {
            com.example.core.SafePickerLaunchers.launch(
                launcher = cameraPermissionLauncher,
                input = Manifest.permission.CAMERA,
                context = context,
                onError = { errorMessage = it },
            )
        }
    }

    if (showFullSourcePreview && scannedPreview != null) {
        FullScreenImagePreviewModal(
            title = "OCR Source Image",
            primaryBitmap = scannedPreview!!,
            subtitleMeta = "${scannedPreview!!.width} × ${scannedPreview!!.height} px",
            onDismiss = { showFullSourcePreview = false },
        )
    }

    if (showEasyShare && exportedFile != null) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = exportedFile!!,
                mimeType = exportedMime,
                displayName = exportedFile!!.name,
            ),
            onDismiss = { showEasyShare = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("text_case_word_counter_screen"),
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
                UtilityHeader(
                    title = "Text Case & Word Counter",
                    subtitle = "Live word/char counts, case conversions & offline OCR import",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onBack = onBack,
                )
                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "Text Utility Notice",
                        message = errorMessage!!,
                        onRetry = { errorMessage = null },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                // Import text from photo or camera via ML Kit OCR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    OutlinedButton(
                        onClick = {
                            rewardedGate.runGatedSelection {
                                launchTextCounterPhotoPicker()
                            }
                        },
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("text_counter_ocr_gallery_btn"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Photo Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            rewardedGate.runGatedSelection {
                                launchCameraOcr()
                            }
                        },
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("text_counter_ocr_camera_btn"),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Page", maxLines = 1)
                    }
                }

                if (scannedPreview != null) {
                    Surface(
                        shape = StudioGrid.ShapeMd,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(StudioGrid.Space12),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Image(
                                bitmap = scannedPreview!!.asImageBitmap(),
                                contentDescription = "Imported OCR scan thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(StudioGrid.ShapeSm)
                                    .clickable { showFullSourcePreview = true },
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Imported Scan Image",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                FullPreviewActionPill(
                                    onClick = { showFullSourcePreview = true },
                                    testTag = "text_counter_full_preview_btn",
                                )
                            }
                        }
                    }
                }

                if (isExtracting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Extracting text on-device…")
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        exportedFile = null
                    },
                    label = { Text("Enter, Paste, or Dictate Text") },
                    placeholder = { Text("Type or paste paragraphs, captions, essay notes, or scanned OCR text here…") },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.example.ui.components.VoiceToTextMicButton(
                                onResult = { spoken ->
                                    inputText = if (inputText.isBlank()) spoken else "$inputText\n$spoken"
                                },
                                testTag = "text_counter_mic_btn",
                                prompt = "Dictate text to count & format…",
                            )
                            if (inputText.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        inputText = ""
                                        exportedFile = null
                                        statusBanner = null
                                    },
                                    modifier = Modifier.testTag("text_counter_clear_btn"),
                                ) {
                                    Icon(Icons.Rounded.ClearAll, contentDescription = "Clear text")
                                }
                            }
                        }
                    },
                    minLines = 7,
                    maxLines = 16,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_counter_input_box"),
                )

                TextUtilityStatsAndCasePanel(
                    text = inputText,
                    onTextTransformed = { updated, message ->
                        inputText = updated
                        exportedFile = null
                        haptics.performLightTick()
                        statusBanner = message
                    },
                    testTagPrefix = "text_counter",
                )

                if (inputText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Fasynq Text", inputText))
                                haptics.performLightTick()
                                statusBanner = "Copied formatted text to clipboard."
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1f)
                                .height(StudioGrid.PrimaryButtonHeight)
                                .testTag("text_counter_copy_btn"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    errorMessage = null
                                    try {
                                        val txtFile = withContext(Dispatchers.IO) {
                                            val f = FileExportHelper.createTempFile(context, "fasynq_text", "txt")
                                            f.writeText(inputText)
                                            f
                                        }
                                        exportedFile = txtFile
                                        exportedMime = "text/plain"
                                        val saved = withContext(Dispatchers.IO) {
                                            FileExportHelper.saveFileToDevice(context, txtFile, "text/plain", txtFile.name)
                                        }
                                        statusBanner = saved.getOrElse { "Saved TXT file." }
                                        haptics.performProcessingComplete()
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (t: Throwable) {
                                        errorMessage = t.localizedMessage ?: "Failed to save TXT."
                                    }
                                }
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1f)
                                .height(StudioGrid.PrimaryButtonHeight)
                                .testTag("text_counter_save_txt_btn"),
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save .TXT")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    errorMessage = null
                                    try {
                                        val pdf = PdfProcessingEngine.textOrDocumentToPdf(
                                            context = context,
                                            toolId = "txt_to_pdf",
                                            title = "Formatted Text Export",
                                            rawText = inputText,
                                            sourceUri = null,
                                        )
                                        val outPdf = pdf.outputFile ?: run {
                                            errorMessage = "PDF file could not be generated."
                                            return@launch
                                        }
                                        exportedFile = outPdf
                                        exportedMime = "application/pdf"
                                        val saved = withContext(Dispatchers.IO) {
                                            FileExportHelper.saveFileToDevice(context, outPdf, "application/pdf", outPdf.name)
                                        }
                                        statusBanner = saved.getOrElse { "Saved A4 PDF." }
                                        haptics.performProcessingComplete()
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (t: Throwable) {
                                        errorMessage = t.localizedMessage ?: "Failed to export PDF."
                                    }
                                }
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("text_counter_save_pdf_btn"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                        EasyShareActionButton(
                            onClick = {
                                scope.launch {
                                    val file = exportedFile ?: withContext(Dispatchers.IO) {
                                        val txt = FileExportHelper.createTempFile(context, "fasynq_text", "txt")
                                        txt.writeText(inputText)
                                        txt
                                    }
                                    exportedFile = file
                                    exportedMime = if (file.extension == "pdf") "application/pdf" else "text/plain"
                                    showEasyShare = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "text_counter_share_btn",
                        )
                    }

                    NextActionChainSection(
                        actions = listOf(
                            NextChainAction("quick_notes_pdf", "Notes to PDF", "Styled A4 doc", Icons.Rounded.Description),
                            NextChainAction("qr_barcode_studio", "Text to QR", "Make QR code", Icons.Rounded.QrCode2),
                        ),
                        onSelectTool = onChainToTool,
                    )
                }

                if (!statusBanner.isNullOrBlank()) {
                    StatusSuccessBanner(statusBanner!!)
                }
                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}

@Composable
private fun TextUtilityStatsAndCasePanel(
    text: String,
    onTextTransformed: (String, String) -> Unit,
    testTagPrefix: String,
) {
    val stats: TextStats = remember(text) { TextUtilityEngine.analyze(text) }

    Surface(
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_stats_card"),
    ) {
        Column(
            modifier = Modifier.padding(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Text(
                text = "Live Word & Character Telemetry",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                TextMetricTile(
                    label = "Words",
                    value = stats.words.toString(),
                    modifier = Modifier.weight(1f),
                    testTag = "${testTagPrefix}_stat_words",
                )
                TextMetricTile(
                    label = "Characters",
                    value = stats.characters.toString(),
                    modifier = Modifier.weight(1f),
                    testTag = "${testTagPrefix}_stat_chars",
                )
                TextMetricTile(
                    label = "No Spaces",
                    value = stats.charactersNoSpaces.toString(),
                    modifier = Modifier.weight(1f),
                    testTag = "${testTagPrefix}_stat_nospaces",
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                TextMetricTile(
                    label = "Sentences",
                    value = stats.sentences.toString(),
                    modifier = Modifier.weight(1f),
                )
                TextMetricTile(
                    label = "Lines",
                    value = stats.lines.toString(),
                    modifier = Modifier.weight(1f),
                )
                val readTimeText = when {
                    stats.readingTimeSeconds <= 0 -> "0s"
                    stats.readingTimeSeconds < 60 -> "${stats.readingTimeSeconds}s"
                    else -> "${stats.readingTimeSeconds / 60}m ${stats.readingTimeSeconds % 60}s"
                }
                TextMetricTile(
                    label = "Read Time",
                    value = readTimeText,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "1-Tap Case Converter & Cleanup",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                items(TextCaseMode.entries) { mode ->
                    FilterChip(
                        selected = false,
                        enabled = text.isNotBlank(),
                        onClick = {
                            val converted = TextUtilityEngine.convertCase(text, mode)
                            onTextTransformed(converted, "Converted to ${mode.label}.")
                        },
                        label = { Text(mode.label, maxLines = 1) },
                        modifier = Modifier.testTag("${testTagPrefix}_case_${mode.name.lowercase()}"),
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        enabled = text.isNotBlank(),
                        onClick = {
                            val cleaned = TextUtilityEngine.cleanWhitespace(text)
                            onTextTransformed(cleaned, "Cleaned extra spaces & blank lines.")
                        },
                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp)) },
                        label = { Text("Clean Spaces", maxLines = 1) },
                        modifier = Modifier.testTag("${testTagPrefix}_clean_spaces_btn"),
                    )
                }
            }
        }
    }
}

@Composable
private fun TextMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    Surface(
        shape = StudioGrid.ShapeSm,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
        modifier = if (testTag != null) modifier.testTag(testTag) else modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioGrid.Space8, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// =============================================================================
// 2. QUICK NOTES TO PDF
// =============================================================================
@Composable
fun QuickNotesToPdfScreen(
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

    var noteTitle by remember { mutableStateOf("Quick Study & Action Notes") }
    var noteBody by remember { mutableStateOf("") }
    var outputPdf by remember { mutableStateOf<File?>(null) }
    var isBuilding by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEasyShare by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(context, maxAgeMs = 15L * 60_000L)
        }
    }

    if (showEasyShare && outputPdf != null) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = outputPdf!!,
                mimeType = "application/pdf",
                displayName = outputPdf!!.name,
                summary = "A4 PDF · ${FileExportHelper.formatFileSize(outputPdf!!.length())}",
            ),
            onDismiss = { showEasyShare = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("quick_notes_pdf_screen"),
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
                UtilityHeader(
                    title = "Quick Notes to PDF",
                    subtitle = "Type or paste structured notes into a crisp A4 PDF",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onBack = onBack,
                )
                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                // Smart Templates
                val templates = listOf(
                    "Meeting Notes" to "Date:\nAttendees:\n\nAgenda:\n1. \n2. \n\nAction Items:\n- ",
                    "Study Summary" to "Topic:\nKey Concepts:\n- \n\nImportant Formulas / Dates:\n- \n\nQuick Revision Points:\n- ",
                    "Checklist" to "Project Checklist\n[ ] Prepare required documents\n[ ] Verify photo dimensions\n[ ] Review final PDF before sharing",
                    "Quick Memo" to "To:\nFrom:\nSubject:\n\nSummary:\n",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                    items(templates) { (label, body) ->
                        FilterChip(
                            selected = noteTitle == label,
                            onClick = {
                                noteTitle = label
                                noteBody = body
                                haptics.performLightTick()
                            },
                            label = { Text(label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    trailingIcon = {
                        com.example.ui.components.VoiceToTextMicButton(
                            onResult = { spoken -> noteTitle = spoken },
                            testTag = "quick_notes_title_mic_btn",
                            prompt = "Speak document title…",
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_notes_title_input"),
                )

                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    label = { Text("Note Content") },
                    placeholder = { Text("Write, dictate, or paste notes, lists, or study points here…") },
                    trailingIcon = {
                        com.example.ui.components.VoiceToTextMicButton(
                            onResult = { spoken ->
                                noteBody = if (noteBody.isBlank()) spoken else "$noteBody\n$spoken"
                            },
                            testTag = "quick_notes_body_mic_btn",
                            prompt = "Dictate note content…",
                        )
                    },
                    minLines = 8,
                    maxLines = 16,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_notes_body_input"),
                )

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "PDF Creation Notice",
                        message = errorMessage!!,
                        onRetry = { errorMessage = null },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                Button(
                    onClick = {
                        if (noteBody.isBlank()) {
                            errorMessage = "Enter some note content before creating a PDF."
                            return@Button
                        }
                        scope.launch {
                            isBuilding = true
                            errorMessage = null
                            try {
                                val res = PdfProcessingEngine.textOrDocumentToPdf(
                                    context = context,
                                    toolId = "txt_to_pdf",
                                    title = noteTitle.ifBlank { "Fasynq Quick Notes" },
                                    rawText = noteBody,
                                    sourceUri = null,
                                )
                                val outPdf = res.outputFile
                                outputPdf = outPdf
                                haptics.performProcessingComplete()
                                val sizeStr = outPdf?.let { FileExportHelper.formatFileSize(it.length()) } ?: "Ready"
                                statusBanner = "PDF ready (${res.pageCount} page(s) · $sizeStr)"
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (t: Throwable) {
                                errorMessage = t.localizedMessage ?: "Could not generate PDF."
                            } finally {
                                isBuilding = false
                            }
                        }
                    },
                    enabled = !isBuilding,
                    shape = StudioGrid.ShapeMd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("quick_notes_generate_btn"),
                ) {
                    if (isBuilding) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Generating A4 PDF…")
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create PDF Document")
                    }
                }

                if (outputPdf != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Button(
                            onClick = {
                                val file = outputPdf ?: return@Button
                                scope.launch {
                                    val safeTitle = noteTitle.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Fasynq_Note" }
                                    val saved = withContext(Dispatchers.IO) {
                                        FileExportHelper.saveFileToDevice(context, file, "application/pdf", "$safeTitle.pdf")
                                    }
                                    saved.onSuccess { statusBanner = it; haptics.performProcessingComplete() }
                                        .onFailure { errorMessage = it.localizedMessage }
                                }
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(StudioGrid.PrimaryButtonHeight)
                                .testTag("quick_notes_save_btn"),
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                        EasyShareActionButton(
                            onClick = { showEasyShare = true },
                            modifier = Modifier.weight(1f),
                            testTag = "quick_notes_easy_share_btn",
                        )
                    }

                    NextActionChainSection(
                        actions = listOf(
                            NextChainAction("compress_pdf", "Compress PDF", "Reduce size", Icons.Rounded.Compress),
                            NextChainAction("password_protect_pdf", "Protect PDF", "Add password", Icons.Rounded.Lock),
                            NextChainAction("add_watermark", "Watermark", "Brand pages", Icons.Rounded.WaterDrop),
                        ),
                        onSelectTool = onChainToTool,
                    )
                }

                if (!statusBanner.isNullOrBlank()) {
                    StatusSuccessBanner(statusBanner!!)
                }
                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}

// =============================================================================
// 3. QUICK CALCULATOR (STANDARD + DOCUMENT DPI / KB HELPER)
// =============================================================================
@Composable
fun QuickCalculatorScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)

    var expression by remember { mutableStateOf("") }
    var displayResult by remember { mutableStateOf("0") }
    var history by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeTab by remember { mutableStateOf(0) } // 0=Calc, 1=GST & %, 2=EMI, 3=Converters

    // GST & Discount State
    var gstAmountInput by remember { mutableStateOf("1000") }
    var gstRatePercent by remember { mutableStateOf(18.0) }
    var gstInclusive by remember { mutableStateOf(false) }
    var gstInterState by remember { mutableStateOf(false) }
    var discMrpInput by remember { mutableStateOf("999") }
    var discPctInput by remember { mutableStateOf("20") }

    // EMI State
    var emiPrincipalInput by remember { mutableStateOf("500000") }
    var emiRateInput by remember { mutableStateOf("9.5") }
    var emiMonthsInput by remember { mutableStateOf("60") }

    // Unit Converter State
    var mmInput by remember { mutableStateOf("35") }
    var dpiInput by remember { mutableStateOf("300") }
    var mbInput by remember { mutableStateOf("2") }
    var unitCategory by remember { mutableStateOf("Length") } // Length, Weight, Temp
    var unitInputVal by remember { mutableStateOf("10") }
    var unitFrom by remember { mutableStateOf("cm") }
    var unitTo by remember { mutableStateOf("in") }

    BackHandler { onBack() }

    fun evaluateNow(commitHistory: Boolean = false) {
        val evaluated = evaluateSafeExpression(expression)
        if (evaluated != null) {
            val formatted = DecimalFormat("#,##0.######").format(evaluated)
            displayResult = formatted
            if (commitHistory && expression.isNotBlank()) {
                history = (listOf("$expression = $formatted") + history).take(8)
                expression = formatted.replace(",", "")
            }
        } else if (commitHistory) {
            displayResult = "Error"
        }
    }

    fun appendToken(token: String) {
        haptics.performLightTick()
        expression += token
        evaluateSafeExpression(expression)?.let {
            displayResult = DecimalFormat("#,##0.######").format(it)
        }
    }

    fun copyString(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        haptics.performLightTick()
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("quick_calculator_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.ScreenVertical),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                UtilityHeader(
                    title = "Calculator & Finance",
                    subtitle = "Math, GST tax, EMI, discounts & unit converters",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onBack = onBack,
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    val tabs = listOf("Calculator", "GST & %", "EMI Loan", "Converters")
                    items(tabs.indices.toList()) { idx ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            label = { Text(tabs[idx], maxLines = 1, softWrap = false) },
                            leadingIcon = if (idx == 0) {
                                { Icon(Icons.Rounded.Calculate, null, Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("calc_mode_tab_$idx"),
                        )
                    }
                }

                when (activeTab) {
                    0 -> {
                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(StudioGlass.cardBrush(accentHighlight = true))
                                    .padding(StudioGrid.Space16),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            ) {
                                Text(
                                    text = expression.ifBlank { "0" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = displayResult,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("calculator_display_result"),
                                )
                                TextButton(onClick = { copyString("Calculator Result", displayResult) }) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy Result")
                                }
                            }
                        }

                        val rows = listOf(
                            listOf("C", "(", ")", "÷"),
                            listOf("7", "8", "9", "×"),
                            listOf("4", "5", "6", "-"),
                            listOf("1", "2", "3", "+"),
                            listOf("%", "0", ".", "="),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                            rows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                ) {
                                    row.forEach { key ->
                                        val isAction = key in setOf("÷", "×", "-", "+", "=", "%")
                                        val isEquals = key == "="
                                        Surface(
                                            shape = StudioGrid.ShapeMd,
                                            color = when {
                                                isEquals -> MaterialTheme.colorScheme.primary
                                                key == "C" -> MaterialTheme.colorScheme.errorContainer
                                                isAction -> MaterialTheme.colorScheme.primaryContainer
                                                else -> StudioGlass.glassContainerColor()
                                            },
                                            border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(StudioGrid.ShapeMd)
                                                .clickable {
                                                    when (key) {
                                                        "C" -> {
                                                            expression = ""
                                                            displayResult = "0"
                                                            haptics.performLightTick()
                                                        }
                                                        "=" -> {
                                                            haptics.performButtonPress()
                                                            evaluateNow(commitHistory = true)
                                                        }
                                                        "%" -> appendToken("/100")
                                                        "×" -> appendToken("*")
                                                        "÷" -> appendToken("/")
                                                        else -> appendToken(key)
                                                    }
                                                }
                                                .testTag("calc_key_$key"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = when {
                                                        isEquals -> MaterialTheme.colorScheme.onPrimary
                                                        key == "C" -> MaterialTheme.colorScheme.onErrorContainer
                                                        isAction -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (expression.isNotEmpty()) {
                                        expression = expression.dropLast(1)
                                        evaluateSafeExpression(expression)?.let {
                                            displayResult = DecimalFormat("#,##0.######").format(it)
                                        } ?: run { if (expression.isEmpty()) displayResult = "0" }
                                    }
                                },
                                shape = StudioGrid.ShapeMd,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Backspace")
                            }
                        }

                        if (history.isNotEmpty()) {
                            Surface(
                                shape = StudioGrid.ShapeMd,
                                color = StudioGlass.glassContainerColor(),
                                border = StudioGlass.cardBorder(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(StudioGrid.CardPadding),
                                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Recent Calculations", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                        TextButton(onClick = { history = emptyList() }) { Text("Clear") }
                                    }
                                    history.forEach { item ->
                                        Text(item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val gstRes = CalculatorMath.calculateGst(
                            amount = gstAmountInput.toDoubleOrNull() ?: 0.0,
                            ratePercent = gstRatePercent,
                            inclusive = gstInclusive,
                        )
                        val moneyFmt = DecimalFormat("#,##0.00")

                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Text("India GST Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = gstAmountInput,
                                    onValueChange = { gstAmountInput = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text(if (gstInclusive) "Total Amount (GST Included ₹)" else "Base Amount (Excluding GST ₹)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(3.0, 5.0, 12.0, 18.0, 28.0)) { slab ->
                                        FilterChip(
                                            selected = gstRatePercent == slab,
                                            onClick = { gstRatePercent = slab },
                                            label = { Text("${slab.toInt()}% GST") },
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !gstInclusive,
                                        onClick = { gstInclusive = false },
                                        label = { Text("Add GST (+)") },
                                        modifier = Modifier.weight(1f),
                                    )
                                    FilterChip(
                                        selected = gstInclusive,
                                        onClick = { gstInclusive = true },
                                        label = { Text("Remove GST (-)") },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !gstInterState,
                                        onClick = { gstInterState = false },
                                        label = { Text("CGST + SGST") },
                                        modifier = Modifier.weight(1f),
                                    )
                                    FilterChip(
                                        selected = gstInterState,
                                        onClick = { gstInterState = true },
                                        label = { Text("IGST") },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    text = "Net Amount: ₹${moneyFmt.format(gstRes.netAmount)}\n" +
                                        if (gstInterState) {
                                            "IGST (${gstRatePercent.toInt()}%): ₹${moneyFmt.format(gstRes.igstAmount)}\n"
                                        } else {
                                            val halfPct = if (gstRatePercent % 2.0 == 0.0) "${(gstRatePercent / 2).toInt()}%" else "${gstRatePercent / 2}%"
                                            "CGST ($halfPct): ₹${moneyFmt.format(gstRes.cgstAmount)} · SGST ($halfPct): ₹${moneyFmt.format(gstRes.sgstAmount)}\n"
                                        } +
                                        "Total Payable: ₹${moneyFmt.format(gstRes.totalAmount)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                OutlinedButton(
                                    onClick = {
                                        copyString(
                                            "GST Breakdown",
                                            "Net ₹${moneyFmt.format(gstRes.netAmount)} + GST ₹${moneyFmt.format(gstRes.gstAmount)} = Total ₹${moneyFmt.format(gstRes.totalAmount)}",
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy GST Summary")
                                }
                            }
                        }

                        // Discount Calculator Card
                        val mrp = discMrpInput.toDoubleOrNull() ?: 0.0
                        val offPct = (discPctInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                        val saved = CalculatorMath.round2(mrp * (offPct / 100.0))
                        val finalPrice = CalculatorMath.round2((mrp - saved).coerceAtLeast(0.0))
                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Text("Discount & Savings Calculator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = discMrpInput,
                                        onValueChange = { discMrpInput = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = { Text("MRP (₹)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = discPctInput,
                                        onValueChange = { discPctInput = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = { Text("Discount (%)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    text = "Final Price: ₹${moneyFmt.format(finalPrice)} · You Save: ₹${moneyFmt.format(saved)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    2 -> {
                        val principal = emiPrincipalInput.toDoubleOrNull() ?: 0.0
                        val rate = emiRateInput.toDoubleOrNull() ?: 0.0
                        val months = emiMonthsInput.toIntOrNull()?.coerceIn(1, 480) ?: 12
                        val emiRes = CalculatorMath.calculateEmi(principal, rate, months)
                        val moneyFmt = DecimalFormat("#,##0.00")

                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Text("Loan EMI & Interest Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = emiPrincipalInput,
                                    onValueChange = { emiPrincipalInput = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Loan Principal (₹)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = emiRateInput,
                                        onValueChange = { emiRateInput = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = { Text("Interest % p.a.") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = emiMonthsInput,
                                        onValueChange = { emiMonthsInput = it.filter(Char::isDigit) },
                                        label = { Text("Months") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    text = "Monthly EMI: ₹${moneyFmt.format(emiRes.monthlyEmi)}\n" +
                                        "Total Interest: ₹${moneyFmt.format(emiRes.totalInterest)}\n" +
                                        "Total Payable: ₹${moneyFmt.format(emiRes.totalPayable)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                OutlinedButton(
                                    onClick = {
                                        copyString(
                                            "EMI Result",
                                            "EMI ₹${moneyFmt.format(emiRes.monthlyEmi)}/mo for $months mo | Total ₹${moneyFmt.format(emiRes.totalPayable)}",
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy EMI Schedule")
                                }
                            }
                        }
                    }

                    else -> {
                        val unitMap = mapOf(
                            "Length" to listOf("mm", "cm", "in", "ft", "m", "km"),
                            "Weight" to listOf("mg", "g", "kg", "oz", "lb"),
                            "Temp" to listOf("°C", "°F", "K"),
                        )
                        val units = unitMap[unitCategory] ?: listOf("cm", "in")
                        val rawVal = unitInputVal.toDoubleOrNull() ?: 0.0
                        val converted = when (unitCategory) {
                            "Weight" -> CalculatorMath.convertWeightGrams(rawVal, unitFrom, unitTo)
                            "Temp" -> CalculatorMath.convertTemperature(rawVal, unitFrom, unitTo)
                            else -> CalculatorMath.convertLengthMeters(rawVal, unitFrom, unitTo)
                        }
                        val convText = DecimalFormat("#,##0.####").format(converted)

                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Text("Unit Converter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Length", "Weight", "Temp").forEach { cat ->
                                        FilterChip(
                                            selected = unitCategory == cat,
                                            onClick = {
                                                unitCategory = cat
                                                val list = unitMap[cat].orEmpty()
                                                unitFrom = list.firstOrNull().orEmpty()
                                                unitTo = list.getOrNull(1) ?: unitFrom
                                            },
                                            label = { Text(cat) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = unitInputVal,
                                    onValueChange = { unitInputVal = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                                    label = { Text("Value ($unitFrom)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text("From:", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(units) { u ->
                                        FilterChip(selected = unitFrom == u, onClick = { unitFrom = u }, label = { Text(u) })
                                    }
                                }
                                Text("To:", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(units) { u ->
                                        FilterChip(selected = unitTo == u, onClick = { unitTo = u }, label = { Text(u) })
                                    }
                                }
                                Text(
                                    text = "$unitInputVal $unitFrom = $convText $unitTo",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Text("Print mm to Pixels & MB to KB", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                    OutlinedTextField(
                                        value = mmInput,
                                        onValueChange = { mmInput = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = { Text("Millimeters (mm)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = dpiInput,
                                        onValueChange = { dpiInput = it.filter(Char::isDigit) },
                                        label = { Text("DPI") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                val mmVal = mmInput.toDoubleOrNull() ?: 0.0
                                val dpiVal = dpiInput.toDoubleOrNull() ?: 300.0
                                val pxVal = ((mmVal / 25.4) * dpiVal).toInt()
                                Text(
                                    text = "Print Width: $pxVal px (at ${dpiVal.toInt()} DPI)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                OutlinedTextField(
                                    value = mbInput,
                                    onValueChange = { mbInput = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("File Size in MB") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val mbVal = mbInput.toDoubleOrNull() ?: 0.0
                                val kbVal = (mbVal * 1024.0).toInt()
                                Text(
                                    text = "$mbVal MB = $kbVal KB",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}

@Composable
private fun UtilityHeader(
    title: String,
    subtitle: String,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)?,
    onBack: () -> Unit,
) {
    GlassmorphicTopBar(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        favoriteContentDescription = "Save tool",
    )
}

@Composable
private fun StatusSuccessBanner(message: String) {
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
            Text(message, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * Clean recursive-descent arithmetic parser supporting +, -, *, /, parentheses, and decimals.
 */
private class SafeExprParser(private val expr: String) {
    private var pos = 0

    private fun peek(): Char? = if (pos < expr.length) expr[pos] else null

    fun parse(): Double? {
        val ans = parseExpr()
        return if (pos != expr.length || ans.isNaN() || ans.isInfinite()) null else ans
    }

    private fun parseExpr(): Double {
        var v = parseTerm()
        while (peek() == '+' || peek() == '-') {
            val op = expr[pos++]
            val rhs = parseTerm()
            v = if (op == '+') v + rhs else v - rhs
        }
        return v
    }

    private fun parseTerm(): Double {
        var v = parseFactor()
        while (peek() == '*' || peek() == '/') {
            val op = expr[pos++]
            val rhs = parseFactor()
            v = if (op == '*') v * rhs else {
                if (rhs == 0.0) throw ArithmeticException("Divide by zero")
                v / rhs
            }
        }
        return v
    }

    private fun parseFactor(): Double {
        if (peek() == '+') {
            pos++
            return parseFactor()
        }
        if (peek() == '-') {
            pos++
            return -parseFactor()
        }
        if (peek() == '(') {
            pos++
            val v = parseExpr()
            if (peek() == ')') pos++
            return v
        }
        val start = pos
        while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
        if (start == pos) throw IllegalArgumentException("Unexpected token")
        return expr.substring(start, pos).toDouble()
    }
}

private fun evaluateSafeExpression(raw: String): Double? {
    val expr = raw.replace(" ", "")
    if (expr.isEmpty()) return null
    return runCatching { SafeExprParser(expr).parse() }.getOrNull()
}
