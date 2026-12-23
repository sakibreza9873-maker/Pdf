package com.example.ocrscanner

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Dedicated strictly offline, on-device OCR Scanner screen.
 * Captures multi-page documents via device camera or zero-permission Photo Picker, runs bundled
 * offline ML Kit text recognition, lets users edit recognized text per page, and exports either a
 * searchable scan PDF (image + invisible selectable text layer) or a clean editable vector text PDF.
 */
@Composable
fun OcrScannerScreen(
    initialToolId: String = "ocr_scanner",
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    ocrViewModel: OcrScannerViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by ocrViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialToolId) {
        ocrViewModel.applyInitialToolDefaults(initialToolId)
    }

    DisposableEffect(Unit) {
        onDispose {
            ocrViewModel.cleanupTempFiles(context)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { saved ->
        val capturedUri = pendingCaptureUri
        pendingCaptureUri = null
        if (saved && capturedUri != null) {
            cameraPermissionError = null
            ocrViewModel.addCapturedUris(
                context = context,
                uris = listOf(capturedUri),
                sourceLabelPrefix = "Camera Scan",
                onCompleteHaptic = haptics::performProcessingComplete,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val (_, uri) = OcrScannerEngine.createCameraCaptureUri(context)
            pendingCaptureUri = uri
            com.example.core.SafePickerLaunchers.launch(
                launcher = takePictureLauncher,
                input = uri,
                context = context,
                fallbackErrorMessage = "Camera is unavailable on this device. You can still import photos or try a sample scan.",
                onError = { cameraPermissionError = it },
            )
        }.onFailure { err ->
            pendingCaptureUri = null
            haptics.performError()
            cameraPermissionError = err.localizedMessage ?: "Camera is unavailable on this device. You can still import photos or try a sample scan."
        }
    }

    val cameraDeniedText = stringResource(R.string.ocr_scanner_camera_denied)
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            cameraPermissionError = null
            launchCameraCapture()
        } else {
            haptics.performError()
            cameraPermissionError = cameraDeniedText
        }
    }

    fun requestCameraAndCapture() {
        haptics.performButtonPress()
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            cameraPermissionError = null
            launchCameraCapture()
        } else {
            com.example.core.SafePickerLaunchers.launch(
                launcher = cameraPermissionLauncher,
                input = Manifest.permission.CAMERA,
                context = context,
                onError = { cameraPermissionError = it },
            )
        }
    }

    val fallbackGalleryDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            cameraPermissionError = null
            ocrViewModel.addCapturedUris(
                context = context,
                uris = uris,
                sourceLabelPrefix = "Photo",
                onCompleteHaptic = haptics::performProcessingComplete,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris ->
        if (uris.isNotEmpty()) {
            cameraPermissionError = null
            ocrViewModel.addCapturedUris(
                context = context,
                uris = uris,
                sourceLabelPrefix = "Photo",
                onCompleteHaptic = haptics::performProcessingComplete,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    fun launchGalleryPicker() {
        haptics.performButtonPress()
        com.example.core.SafePickerLaunchers.launch(
            launcher = galleryPicker,
            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            context = context,
            fallbackErrorMessage = "No image picker available on this device.",
            onError = { cameraPermissionError = it },
            onFallback = { fallbackGalleryDocPicker.launch(arrayOf("image/*")) },
        )
    }

    BackHandler {
        if (uiState.isBusyScanning || uiState.isExporting) {
            haptics.performLightTick()
            ocrViewModel.cancelWork()
        } else {
            haptics.performLightTick()
            onBack()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("ocr_scanner_screen"),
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
                    .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.Space12),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
            ) {
                // Header
                GlassmorphicTopBar(
                    title = stringResource(R.string.ocr_scanner_title),
                    subtitle = stringResource(R.string.ocr_scanner_subtitle),
                    onBack = {
                        haptics.performLightTick()
                        if (uiState.isBusyScanning || uiState.isExporting) ocrViewModel.cancelWork()
                        onBack()
                    },
                    backButtonTestTag = "ocr_scanner_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            haptics.performLightTick()
                            toggle()
                        }
                    },
                    favoriteButtonTestTag = "ocr_scanner_favorite_btn",
                )

                // Offline On-Device Privacy Badge + Quick Add Actions when pages exist
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.pages.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                            OutlinedButton(
                                onClick = { rewardedGate.runGatedSelection { requestCameraAndCapture() } },
                                enabled = !uiState.isBusyScanning && !uiState.isExporting,
                                shape = StudioGrid.ShapeSm,
                                modifier = Modifier.testTag("ocr_scanner_add_camera_btn"),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(StudioGrid.Space4))
                                Text("+ Camera", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { rewardedGate.runGatedSelection { launchGalleryPicker() } },
                                enabled = !uiState.isBusyScanning && !uiState.isExporting,
                                shape = StudioGrid.ShapeSm,
                                modifier = Modifier.testTag("ocr_scanner_add_gallery_btn"),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(StudioGrid.Space4))
                                Text("+ Photos", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (uiState.pages.isEmpty()) {
                    OcrScannerEmptyCard(
                        isBusy = uiState.isBusyScanning,
                        statusMessage = uiState.statusMessage,
                        requiresAd = rewardedGate.requiresAd,
                        isLoadingAd = rewardedGate.isLoadingAd,
                        onCaptureCamera = { rewardedGate.runGatedSelection { requestCameraAndCapture() } },
                        onPickGallery = { rewardedGate.runGatedSelection { launchGalleryPicker() } },
                        onLoadSample = {
                            haptics.performButtonPress()
                            cameraPermissionError = null
                            ocrViewModel.loadSampleDocumentScan(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                    )
                } else {
                    OcrScannedPagesCard(
                        pages = uiState.pages,
                        activePageIndex = uiState.activePageIndex,
                        totalWordCount = uiState.totalWordCount,
                        onSelectPage = { idx ->
                            haptics.performLightTick()
                            ocrViewModel.selectActivePage(idx)
                        },
                        onRemovePage = { pageId ->
                            haptics.performHeavyAction()
                            ocrViewModel.removePage(pageId)
                        },
                        onUpdateActiveText = ocrViewModel::updateActivePageText,
                        onCopyText = {
                            val textToCopy = uiState.activePage?.editedText.orEmpty()
                            if (textToCopy.isNotBlank()) {
                                haptics.performLightTick()
                                clipboard.setText(AnnotatedString(textToCopy))
                                Toast.makeText(context, "OCR text copied", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onClearAll = {
                            haptics.performHeavyAction()
                            ocrViewModel.clearAll()
                        },
                    )

                    OcrExportOptionsCard(
                        scanFilter = uiState.scanFilter,
                        outputMode = uiState.outputMode,
                        onSelectFilter = { filter ->
                            haptics.performLightTick()
                            ocrViewModel.selectFilter(filter)
                        },
                        onSelectOutputMode = { mode ->
                            haptics.performLightTick()
                            ocrViewModel.selectOutputMode(mode)
                        },
                    )

                    // Output Filename
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = StudioGrid.ShapeLg,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioGlass.cardBrush())
                                .padding(StudioGrid.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            Text(
                                text = stringResource(R.string.pdf_merge_output_name_label),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            OutlinedTextField(
                                value = uiState.outputFileName,
                                onValueChange = ocrViewModel::updateOutputFileName,
                                singleLine = true,
                                suffix = {
                                    Text(
                                        text = ".pdf",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                shape = StudioGrid.ShapeSm,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ocr_scanner_output_name_input"),
                            )
                        }
                    }

                    // Active OCR / Export Progress Banner
                    if (uiState.isBusyScanning || uiState.isExporting) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = StudioGrid.ShapeMd,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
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
                                        text = uiState.statusMessage.ifBlank { "Processing locally…" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTick()
                                            ocrViewModel.cancelWork()
                                        },
                                        modifier = Modifier.testTag("ocr_scanner_cancel_btn"),
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                                if (uiState.isExporting) {
                                    LinearProgressIndicator(
                                        progress = { uiState.progress.coerceIn(0.05f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    // Export Searchable / Text-Editable PDF CTA
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            ocrViewModel.exportSearchablePdf(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                        enabled = uiState.canExport,
                        shape = StudioGrid.ShapeMd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("ocr_scanner_export_btn"),
                    ) {
                        if (uiState.isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(StudioGrid.Space12))
                            Text(
                                text = "Building Searchable PDF…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text(
                                text = stringResource(R.string.ocr_scanner_export_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    val exportResult = uiState.exportResult
                    if (exportResult != null) {
                        OcrExportResultCard(
                            result = exportResult,
                            isSaving = uiState.isSaving,
                            saveSuccessMessage = uiState.saveSuccessMessage,
                            onSave = {
                                haptics.performButtonPress()
                                ocrViewModel.saveExportedPdf(
                                    context = context,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onShare = {
                                haptics.performButtonPress()
                                ocrViewModel.shareExportedPdf(context)
                            },
                            onPrint = {
                                haptics.performButtonPress()
                                ocrViewModel.printExportedPdf(context)
                            },
                        )
                    }
                }

                val activeError = cameraPermissionError ?: uiState.errorMessage
                if (activeError != null) {
                    StandardErrorCard(
                        message = activeError,
                        onRetry = {
                            haptics.performButtonPress()
                            val wasCameraErr = cameraPermissionError != null
                            cameraPermissionError = null
                            ocrViewModel.clearError()
                            if (wasCameraErr) {
                                requestCameraAndCapture()
                            } else if (uiState.canExport) {
                                ocrViewModel.exportSearchablePdf(
                                    context = context,
                                    onCompleteHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            }
                        },
                        onBack = onBack,
                        onReportIssue = onReportIssue,
                    )
                }

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}
