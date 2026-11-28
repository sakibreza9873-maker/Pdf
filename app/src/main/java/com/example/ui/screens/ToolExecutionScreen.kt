package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace
import com.example.engine.AiPdfEngine
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.PdfProcessingEngine
import com.example.ui.components.AdvancedOptionsPanel
import com.example.ui.components.DiscardDraftDialog
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.LiveBeforeAfterComparisonCard
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.components.NextActionChainSection
import com.example.ui.components.NextChainAction
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.UploadedDocumentsPreviewStrip
import com.example.ui.components.rememberPdfDocumentPicker
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private data class ChatEntry(
    val isUser: Boolean,
    val text: String,
)

@Composable
fun ToolExecutionScreen(
    tool: ToolDefinition,
    prefs: AppLocalPreferences,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onChainToTool: (String) -> Unit = {},
    onBack: () -> Unit,
    onReportIssue: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHapticFeedbackManager(enabled = prefs.hapticFeedback)
    val isHindi = prefs.language == "HI"

    // On-demand lazy modules for instant launch speed on low-to-mid-end devices
    val aiEngineLazy = remember(tool.id) { lazy { AiPdfEngine() } }

    // Lazy Text-to-Speech initialized ONLY when user taps Read Aloud
    var ttsInstance by remember(tool.id) { mutableStateOf<TextToSpeech?>(null) }
    var isSpeaking by remember(tool.id) { mutableStateOf(false) }

    fun toggleReadAloud(textToSpeak: String) {
        val clean = textToSpeak.trim().take(3800)
        if (clean.isEmpty()) return
        val existing = ttsInstance
        if (isSpeaking && existing != null) {
            existing.stop()
            isSpeaking = false
            return
        }
        if (existing != null) {
            existing.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "everytool_tts")
            isSpeaking = true
        } else {
            var created: TextToSpeech? = null
            created = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    created?.language = if (isHindi) Locale("hi", "IN") else Locale.US
                    created?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "everytool_tts")
                    isSpeaking = true
                }
            }
            ttsInstance = created
        }
    }

    // Selected input state
    var selectedUris by remember(tool.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var overlayImageUri by remember(tool.id) { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    // Configuration states
    var qualityPreset by remember(tool.id) { mutableStateOf(prefs.defaultPdfQuality) }
    var customQuality by remember(tool.id) { mutableIntStateOf(75) }
    var pageSize by remember(tool.id) { mutableStateOf("A4") }
    var addMargins by remember(tool.id) { mutableStateOf(true) }
    var pageRangeExpr by remember(tool.id) { mutableStateOf("") }
    var rotationDegrees by remember(tool.id) { mutableIntStateOf(90) }
    var targetFormat by remember(tool.id) {
        mutableStateOf(
            when {
                tool.id.endsWith("png") -> "PNG"
                tool.id.endsWith("webp") -> "WEBP"
                tool.id.endsWith("jpg") -> "JPG"
                else -> prefs.defaultImageFormat
            },
        )
    }
    var docTitle by remember(tool.id) { mutableStateOf("") }
    var textOrUrlInput by remember(tool.id) { mutableStateOf("") }
    var overlayText by remember(tool.id) { mutableStateOf("") }
    var stampLabel by remember(tool.id) { mutableStateOf("APPROVED") }
    var headerText by remember(tool.id) { mutableStateOf("") }
    var footerText by remember(tool.id) { mutableStateOf("") }
    var shapeType by remember(tool.id) { mutableStateOf("RECTANGLE") }
    var cropMarginPct by remember(tool.id) { mutableFloatStateOf(0.08f) }
    var pageTintHex by remember(tool.id) { mutableStateOf("#FEF3C7") }
    var redactPositionPct by remember(tool.id) { mutableFloatStateOf(0.24f) }
    var passwordInput by remember(tool.id) { mutableStateOf("") }
    var newPasswordInput by remember(tool.id) { mutableStateOf("") }
    var scanMode by remember(tool.id) { mutableStateOf(if (tool.id == "remove_scan_noise") "DENOISE" else "ENHANCE") }
    var scanAutoCrop by remember(tool.id) { mutableStateOf(true) }
    var scanDeskewDeg by remember(tool.id) { mutableFloatStateOf(0f) }
    var resizePercent by remember(tool.id) { mutableIntStateOf(75) }
    var cropAspect by remember(tool.id) { mutableStateOf("1:1") }
    var brightness by remember(tool.id) { mutableFloatStateOf(0f) }
    var contrast by remember(tool.id) { mutableFloatStateOf(1f) }
    var saturation by remember(tool.id) { mutableFloatStateOf(1f) }
    var flipH by remember(tool.id) { mutableStateOf(false) }
    var aiTargetLang by remember(tool.id) { mutableStateOf("Hindi") }
    var aiCustomPrompt by remember(tool.id) { mutableStateOf("") }
    var findQuery by remember(tool.id) { mutableStateOf("") }
    var replaceQuery by remember(tool.id) { mutableStateOf("") }

    // Reader controls
    var readerDarkMode by remember(tool.id) { mutableStateOf(tool.id == "pdf_dark_mode") }
    var readerZoom by remember(tool.id) { mutableFloatStateOf(1f) }
    var readerSinglePage by remember(tool.id) { mutableStateOf(tool.id in setOf("pdf_single_page", "presentation_mode", "pdf_page_nav")) }
    var readerTwoPage by remember(tool.id) { mutableStateOf(tool.id == "pdf_two_page") }
    var readerCurrentPage by remember(tool.id) { mutableIntStateOf(0) }

    // AI Consent & Multi-turn Chat (explicit consent before first AI run; clear on-device vs online badge)
    var aiConsentGranted by remember(tool.id) {
        mutableStateOf(tool.executionKind != ToolExecutionKind.AI_PDF_TOOL && tool.privacy != ProcessingPrivacy.ONLINE_AI)
    }
    var showAiConsentDialog by remember(tool.id) { mutableStateOf(false) }
    var chatMessages by remember(tool.id) { mutableStateOf<List<ChatEntry>>(emptyList()) }
    var chatDraft by remember(tool.id) { mutableStateOf("") }

    // Execution & Result state
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successBanner by remember { mutableStateOf<String?>(null) }

    var resultFile by remember(tool.id) { mutableStateOf<File?>(null) }
    var resultAdditionalFiles by remember(tool.id) { mutableStateOf<List<File>>(emptyList()) }
    var resultMime by remember(tool.id) { mutableStateOf("application/pdf") }
    var resultPreviews by remember(tool.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var resultSummary by remember(tool.id) { mutableStateOf("") }
    var resultTextOutput by remember(tool.id) { mutableStateOf("") }
    var resultBeforeBytes by remember(tool.id) { mutableStateOf(0L) }
    var showEasyShareSheet by remember(tool.id) { mutableStateOf(false) }
    var activeSmartPreset by remember(tool.id) { mutableStateOf("Balanced") }

    DisposableEffect(tool.id) {
        onDispose {
            activeJob?.cancel()
            ttsInstance?.stop()
            ttsInstance?.shutdown()
            ttsInstance = null
            resultPreviews.forEach { bmp -> if (!bmp.isRecycled) bmp.recycle() }
            PdfProcessingEngine.cleanupStaleToolTempFiles(context.applicationContext)
        }
    }

    val isTextOcrTool = tool.id in setOf("ocr_pdf", "image_to_text", "extract_text", "searchable_pdf", "handwriting_recognition", "table_extraction")
    val expectsImages = (tool.executionKind in setOf(
        ToolExecutionKind.IMAGE_TO_PDF,
        ToolExecutionKind.IMAGE_UTILITY_OP,
    ) || (tool.executionKind == ToolExecutionKind.PDF_SCANNER_OCR && !isTextOcrTool) || tool.id == "image_to_text") && tool.id != "combine_pdf_images"

    val rewardedGate = rememberRewardedInputGate()

    // Zero-permission Pickers (Android Photo Picker + SAF OpenDocument)
    val overlayImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            overlayImageUri = uri
            errorMessage = null
        }
    }
    val singleImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUris = listOf(uri)
            errorMessage = null
        }
    }
    val multiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            errorMessage = null
        }
    }
    val pdfGetContentPicker = rememberPdfDocumentPicker { uri ->
        selectedUris = if (tool.allowsMultiFile) {
            (selectedUris + uri).distinct()
        } else {
            listOf(uri)
        }
        errorMessage = null
    }
    val singleDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUris = listOf(uri)
            errorMessage = null
        }
    }
    val multiDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            errorMessage = null
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingCameraFile
        if (ok && f != null && f.exists() && f.length() > 0) {
            selectedUris = selectedUris + Uri.fromFile(f)
            errorMessage = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val f = FileExportHelper.createTempFile(context, "scan_cam", "jpg")
            pendingCameraFile = f
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            takePictureLauncher.launch(uri)
        } else {
            errorMessage = "Camera permission denied. Choose images from Gallery instead."
        }
    }

    fun launchFileSelection() {
        if (expectsImages && tool.id != "combine_pdf_images") {
            if (tool.allowsMultiFile) {
                multiImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                singleImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        } else {
            val usesPurePdfMime = tool.executionKind !in setOf(
                ToolExecutionKind.DOC_TEXT_TO_PDF,
                ToolExecutionKind.WEB_URL_TO_PDF,
                ToolExecutionKind.PDF_SECURITY_OPS,
                ToolExecutionKind.PDF_SCANNER_OCR,
            ) && tool.id != "combine_pdf_images"

            if (!tool.allowsMultiFile && usesPurePdfMime) {
                pdfGetContentPicker()
            } else {
                val mimeTypes = when (tool.executionKind) {
                    ToolExecutionKind.DOC_TEXT_TO_PDF, ToolExecutionKind.WEB_URL_TO_PDF -> arrayOf("*/*")
                    ToolExecutionKind.PDF_SECURITY_OPS -> arrayOf("application/pdf", "application/octet-stream", "*/*")
                    ToolExecutionKind.PDF_SCANNER_OCR -> arrayOf("application/pdf", "image/*")
                    else -> if (tool.id == "combine_pdf_images") arrayOf("application/pdf", "image/*") else arrayOf("application/pdf")
                }
                if (tool.allowsMultiFile) {
                    multiDocPicker.launch(mimeTypes)
                } else {
                    singleDocPicker.launch(mimeTypes)
                }
            }
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val f = FileExportHelper.createTempFile(context, "scan_cam", "jpg")
            pendingCameraFile = f
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun executeToolAction(bypassConsent: Boolean = false) {
        if ((tool.privacy == ProcessingPrivacy.ONLINE_AI || tool.executionKind == ToolExecutionKind.AI_PDF_TOOL) &&
            !aiConsentGranted && !bypassConsent
        ) {
            showAiConsentDialog = true
            return
        }

        activeJob?.cancel()
        errorMessage = null
        successBanner = null
        resultAdditionalFiles = emptyList()
        resultBeforeBytes = selectedUris.sumOf { FileExportHelper.getFileSizeBytes(context, it) }
        isProcessing = true
        progress = 0.1f
        statusText = if (selectedUris.size > 1) {
            "Batch queue: processing ${selectedUris.size} files…"
        } else {
            "Starting ${tool.name}…"
        }

        activeJob = scope.launch {
            try {
                when (tool.executionKind) {
                    ToolExecutionKind.IMAGE_TO_PDF -> {
                        val res = PdfProcessingEngine.imagesToPdf(
                            context = context,
                            imageUris = selectedUris,
                            quality = customQuality,
                            pageSize = pageSize,
                            addMargins = addMargins,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultAdditionalFiles = res.additionalFiles
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                    }

                    ToolExecutionKind.DOC_TEXT_TO_PDF, ToolExecutionKind.WEB_URL_TO_PDF -> {
                        val res = PdfProcessingEngine.textOrDocumentToPdf(
                            context = context,
                            toolId = tool.id,
                            title = docTitle.ifBlank { tool.name },
                            rawText = textOrUrlInput,
                            sourceUri = selectedUris.firstOrNull(),
                            urlInput = textOrUrlInput,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                    }

                    ToolExecutionKind.PDF_TO_IMAGE -> {
                        require(selectedUris.isNotEmpty()) { "Select a PDF file first." }
                        val res = PdfProcessingEngine.pdfToImages(
                            context = context,
                            pdfUri = selectedUris.first(),
                            format = targetFormat,
                            quality = customQuality,
                            pageRangeExpr = pageRangeExpr,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultAdditionalFiles = res.additionalFiles
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                    }

                    ToolExecutionKind.PDF_TO_DOCUMENT -> {
                        require(selectedUris.isNotEmpty()) { "Select a PDF file first." }
                        val res = PdfProcessingEngine.pdfToTextOrDocument(
                            context = context,
                            pdfUri = selectedUris.first(),
                            toolId = tool.id,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                        resultTextOutput = res.extractedText
                    }

                    ToolExecutionKind.PDF_COMPRESS_OPT -> {
                        require(selectedUris.isNotEmpty()) { "Select a PDF file to optimize." }
                        val res = PdfProcessingEngine.compressOrOptimizePdf(
                            context = context,
                            pdfUri = selectedUris.first(),
                            toolId = tool.id,
                            qualityLevel = qualityPreset,
                            customQuality = customQuality,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                    }

                    ToolExecutionKind.PDF_PAGE_OPS -> {
                        val res = PdfProcessingEngine.managePdfPages(
                            context = context,
                            uris = selectedUris,
                            toolId = tool.id,
                            pageRangeExpr = pageRangeExpr,
                            rotationDegrees = rotationDegrees,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultAdditionalFiles = res.additionalFiles
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                        if (res.extractedText.isNotBlank()) resultTextOutput = res.extractedText
                    }

                    ToolExecutionKind.PDF_EDIT_OVERLAY, ToolExecutionKind.PDF_FORMS_OPS -> {
                        if (selectedUris.isEmpty() && tool.id in setOf("create_pdf_forms", "create_fillable_pdf")) {
                            val formTemplate = buildString {
                                appendLine(docTitle.ifBlank { "Fasynq Fillable Form" })
                                appendLine()
                                appendLine("Full Name: ________________________________________")
                                appendLine("Email Address: ____________________________________")
                                appendLine("Date: ____ / ____ / ________")
                                appendLine("[ ] Option A    [ ] Option B    [ ] Option C")
                                appendLine()
                                appendLine("Notes / Responses:")
                                appendLine(overlayText.ifBlank { "___________________________________________________" })
                                appendLine()
                                appendLine("Authorized Signature: _____________________________")
                            }
                            val res = PdfProcessingEngine.textOrDocumentToPdf(
                                context = context,
                                toolId = "txt_to_pdf",
                                title = docTitle.ifBlank { "Fasynq Form" },
                                rawText = formTemplate,
                                sourceUri = null,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                        } else {
                            require(selectedUris.isNotEmpty()) { "Select a PDF file first." }
                            val tint = if (tool.id in setOf("change_page_bg", "change_page_color", "add_background")) {
                                AndroidColor.parseColor(pageTintHex)
                            } else null
                            val res = PdfProcessingEngine.editOrAnnotatePdf(
                                context = context,
                                pdfUri = selectedUris.first(),
                                toolId = tool.id,
                                overlayText = overlayText,
                                stampText = stampLabel,
                                headerText = headerText,
                                footerText = footerText,
                                pageTintColor = tint,
                                cropMarginPct = cropMarginPct,
                                shapeType = shapeType,
                                overlayImageUri = overlayImageUri,
                                redactPositionPct = redactPositionPct,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                            if (res.extractedText.isNotBlank()) resultTextOutput = res.extractedText
                        }
                    }

                    ToolExecutionKind.PDF_SECURITY_OPS -> {
                        require(selectedUris.isNotEmpty()) { "Select a PDF file first." }
                        if (tool.id in setOf("password_protect_pdf", "encrypt_pdf", "unlock_pdf", "decrypt_pdf", "change_password")) {
                            val res = PdfProcessingEngine.protectOrDecryptPdf(
                                context = context,
                                pdfUri = selectedUris.first(),
                                toolId = tool.id,
                                password = passwordInput,
                                newPassword = newPasswordInput,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                        } else if (tool.id == "verify_digital_signature") {
                            val res = PdfProcessingEngine.validateAndRepairPdf(context, selectedUris, tool.id) { p, s ->
                                progress = p; statusText = s
                            }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                            resultTextOutput = res.extractedText
                        } else {
                            val res = PdfProcessingEngine.editOrAnnotatePdf(
                                context = context,
                                pdfUri = selectedUris.first(),
                                toolId = tool.id,
                                overlayText = overlayText.ifBlank { "Verified Signature" },
                                redactPositionPct = redactPositionPct,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                        }
                    }

                    ToolExecutionKind.PDF_SCANNER_OCR -> {
                        if (isTextOcrTool) {
                            require(selectedUris.isNotEmpty()) { "Select or capture a document photo or PDF first." }
                            resultTextOutput = ""
                            statusText = "Extracting text locally on-device…"
                            progress = 0.45f
                            aiEngineLazy.value.streamDocumentAnalysis(
                                context = context,
                                toolId = tool.id,
                                toolName = tool.name,
                                uris = selectedUris,
                                userPrompt = aiCustomPrompt,
                                targetLanguage = aiTargetLang,
                            ).collect { partial ->
                                resultTextOutput = partial
                                progress = 0.85f
                            }
                            val ext = if (tool.id == "table_extraction") "md" else "txt"
                            val mime = if (tool.id == "table_extraction") "text/markdown" else "text/plain"
                            val outTxt = FileExportHelper.createTempFile(context, "everytool_${tool.id}", ext)
                            outTxt.writeText(resultTextOutput)
                            resultFile = outTxt
                            resultMime = mime
                            resultSummary = "On-device extraction complete (${resultTextOutput.length} characters · zero uploads)."
                        } else {
                            val res = PdfProcessingEngine.scanEnhanceToPdf(
                                context = context,
                                imageUris = selectedUris,
                                enhanceMode = scanMode,
                                autoCrop = scanAutoCrop,
                                deskewDegrees = if (tool.id == "deskew_scan") scanDeskewDeg else 0f,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                        }
                    }

                    ToolExecutionKind.PDF_READER_VIEWER -> {
                        require(selectedUris.isNotEmpty()) { "Select a PDF file to open." }
                        if (tool.id == "pdf_find_replace") {
                            val res = PdfProcessingEngine.findAndReplaceInPdf(
                                context = context,
                                pdfUri = selectedUris.first(),
                                findQuery = findQuery,
                                replaceWith = replaceQuery,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = res.previewBitmaps
                            resultSummary = res.summaryReport
                            resultTextOutput = res.extractedText
                        } else {
                            statusText = "Rendering PDF pages locally…"
                            progress = 0.4f
                            val copied = PdfProcessingEngine.copyUriToTempFile(context, selectedUris.first(), "pdf")
                            val (count, pages) = PdfProcessingEngine.renderPdfFilePages(
                                pdfFile = copied,
                                maxPages = 24,
                                targetWidth = 1000,
                                invertDark = readerDarkMode,
                            )
                            resultFile = copied
                            resultMime = "application/pdf"
                            resultPreviews = pages
                            readerCurrentPage = 0
                            resultSummary = "Loaded $count page(s) locally · ${FileExportHelper.formatFileSize(copied.length())}"
                            if (tool.id in setOf("read_aloud_pdf", "pdf_search_text")) {
                                val txtRes = PdfProcessingEngine.pdfToTextOrDocument(context, selectedUris.first(), "pdf_to_txt")
                                val fullTxt = txtRes.extractedText
                                if (tool.id == "pdf_search_text" && findQuery.isNotBlank()) {
                                    val matchingLines = fullTxt.lines().filter { it.contains(findQuery, ignoreCase = true) }
                                    resultTextOutput = if (matchingLines.isEmpty()) {
                                        "No matches found for \"$findQuery\" in embedded PDF text."
                                    } else {
                                        "Found ${matchingLines.size} matching line(s) for \"$findQuery\":\n\n" +
                                            matchingLines.take(40).joinToString("\n• ", prefix = "• ")
                                    }
                                    resultSummary = "Search complete: ${matchingLines.size} match(es) across $count page(s)."
                                } else {
                                    resultTextOutput = fullTxt
                                }
                            }
                            if (tool.id == "print_pdf") {
                                FileExportHelper.printPdfFile(context, copied, tool.name)
                            }
                        }
                    }

                    ToolExecutionKind.PDF_REPAIR_VALIDATE -> {
                        val res = PdfProcessingEngine.validateAndRepairPdf(
                            context = context,
                            uris = selectedUris,
                            toolId = tool.id,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultMime = res.mimeType
                        resultPreviews = res.previewBitmaps
                        resultSummary = res.summaryReport
                        if (res.extractedText.isNotBlank()) resultTextOutput = res.extractedText
                    }

                    ToolExecutionKind.AI_PDF_TOOL -> {
                        require(selectedUris.isNotEmpty()) { "Select a PDF document to analyze locally." }
                        resultTextOutput = ""
                        statusText = "Running on-device document intelligence…"
                        progress = 0.35f
                        aiEngineLazy.value.streamDocumentAnalysis(
                            context = context,
                            toolId = tool.id,
                            toolName = tool.name,
                            uris = selectedUris,
                            userPrompt = aiCustomPrompt,
                            targetLanguage = aiTargetLang,
                        ).collect { accumulated ->
                            resultTextOutput = accumulated
                            progress = 0.85f
                        }
                        val txtFile = FileExportHelper.createTempFile(context, "everytool_ai", "txt")
                        txtFile.writeText(resultTextOutput)
                        resultFile = txtFile
                        resultMime = "text/plain"
                        resultSummary = "On-device analysis finished (${resultTextOutput.length} chars · zero uploads)."
                    }

                    ToolExecutionKind.IMAGE_UTILITY_OP -> {
                        val res = ImageProcessingEngine.processImageUtility(
                            context = context,
                            uris = selectedUris,
                            toolId = tool.id,
                            quality = customQuality,
                            targetFormat = targetFormat,
                            resizePercent = resizePercent,
                            aspectRatio = cropAspect,
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation,
                            rotationDeg = rotationDegrees,
                            flipHorizontal = flipH,
                            overlayText = overlayText,
                        ) { p, s -> progress = p; statusText = s }
                        resultFile = res.outputFile
                        resultMime = res.mimeType
                        resultPreviews = listOfNotNull(res.previewBitmap)
                        resultSummary = res.summary
                    }

                    ToolExecutionKind.PG_REMOVER_STUDIO -> Unit
                }
                progress = 1f
                statusText = "Complete"
                haptics.performProcessingComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.performError()
                errorMessage = e.localizedMessage ?: "An unexpected error occurred while processing."
            } finally {
                isProcessing = false
            }
        }
    }

    fun sendAiChatTurn() {
        val question = chatDraft.trim()
        if (question.isEmpty()) return
        if (!aiConsentGranted) {
            showAiConsentDialog = true
            return
        }
        if (selectedUris.isEmpty()) {
            errorMessage = "Please select a PDF document first to chat with it."
            return
        }
        val isFirst = chatMessages.isEmpty()
        chatMessages = chatMessages + ChatEntry(isUser = true, text = question)
        chatDraft = ""
        isProcessing = true
        errorMessage = null

        scope.launch {
            try {
                val reply = aiEngineLazy.value.sendChatMessage(
                    context = context,
                    pdfUri = selectedUris.first(),
                    message = question,
                    isFirstTurn = isFirst,
                )
                chatMessages = chatMessages + ChatEntry(isUser = false, text = reply)
                haptics.performProcessingComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.performError()
                errorMessage = e.localizedMessage ?: "Local chat request failed."
            } finally {
                isProcessing = false
            }
        }
    }

    var showDiscardDialog by remember(tool.id) { mutableStateOf(false) }
    var isFocusReading by remember(tool.id) { mutableStateOf(false) }
    val hasUnsavedDraft = (
        selectedUris.isNotEmpty() ||
            textOrUrlInput.isNotBlank() ||
            overlayText.isNotBlank() ||
            resultFile != null
        ) && successBanner == null
    val requestBack = {
        when {
            isFocusReading -> isFocusReading = false
            hasUnsavedDraft -> showDiscardDialog = true
            else -> {
                activeJob?.cancel()
                onBack()
            }
        }
    }

    BackHandler {
        requestBack()
    }

    if (showDiscardDialog) {
        DiscardDraftDialog(
            title = "Discard current draft?",
            message = "Leaving ${tool.shortName} now will clear your selected files and unsaved output.",
            confirmLabel = "Discard",
            dismissLabel = "Keep Working",
            onConfirmDiscard = {
                showDiscardDialog = false
                activeJob?.cancel()
                onBack()
            },
            onKeepEditing = { showDiscardDialog = false },
        )
    }

    if (showAiConsentDialog) {
        AiPrivacyConsentDialog(
            toolName = tool.name,
            onAccept = {
                aiConsentGranted = true
                showAiConsentDialog = false
                if (tool.id == "ai_chat_pdf") {
                    if (chatDraft.isNotBlank()) sendAiChatTurn()
                } else {
                    executeToolAction(bypassConsent = true)
                }
            },
            onDecline = { showAiConsentDialog = false },
        )
    }

    if (showEasyShareSheet && resultFile != null && resultFile!!.exists()) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = resultFile!!,
                mimeType = resultMime,
                displayName = resultFile!!.name,
                summary = "${tool.name} · ${FileExportHelper.formatFileSize(resultFile!!.length())}",
            ),
            onDismiss = { showEasyShareSheet = false },
        )
    }

    Surface(
        modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize())
            .safeDrawingPadding(),
        color = Color.Transparent,
    ) {
        if (isFocusReading && tool.executionKind == ToolExecutionKind.PDF_READER_VIEWER && resultPreviews.isNotEmpty()) {
            val safeIdx = readerCurrentPage.coerceIn(0, resultPreviews.lastIndex)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("pdf_focus_reader_canvas"),
            ) {
                if (readerSinglePage) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = StudioGrid.Space12, vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = resultPreviews[safeIdx].asImageBitmap(),
                            contentDescription = "PDF Page ${safeIdx + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(StudioGrid.ShapeMd)
                                .graphicsLayer(scaleX = readerZoom, scaleY = readerZoom),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = StudioGrid.Space12,
                                end = StudioGrid.Space12,
                                top = 64.dp,
                                bottom = 96.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        resultPreviews.forEachIndexed { idx, bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF Page ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(StudioGrid.ShapeSm)
                                    .graphicsLayer(scaleX = readerZoom, scaleY = readerZoom),
                            )
                        }
                    }
                }

                // Minimal Top Bar
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                    shape = StudioGrid.ShapeMd,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (readerSinglePage) {
                                "${tool.shortName} · Page ${safeIdx + 1}/${resultPreviews.size}"
                            } else {
                                "${tool.shortName} · ${resultPreviews.size} Pages"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { isFocusReading = false },
                            modifier = Modifier
                                .heightIn(min = StudioGrid.MinTapTarget)
                                .testTag("pdf_exit_focus_reader_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit focus reader",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(StudioGrid.Space4))
                            Text("Exit Focus")
                        }
                    }
                }

                // Minimal Thumb-Friendly Bottom Control Bar
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space12),
                    shape = StudioGrid.ShapeMd,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            Text(
                                text = "Zoom ${(readerZoom * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = readerZoom,
                                onValueChange = { readerZoom = it },
                                valueRange = 1f..2.5f,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (readerSinglePage && resultPreviews.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = { if (readerCurrentPage > 0) readerCurrentPage-- },
                                    enabled = readerCurrentPage > 0,
                                ) {
                                    Text("Previous")
                                }
                                Text(
                                    text = "Page ${safeIdx + 1} / ${resultPreviews.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                TextButton(
                                    onClick = { if (readerCurrentPage < resultPreviews.lastIndex) readerCurrentPage++ },
                                    enabled = readerCurrentPage < resultPreviews.lastIndex,
                                ) {
                                    Text("Next")
                                }
                            }
                        }
                    }
                }
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Unified GlassmorphicTopBar
            GlassmorphicTopBar(
                title = tool.name,
                subtitle = tool.supportedFormats.joinToString(" · "),
                subtitleAccentColor = true,
                useSecondaryAccent = tool.workspace == ToolWorkspace.IMAGE,
                onBack = { requestBack() },
                backButtonTestTag = "tool_back_btn",
                isFavorite = isFavorite,
                onToggleFavorite = {
                    haptics.performLightTick()
                    onToggleFavorite()
                },
                favoriteContentDescription = "Favorite tool",
                favoriteButtonTestTag = "tool_favorite_btn",
            )

            // Privacy Processing Transparency Label + Description
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrivacyProcessingBadge(privacy = tool.privacy, isHindi = isHindi)
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Step 3: File Selection Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (selectedUris.isEmpty()) "1. Select Input File(s)" else "1. Selected (${selectedUris.size} file${if (selectedUris.size > 1) "s" else ""})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (selectedUris.size > 1) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.testTag("tool_batch_queue_badge"),
                            ) {
                                Text(
                                    text = "Batch Queue · ${selectedUris.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    if (selectedUris.isNotEmpty()) {
                        UploadedDocumentsPreviewStrip(
                            uris = selectedUris,
                            onRemoveUri = { removed ->
                                selectedUris = selectedUris.filterNot { it == removed }
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { rewardedGate.runGatedSelection { launchFileSelection() } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_pick_file_btn"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = if (expectsImages) Icons.Rounded.PhotoLibrary else Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when {
                                    selectedUris.isEmpty() && expectsImages -> "Choose Photo(s)"
                                    selectedUris.isEmpty() && !tool.allowsMultiFile -> "Select PDF"
                                    selectedUris.isEmpty() -> "Browse File(s)"
                                    else -> "Change File(s)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (rewardedGate.requiresAd) {
                                Spacer(Modifier.width(8.dp))
                                RewardedWatchAdPill(
                                    visible = true,
                                    isLoading = rewardedGate.isLoadingAd,
                                    onPrimaryContainer = true,
                                )
                            }
                        }
                        if (!expectsImages && tool.allowsMultiFile) {
                            OutlinedButton(
                                onClick = { rewardedGate.runGatedSelection { pdfGetContentPicker() } },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.testTag("tool_add_pdf_btn"),
                            ) {
                                Text("+ PDF")
                            }
                        }
                        if (expectsImages) {
                            OutlinedButton(
                                onClick = { rewardedGate.runGatedSelection { launchCameraCapture() } },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.testTag("tool_camera_btn"),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera capture", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Step 4: Tool-Specific Configuration Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("2. Configuration", style = MaterialTheme.typography.titleMedium)

                    // One-Tap Smart Presets for quick studio configuration
                    if (tool.executionKind in setOf(
                            ToolExecutionKind.IMAGE_TO_PDF,
                            ToolExecutionKind.PDF_TO_IMAGE,
                            ToolExecutionKind.PDF_COMPRESS_OPT,
                            ToolExecutionKind.PDF_SCANNER_OCR,
                            ToolExecutionKind.IMAGE_UTILITY_OP,
                        )
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                listOf(
                                    "Balanced" to Triple("MEDIUM", 78, "A4"),
                                    "Email Small" to Triple("HIGH", 52, "A4"),
                                    "Print HD" to Triple("LOW", 95, "A4"),
                                    "Compact Fit" to Triple("HIGH", 60, "FIT"),
                                ),
                            ) { (label, preset) ->
                                FilterChip(
                                    selected = activeSmartPreset == label,
                                    onClick = {
                                        activeSmartPreset = label
                                        qualityPreset = preset.first
                                        customQuality = preset.second
                                        pageSize = preset.third
                                        haptics.performLightTick()
                                    },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("tool_smart_preset_${label.lowercase().replace(" ", "_")}"),
                                )
                            }
                        }
                    }

                    when (tool.executionKind) {
                        ToolExecutionKind.IMAGE_TO_PDF -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("A4", "LETTER", "FIT").forEach { size ->
                                    FilterChip(
                                        selected = pageSize == size,
                                        onClick = { pageSize = size },
                                        label = { Text(size) },
                                    )
                                }
                            }
                            AdvancedOptionsPanel(
                                title = "Advanced Output",
                                summary = "Margins: ${if (addMargins) "On" else "Off"} · Quality $customQuality%",
                                testTag = "img_to_pdf_advanced",
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Add Clean Margins", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = addMargins, onCheckedChange = { addMargins = it })
                                }
                                Text("Output Quality: $customQuality%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = customQuality.toFloat(), onValueChange = { customQuality = it.toInt() }, valueRange = 40f..100f)
                            }
                        }

                        ToolExecutionKind.DOC_TEXT_TO_PDF, ToolExecutionKind.WEB_URL_TO_PDF -> {
                            OutlinedTextField(
                                value = docTitle,
                                onValueChange = { docTitle = it },
                                label = { Text("Document Title (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = textOrUrlInput,
                                onValueChange = { textOrUrlInput = it },
                                label = {
                                    Text(if (tool.id == "url_to_pdf") "Webpage URL (https://…)" else "Paste Text / Markdown / CSV / HTML (or pick file above)")
                                },
                                minLines = if (tool.id == "url_to_pdf") 1 else 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("doc_text_input"),
                            )
                        }

                        ToolExecutionKind.PDF_TO_IMAGE -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("JPG", "PNG", "WEBP").forEach { fmt ->
                                    FilterChip(
                                        selected = targetFormat == fmt,
                                        onClick = { targetFormat = fmt },
                                        label = { Text(fmt) },
                                    )
                                }
                            }
                            AdvancedOptionsPanel(
                                title = "Advanced Export",
                                summary = "Pages: ${pageRangeExpr.ifBlank { "All" }} · Quality $customQuality%",
                                testTag = "pdf_to_img_advanced",
                            ) {
                                OutlinedTextField(
                                    value = pageRangeExpr,
                                    onValueChange = { pageRangeExpr = it },
                                    label = { Text("Pages (blank = all, e.g. 1-3, 5)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text("Export Quality: $customQuality%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = customQuality.toFloat(), onValueChange = { customQuality = it.toInt() }, valueRange = 40f..100f)
                            }
                        }

                        ToolExecutionKind.PDF_COMPRESS_OPT -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("LOW", "RECOMMENDED", "HIGH", "CUSTOM")) { lvl ->
                                    FilterChip(
                                        selected = qualityPreset == lvl,
                                        onClick = { qualityPreset = lvl },
                                        label = { Text(lvl) },
                                    )
                                }
                            }
                            AdvancedOptionsPanel(
                                title = "Advanced Quality",
                                summary = "Custom quality: $customQuality%",
                                initiallyExpanded = qualityPreset == "CUSTOM",
                                testTag = "pdf_compress_advanced",
                            ) {
                                Text("Custom Quality: $customQuality%", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = customQuality.toFloat(),
                                    onValueChange = {
                                        qualityPreset = "CUSTOM"
                                        customQuality = it.toInt()
                                    },
                                    valueRange = 25f..95f,
                                )
                            }
                        }

                        ToolExecutionKind.PDF_PAGE_OPS -> {
                            if (tool.id == "rotate_pages") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(90, 180, 270).forEach { deg ->
                                        FilterChip(
                                            selected = rotationDegrees == deg,
                                            onClick = { rotationDegrees = deg },
                                            label = { Text("${deg}°") },
                                        )
                                    }
                                }
                            }
                            if (tool.id != "extract_attachments") {
                                val isOrderTool = tool.id in setOf("reorder_pages", "organize_pdf", "move_pages")
                                AdvancedOptionsPanel(
                                    title = if (isOrderTool) "Page Order" else "Advanced Page Range",
                                    summary = pageRangeExpr.ifBlank { "All pages" },
                                    initiallyExpanded = tool.id != "rotate_pages",
                                    testTag = "pdf_page_range_advanced",
                                ) {
                                    OutlinedTextField(
                                        value = pageRangeExpr,
                                        onValueChange = { pageRangeExpr = it },
                                        label = {
                                            Text(
                                                if (isOrderTool)
                                                    "New Page Order (e.g. 3, 1, 2 or 4-1)"
                                                else
                                                    "Page Range (blank = all, e.g. 1-2, 4)",
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        ToolExecutionKind.PDF_EDIT_OVERLAY, ToolExecutionKind.PDF_FORMS_OPS -> {
                            when {
                                tool.id == "stamps_pdf" -> {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("APPROVED", "CONFIDENTIAL", "DRAFT", "FINAL")) { s ->
                                            FilterChip(selected = stampLabel == s, onClick = { stampLabel = s }, label = { Text(s) })
                                        }
                                    }
                                }
                                tool.id == "header_footer" -> {
                                    OutlinedTextField(value = headerText, onValueChange = { headerText = it }, label = { Text("Header Text") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = footerText, onValueChange = { footerText = it }, label = { Text("Footer Text") }, modifier = Modifier.fillMaxWidth())
                                }
                                tool.id == "crop_pdf" -> {
                                    Text("Crop Margin Trim: ${(cropMarginPct * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                    Slider(value = cropMarginPct, onValueChange = { cropMarginPct = it }, valueRange = 0.02f..0.25f)
                                }
                                tool.id in setOf("change_page_bg", "change_page_color", "add_background") -> {
                                    Text("Page Surface Tint", style = MaterialTheme.typography.labelMedium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(
                                            listOf(
                                                "Warm Cream" to "#FEF3C7",
                                                "Sky Mist" to "#DBEAFE",
                                                "Mint Paper" to "#DCFCE7",
                                                "Soft Slate" to "#E2E8F0",
                                            ),
                                        ) { (label, hex) ->
                                            FilterChip(selected = pageTintHex == hex, onClick = { pageTintHex = hex }, label = { Text(label) })
                                        }
                                    }
                                }
                                tool.id in setOf("add_shapes", "draw_on_pdf") -> {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("RECTANGLE", "CIRCLE", "ARROW", "CALLOUT")) { sh ->
                                            FilterChip(selected = shapeType == sh, onClick = { shapeType = sh }, label = { Text(sh) })
                                        }
                                    }
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text("Optional Callout Label") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                tool.id in setOf("add_image", "replace_pdf_image") -> {
                                    OutlinedButton(
                                        onClick = {
                                            overlayImagePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("tool_pick_overlay_image_btn"),
                                        shape = StudioGrid.ShapeSm,
                                    ) {
                                        Icon(
                                            imageVector = if (overlayImageUri == null) Icons.Rounded.PhotoLibrary else Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(StudioGrid.Space8))
                                        Text(if (overlayImageUri == null) "Select Overlay Image / Logo" else "Overlay Image Selected")
                                    }
                                }
                                tool.id == "export_form_data" -> {
                                    Text(
                                        "Extracts detected Key: Value form entries from your PDF into a local JSON file.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                tool.id in setOf("add_bookmarks", "edit_bookmarks") -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text("Bookmark Entries (one per line)") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = {
                                            Text(
                                                when (tool.id) {
                                                    "form_radio_buttons" -> "Radio Options (comma-separated, e.g. Yes, No, N/A)"
                                                    "form_date_fields" -> "Date Value (blank = today)"
                                                    "edit_metadata" -> "Title / Author / Subject Metadata"
                                                    else -> "Text / Watermark / Form Entry / Signature Label"
                                                },
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        ToolExecutionKind.PDF_SECURITY_OPS -> {
                            when {
                                tool.id == "change_password" -> {
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = { Text("Current Passphrase (min 4 chars)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = newPasswordInput,
                                        onValueChange = { newPasswordInput = it },
                                        label = { Text("New Passphrase (min 4 chars)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                tool.id in setOf("password_protect_pdf", "encrypt_pdf", "unlock_pdf", "decrypt_pdf") -> {
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = { Text("Authorized Passphrase (min 4 chars)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                tool.id == "redact_pdf" -> {
                                    Text("Redaction Vertical Position: ${(redactPositionPct * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                    Slider(value = redactPositionPct, onValueChange = { redactPositionPct = it }, valueRange = 0.08f..0.85f)
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text("Signer Name / Security Note") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        ToolExecutionKind.PDF_SCANNER_OCR -> {
                            if (!isTextOcrTool) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("ENHANCE", "BW", "GRAYSCALE", "DENOISE")) { mode ->
                                        FilterChip(selected = scanMode == mode, onClick = { scanMode = mode }, label = { Text(mode) })
                                    }
                                }
                                if (tool.id == "deskew_scan") {
                                    Text("Straighten Angle: ${scanDeskewDeg.toInt()}°", style = MaterialTheme.typography.labelMedium)
                                    Slider(value = scanDeskewDeg, onValueChange = { scanDeskewDeg = it }, valueRange = -15f..15f)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Auto-Crop Document Edges", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = scanAutoCrop, onCheckedChange = { scanAutoCrop = it })
                                }
                            } else {
                                Text(
                                    "Extracts text & structured tables 100% locally on-device with zero server or Firebase uploads.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        ToolExecutionKind.PDF_READER_VIEWER -> {
                            if (tool.id == "pdf_search_text") {
                                OutlinedTextField(
                                    value = findQuery,
                                    onValueChange = { findQuery = it },
                                    label = { Text("Search Keyword inside PDF") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else if (tool.id == "pdf_find_replace") {
                                OutlinedTextField(
                                    value = findQuery,
                                    onValueChange = { findQuery = it },
                                    label = { Text("Find Text") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = replaceQuery,
                                    onValueChange = { replaceQuery = it },
                                    label = { Text("Replace With") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.DarkMode, null, Modifier.size(18.dp))
                                        Text("Dark Reading Mode", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(checked = readerDarkMode, onCheckedChange = { readerDarkMode = it })
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = !readerSinglePage && !readerTwoPage,
                                            onClick = { readerSinglePage = false; readerTwoPage = false },
                                            label = { Text("Continuous") },
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = readerSinglePage && !readerTwoPage,
                                            onClick = { readerSinglePage = true; readerTwoPage = false },
                                            label = { Text("Single Page") },
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = readerTwoPage,
                                            onClick = { readerTwoPage = true; readerSinglePage = false },
                                            label = { Text("Two-Page Spread") },
                                        )
                                    }
                                }
                            }
                        }

                        ToolExecutionKind.AI_PDF_TOOL -> {
                            if (tool.id == "ai_pdf_translator") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("Hindi", "English", "Spanish", "French", "German", "Japanese")) { lang ->
                                        FilterChip(selected = aiTargetLang == lang, onClick = { aiTargetLang = lang }, label = { Text(lang) })
                                    }
                                }
                            }
                            if (tool.id != "ai_chat_pdf") {
                                OutlinedTextField(
                                    value = aiCustomPrompt,
                                    onValueChange = { aiCustomPrompt = it },
                                    label = { Text("Focus Keyword or Question (Optional · Runs On-Device)") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Text(
                                    "Select a PDF above, then ask questions below. All analysis runs 100% on-device with zero uploads.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        ToolExecutionKind.IMAGE_UTILITY_OP -> {
                            when (tool.id) {
                                "image_converter", "image_format_converter" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("JPG", "PNG", "WEBP").forEach { f ->
                                            FilterChip(selected = targetFormat == f, onClick = { targetFormat = f }, label = { Text(f) })
                                        }
                                    }
                                }
                                "image_resizer" -> {
                                    Text("Scale: $resizePercent%", style = MaterialTheme.typography.labelMedium)
                                    Slider(value = resizePercent.toFloat(), onValueChange = { resizePercent = it.toInt() }, valueRange = 20f..100f)
                                }
                                "image_cropper" -> {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("1:1", "4:3", "16:9", "3:4", "9:16")) { r ->
                                            FilterChip(selected = cropAspect == r, onClick = { cropAspect = r }, label = { Text(r) })
                                        }
                                    }
                                }
                                "image_editor" -> {
                                    Text("Brightness: ${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                    Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.5f..0.5f)
                                    Text("Contrast: ${String.format(Locale.US, "%.1f", contrast)}x", style = MaterialTheme.typography.labelSmall)
                                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f)
                                    Text("Saturation: ${String.format(Locale.US, "%.1f", saturation)}x", style = MaterialTheme.typography.labelSmall)
                                    Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = rotationDegrees == 90, onClick = { rotationDegrees = if (rotationDegrees == 90) 0 else 90 }, label = { Text("Rotate 90°") })
                                        FilterChip(selected = flipH, onClick = { flipH = !flipH }, label = { Text("Flip H") })
                                    }
                                }
                                "add_text_to_image", "image_watermark" -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text(if (tool.id == "image_watermark") "Watermark Text" else "Caption Text") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                "image_compressor" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("Small" to 55, "Balanced" to 75, "High" to 90).forEach { (label, q) ->
                                            FilterChip(
                                                selected = customQuality == q,
                                                onClick = { customQuality = q },
                                                label = { Text(label) },
                                            )
                                        }
                                    }
                                    AdvancedOptionsPanel(
                                        title = "Advanced Quality",
                                        summary = "Quality $customQuality%",
                                        testTag = "img_compress_advanced",
                                    ) {
                                        Text("Compression Quality: $customQuality%", style = MaterialTheme.typography.labelMedium)
                                        Slider(value = customQuality.toFloat(), onValueChange = { customQuality = it.toInt() }, valueRange = 25f..95f)
                                    }
                                }
                                else -> {
                                    Text("Ready to inspect/process locally on-device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        else -> {
                            Text("All parameters ready for local execution.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Primary Execute Action (Non-Chat tools)
                    if (tool.id != "ai_chat_pdf") {
                        Button(
                            onClick = {
                                haptics.performButtonPress()
                                executeToolAction()
                            },
                            enabled = !isProcessing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("tool_execute_btn"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = if (tool.privacy == ProcessingPrivacy.ONLINE_AI) Icons.Rounded.AutoAwesome else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isProcessing) "Processing…" else "Run ${tool.shortName}")
                        }
                    }
                }
            }

            // Multi-turn Chat with PDF Workspace
            if (tool.id == "ai_chat_pdf") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Document AI Chat", style = MaterialTheme.typography.titleMedium)
                        chatMessages.forEach { msg ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (msg.isUser) "You" else "Fasynq AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = chatDraft,
                                onValueChange = { chatDraft = it },
                                placeholder = { Text("Ask anything about your PDF…") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_chat_input"),
                                singleLine = true,
                            )
                            IconButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    sendAiChatTurn()
                                },
                                enabled = !isProcessing && chatDraft.isNotBlank(),
                                modifier = Modifier.testTag("ai_chat_send_btn"),
                            ) {
                                if (isProcessing) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                                else Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Step 5: Processing Progress Indicator + Cancel
            if (isProcessing) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(statusText.ifBlank { "Processing…" }, style = MaterialTheme.typography.titleSmall)
                            TextButton(
                                onClick = {
                                    activeJob?.cancel()
                                    isProcessing = false
                                },
                            ) {
                                Text("Cancel")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Standardized Error Handling (PRD Section 12)
            if (!errorMessage.isNullOrBlank()) {
                StandardErrorCard(
                    message = errorMessage!!,
                    onRetry = { executeToolAction() },
                    onBack = onBack,
                    onReportIssue = onReportIssue,
                )
            }

            // Step 6 & 7: Result Preview, Export, Save, Share, Print, Read Aloud
            if (resultSummary.isNotBlank() || resultPreviews.isNotEmpty() || resultTextOutput.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_result_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                            Text("Result Ready", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }

                        if (resultSummary.isNotBlank()) {
                            Text(resultSummary, style = MaterialTheme.typography.bodyMedium)
                        }

                        if (successBanner != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = successBanner!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        // Visual Page / Image Previews (with Zoom & Single/Continuous Reader controls)
                        if (resultPreviews.isNotEmpty()) {
                            if (tool.executionKind == ToolExecutionKind.PDF_READER_VIEWER) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Zoom ${(readerZoom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = readerZoom,
                                        onValueChange = { readerZoom = it },
                                        valueRange = 1f..2.5f,
                                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    )
                                    TextButton(
                                        onClick = { isFocusReading = true },
                                        modifier = Modifier
                                            .heightIn(min = StudioGrid.MinTapTarget)
                                            .testTag("pdf_focus_reader_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = "Open distraction-free reader",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(StudioGrid.Space4))
                                        Text("Focus")
                                    }
                                }
                                if (readerTwoPage) {
                                    val pairs = resultPreviews.chunked(2)
                                    pairs.forEachIndexed { pairIdx, spread ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            spread.forEachIndexed { slot, bmp ->
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Page ${pairIdx * 2 + slot + 1}",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 180.dp, max = 320.dp)
                                                        .clip(StudioGrid.ShapeSm),
                                                )
                                            }
                                            if (spread.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                } else if (readerSinglePage) {
                                    val idx = readerCurrentPage.coerceIn(0, resultPreviews.lastIndex)
                                    Image(
                                        bitmap = resultPreviews[idx].asImageBitmap(),
                                        contentDescription = "PDF Page ${idx + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 240.dp, max = 420.dp)
                                            .clip(StudioGrid.ShapeMd)
                                            .graphicsLayer(scaleX = readerZoom, scaleY = readerZoom),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TextButton(onClick = { if (readerCurrentPage > 0) readerCurrentPage-- }) { Text("Previous") }
                                        Text("Page ${idx + 1} / ${resultPreviews.size}", style = MaterialTheme.typography.labelMedium)
                                        TextButton(onClick = { if (readerCurrentPage < resultPreviews.lastIndex) readerCurrentPage++ }) { Text("Next") }
                                    }
                                    if (resultPreviews.size > 1) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(resultPreviews.indices.toList()) { pageIdx ->
                                                FilterChip(
                                                    selected = idx == pageIdx,
                                                    onClick = { readerCurrentPage = pageIdx },
                                                    label = { Text("${pageIdx + 1}") },
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    resultPreviews.forEachIndexed { idx, bmp ->
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Page ${idx + 1}",
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(StudioGrid.ShapeSm)
                                                .graphicsLayer(scaleX = readerZoom, scaleY = readerZoom),
                                        )
                                    }
                                }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(resultPreviews) { bmp ->
                                        Surface(
                                            shape = StudioGrid.ShapeMd,
                                            border = StudioGlass.cardBorder(),
                                            modifier = Modifier.height(170.dp),
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Output preview",
                                                contentScale = ContentScale.Fit,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Text / On-Device Intelligence Result Output
                        if (resultTextOutput.isNotBlank()) {
                            Surface(
                                shape = StudioGrid.ShapeSm,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = resultTextOutput,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(StudioGrid.Space16),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.performButtonPress()
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Fasynq Result", resultTextOutput))
                                        successBanner = "Copied text to clipboard."
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.performButtonPress()
                                        toggleReadAloud(resultTextOutput)
                                    },
                                ) {
                                    Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isSpeaking) "Stop Audio" else "Read Aloud")
                                }
                            }
                        }

                        // Live Before / After Comparison Telemetry
                        val outFileForCompare = resultFile
                        if (outFileForCompare != null && outFileForCompare.exists() && resultBeforeBytes > 0L) {
                            LiveBeforeAfterComparisonCard(
                                beforeLabel = "Original Input",
                                afterLabel = "Processed Output",
                                beforeSizeBytes = resultBeforeBytes,
                                afterSizeBytes = outFileForCompare.length(),
                                afterBitmap = resultPreviews.firstOrNull(),
                                beforeMeta = if (selectedUris.size > 1) "${selectedUris.size} files queued" else tool.supportedFormats.firstOrNull().orEmpty(),
                                afterMeta = outFileForCompare.extension.uppercase(),
                            )
                        }

                        // Save / Easy Share / Print Actions (supports single and multi-file outputs)
                        val outFile = resultFile
                        if (outFile != null && outFile.exists()) {
                            val allOutputs = listOf(outFile) + resultAdditionalFiles.filter { it.exists() }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        haptics.performButtonPress()
                                        var savedCount = 0
                                        var lastMsg = ""
                                        var firstError: Throwable? = null
                                        allOutputs.forEach { file ->
                                            FileExportHelper.saveFileToDevice(context, file, resultMime)
                                                .onSuccess { msg ->
                                                    savedCount++
                                                    lastMsg = msg
                                                }
                                                .onFailure { err ->
                                                    if (firstError == null) firstError = err
                                                }
                                        }
                                        if (savedCount > 0) {
                                            haptics.performProcessingComplete()
                                            successBanner = if (allOutputs.size > 1) {
                                                "Saved $savedCount of ${allOutputs.size} files to device."
                                            } else {
                                                lastMsg
                                            }
                                        } else {
                                            haptics.performError()
                                            errorMessage = firstError?.localizedMessage ?: "Save failed."
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(StudioGrid.PrimaryButtonHeight)
                                        .testTag("tool_save_btn"),
                                    shape = StudioGrid.ShapeSm,
                                ) {
                                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (allOutputs.size > 1) "Save All (${allOutputs.size})" else "Save")
                                }
                                EasyShareActionButton(
                                    onClick = {
                                        haptics.performButtonPress()
                                        showEasyShareSheet = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "tool_easy_share_btn",
                                )
                            }
                            if (resultMime == "application/pdf") {
                                OutlinedButton(
                                    onClick = {
                                        haptics.performButtonPress()
                                        FileExportHelper.printPdfFile(context, outFile, tool.name)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = StudioGrid.ShapeSm,
                                ) {
                                    Icon(Icons.Rounded.Print, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Print PDF")
                                }
                            }
                        }

                        // Next-Action Chaining based on output type
                        val nextActions = remember(tool.id, resultMime) {
                            if (resultMime == "application/pdf") {
                                listOf(
                                    NextChainAction("compress_pdf", "Compress PDF", "Shrink file size", Icons.Rounded.Compress),
                                    NextChainAction("protect_pdf", "Protect PDF", "Add password", Icons.Rounded.Lock),
                                    NextChainAction("split_pdf", "Split PDF", "Extract pages", Icons.Rounded.Layers),
                                    NextChainAction("add_watermark", "Watermark", "Brand pages", Icons.Rounded.WaterDrop),
                                ).filter { it.toolId != tool.id }
                            } else {
                                listOf(
                                    NextChainAction("jpg_to_pdf", "Image to PDF", "Build A4 PDF", Icons.Rounded.PictureAsPdf),
                                    NextChainAction("image_compressor", "Compress Image", "Reduce KB", Icons.Rounded.Compress),
                                    NextChainAction("exam_photo_resizer", "Exam Resizer", "Exact KB & px", Icons.Rounded.PhotoSizeSelectLarge),
                                    NextChainAction("in_image_text_editor", "Edit Image Text", "Replace words", Icons.Rounded.TextFields),
                                ).filter { it.toolId != tool.id }
                            }
                        }
                        NextActionChainSection(
                            actions = nextActions,
                            onSelectTool = onChainToTool,
                        )

                        TextButton(
                            onClick = {
                                haptics.performButtonPress()
                                executeToolAction()
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run Again")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        }
    }
}
