package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private enum class ScanFilterMode(val label: String) {
    MAGIC_SCAN("Magic Scan"),
    CRISP_BW("Crisp B&W"),
    GRAYSCALE("Grayscale"),
    ORIGINAL("Original"),
}

private data class ScannedDocPage(
    val id: Long,
    val rawBitmap: Bitmap,
    val processedBitmap: Bitmap,
    val filter: ScanFilterMode,
    val perspectiveInset: Float,
    val ocrText: String = "",
)

@Composable
fun DocumentScannerProScreen(
    onOpenAiAssistantWithText: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = StudioGlass.isDarkThemeSurface()
    val cardBg = if (isDark) Color(0xFF181A1F) else Color(0xFFFFFFFF)
    val borderCol = if (isDark) Color(0xFF2E333E) else Color(0xFFE5E0D8)

    val pages = remember { mutableStateListOf<ScannedDocPage>() }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var activeFilter by remember { mutableStateOf(ScanFilterMode.MAGIC_SCAN) }
    var perspectiveInset by remember { mutableFloatStateOf(0.04f) }
    var isProcessing by remember { mutableStateOf(false) }
    var exportedPdf by remember { mutableStateOf<File?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var statusMessage by remember { mutableStateOf("") }

    fun ingestBitmaps(rawList: List<Bitmap>) {
        if (rawList.isEmpty()) return
        isProcessing = true
        statusMessage = "Auto-cropping & applying ${activeFilter.label}..."
        scope.launch {
            val added = withContext(Dispatchers.Default) {
                rawList.map { raw ->
                    val downscaled = limitBitmapDimension(raw, 1600)
                    val enhanced = processDocumentPage(downscaled, activeFilter, perspectiveInset)
                    val extracted = runCatching {
                        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                        val result = recognizer.process(InputImage.fromBitmap(enhanced, 0)).await()
                        result.text.trim()
                    }.getOrDefault("")
                    ScannedDocPage(
                        id = System.nanoTime(),
                        rawBitmap = downscaled,
                        processedBitmap = enhanced,
                        filter = activeFilter,
                        perspectiveInset = perspectiveInset,
                        ocrText = extracted,
                    )
                }
            }
            pages.addAll(added)
            selectedIdx = pages.lastIndex.coerceAtLeast(0)
            isProcessing = false
            statusMessage = "Scanned ${pages.size} page(s) with Auto-Crop & OCR ready."
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }
                if (bmp != null) ingestBitmaps(listOf(bmp))
            }
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val file = File(FileExportHelper.getTempDir(context), "scan_capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCaptureUri = uri
            com.example.core.SafePickerLaunchers.launch(
                launcher = takePictureLauncher,
                input = uri,
                context = context,
                fallbackErrorMessage = "No camera app available. Use Import Pages instead.",
            )
        }.onFailure {
            Toast.makeText(context, it.localizedMessage ?: "Unable to open camera.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(context, "Camera permission denied. You can still import photos from Gallery.", Toast.LENGTH_LONG).show()
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                uris.mapNotNull { u ->
                    context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) }
                }
            }
            ingestBitmaps(loaded)
        }
    }

    fun reprocessSelectedPage(newFilter: ScanFilterMode, newInset: Float) {
        val idx = selectedIdx.takeIf { it in pages.indices } ?: return
        val current = pages[idx]
        activeFilter = newFilter
        perspectiveInset = newInset
        scope.launch {
            val updated = withContext(Dispatchers.Default) {
                processDocumentPage(current.rawBitmap, newFilter, newInset)
            }
            if (idx in pages.indices) {
                pages[idx] = current.copy(
                    processedBitmap = updated,
                    filter = newFilter,
                    perspectiveInset = newInset,
                )
            }
        }
    }

    val combinedOcrText = remember(pages.toList()) {
        pages.mapIndexedNotNull { i, p ->
            p.ocrText.takeIf { it.isNotBlank() }?.let { "--- Page ${i + 1} ---\n$it" }
        }.joinToString("\n\n")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("doc_scanner_pro_screen"),
    ) {
        Surface(color = cardBg, border = BorderStroke(1.dp, borderCol)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("scanner_pro_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Document Scanner Pro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Auto-Crop, Perspective Fix, Magic Scan & OCR PDF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(StudioGrid.ScreenHorizontal, StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "capture_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) launchCameraCapture() else com.example.core.SafePickerLaunchers.launch(
                                launcher = cameraPermissionLauncher,
                                input = Manifest.permission.CAMERA,
                                context = context,
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("scanner_camera_btn"),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera Scan")
                    }
                    OutlinedButton(
                        onClick = {
                            com.example.core.SafePickerLaunchers.launch(
                                launcher = galleryPicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                context = context,
                                fallbackErrorMessage = "No image picker available on this device.",
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("scanner_gallery_btn"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Pages")
                    }
                }
            }

            if (isProcessing) {
                item(key = "scanner_loading") {
                    Surface(shape = RoundedCornerShape(14.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(statusMessage.ifBlank { "Scanning..." }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            val currentPage = pages.getOrNull(selectedIdx)
            if (currentPage == null) {
                item(key = "scanner_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Ready to Scan Documents", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Capture with Camera or import photos. Auto-Edge detection flattens perspective, removes glare/shadows, extracts OCR text, and builds searchable PDFs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "scanner_preview") {
                    var showScanFullPreview by remember { mutableStateOf(false) }
                    if (showScanFullPreview) {
                        FullScreenImagePreviewModal(
                            title = "Scanned Page ${selectedIdx + 1} of ${pages.size}",
                            primaryBitmap = currentPage.processedBitmap,
                            originalBitmap = currentPage.rawBitmap,
                            primaryLabel = currentPage.filter.label,
                            originalLabel = "Raw Capture",
                            subtitleMeta = "${currentPage.processedBitmap.width} × ${currentPage.processedBitmap.height} px",
                            onDismiss = { showScanFullPreview = false },
                        )
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Page ${selectedIdx + 1} of ${pages.size}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                FullPreviewActionPill(
                                    onClick = { showScanFullPreview = true },
                                    testTag = "scanner_full_preview_btn",
                                )
                                IconButton(
                                    onClick = {
                                        pages.removeAt(selectedIdx)
                                        selectedIdx = (selectedIdx - 1).coerceAtLeast(0)
                                    },
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove page", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Image(
                                bitmap = currentPage.processedBitmap.asImageBitmap(),
                                contentDescription = "Scanned page preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.75f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0F172A)),
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ScanFilterMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = currentPage.filter == mode,
                                        onClick = { reprocessSelectedPage(mode, currentPage.perspectiveInset) },
                                        label = { Text(mode.label) },
                                    )
                                }
                            }
                            Text(
                                text = "Auto-Perspective & Margin Trim: ${(currentPage.perspectiveInset * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Slider(
                                value = currentPage.perspectiveInset,
                                onValueChange = { reprocessSelectedPage(currentPage.filter, it) },
                                valueRange = 0f..0.16f,
                            )
                        }
                    }
                }

                if (pages.size > 1) {
                    item(key = "scanner_thumbnails") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(pages) { index, page ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (index == selectedIdx) 2.5.dp else 1.dp,
                                            color = if (index == selectedIdx) MaterialTheme.colorScheme.primary else borderCol,
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable { selectedIdx = index },
                                ) {
                                    Image(
                                        bitmap = page.processedBitmap.asImageBitmap(),
                                        contentDescription = "Page ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }

                if (combinedOcrText.isNotBlank()) {
                    item(key = "scanner_ocr_ai_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Extracted OCR Text (${combinedOcrText.length} chars)", fontWeight = FontWeight.Bold)
                                Text(
                                    text = combinedOcrText.take(260) + if (combinedOcrText.length > 260) "…" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { onOpenAiAssistantWithText(combinedOcrText) },
                                    modifier = Modifier.fillMaxWidth().testTag("scanner_ask_ai_btn"),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Summarize / Translate / Q&A with AI Assistant")
                                }
                            }
                        }
                    }
                }

                item(key = "scanner_export_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                isProcessing = true
                                statusMessage = "Building searchable PDF..."
                                scope.launch {
                                    val pdf = withContext(Dispatchers.IO) {
                                        buildPdfFromBitmaps(
                                            context = context,
                                            bitmaps = pages.map { it.processedBitmap },
                                            fileName = "Fasynq_MagicScan_${System.currentTimeMillis()}.pdf",
                                            quality = 86,
                                            watermark = null,
                                        )
                                    }
                                    exportedPdf = pdf
                                    val saved = withContext(Dispatchers.IO) {
                                        FileExportHelper.saveFileToDevice(context, pdf, "application/pdf", pdf.name)
                                    }
                                    isProcessing = false
                                    Toast.makeText(
                                        context,
                                        saved.getOrElse { it.localizedMessage ?: "Export failed" },
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("scanner_export_pdf_btn"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save OCR PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val existing = exportedPdf
                                scope.launch {
                                    val file = existing ?: withContext(Dispatchers.IO) {
                                        buildPdfFromBitmaps(
                                            context = context,
                                            bitmaps = pages.map { it.processedBitmap },
                                            fileName = "Fasynq_MagicScan_${System.currentTimeMillis()}.pdf",
                                            quality = 86,
                                            watermark = null,
                                        )
                                    }
                                    exportedPdf = file
                                    FileExportHelper.shareFile(context, file, "application/pdf", "Share Scanned PDF")
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("scanner_share_pdf_btn"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }
                }
            }
        }
    }
}

private fun limitBitmapDimension(src: Bitmap, maxDim: Int): Bitmap {
    val maxSide = maxOf(src.width, src.height)
    if (maxSide <= maxDim) return src
    val scale = maxDim.toFloat() / maxSide.toFloat()
    return Bitmap.createScaledBitmap(
        src,
        (src.width * scale).toInt().coerceAtLeast(1),
        (src.height * scale).toInt().coerceAtLeast(1),
        true,
    )
}

private fun processDocumentPage(
    src: Bitmap,
    filter: ScanFilterMode,
    perspectiveInset: Float,
): Bitmap {
    // 1. Perspective rectification + edge auto-crop via setPolyToPoly
    val w = src.width.toFloat()
    val h = src.height.toFloat()
    val insetX = w * perspectiveInset.coerceIn(0f, 0.2f)
    val insetY = h * perspectiveInset.coerceIn(0f, 0.2f)
    val srcPts = floatArrayOf(
        insetX, insetY,
        w - insetX, insetY,
        w - insetX * 0.7f, h - insetY,
        insetX * 0.7f, h - insetY,
    )
    val dstPts = floatArrayOf(
        0f, 0f,
        w, 0f,
        w, h,
        0f, h,
    )
    val matrix = Matrix()
    matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

    val rectified = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(rectified)
    canvas.drawColor(AndroidColor.WHITE)
    canvas.drawBitmap(src, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))

    if (filter == ScanFilterMode.ORIGINAL) return rectified

    // 2. Apply studio document filters (Magic Scan glare/shadow cleanup, Crisp B&W, Grayscale)
    val out = Bitmap.createBitmap(rectified.width, rectified.height, Bitmap.Config.ARGB_8888)
    val outCanvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    when (filter) {
        ScanFilterMode.GRAYSCALE -> {
            val cm = ColorMatrix().apply { setSaturation(0f) }
            paint.colorFilter = ColorMatrixColorFilter(cm)
            outCanvas.drawBitmap(rectified, 0f, 0f, paint)
            return out
        }
        ScanFilterMode.MAGIC_SCAN -> {
            // High-clarity document whitening + shadow lift + vibrant ink contrast
            val contrast = 1.38f
            val brightness = 24f
            val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
            val cm = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
            outCanvas.drawBitmap(rectified, 0f, 0f, paint)
            return out
        }
        ScanFilterMode.CRISP_BW -> {
            val pw = rectified.width
            val ph = rectified.height
            val pixels = IntArray(pw * ph)
            rectified.getPixels(pixels, 0, pw, 0, 0, pw, ph)
            var sumLuma = 0L
            for (p in pixels) {
                sumLuma += ((AndroidColor.red(p) * 299 + AndroidColor.green(p) * 587 + AndroidColor.blue(p) * 114) / 1000)
            }
            val threshold = ((sumLuma / pixels.size.coerceAtLeast(1)).toInt() - 18).coerceIn(85, 200)
            for (i in pixels.indices) {
                val p = pixels[i]
                val luma = (AndroidColor.red(p) * 299 + AndroidColor.green(p) * 587 + AndroidColor.blue(p) * 114) / 1000
                pixels[i] = if (luma > threshold) AndroidColor.WHITE else AndroidColor.rgb(18, 20, 24)
            }
            out.setPixels(pixels, 0, pw, 0, 0, pw, ph)
            return out
        }
        ScanFilterMode.ORIGINAL -> return rectified
    }
}
