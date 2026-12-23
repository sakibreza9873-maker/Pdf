package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private enum class PassportPhotoPreset(val label: String, val widthMm: Float, val heightMm: Float) {
    INDIA_PASSPORT("India Passport (35×45mm)", 35f, 45f),
    US_VISA("US / Visa (51×51mm)", 51f, 51f),
    PAN_EXAM("PAN / Exam (25×35mm)", 25f, 35f),
    STAMP("Stamp (20×25mm)", 20f, 25f),
}

private enum class PrintSheetSize(val label: String, val widthMm: Float, val heightMm: Float) {
    SHEET_4X6("4×6 in Photo Paper", 101.6f, 152.4f),
    SHEET_A4("A4 Print Sheet", 210f, 297f),
}

@Composable
fun PassportSheetMakerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = StudioGlass.isDarkThemeSurface()
    val cardBg = if (isDark) Color(0xFF181A1F) else Color(0xFFFFFFFF)
    val borderCol = if (isDark) Color(0xFF2E333E) else Color(0xFFE5E0D8)

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sheetPreview by remember { mutableStateOf<Bitmap?>(null) }
    var photoPreset by remember { mutableStateOf(PassportPhotoPreset.INDIA_PASSPORT) }
    var sheetSize by remember { mutableStateOf(PrintSheetSize.SHEET_4X6) }
    var copyCount by remember { mutableIntStateOf(8) }
    var showCutBorders by remember { mutableStateOf(true) }
    var bgColorInt by remember { mutableIntStateOf(AndroidColor.WHITE) }
    var isExporting by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
            if (bmp != null) {
                sourceBitmap = bmp
            } else {
                Toast.makeText(context, "Unable to decode selected photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(sourceBitmap, photoPreset, sheetSize, copyCount, showCutBorders, bgColorInt) {
        val src = sourceBitmap ?: return@LaunchedEffect
        sheetPreview = withContext(Dispatchers.Default) {
            renderPassportSheet(
                source = src,
                preset = photoPreset,
                sheet = sheetSize,
                copies = copyCount,
                drawCutLines = showCutBorders,
                photoBgColor = bgColorInt,
                dpi = 120f,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("passport_sheet_maker_screen"),
    ) {
        Surface(color = cardBg, border = BorderStroke(1.dp, borderCol)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("passport_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Passport & ID Sheet Maker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Print-ready A4 & 4×6 sheets @ 300 DPI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        com.example.core.SafePickerLaunchers.launch(
                            launcher = photoPicker,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            context = context,
                            fallbackErrorMessage = "No image picker available on this device.",
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("passport_pick_photo_btn"),
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (sourceBitmap == null) "Pick Photo" else "Change")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(StudioGrid.ScreenHorizontal, StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "sheet_preview_card") {
                var showSheetFullPreview by remember { mutableStateOf(false) }
                val preview = sheetPreview
                if (showSheetFullPreview && preview != null) {
                    FullScreenImagePreviewModal(
                        title = "${sheetSize.label} Print Sheet",
                        primaryBitmap = preview,
                        originalBitmap = sourceBitmap,
                        primaryLabel = "Print Sheet (${photoPreset.label})",
                        originalLabel = "Source Photo",
                        subtitleMeta = "${preview.width} × ${preview.height} px · 300 DPI",
                        onDismiss = { showSheetFullPreview = false },
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .aspectRatio(sheetSize.widthMm / sheetSize.heightMm)
                            .background(Color(0xFFF3F4F6), RoundedCornerShape(10.dp))
                            .border(1.dp, borderCol, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (preview != null) {
                            Image(
                                bitmap = preview.asImageBitmap(),
                                contentDescription = "Passport print sheet preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showSheetFullPreview = true },
                            )
                            FullPreviewActionPill(
                                onClick = { showSheetFullPreview = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp),
                                testTag = "passport_sheet_full_preview_btn",
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.clickable {
                                    com.example.core.SafePickerLaunchers.launch(
                                        launcher = photoPicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        fallbackErrorMessage = "No image picker available on this device.",
                                    )
                                }.padding(24.dp),
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("Tap to pick a photo or BG Remover cutout", fontWeight = FontWeight.SemiBold)
                                Text("Generates crisp 300 DPI print sheets with cut lines", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item(key = "sheet_controls_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("1. Photo Size Standard", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PassportPhotoPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = photoPreset == preset,
                                    onClick = { photoPreset = preset },
                                    label = { Text(preset.label) },
                                )
                            }
                        }

                        Text("2. Paper Sheet Size", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrintSheetSize.entries.forEach { sz ->
                                FilterChip(
                                    selected = sheetSize == sz,
                                    onClick = { sheetSize = sz },
                                    label = { Text(sz.label) },
                                )
                            }
                        }

                        Text("3. Number of Copies", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(4, 6, 8, 12, 16, 24, 30).forEach { count ->
                                FilterChip(
                                    selected = copyCount == count,
                                    onClick = { copyCount = count },
                                    label = { Text("$count photos") },
                                )
                            }
                        }

                        Text("4. Backdrop Fill (for Transparent Cutouts)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val swatches = listOf(
                                AndroidColor.WHITE to "White",
                                AndroidColor.parseColor("#E0F2FE") to "Sky",
                                AndroidColor.parseColor("#F1F5F9") to "Studio Gray",
                                AndroidColor.parseColor("#1D4ED8") to "Visa Blue",
                            )
                            swatches.forEach { (colInt, _) ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(colInt))
                                        .border(
                                            width = if (bgColorInt == colInt) 3.dp else 1.dp,
                                            color = if (bgColorInt == colInt) MaterialTheme.colorScheme.primary else borderCol,
                                            shape = CircleShape,
                                        )
                                        .clickable { bgColorInt = colInt },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Show Scissor Cut-Guide Borders", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(checked = showCutBorders, onCheckedChange = { showCutBorders = it })
                        }
                    }
                }
            }

            item(key = "sheet_export_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val src = sourceBitmap ?: return@Button
                            isExporting = true
                            scope.launch {
                                val res = exportSheetAsPng(context, src, photoPreset, sheetSize, copyCount, showCutBorders, bgColorInt)
                                isExporting = false
                                Toast.makeText(
                                    context,
                                    res.getOrElse { it.localizedMessage ?: "Export failed" },
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        enabled = sourceBitmap != null && !isExporting,
                        modifier = Modifier.weight(1f).testTag("passport_export_png_btn"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save HD PNG")
                    }
                    OutlinedButton(
                        onClick = {
                            val src = sourceBitmap ?: return@OutlinedButton
                            isExporting = true
                            scope.launch {
                                val res = exportSheetAsPdf(context, src, photoPreset, sheetSize, copyCount, showCutBorders, bgColorInt)
                                isExporting = false
                                res.onSuccess { file ->
                                    val saved = FileExportHelper.saveFileToDevice(context, file, "application/pdf", file.name)
                                    Toast.makeText(
                                        context,
                                        saved.getOrElse { "PDF ready" },
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }.onFailure {
                                    Toast.makeText(context, it.localizedMessage ?: "PDF failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = sourceBitmap != null && !isExporting,
                        modifier = Modifier.weight(1f).testTag("passport_export_pdf_btn"),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print PDF")
                    }
                }
            }

            if (sourceBitmap != null) {
                item(key = "sheet_share_btn") {
                    OutlinedButton(
                        onClick = {
                            val src = sourceBitmap ?: return@OutlinedButton
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    val hiRes = renderPassportSheet(src, photoPreset, sheetSize, copyCount, showCutBorders, bgColorInt, 300f)
                                    File(FileExportHelper.getTempDir(context), "Fasynq_PassportSheet_${System.currentTimeMillis()}.png").also { f ->
                                        FileOutputStream(f).use { hiRes.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                    }
                                }
                                FileExportHelper.shareFile(context, file, "image/png", "Share Passport Sheet")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("passport_share_btn"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share 300 DPI Sheet")
                    }
                }
            }
        }
    }
}

private fun renderPassportSheet(
    source: Bitmap,
    preset: PassportPhotoPreset,
    sheet: PrintSheetSize,
    copies: Int,
    drawCutLines: Boolean,
    photoBgColor: Int,
    dpi: Float,
): Bitmap {
    val pxPerMm = dpi / 25.4f
    val sheetW = (sheet.widthMm * pxPerMm).toInt().coerceAtLeast(300)
    val sheetH = (sheet.heightMm * pxPerMm).toInt().coerceAtLeast(300)
    val photoW = (preset.widthMm * pxPerMm).toInt().coerceAtLeast(40)
    val photoH = (preset.heightMm * pxPerMm).toInt().coerceAtLeast(40)
    val marginPx = (5f * pxPerMm).toInt()
    val gapPx = (3.5f * pxPerMm).toInt()

    val result = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawColor(AndroidColor.WHITE)

    val cols = ((sheetW - marginPx * 2 + gapPx) / (photoW + gapPx)).coerceAtLeast(1)
    val rows = ((sheetH - marginPx * 2 + gapPx) / (photoH + gapPx)).coerceAtLeast(1)
    val maxFit = cols * rows
    val count = copies.coerceIn(1, maxFit)

    val bgPaint = Paint().apply { color = photoBgColor; style = Paint.Style.FILL }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#94A3B8")
        style = Paint.Style.STROKE
        strokeWidth = (dpi / 150f).coerceAtLeast(1f)
    }

    // Center-crop source bitmap to preset aspect ratio
    val targetRatio = preset.widthMm / preset.heightMm
    val srcRatio = source.width.toFloat() / source.height.toFloat()
    val cropRect = if (srcRatio > targetRatio) {
        val newW = (source.height * targetRatio).toInt()
        val dx = (source.width - newW) / 2
        Rect(dx, 0, dx + newW, source.height)
    } else {
        val newH = (source.width / targetRatio).toInt()
        val dy = (source.height - newH) / 2
        Rect(0, dy, source.width, dy + newH)
    }

    val totalGridW = cols * photoW + (cols - 1) * gapPx
    val startX = ((sheetW - totalGridW) / 2).coerceAtLeast(marginPx)

    for (i in 0 until count) {
        val r = i / cols
        val c = i % cols
        val left = startX + c * (photoW + gapPx)
        val top = marginPx + r * (photoH + gapPx)
        val dst = Rect(left, top, left + photoW, top + photoH)
        canvas.drawRect(dst, bgPaint)
        canvas.drawBitmap(source, cropRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        if (drawCutLines) {
            canvas.drawRect(dst, borderPaint)
        }
    }
    return result
}

private suspend fun exportSheetAsPng(
    context: Context,
    src: Bitmap,
    preset: PassportPhotoPreset,
    sheet: PrintSheetSize,
    copies: Int,
    cutLines: Boolean,
    bgColorInt: Int,
): Result<String> = withContext(Dispatchers.IO) {
    val bmp = renderPassportSheet(src, preset, sheet, copies, cutLines, bgColorInt, 300f)
    val outFile = File(FileExportHelper.getTempDir(context), "Fasynq_Passport_${preset.name}_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    FileExportHelper.saveFileToDevice(context, outFile, "image/png", outFile.name)
}

private suspend fun exportSheetAsPdf(
    context: Context,
    src: Bitmap,
    preset: PassportPhotoPreset,
    sheet: PrintSheetSize,
    copies: Int,
    cutLines: Boolean,
    bgColorInt: Int,
): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
        val bmp = renderPassportSheet(src, preset, sheet, copies, cutLines, bgColorInt, 300f)
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        pdf.finishPage(page)
        val outFile = File(FileExportHelper.getTempDir(context), "Fasynq_PassportSheet_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        outFile
    }
}
