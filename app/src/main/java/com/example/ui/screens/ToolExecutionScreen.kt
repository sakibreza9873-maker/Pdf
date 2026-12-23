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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace
import com.example.engine.AiPdfEngine
import com.example.ui.theme.FasynqAnimatedSuccessCheck
import com.example.ui.theme.FasynqConfettiBurstCheck
import com.example.ui.theme.FasynqCuteProcessingOrbit
import com.example.ui.theme.FasynqPlayfulFloatBadge
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.PdfProcessingEngine
import com.example.engine.PhotoFilterEngine
import com.example.engine.PhotoFilterPreset
import com.example.ui.components.AdvancedOptionsPanel
import com.example.ui.components.DiscardDraftDialog
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.FasynqProcessingVectorIllustration
import com.example.ui.components.FasynqUploadDropzoneVectorIllustration
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.LiveBeforeAfterComparisonCard
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.components.NextActionChainSection
import com.example.ui.components.NextChainAction
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.ToolVisualGuideBanner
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
import kotlin.math.roundToInt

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
    var photoFilter by remember(tool.id) { mutableStateOf(PhotoFilterPreset.ORIGINAL) }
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
    var activeSmartPreset by remember(tool.id) { mutableStateOf("⚡ Turbo <0.1s") }
    var lastExecutionMs by remember(tool.id) { mutableIntStateOf(0) }
    var dopCandidateName by remember(tool.id) { mutableStateOf("CANDIDATE NAME") }
    var dopDateText by remember(tool.id) {
        mutableStateOf(java.text.SimpleDateFormat("dd/MM/yyyy", Locale.US).format(java.util.Date()))
    }
    var extModeOption by remember(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "pdf_split_even_odd" -> "ODD"
                "pdf_mirror_flip" -> "HORIZONTAL"
                "pdf_grid_lined_paper_gen" -> "RULED"
                "image_circle_avatar_crop" -> "RING"
                "image_aspect_padding" -> "BLUR"
                "image_grayscale_sepia" -> "BW"
                "image_split_tiles_grid" -> "2X2"
                else -> ""
            },
        )
    }
    var extMarginPts by remember(tool.id) { mutableIntStateOf(36) }
    var extPagesGen by remember(tool.id) { mutableIntStateOf(2) }
    var extStrengthPct by remember(tool.id) { mutableIntStateOf(55) }
    var extFlipV by remember(tool.id) { mutableStateOf(false) }
    var genField1 by remember(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "pdf_invoice_receipt_maker" -> "Minesaf.in Studio"
                "pdf_certificate_maker" -> "Jay Gurjar"
                "pdf_resume_layout_builder" -> "Aarav Sharma"
                "image_meme_captioner" -> "WHEN PDF MERGES"
                else -> ""
            },
        )
    }
    var genField2 by remember(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "pdf_invoice_receipt_maker" -> "Valued Client"
                "pdf_certificate_maker" -> "Fasynq Pro Mastery"
                "pdf_resume_layout_builder" -> "Senior Android Engineer"
                "image_meme_captioner" -> "IN 0.08 SECONDS"
                else -> ""
            },
        )
    }
    var genField3 by remember(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "pdf_invoice_receipt_maker" -> "Fasynq Pro Annual Suite"
                "pdf_certificate_maker" -> "Minesaf.in Academy"
                "pdf_resume_layout_builder" -> "aarav@minesaf.in • Bengaluru, IN"
                else -> ""
            },
        )
    }
    var genField4 by remember(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "pdf_invoice_receipt_maker" -> "1"
                "pdf_certificate_maker" -> java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(java.util.Date())
                "pdf_resume_layout_builder" -> "Kotlin, Jetpack Compose, PDF & On-Device ML, Firebase"
                else -> ""
            },
        )
    }
    var genField5 by remember(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "pdf_invoice_receipt_maker" -> "499"
                "pdf_resume_layout_builder" -> "4+ years crafting offline-first mobile utility & document suites."
                else -> ""
            },
        )
    }
    var genField6 by remember(tool.id) {
        mutableStateOf(if (tool.id == "pdf_invoice_receipt_maker") "18" else "")
    }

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

    val isExtendedPdf = remember(tool.id) { com.example.engine.PdfExtendedToolsEngine.isExtendedPdfTool(tool.id) }
    val isExpandedPdf = remember(tool.id) { com.example.engine.ExpandedPdfOpsEngine.isExpandedPdfTool(tool.id) }
    val isNoInputPdfGen = remember(tool.id) {
        com.example.engine.PdfExtendedToolsEngine.isNoInputGenerator(tool.id) ||
            com.example.engine.ExpandedPdfOpsEngine.isNoInputGenerator(tool.id)
    }
    val isExtendedImg = remember(tool.id) { com.example.engine.ImageExtendedToolsEngine.isExtendedImageTool(tool.id) }
    val isExpandedImg = remember(tool.id) { com.example.engine.ExpandedImageOpsEngine.isExpandedImageTool(tool.id) }
    val isTextOcrTool = tool.id in setOf("ocr_pdf", "image_to_text", "extract_text", "searchable_pdf", "handwriting_recognition", "table_extraction")
    val expectsImages = !isExtendedPdf && !isExpandedPdf && (
        tool.executionKind in setOf(
            ToolExecutionKind.IMAGE_TO_PDF,
            ToolExecutionKind.IMAGE_UTILITY_OP,
        ) || (tool.executionKind == ToolExecutionKind.PDF_SCANNER_OCR && !isTextOcrTool) || tool.id == "image_to_text"
    ) && tool.id != "combine_pdf_images"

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
    val appendImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = (selectedUris + uris).distinct()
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
    val fallbackSingleImageDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUris = listOf(uri)
            errorMessage = null
        }
    }
    val fallbackMultiImageDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            errorMessage = null
        }
    }
    val fallbackAppendImageDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = (selectedUris + uris).distinct()
            errorMessage = null
        }
    }
    val fallbackOverlayImageDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            overlayImageUri = uri
            errorMessage = null
        }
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
            runCatching {
                val f = FileExportHelper.createTempFile(context, "scan_cam", "jpg")
                pendingCameraFile = f
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                com.example.core.SafePickerLaunchers.launch(
                    launcher = takePictureLauncher,
                    input = uri,
                    context = context,
                    fallbackErrorMessage = "No camera app available. Choose images from Gallery instead.",
                    onError = { errorMessage = it },
                )
            }.onFailure { errorMessage = it.localizedMessage ?: "Unable to start camera." }
        } else {
            errorMessage = "Camera permission denied. Choose images from Gallery instead."
        }
    }

    fun launchFileSelection() {
        if (expectsImages && tool.id != "combine_pdf_images") {
            if (tool.allowsMultiFile) {
                com.example.core.SafePickerLaunchers.launch(
                    launcher = multiImagePicker,
                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    context = context,
                    fallbackErrorMessage = "No image picker available on this device.",
                    onError = { errorMessage = it },
                    onFallback = { fallbackMultiImageDocPicker.launch(arrayOf("image/*")) },
                )
            } else {
                com.example.core.SafePickerLaunchers.launch(
                    launcher = singleImagePicker,
                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    context = context,
                    fallbackErrorMessage = "No image picker available on this device.",
                    onError = { errorMessage = it },
                    onFallback = { fallbackSingleImageDocPicker.launch(arrayOf("image/*")) },
                )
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
                    com.example.core.SafePickerLaunchers.launch(
                        launcher = multiDocPicker,
                        input = mimeTypes,
                        context = context,
                        fallbackErrorMessage = "No document picker available on this device.",
                        onError = { errorMessage = it },
                    )
                } else {
                    com.example.core.SafePickerLaunchers.launch(
                        launcher = singleDocPicker,
                        input = mimeTypes,
                        context = context,
                        fallbackErrorMessage = "No document picker available on this device.",
                        onError = { errorMessage = it },
                    )
                }
            }
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching {
                val f = FileExportHelper.createTempFile(context, "scan_cam", "jpg")
                pendingCameraFile = f
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                com.example.core.SafePickerLaunchers.launch(
                    launcher = takePictureLauncher,
                    input = uri,
                    context = context,
                    fallbackErrorMessage = "No camera app available. Choose images from Gallery instead.",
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
            val execStartNs = System.nanoTime()
            try {
                if (isExtendedPdf) {
                    val computedOverlay = when (tool.id) {
                        "pdf_bates_numbering" -> overlayText.ifBlank { "EXH" }
                        "pdf_invoice_receipt_maker" -> "${genField1.ifBlank { "Minesaf.in" }}|${genField2.ifBlank { "Customer" }}|${genField3.ifBlank { "Fasynq Pro" }}|${genField4.ifBlank { "1" }}|${genField5.ifBlank { "499" }}|${genField6.ifBlank { "18" }}|INV-${(System.currentTimeMillis() % 10000).toInt()}"
                        "pdf_certificate_maker" -> "${genField1.ifBlank { "Recipient" }}|${genField2.ifBlank { "Course Completion" }}|${genField3.ifBlank { "Minesaf.in" }}|${genField4.ifBlank { "2026" }}"
                        "pdf_resume_layout_builder" -> "${genField1.ifBlank { "Aarav Sharma" }}|${genField2.ifBlank { "Android Developer" }}|${genField3.ifBlank { "aarav@minesaf.in" }}|${genField4.ifBlank { "Kotlin, Compose" }}|${genField5.ifBlank { "Building offline tools." }}"
                        else -> overlayText
                    }
                    val res = com.example.engine.PdfExtendedToolsEngine.execute(
                        context = context,
                        toolId = tool.id,
                        uris = selectedUris,
                        overlayText = computedOverlay,
                        modeOption = extModeOption,
                        marginPts = extMarginPts,
                        pagesToGenerate = extPagesGen,
                    ) { p, s -> progress = p; statusText = s }
                    resultFile = res.outputFile
                    resultAdditionalFiles = res.additionalFiles
                    resultMime = res.mimeType
                    resultPreviews = res.previewBitmaps
                    resultSummary = res.summaryReport
                    if (res.extractedText.isNotBlank()) resultTextOutput = res.extractedText
                } else if (isExpandedPdf) {
                    val res = com.example.engine.ExpandedPdfOpsEngine.execute(
                        context = context,
                        toolId = tool.id,
                        uris = selectedUris,
                        overlayText = overlayText,
                    ) { p, s -> progress = p; statusText = s }
                    resultFile = res.outputFile
                    resultAdditionalFiles = res.additionalFiles
                    resultMime = res.mimeType
                    resultPreviews = res.previewBitmaps
                    resultSummary = res.summaryReport
                    if (res.extractedText.isNotBlank()) resultTextOutput = res.extractedText
                } else when (tool.executionKind) {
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
                        require(selectedUris.isNotEmpty()) { "Select a PDF document to analyze." }
                        resultTextOutput = ""
                        statusText = "Running Firebase AI Logic document analysis…"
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
                        resultSummary = "AI analysis finished (${resultTextOutput.length} chars)."
                    }

                    ToolExecutionKind.IMAGE_UTILITY_OP -> {
                        if (isExtendedImg) {
                            val imgOverlay = if (tool.id == "image_meme_captioner") {
                                "${genField1.ifBlank { "TOP CAPTION" }}|${genField2.ifBlank { "BOTTOM CAPTION" }}"
                            } else {
                                overlayText
                            }
                            val res = com.example.engine.ImageExtendedToolsEngine.execute(
                                context = context,
                                uris = selectedUris,
                                toolId = tool.id,
                                quality = customQuality,
                                aspectRatio = cropAspect,
                                rotationDeg = rotationDegrees,
                                flipHorizontal = flipH,
                                flipVertical = extFlipV,
                                overlayText = imgOverlay,
                                modeOption = extModeOption,
                                strengthPct = extStrengthPct,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = listOfNotNull(res.previewBitmap)
                            resultSummary = res.summary
                        } else if (isExpandedImg) {
                            val res = com.example.engine.ExpandedImageOpsEngine.execute(
                                context = context,
                                uris = selectedUris,
                                toolId = tool.id,
                                quality = customQuality,
                                overlayText = overlayText,
                                strengthPct = extStrengthPct,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = listOfNotNull(res.previewBitmap)
                            resultSummary = res.summary
                        } else {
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
                                photoFilter = photoFilter,
                                rotationDeg = rotationDegrees,
                                flipHorizontal = flipH,
                                overlayText = overlayText,
                            ) { p, s -> progress = p; statusText = s }
                            resultFile = res.outputFile
                            resultMime = res.mimeType
                            resultPreviews = listOfNotNull(res.previewBitmap)
                            resultSummary = res.summary
                        }
                    }

                    ToolExecutionKind.PG_REMOVER_STUDIO,
                    ToolExecutionKind.DEV_WEB_TOOL,
                    ToolExecutionKind.AV_DAILY_TOOL,
                    ToolExecutionKind.VIRAL_STUDIO_TOOL,
                    -> Unit
                }
                lastExecutionMs = ((System.nanoTime() - execStartNs) / 1_000_000L).toInt().coerceAtLeast(1)
                progress = 1f
                statusText = "Complete in ${lastExecutionMs}ms"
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

    fun runInstantDemoSample() {
        scope.launch {
            try {
                errorMessage = null
                if (isNoInputPdfGen) {
                    aiConsentGranted = true
                    executeToolAction(bypassConsent = true)
                    return@launch
                }
                if (tool.executionKind in setOf(ToolExecutionKind.DOC_TEXT_TO_PDF, ToolExecutionKind.WEB_URL_TO_PDF)) {
                    if (docTitle.isBlank()) docTitle = "${tool.shortName} Studio Sample"
                    if (textOrUrlInput.isBlank()) {
                        textOrUrlInput = if (tool.id == "url_to_pdf") {
                            "https://minesaf.in/fasynq"
                        } else {
                            "# Fasynq Turbo Studio Document\n\n- 100% On-Device Processing (<0.1s)\n- Zero Cloud Uploads\n- Print-Ready A4 Vector Layout\n- Verified by Fasynq Engine"
                        }
                    }
                } else if (expectsImages) {
                    val sampleImgFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        val bmp = Bitmap.createBitmap(640, 800, Bitmap.Config.ARGB_8888)
                        val c = android.graphics.Canvas(bmp)
                        c.drawColor(AndroidColor.parseColor("#E0F2FE"))
                        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.parseColor("#0284C7")
                            style = android.graphics.Paint.Style.FILL
                        }
                        c.drawCircle(320f, 310f, 120f, p)
                        c.drawRoundRect(android.graphics.RectF(160f, 460f, 480f, 700f), 40f, 40f, p)
                        val txtP = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.parseColor("#0F172A")
                            textSize = 30f
                            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                        c.drawText("FASYNQ STUDIO SAMPLE", 320f, 110f, txtP)
                        val f = FileExportHelper.createTempFile(context, "instant_demo_img", "jpg")
                        java.io.FileOutputStream(f).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                        bmp.recycle()
                        f
                    }
                    val uri = Uri.fromFile(sampleImgFile)
                    selectedUris = if (tool.id in setOf("image_collage_maker", "id_card_a4_combiner")) {
                        listOf(uri, uri)
                    } else {
                        listOf(uri)
                    }
                } else {
                    val samplePdfRes = PdfProcessingEngine.textOrDocumentToPdf(
                        context = context,
                        toolId = "txt_to_pdf",
                        title = "${tool.shortName} Sample PDF",
                        rawText = "Fasynq Turbo Studio Sample PDF\n\nPage 1: High-speed on-device document processing verified in <0.1s.\n\nAll features 100% functional offline.",
                        sourceUri = null,
                    )
                    val pdfUri = Uri.fromFile(samplePdfRes.outputFile)
                    selectedUris = if (tool.allowsMultiFile && tool.id.contains("merge")) {
                        listOf(pdfUri, pdfUri)
                    } else {
                        listOf(pdfUri)
                    }
                }
                if (tool.id == "photo_name_date_stamper" && overlayText.isBlank()) {
                    overlayText = "$dopCandidateName|$dopDateText"
                }
                if (passwordInput.isBlank() && tool.executionKind == ToolExecutionKind.PDF_SECURITY_OPS) {
                    passwordInput = "Fasynq123"
                    newPasswordInput = "FasynqPro2026"
                }
                if (findQuery.isBlank() && tool.id in setOf("pdf_find_replace", "pdf_search_text")) {
                    findQuery = "Fasynq"
                    replaceQuery = "Fasynq Pro"
                }
                aiConsentGranted = true
                executeToolAction(bypassConsent = true)
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Unable to prepare instant sample."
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

            // Visual Guide Banner + Live 3-Step Visual Progress Strip
            ToolVisualGuideBanner(
                tool = tool,
                hasInputSelected = selectedUris.isNotEmpty() || textOrUrlInput.isNotBlank() || isNoInputPdfGen,
                hasResultReady = resultFile != null || resultTextOutput.isNotBlank(),
                isHindi = isHindi,
                modifier = Modifier.fasynqCardEntrance(delayMillis = 0),
            )

            // Step 3: File Selection Card (skipped for zero-input A4 generators)
            if (!isNoInputPdfGen) Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fasynqCardEntrance(delayMillis = 40),
                shape = StudioGrid.ShapeBentoHero,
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
                            onMoveLeft = if (tool.allowsMultiFile && selectedUris.size > 1) { idx ->
                                if (idx > 0) {
                                    val mutable = selectedUris.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx - 1, item)
                                    selectedUris = mutable
                                }
                            } else null,
                            onMoveRight = if (tool.allowsMultiFile && selectedUris.size > 1) { idx ->
                                if (idx < selectedUris.lastIndex) {
                                    val mutable = selectedUris.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx + 1, item)
                                    selectedUris = mutable
                                }
                            } else null,
                        )
                    } else {
                        val dropzoneAccent = if (tool.workspace == ToolWorkspace.IMAGE) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fasynqBouncyLaunch(targetScale = 0.96f)
                                .clip(StudioGrid.ShapeBentoTile)
                                .background(dropzoneAccent.copy(alpha = 0.08f))
                                .clickable { rewardedGate.runGatedSelection { launchFileSelection() } }
                                .testTag("tool_visual_dropzone"),
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawRoundRect(
                                    color = dropzoneAccent.copy(alpha = 0.55f),
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                                    ),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = StudioGrid.Space16, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FasynqPlayfulFloatBadge(
                                    isSelected = selectedUris.isNotEmpty(),
                                ) {
                                    FasynqUploadDropzoneVectorIllustration(
                                        modifier = Modifier
                                            .width(128.dp)
                                            .height(74.dp),
                                        animated = true,
                                    )
                                }
                                Text(
                                    text = when {
                                        isHindi && expectsImages -> "यहाँ टैप कर गैलरी से फ़ोटो चुनें"
                                        isHindi -> "यहाँ टैप कर PDF या फ़ाइल चुनें"
                                        expectsImages -> "Tap here to pick Photo(s) from Gallery"
                                        else -> "Tap here to pick PDF / Document"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    tool.supportedFormats.take(3).forEach { fmt ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                            border = BorderStroke(
                                                width = StudioGrid.HairlineBorder,
                                                color = dropzoneAccent.copy(alpha = 0.35f),
                                            ),
                                        ) {
                                            Text(
                                                text = fmt,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = dropzoneAccent.copy(alpha = 0.12f),
                                        border = BorderStroke(StudioGrid.HairlineBorder, dropzoneAccent.copy(alpha = 0.35f)),
                                    ) {
                                        Text(
                                            text = "100% On-Device",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = dropzoneAccent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { rewardedGate.runGatedSelection { launchFileSelection() } },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.95f)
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
                                    softWrap = false,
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
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tool_add_pdf_btn"),
                                ) {
                                    Text("+ PDF", maxLines = 1, softWrap = false)
                                }
                            }
                            if (expectsImages && tool.allowsMultiFile && selectedUris.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        rewardedGate.runGatedSelection {
                                            com.example.core.SafePickerLaunchers.launch(
                                                launcher = appendImagePicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                context = context,
                                                fallbackErrorMessage = "No image picker available on this device.",
                                                onError = { errorMessage = it },
                                                onFallback = { fallbackAppendImageDocPicker.launch(arrayOf("image/*")) },
                                            )
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tool_add_photo_btn"),
                                ) {
                                    Text("+ Photo", maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (expectsImages) {
                                OutlinedButton(
                                    onClick = { rewardedGate.runGatedSelection { launchCameraCapture() } },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("tool_camera_btn"),
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera capture", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isHindi) "कैमरा" else "Camera", maxLines = 1, softWrap = false)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    runInstantDemoSample()
                                },
                                enabled = !isProcessing,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tool_instant_demo_btn"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Instant Demo <0.1s", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isHindi) "⚡ डेमो <0.1s" else "⚡ Instant <0.1s", maxLines = 1, softWrap = false)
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
                                    "⚡ Turbo <0.1s" to Triple("MEDIUM", 80, "A4"),
                                    "✨ Max Pro HD" to Triple("LOW", 98, "A4"),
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

                    if (isExtendedPdf) {
                        when (tool.id) {
                            "pdf_split_even_odd" -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = extModeOption != "EVEN", onClick = { extModeOption = "ODD" }, label = { Text("Odd Pages (1, 3, 5…)") })
                                    FilterChip(selected = extModeOption == "EVEN", onClick = { extModeOption = "EVEN" }, label = { Text("Even Pages (2, 4, 6…)") })
                                }
                            }
                            "pdf_mirror_flip" -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = extModeOption != "VERTICAL", onClick = { extModeOption = "HORIZONTAL" }, label = { Text("Mirror Horizontal") })
                                    FilterChip(selected = extModeOption == "VERTICAL", onClick = { extModeOption = "VERTICAL" }, label = { Text("Flip Vertical") })
                                }
                            }
                            "pdf_margins_adder" -> {
                                Text("Page Margin Padding: $extMarginPts pt", style = MaterialTheme.typography.labelMedium)
                                Slider(value = extMarginPts.toFloat(), onValueChange = { extMarginPts = it.toInt() }, valueRange = 16f..72f)
                            }
                            "pdf_bates_numbering" -> {
                                OutlinedTextField(
                                    value = overlayText,
                                    onValueChange = { overlayText = it },
                                    label = { Text("Bates Prefix (e.g. EXH, LEGAL, DOC)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            "pdf_grid_lined_paper_gen" -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("RULED" to "Ruled Lines", "GRID" to "Math Grid", "DOT" to "Dot Grid").forEach { (code, label) ->
                                        FilterChip(selected = extModeOption == code, onClick = { extModeOption = code }, label = { Text(label) })
                                    }
                                }
                                Text("Pages: $extPagesGen A4 Sheets", style = MaterialTheme.typography.labelMedium)
                                Slider(value = extPagesGen.toFloat(), onValueChange = { extPagesGen = it.toInt().coerceIn(1, 10) }, valueRange = 1f..10f)
                                OutlinedTextField(value = overlayText, onValueChange = { overlayText = it }, label = { Text("Optional Sheet Header Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            "pdf_invoice_receipt_maker" -> {
                                OutlinedTextField(value = genField1, onValueChange = { genField1 = it }, label = { Text("Seller / Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField2, onValueChange = { genField2 = it }, label = { Text("Client / Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField3, onValueChange = { genField3 = it }, label = { Text("Item / Service Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = genField4, onValueChange = { genField4 = it.filter(Char::isDigit) }, label = { Text("Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = genField5, onValueChange = { genField5 = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Rate (₹)") }, singleLine = true, modifier = Modifier.weight(1.4f))
                                    OutlinedTextField(value = genField6, onValueChange = { genField6 = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("GST %") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                            }
                            "pdf_certificate_maker" -> {
                                OutlinedTextField(value = genField1, onValueChange = { genField1 = it }, label = { Text("Recipient Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField2, onValueChange = { genField2 = it }, label = { Text("Course / Achievement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField3, onValueChange = { genField3 = it }, label = { Text("Issuing Organization") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField4, onValueChange = { genField4 = it }, label = { Text("Award Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            "pdf_resume_layout_builder" -> {
                                OutlinedTextField(value = genField1, onValueChange = { genField1 = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField2, onValueChange = { genField2 = it }, label = { Text("Target Job Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField3, onValueChange = { genField3 = it }, label = { Text("Email · Phone · City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField4, onValueChange = { genField4 = it }, label = { Text("Core Skills (comma separated)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = genField5, onValueChange = { genField5 = it }, label = { Text("Professional Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            }
                            else -> {
                                Text("Ready to run locally on-device with zero uploads.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else if (isExpandedPdf) {
                        if (isNoInputPdfGen) {
                            OutlinedTextField(
                                value = overlayText,
                                onValueChange = { overlayText = it },
                                label = { Text("Optional Sheet / Header Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "Generates a crisp printable A4 PDF template 100% locally on-device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                text = "Applies real on-device PDF transformation across all pages with live preview.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else when (tool.executionKind) {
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
                                            com.example.core.SafePickerLaunchers.launch(
                                                launcher = overlayImagePicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                context = context,
                                                fallbackErrorMessage = "No image picker available on this device.",
                                                onError = { errorMessage = it },
                                                onFallback = { fallbackOverlayImageDocPicker.launch(arrayOf("image/*")) },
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
                                    label = { Text("Focus Keyword or Instruction (Optional · Gemini AI)") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Text(
                                    "Select a PDF above, then ask questions below using Firebase AI Logic (with offline fallback).",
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
                                    Text(
                                        text = stringResource(R.string.editor_filter_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(PhotoFilterPreset.entries, key = { it.name }) { preset ->
                                            FilterChip(
                                                selected = photoFilter == preset,
                                                onClick = { photoFilter = preset },
                                                label = { Text(preset.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                                ),
                                                modifier = Modifier.testTag("editor_filter_${preset.name.lowercase()}"),
                                            )
                                        }
                                    }
                                    val brightnessPct = (brightness * 100f).roundToInt()
                                    Text(
                                        text = "Brightness: ${if (brightnessPct > 0) "+$brightnessPct%" else "$brightnessPct%"}",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                    Slider(
                                        value = brightness,
                                        onValueChange = { brightness = it },
                                        valueRange = -0.5f..0.5f,
                                        modifier = Modifier.testTag("editor_brightness_slider"),
                                    )
                                    Text("Contrast: ${String.format(Locale.US, "%.1f", contrast)}x", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = contrast,
                                        onValueChange = { contrast = it },
                                        valueRange = 0.5f..1.8f,
                                        modifier = Modifier.testTag("editor_contrast_slider"),
                                    )
                                    Text("Saturation: ${String.format(Locale.US, "%.1f", saturation)}x", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = saturation,
                                        onValueChange = { saturation = it },
                                        valueRange = 0f..2f,
                                        modifier = Modifier.testTag("editor_saturation_slider"),
                                    )
                                    val hasEdits = PhotoFilterEngine.hasAdjustments(photoFilter, brightness, contrast, saturation) ||
                                        rotationDegrees != 0 ||
                                        flipH
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = rotationDegrees == 90, onClick = { rotationDegrees = if (rotationDegrees == 90) 0 else 90 }, label = { Text("Rotate 90°") })
                                        FilterChip(selected = flipH, onClick = { flipH = !flipH }, label = { Text("Flip H") })
                                        if (hasEdits) {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    photoFilter = PhotoFilterPreset.ORIGINAL
                                                    brightness = 0f
                                                    contrast = 1f
                                                    saturation = 1f
                                                    rotationDegrees = 0
                                                    flipH = false
                                                },
                                                label = { Text(stringResource(R.string.compressor_reset_effects)) },
                                                modifier = Modifier.testTag("editor_reset_effects_btn"),
                                            )
                                        }
                                    }
                                }
                                "photo_name_date_stamper" -> {
                                    OutlinedTextField(
                                        value = dopCandidateName,
                                        onValueChange = {
                                            dopCandidateName = it
                                            overlayText = "${it.trim()}|${dopDateText.trim()}"
                                        },
                                        label = { Text("Candidate Full Name (Printed on White Slate)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = dopDateText,
                                        onValueChange = {
                                            dopDateText = it
                                            overlayText = "${dopCandidateName.trim()}|${it.trim()}"
                                        },
                                        label = { Text("Date of Photograph (DOP · DD/MM/YYYY)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    LaunchedEffect(dopCandidateName, dopDateText) {
                                        overlayText = "${dopCandidateName.trim()}|${dopDateText.trim()}"
                                    }
                                }
                                "id_card_a4_combiner" -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text("A4 Sheet Header Title (e.g., Aadhaar / PAN Verification)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text(
                                        text = "Pick 1 or 2 photos above (Front & Back of ID Card) to align them onto a 1-page A4 sheet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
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
                                "image_metadata_viewer" -> {
                                    Text(
                                        text = "Inspects resolution, file size, MIME type, color config, and alpha channel locally with live preview.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                "image_collage_maker" -> {
                                    Text(
                                        text = "Select 1 to 4 photos above to arrange them into a crisp 1200×1200 studio grid collage.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                "image_blur_pixelate" -> {
                                    Text("Mosaic Block Intensity: $extStrengthPct%", style = MaterialTheme.typography.labelMedium)
                                    Slider(value = extStrengthPct.toFloat(), onValueChange = { extStrengthPct = it.toInt() }, valueRange = 15f..100f)
                                }
                                "image_circle_avatar_crop" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = extModeOption != "NO_RING", onClick = { extModeOption = "RING" }, label = { Text("Teal Border Ring ON") })
                                        FilterChip(selected = extModeOption == "NO_RING", onClick = { extModeOption = "NO_RING" }, label = { Text("Borderless PNG") })
                                    }
                                }
                                "image_rounded_corner_frame", "image_vignette_enhancer" -> {
                                    Text(
                                        text = if (tool.id == "image_rounded_corner_frame") "Corner Radius: $extStrengthPct%" else "Vignette Intensity: $extStrengthPct%",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    Slider(value = extStrengthPct.toFloat(), onValueChange = { extStrengthPct = it.toInt() }, valueRange = 15f..100f)
                                }
                                "image_polaroid_frame" -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text("Polaroid Bottom Caption") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                "image_aspect_padding" -> {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("1:1", "4:5", "16:9", "9:16")) { ratio ->
                                            FilterChip(selected = cropAspect == ratio, onClick = { cropAspect = ratio }, label = { Text(ratio) })
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = extModeOption != "SOLID", onClick = { extModeOption = "BLUR" }, label = { Text("Blurred Fill") })
                                        FilterChip(selected = extModeOption == "SOLID", onClick = { extModeOption = "SOLID" }, label = { Text("Clean White Pad") })
                                    }
                                }
                                "image_flip_rotate_studio" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(0, 90, 180, 270).forEach { deg ->
                                            FilterChip(selected = rotationDegrees == deg, onClick = { rotationDegrees = deg }, label = { Text("${deg}°") })
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = flipH, onClick = { flipH = !flipH }, label = { Text("Flip Horizontal") })
                                        FilterChip(selected = extFlipV, onClick = { extFlipV = !extFlipV }, label = { Text("Flip Vertical") })
                                    }
                                }
                                "image_grayscale_sepia" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("BW" to "Black & White", "SEPIA" to "Vintage Sepia", "NEGATIVE" to "Negative").forEach { (code, label) ->
                                            FilterChip(selected = extModeOption == code, onClick = { extModeOption = code }, label = { Text(label) })
                                        }
                                    }
                                }
                                "image_split_tiles_grid" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = extModeOption != "3X1", onClick = { extModeOption = "2X2" }, label = { Text("2×2 Grid Sheet") })
                                        FilterChip(selected = extModeOption == "3X1", onClick = { extModeOption = "3X1" }, label = { Text("3×1 Panorama Split") })
                                    }
                                }
                                "image_meme_captioner" -> {
                                    OutlinedTextField(value = genField1, onValueChange = { genField1 = it }, label = { Text("Top Meme Caption") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = genField2, onValueChange = { genField2 = it }, label = { Text("Bottom Meme Caption") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                }
                                "img_warmth_gold_tone",
                                "img_cool_arctic_tint",
                                "img_sharpen_crisp_boost",
                                "img_soft_pastel_fade",
                                "img_fade_matte_film",
                                "img_high_key_bright",
                                "img_low_key_moody",
                                "img_solarize_art_fx",
                                "img_posterize_layers",
                                "img_emboss_relief_fx",
                                "img_edge_sketch_pencil",
                                -> {
                                    Text("Effect Intensity: $extStrengthPct%", style = MaterialTheme.typography.labelMedium)
                                    Slider(
                                        value = extStrengthPct.toFloat(),
                                        onValueChange = { extStrengthPct = it.toInt() },
                                        valueRange = 10f..100f,
                                    )
                                }
                                "img_watermark_tile_repeat" -> {
                                    OutlinedTextField(
                                        value = overlayText,
                                        onValueChange = { overlayText = it },
                                        label = { Text("Tiled Watermark Text (e.g. © Minesaf.in)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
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
                                .fasynqBouncyLaunch(targetScale = 0.96f, enabled = !isProcessing)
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

            // Step 5: Cute 60fps Orbiting Processing Indicator + Cancel
            if (isProcessing) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fasynqCardEntrance(delayMillis = 0),
                    shape = StudioGrid.ShapeBentoHero,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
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
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                FasynqCuteProcessingOrbit(
                                    primaryColor = MaterialTheme.colorScheme.primary,
                                    secondaryColor = MaterialTheme.colorScheme.secondary,
                                    size = 44.dp,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Crossfade(
                                        targetState = statusText.ifBlank { "Working magic on your file…" },
                                        animationSpec = tween(durationMillis = 180),
                                        label = "processing_stage_crossfade",
                                    ) { currentStage ->
                                        Text(
                                            text = currentStage,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "${(progress.coerceIn(0.05f, 1f) * 100).toInt()}% • On-Device Engine",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    activeJob?.cancel()
                                    isProcessing = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Cancel", maxLines = 1, softWrap = false)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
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
                        .fasynqCardEntrance(delayMillis = 0)
                        .testTag("tool_result_card"),
                    shape = StudioGrid.ShapeBentoHero,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        var inspectedFullPreviewBitmap by remember(resultPreviews) { mutableStateOf<Bitmap?>(null) }
                        if (inspectedFullPreviewBitmap != null) {
                            com.example.ui.components.FullScreenImagePreviewModal(
                                title = "${tool.name} · Full Preview",
                                primaryBitmap = inspectedFullPreviewBitmap!!,
                                primaryLabel = "Processed Output",
                                subtitleMeta = resultSummary.ifBlank { "${inspectedFullPreviewBitmap!!.width} × ${inspectedFullPreviewBitmap!!.height} px" },
                                onDismiss = { inspectedFullPreviewBitmap = null },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                FasynqConfettiBurstCheck(
                                    size = 32.dp,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    secondaryColor = MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    text = "Result Ready",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                                if (lastExecutionMs > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    ) {
                                        Text(
                                            text = if (lastExecutionMs < 100) "⚡ ${lastExecutionMs}ms (<0.1s)" else "⚡ ${lastExecutionMs}ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            if (resultPreviews.isNotEmpty()) {
                                com.example.ui.components.FullPreviewActionPill(
                                    onClick = {
                                        val idx = readerCurrentPage.coerceIn(0, resultPreviews.lastIndex)
                                        inspectedFullPreviewBitmap = resultPreviews[idx]
                                    },
                                    label = "Full Preview",
                                    testTag = "tool_result_full_preview_btn",
                                )
                            }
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
                                                        .clip(StudioGrid.ShapeSm)
                                                        .clickable { inspectedFullPreviewBitmap = bmp },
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
                                            .clickable { inspectedFullPreviewBitmap = resultPreviews[idx] }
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
                                                .clickable { inspectedFullPreviewBitmap = bmp }
                                                .graphicsLayer(scaleX = readerZoom, scaleY = readerZoom),
                                        )
                                    }
                                }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(resultPreviews) { bmp ->
                                        Surface(
                                            shape = StudioGrid.ShapeMd,
                                            border = StudioGlass.cardBorder(highlighted = true),
                                            modifier = Modifier
                                                .height(176.dp)
                                                .clickable { inspectedFullPreviewBitmap = bmp },
                                        ) {
                                            Box {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Output preview (tap for full preview)",
                                                    contentScale = ContentScale.Fit,
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Fullscreen,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                        Text(
                                                            text = "Zoom",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                            }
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.performButtonPress()
                                        toggleReadAloud(resultTextOutput)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isSpeaking) "Stop Audio" else "Read Aloud", maxLines = 1, softWrap = false)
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
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("tool_save_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (allOutputs.size > 1) "Save All (${allOutputs.size})" else "Save",
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                EasyShareActionButton(
                                    onClick = {
                                        haptics.performButtonPress()
                                        showEasyShareSheet = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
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
                                    NextChainAction("password_protect_pdf", "Protect PDF", "Add password", Icons.Rounded.Lock),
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
