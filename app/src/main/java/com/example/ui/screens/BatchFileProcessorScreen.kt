package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.FileExportHelper
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private enum class BatchOperation(val label: String, val isPdfMode: Boolean) {
    IMG_COMPRESS("Compress Images", false),
    IMG_WATERMARK("Watermark Images", false),
    IMG_CONVERT("Convert Format", false),
    IMG_STRIP_EXIF("Strip EXIF Metadata", false),
    PDF_COMPRESS("Compress PDFs", true),
    PDF_WATERMARK("Watermark PDFs", true),
}

private data class BatchResultItem(
    val sourceName: String,
    val originalBytes: Long,
    val outputFile: File,
    val mimeType: String,
)

@Composable
fun BatchFileProcessorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = StudioGlass.isDarkThemeSurface()
    val cardBg = if (isDark) Color(0xFF181A1F) else Color(0xFFFFFFFF)
    val borderCol = if (isDark) Color(0xFF2E333E) else Color(0xFFE5E0D8)

    var operation by remember { mutableStateOf(BatchOperation.IMG_COMPRESS) }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val results = remember { mutableStateListOf<BatchResultItem>() }
    var qualityPct by remember { mutableFloatStateOf(72f) }
    var targetFormat by remember { mutableStateOf("JPG") }
    var watermarkText by remember { mutableStateOf("Fasynq Pro") }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusLabel by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris.clear()
            selectedUris.addAll(uris)
            results.clear()
            statusLabel = "${uris.size} photo(s) queued for ${operation.label}."
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris.clear()
            selectedUris.addAll(uris)
            results.clear()
            statusLabel = "${uris.size} PDF file(s) queued for ${operation.label}."
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("batch_processor_screen"),
    ) {
        Surface(color = cardBg, border = BorderStroke(1.dp, borderCol)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("batch_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Batch File Processor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Multi-Photo & Multi-PDF Queue Engine", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(StudioGrid.ScreenHorizontal, StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "batch_op_card") {
                Surface(shape = RoundedCornerShape(16.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("1. Choose Batch Action", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BatchOperation.entries.forEach { op ->
                                FilterChip(
                                    selected = operation == op,
                                    onClick = {
                                        if (operation.isPdfMode != op.isPdfMode) {
                                            selectedUris.clear()
                                            results.clear()
                                        }
                                        operation = op
                                    },
                                    label = { Text(op.label) },
                                )
                            }
                        }

                        if (operation == BatchOperation.IMG_COMPRESS || operation == BatchOperation.PDF_COMPRESS) {
                            Text("Compression Quality: ${qualityPct.toInt()}%", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = qualityPct,
                                onValueChange = { qualityPct = it },
                                valueRange = 30f..95f,
                            )
                        }

                        if (operation == BatchOperation.IMG_CONVERT) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("JPG", "PNG", "WEBP").forEach { fmt ->
                                    FilterChip(
                                        selected = targetFormat == fmt,
                                        onClick = { targetFormat = fmt },
                                        label = { Text("Export as $fmt") },
                                    )
                                }
                            }
                        }

                        if (operation == BatchOperation.IMG_WATERMARK || operation == BatchOperation.PDF_WATERMARK) {
                            OutlinedTextField(
                                value = watermarkText,
                                onValueChange = { watermarkText = it },
                                label = { Text("Watermark Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (operation.isPdfMode) {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = pdfPicker,
                                            input = arrayOf("application/pdf"),
                                            context = context,
                                            fallbackErrorMessage = "No PDF picker available on this device.",
                                        )
                                    } else {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = imagePicker,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            context = context,
                                            fallbackErrorMessage = "No image picker available on this device.",
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("batch_pick_files_btn"),
                            ) {
                                Icon(
                                    if (operation.isPdfMode) Icons.Rounded.PictureAsPdf else Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (selectedUris.isEmpty()) "Select Files" else "${selectedUris.size} Selected")
                            }
                            Button(
                                onClick = {
                                    if (selectedUris.isEmpty()) return@Button
                                    isProcessing = true
                                    results.clear()
                                    progress = 0f
                                    scope.launch {
                                        val total = selectedUris.size
                                        selectedUris.forEachIndexed { idx, uri ->
                                            statusLabel = "Processing ${idx + 1} of $total..."
                                            progress = (idx + 0.3f) / total.toFloat()
                                            val item = withContext(Dispatchers.IO) {
                                                processSingleBatchFile(
                                                    context = context,
                                                    uri = uri,
                                                    index = idx + 1,
                                                    op = operation,
                                                    quality = qualityPct.toInt(),
                                                    format = targetFormat,
                                                    watermark = watermarkText,
                                                )
                                            }
                                            if (item != null) results.add(item)
                                            progress = (idx + 1f) / total.toFloat()
                                        }
                                        isProcessing = false
                                        statusLabel = "Completed ${results.size}/$total file(s)."
                                    }
                                },
                                enabled = selectedUris.isNotEmpty() && !isProcessing,
                                modifier = Modifier.weight(1f).testTag("batch_run_btn"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Run Batch")
                            }
                        }

                        if (isProcessing || statusLabel.isNotBlank()) {
                            Text(statusLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            if (isProcessing) {
                                LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                val totalBefore = results.sumOf { it.originalBytes }
                val totalAfter = results.sumOf { it.outputFile.length() }
                item(key = "batch_summary_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Batch Queue Complete (${results.size} files)", fontWeight = FontWeight.Bold)
                                    Text(
                                        "${FileExportHelper.formatFileSize(totalBefore)} → ${FileExportHelper.formatFileSize(totalAfter)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        var savedCount = 0
                                        withContext(Dispatchers.IO) {
                                            results.forEach { r ->
                                                if (FileExportHelper.saveFileToDevice(context, r.outputFile, r.mimeType, r.outputFile.name).isSuccess) {
                                                    savedCount++
                                                }
                                            }
                                        }
                                        Toast.makeText(context, "Saved $savedCount/${results.size} files to Fasynq folder", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("batch_save_all_btn"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save All ${results.size} Files to Device")
                            }
                        }
                    }
                }

                items(results, key = { it.outputFile.absolutePath }) { item ->
                    Surface(shape = RoundedCornerShape(14.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.DynamicFeed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.outputFile.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${FileExportHelper.formatFileSize(item.originalBytes)} → ${FileExportHelper.formatFileSize(item.outputFile.length())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { FileExportHelper.shareFile(context, item.outputFile, item.mimeType, "Share ${item.outputFile.name}") }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share file")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun processSingleBatchFile(
    context: android.content.Context,
    uri: Uri,
    index: Int,
    op: BatchOperation,
    quality: Int,
    format: String,
    watermark: String,
): BatchResultItem? {
    val srcName = FileExportHelper.getDisplayName(context, uri)
    val origBytes = FileExportHelper.getFileSizeBytes(context, uri)
    return runCatching {
        if (op.isPdfMode) {
            val tempIn = File(FileExportHelper.getTempDir(context), "batch_in_${index}_${System.currentTimeMillis()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempIn).use { output -> input.copyTo(output) }
            } ?: return null
            val outPdf = when (op) {
                BatchOperation.PDF_COMPRESS -> reencodePdf(context, tempIn, quality = quality.coerceIn(35, 90), watermark = null)
                BatchOperation.PDF_WATERMARK -> reencodePdf(context, tempIn, quality = 80, watermark = watermark.ifBlank { "Fasynq" })
                else -> tempIn
            }
            BatchResultItem(srcName, origBytes, outPdf, "application/pdf")
        } else {
            val rawBmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val processed = when (op) {
                BatchOperation.IMG_WATERMARK -> stampBitmapWatermark(rawBmp, watermark.ifBlank { "Fasynq" })
                BatchOperation.IMG_STRIP_EXIF -> rawBmp.copy(Bitmap.Config.ARGB_8888, false)
                else -> rawBmp
            }
            val (ext, mime, compressFmt) = when {
                op == BatchOperation.IMG_CONVERT && format == "PNG" -> Triple("png", "image/png", Bitmap.CompressFormat.PNG)
                op == BatchOperation.IMG_CONVERT && format == "WEBP" -> {
                    val webpFmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                    Triple("webp", "image/webp", webpFmt)
                }
                else -> Triple("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG)
            }
            val q = if (op == BatchOperation.IMG_COMPRESS) quality.coerceIn(30, 95) else 90
            val outFile = File(FileExportHelper.getTempDir(context), "Fasynq_Batch_${index}_${System.currentTimeMillis()}.$ext")
            FileOutputStream(outFile).use { processed.compress(compressFmt, q, it) }
            BatchResultItem(srcName, origBytes, outFile, mime)
        }
    }.getOrNull()
}
