package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.RuntimeSafetyGuard
import com.example.data.model.ProcessingPrivacy
import com.example.engine.BarcodeOutputFormat
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.QrBarcodeEngine
import com.example.engine.ScannedCodeResult
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassmorphicTopBar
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

private enum class QrStudioTab(val label: String) {
    GENERATE("Generator"),
    SCAN("Scanner"),
}

@Composable
fun QrBarcodeStudioScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val rewardedGate = rememberRewardedInputGate()

    var activeTab by remember { mutableStateOf(QrStudioTab.GENERATE) }
    var format by remember { mutableStateOf(BarcodeOutputFormat.QR_CODE) }
    var inputText by remember { mutableStateOf("https://minesaf.in") }
    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exportedFile by remember { mutableStateOf<File?>(null) }

    var scannedResult by remember { mutableStateOf<ScannedCodeResult?>(null) }
    var scannedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var isScanning by remember { mutableStateOf(false) }

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEasyShare by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            RuntimeSafetyGuard.sweepStaleTempFilesAsync(context, maxAgeMs = 15L * 60_000L)
        }
    }

    LaunchedEffect(format, inputText) {
        val text = inputText.trim()
        if (text.isNotEmpty()) {
            try {
                generatedBitmap = withContext(Dispatchers.Default) {
                    when (format) {
                        BarcodeOutputFormat.QR_CODE -> QrBarcodeEngine.generateQrBitmap(text, sizePx = 720)
                        BarcodeOutputFormat.CODE_128 -> QrBarcodeEngine.generateCode128Bitmap(text)
                    }
                }
                exportedFile = null
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Could not generate code for this input."
            }
        }
    }

    fun scanUri(uri: Uri) {
        scope.launch {
            isScanning = true
            errorMessage = null
            statusBanner = null
            try {
                val safeDim = RuntimeSafetyGuard.recommendedPreviewMaxDim(context, 1400)
                val bmp = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = safeDim)
                scannedPreview = bmp
                val res = QrBarcodeEngine.scanFromBitmap(bmp)
                scannedResult = res
                if (res == null) {
                    statusBanner = "No barcode or readable code found in image. Try closer framing."
                } else {
                    haptics.performProcessingComplete()
                    statusBanner = "Decoded ${res.formatLabel} (${res.contentType})"
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Scan failed. Try a clearer photo."
            } finally {
                isScanning = false
            }
        }
    }

    val fallbackImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) scanUri(uri) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) scanUri(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { ok ->
        if (ok && pendingCameraUri != null) scanUri(pendingCameraUri!!)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            runCatching {
                val tmp = FileExportHelper.createTempFile(context, "qr_scan_cam", "jpg")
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
            errorMessage = "Camera permission denied. Choose a QR or barcode image from Gallery instead."
        }
    }

    fun launchQrCameraScan() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            runCatching {
                val tmp = FileExportHelper.createTempFile(context, "qr_scan_cam", "jpg")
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

    fun ensureExportPng(onReady: (File) -> Unit) {
        val bmp = generatedBitmap ?: return
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val prefix = if (format == BarcodeOutputFormat.QR_CODE) "fasynq_qr" else "fasynq_barcode"
                    val out = FileExportHelper.createTempFile(context, prefix, "png")
                    FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    out
                }
                exportedFile = file
                onReady(file)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errorMessage = t.localizedMessage ?: "Export failed."
            }
        }
    }

    if (showEasyShare && exportedFile != null) {
        EasyShareModalSheet(
            initialPayload = EasySharePayload(
                file = exportedFile!!,
                mimeType = "image/png",
                displayName = exportedFile!!.name,
                summary = "${format.label} · ${FileExportHelper.formatFileSize(exportedFile!!.length())}",
            ),
            onDismiss = { showEasyShare = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("qr_barcode_studio_screen"),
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
                GlassmorphicTopBar(
                    title = "QR & Barcode Studio",
                    subtitle = "Generate & scan QR codes and Code-128 barcodes offline",
                    useSecondaryAccent = true,
                    onBack = onBack,
                    backButtonTestTag = "qr_studio_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    favoriteContentDescription = "Save tool",
                )

                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                // Tab switcher: Generator vs Scanner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    QrStudioTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab; haptics.performLightTick() },
                            label = { Text(tab.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (tab == QrStudioTab.GENERATE) Icons.Rounded.QrCode2 else Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    StandardErrorCard(
                        title = "QR / Barcode Notice",
                        message = errorMessage!!,
                        onRetry = { errorMessage = null },
                        onBack = null,
                        onReportIssue = onReportIssue,
                    )
                }

                if (activeTab == QrStudioTab.GENERATE) {
                    // Format selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        BarcodeOutputFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = format == fmt,
                                onClick = { format = fmt; haptics.performLightTick() },
                                label = { Text(fmt.label) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Quick Smart Presets
                    val presets = listOf(
                        "Website" to "https://minesaf.in",
                        "Wi-Fi" to "WIFI:T:WPA;S:MyNetwork;P:MyPassword;;",
                        "UPI" to "upi://pay?pa=name@bank&pn=Fasynq",
                        "Phone" to "tel:+919876543210",
                        "Serial ID" to "FSQ-2026-00481",
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        items(presets) { (label, template) ->
                            FilterChip(
                                selected = inputText == template,
                                onClick = { inputText = template; haptics.performLightTick() },
                                label = { Text(label) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it.take(104) },
                        label = { Text(if (format == BarcodeOutputFormat.QR_CODE) "URL, Wi-Fi, UPI or Text (max 104 chars)" else "Code-128 ASCII Text (max 38 chars)") },
                        trailingIcon = {
                            com.example.ui.components.VoiceToTextMicButton(
                                onResult = { spoken -> inputText = spoken.take(104) },
                                testTag = "qr_content_mic_btn",
                                prompt = "Speak QR or barcode text…",
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_content_input"),
                    )

                    if (generatedBitmap != null) {
                        var showGeneratedFullPreview by remember { mutableStateOf(false) }
                        if (showGeneratedFullPreview) {
                            FullScreenImagePreviewModal(
                                title = "Generated ${format.label}",
                                primaryBitmap = generatedBitmap!!,
                                subtitleMeta = "${generatedBitmap!!.width} × ${generatedBitmap!!.height} px",
                                onDismiss = { showGeneratedFullPreview = false },
                            )
                        }
                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (format == BarcodeOutputFormat.QR_CODE) Modifier.aspectRatio(1.25f)
                                    else Modifier.height(190.dp),
                                ),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Image(
                                    bitmap = generatedBitmap!!.asImageBitmap(),
                                    contentDescription = "Generated ${format.label}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(StudioGrid.Space16),
                                )
                                FullPreviewActionPill(
                                    onClick = { showGeneratedFullPreview = true },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(StudioGrid.Space12),
                                    testTag = "qr_generated_full_preview_btn",
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            Button(
                                onClick = {
                                    ensureExportPng { file ->
                                        scope.launch {
                                            val res = withContext(Dispatchers.IO) {
                                                FileExportHelper.saveFileToDevice(context, file, "image/png", file.name)
                                            }
                                            res.onSuccess { msg ->
                                                haptics.performProcessingComplete()
                                                statusBanner = msg
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Save failed."
                                            }
                                        }
                                    }
                                },
                                shape = StudioGrid.ShapeSm,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(StudioGrid.PrimaryButtonHeight)
                                    .testTag("qr_save_btn"),
                            ) {
                                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save HD PNG")
                            }
                            EasyShareActionButton(
                                onClick = { ensureExportPng { showEasyShare = true } },
                                modifier = Modifier.weight(1f),
                                testTag = "qr_easy_share_btn",
                            )
                        }
                    }
                } else {
                    // SCAN TAB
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
                                .padding(StudioGrid.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Text("Scan Barcode or Printed Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Capture a barcode, product label, URL, or code sheet from camera or gallery. Everything decodes locally on-device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            ) {
                                Button(
                                    onClick = {
                                        rewardedGate.runGatedSelection {
                                            launchQrCameraScan()
                                        }
                                    },
                                    shape = StudioGrid.ShapeSm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(StudioGrid.PrimaryButtonHeight)
                                        .testTag("qr_scan_camera_btn"),
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Camera", maxLines = 1)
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
                                            com.example.core.SafePickerLaunchers.launch(
                                                launcher = photoPicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                context = context,
                                                fallbackErrorMessage = "No image picker available on this device.",
                                                onError = { errorMessage = it },
                                                onFallback = { fallbackImagePicker.launch(arrayOf("image/*")) },
                                            )
                                        }
                                    },
                                    shape = StudioGrid.ShapeSm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(StudioGrid.PrimaryButtonHeight)
                                        .testTag("qr_scan_gallery_btn"),
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gallery")
                                }
                            }
                        }
                    }

                    if (isScanning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Decoding locally…")
                        }
                    }

                    if (scannedPreview != null) {
                        var showScannedFullPreview by remember { mutableStateOf(false) }
                        if (showScannedFullPreview) {
                            FullScreenImagePreviewModal(
                                title = "Scanned Barcode Image",
                                primaryBitmap = scannedPreview!!,
                                subtitleMeta = "${scannedPreview!!.width} × ${scannedPreview!!.height} px",
                                onDismiss = { showScannedFullPreview = false },
                            )
                        }
                        Surface(
                            shape = StudioGrid.ShapeMd,
                            border = StudioGlass.cardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    bitmap = scannedPreview!!.asImageBitmap(),
                                    contentDescription = "Scanned image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                FullPreviewActionPill(
                                    onClick = { showScannedFullPreview = true },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(StudioGrid.Space8),
                                    testTag = "qr_scanned_full_preview_btn",
                                )
                            }
                        }
                    }

                    if (scannedResult != null) {
                        val res = scannedResult!!
                        Surface(
                            shape = StudioGrid.ShapeLg,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_scan_result_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Text(
                                    text = "${res.formatLabel} · ${res.contentType}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = res.rawValue,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                ) {
                                    Button(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Scanned Code", res.rawValue))
                                            statusBanner = "Copied value to clipboard."
                                            haptics.performLightTick()
                                        },
                                        shape = StudioGrid.ShapeSm,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy")
                                    }
                                    if (res.isUrl) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.rawValue)))
                                                }.onFailure { errorMessage = "No browser found to open link." }
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Link")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                inputText = res.rawValue
                                                activeTab = QrStudioTab.GENERATE
                                            },
                                            shape = StudioGrid.ShapeSm,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Rounded.QrCode2, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Make QR")
                                        }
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

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}
