package com.example.ocrscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.example.engine.PdfTextAndFormatCodec
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.Deflater
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Strictly offline, on-device OCR Scanner & Searchable PDF Generator.
 *
 * Uses the bundled ML Kit Latin Text Recognition model (`com.google.mlkit:text-recognition`)
 * which requires zero internet connectivity, combined with a native PDF 1.4 writer capable of:
 * 1. Searchable Scan PDF: embeds the enhanced document image (`/DCTDecode`) + an invisible
 *    selectable text layer (`3 Tr`) positioned at each recognized line's exact coordinates.
 * 2. Editable Text PDF: creates a crisp, reflowed multi-page vector text PDF directly from the
 *    user's reviewed & edited OCR text.
 */
object OcrScannerEngine {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val MAX_SCAN_EDGE_PX = 1800

    fun createCameraCaptureUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val file = File(dir, "ocr_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    /**
     * Runs 100% offline ML Kit Text Recognition on a local image URI, returning a preview thumbnail
     * and line-level text + normalized bounding boxes.
     */
    suspend fun recognizeDocumentImage(
        context: Context,
        uri: Uri,
        label: String,
    ): ScannedOcrPage = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val fullBitmap = decodeSampledBitmap(appContext, uri, maxEdge = MAX_SCAN_EDGE_PX)
            ?: throw IllegalStateException("Could not decode the captured image.")

        try {
            val ocrBitmap = applyScanFilter(fullBitmap, OcrScanFilter.DOCUMENT_ENHANCE)
            val lines = try {
                runMlKitOcr(ocrBitmap)
            } finally {
                if (ocrBitmap !== fullBitmap) ocrBitmap.recycle()
            }

            val thumbW = min(320, fullBitmap.width)
            val thumbH = max(1, (fullBitmap.height * thumbW.toFloat() / fullBitmap.width).roundToInt())
            val thumb = Bitmap.createScaledBitmap(fullBitmap, thumbW, thumbH, true)

            val joinedText = lines.joinToString("\n") { it.text }.trim()
            ScannedOcrPage(
                sourceUri = uri,
                label = label,
                thumbnail = thumb,
                recognizedLines = lines,
                editedText = joinedText,
                isRecognizing = false,
            )
        } finally {
            fullBitmap.recycle()
        }
    }

    /**
     * Generates a searchable or text-editable PDF completely locally on-device.
     */
    suspend fun exportSearchablePdf(
        context: Context,
        pages: List<ScannedOcrPage>,
        filter: OcrScanFilter,
        outputMode: OcrPdfOutputMode,
        outputBaseName: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): OcrPdfExportResult = withContext(Dispatchers.IO) {
        if (pages.isEmpty()) throw IllegalArgumentException("Capture or add at least one document page first.")
        val appContext = context.applicationContext
        val safeName = outputBaseName.trim().removeSuffix(".pdf").ifBlank { "EveryTool_OCR_Scan" }
        val outFile = createNamedTempPdf(appContext, safeName)

        when (outputMode) {
            OcrPdfOutputMode.SEARCHABLE_SCAN -> {
                writeSearchableImagePdf(
                    context = appContext,
                    pages = pages,
                    filter = filter,
                    outFile = outFile,
                    onProgress = onProgress,
                )
            }
            OcrPdfOutputMode.EDITABLE_TEXT -> {
                writeEditableVectorTextPdf(
                    pages = pages,
                    outFile = outFile,
                    onProgress = onProgress,
                )
            }
        }

        onProgress(0.94f, "Verifying searchable text layer locally…")
        val (pageCount, previews) = renderPdfPreviews(outFile, maxPages = 4)
        val extractedText = runCatching {
            PdfTextAndFormatCodec.extractTextFromPdfBytes(outFile.readBytes())
        }.getOrDefault("")

        onProgress(1f, "Ready")
        OcrPdfExportResult(
            outputFile = outFile,
            pageCount = max(1, pageCount),
            sizeBytes = outFile.length(),
            embeddedCharCount = extractedText.replace(Regex("\\s+"), "").length,
            outputMode = outputMode,
            previewBitmaps = previews,
        )
    }

    /**
     * Generates a crisp photographed-style sample document image locally so users can verify real
     * offline ML Kit OCR recognition and searchable PDF generation immediately without a camera.
     */
    suspend fun createSampleDocumentImage(context: Context): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val file = File(dir, "sample_ocr_scan_${System.currentTimeMillis()}.jpg")
        val bmp = Bitmap.createBitmap(1240, 1754, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bmp)
            // Subtle warm paper tone so scan enhancement shows a clear cleanup effect
            canvas.drawColor(Color.rgb(246, 245, 240))

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 118, 110) }
            canvas.drawRect(80f, 80f, 1160f, 210f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 48f
                isFakeBoldText = true
            }
            canvas.drawText("INVOICE #ET-2026-409", 120f, 162f, titlePaint)

            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 36f
                isFakeBoldText = true
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 32f
            }

            canvas.drawText("Prepared For: Minesaf Product Studio", 100f, 320f, headingPaint)
            val lines = listOf(
                "Date: November 26, 2026",
                "Reference: Offline OCR Document Verification",
                "",
                "Item 1: Mobile Document Scanner Module       $450.00",
                "Item 2: On-Device Searchable PDF Layer       $320.00",
                "Item 3: Local Privacy Compliance Audit       $180.00",
                "",
                "Subtotal: $950.00",
                "Total Due: $950.00",
                "",
                "Notes: Scanned and recognized 100% offline using",
                "on-device ML Kit text recognition with zero uploads.",
            )
            var y = 410f
            lines.forEach { line ->
                if (line.isNotEmpty()) {
                    canvas.drawText(line, 100f, y, bodyPaint)
                }
                y += 66f
            }

            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        } finally {
            bmp.recycle()
        }
        Uri.fromFile(file)
    }

    private suspend fun runMlKitOcr(bitmap: Bitmap): List<OcrLineBox> = suspendCancellableCoroutine { cont ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromBitmap(bitmap, 0)
        val w = max(1, bitmap.width).toFloat()
        val h = max(1, bitmap.height).toFloat()

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val extracted = mutableListOf<OcrLineBox>()
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val txt = line.text.trim()
                        if (txt.isEmpty()) continue
                        val box = line.boundingBox
                        if (box != null) {
                            extracted.add(
                                OcrLineBox(
                                    text = txt,
                                    normLeft = (box.left / w).coerceIn(0f, 0.98f),
                                    normTop = (box.top / h).coerceIn(0f, 0.98f),
                                    normRight = (box.right / w).coerceIn(0.02f, 1f),
                                    normBottom = (box.bottom / h).coerceIn(0.02f, 1f),
                                ),
                            )
                        } else {
                            extracted.add(OcrLineBox(txt, 0.08f, 0.1f, 0.92f, 0.14f))
                        }
                    }
                }
                recognizer.close()
                if (cont.isActive) cont.resume(extracted)
            }
            .addOnFailureListener { err ->
                recognizer.close()
                if (cont.isActive) cont.resumeWithException(err)
            }

        cont.invokeOnCancellation {
            runCatching { recognizer.close() }
        }
    }

    /**
     * Writes a genuine searchable PDF 1.4: each page draws the enhanced scan image (`/DCTDecode`)
     * AND embeds an invisible (`3 Tr`), precisely positioned `/Type1 /Helvetica` OCR text layer.
     */
    private suspend fun writeSearchableImagePdf(
        context: Context,
        pages: List<ScannedOcrPage>,
        filter: OcrScanFilter,
        outFile: File,
        onProgress: (Float, String) -> Unit,
    ) {
        data class PreparedPage(
            val pageW: Int,
            val pageH: Int,
            val imgW: Int,
            val imgH: Int,
            val jpeg: ByteArray,
            val lines: List<OcrLineBox>,
        )

        val prepared = mutableListOf<PreparedPage>()
        pages.forEachIndexed { idx, page ->
            coroutineContext.ensureActive()
            onProgress(0.08f + 0.65f * ((idx + 0.5f) / pages.size), "Building searchable page ${idx + 1} of ${pages.size}…")
            val rawBmp = decodeSampledBitmap(context, page.sourceUri, maxEdge = MAX_SCAN_EDGE_PX)
                ?: throw IllegalStateException("Could not load page ${idx + 1} image.")
            val filtered = applyScanFilter(rawBmp, filter)
            if (filtered !== rawBmp) rawBmp.recycle()

            val imgW = filtered.width
            val imgH = filtered.height
            val isLandscape = imgW > imgH
            val pageW = if (isLandscape) A4_HEIGHT_PT else A4_WIDTH_PT
            val pageH = if (isLandscape) A4_WIDTH_PT else A4_HEIGHT_PT

            val jpeg = ByteArrayOutputStream().use { bos ->
                filtered.compress(Bitmap.CompressFormat.JPEG, 82, bos)
                bos.toByteArray()
            }
            filtered.recycle()

            val syncedLines = syncEditedTextToLineBoxes(page.editedText, page.recognizedLines)
            prepared.add(PreparedPage(pageW, pageH, imgW, imgH, jpeg, syncedLines))
        }

        onProgress(0.80f, "Embedding invisible searchable text layer…")
        val buffer = ByteArrayOutputStream()
        fun writeAscii(s: String) = buffer.write(s.toByteArray(Charsets.US_ASCII))

        writeAscii("%PDF-1.4\n")
        buffer.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        // Objects: 1=Catalog, 2=Pages, 3=Helvetica Font, per page i: (4+3*i)=Page, (5+3*i)=Image, (6+3*i)=Content
        val totalObjects = 3 + prepared.size * 3 + 1
        val offsets = LongArray(totalObjects + 1)
        fun beginObj(id: Int) {
            offsets[id] = buffer.size().toLong()
            writeAscii("$id 0 obj\n")
        }

        beginObj(1)
        writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        val kids = (0 until prepared.size).joinToString(" ") { "${4 + it * 3} 0 R" }
        beginObj(2)
        writeAscii("<< /Type /Pages /Count ${prepared.size} /Kids [$kids] >>\nendobj\n")

        beginObj(3)
        writeAscii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n")

        prepared.forEachIndexed { idx, p ->
            val pageObjId = 4 + idx * 3
            val imgObjId = pageObjId + 1
            val contentObjId = pageObjId + 2

            beginObj(pageObjId)
            writeAscii(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${p.pageW} ${p.pageH}] " +
                    "/Resources << /Font << /F1 3 0 R >> /XObject << /Im0 $imgObjId 0 R >> /ProcSet [/PDF /Text /ImageC] >> " +
                    "/Contents $contentObjId 0 R >>\nendobj\n",
            )

            beginObj(imgObjId)
            writeAscii(
                "<< /Type /XObject /Subtype /Image /Width ${p.imgW} /Height ${p.imgH} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${p.jpeg.size} >>\nstream\n",
            )
            buffer.write(p.jpeg)
            writeAscii("\nendstream\nendobj\n")

            // Fit image cleanly preserving aspect ratio, then overlay invisible (3 Tr) positioned text
            val imgAspect = p.imgW.toFloat() / max(1, p.imgH).toFloat()
            val pageAspect = p.pageW.toFloat() / p.pageH.toFloat()
            val drawW: Float
            val drawH: Float
            val offsetX: Float
            val offsetY: Float
            if (imgAspect > pageAspect) {
                drawW = p.pageW.toFloat()
                drawH = drawW / imgAspect
                offsetX = 0f
                offsetY = (p.pageH - drawH) / 2f
            } else {
                drawH = p.pageH.toFloat()
                drawW = drawH * imgAspect
                offsetX = (p.pageW - drawW) / 2f
                offsetY = 0f
            }

            val streamCmd = buildString {
                append(String.format(Locale.US, "q %.2f 0 0 %.2f %.2f %.2f cm /Im0 Do Q\n", drawW, drawH, offsetX, offsetY))
                if (p.lines.isNotEmpty()) {
                    append("BT\n3 Tr\n")
                    p.lines.forEach { box ->
                        val sanitized = sanitizeWinAnsi(box.text)
                        if (sanitized.isNotEmpty()) {
                            val boxHeightPt = ((box.normBottom - box.normTop) * drawH).coerceIn(7f, 36f)
                            val fontSize = (boxHeightPt * 0.85f).coerceIn(6.5f, 32f)
                            val xPt = offsetX + box.normLeft * drawW
                            val yPt = offsetY + (1f - box.normBottom) * drawH
                            append(String.format(Locale.US, "/F1 %.2f Tf\n1 0 0 1 %.2f %.2f Tm\n", fontSize, xPt, yPt))
                            append("(${escapePdfLiteral(sanitized)}) Tj\n")
                        }
                    }
                    append("ET\n")
                }
            }
            val deflated = deflate(streamCmd.toByteArray(Charsets.ISO_8859_1))
            beginObj(contentObjId)
            writeAscii("<< /Filter /FlateDecode /Length ${deflated.size} >>\nstream\n")
            buffer.write(deflated)
            writeAscii("\nendstream\nendobj\n")
        }

        val infoObjId = totalObjects
        beginObj(infoObjId)
        writeAscii("<< /Title (OCR Scanned Document) /Creator (EveryTool Offline OCR Scanner) /Producer (EveryTool On-Device PDF Engine) >>\nendobj\n")

        val xrefOffset = buffer.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n0000000000 65535 f \n")
        for (id in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[id]))
        }
        writeAscii("trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R /Info $infoObjId 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")

        FileOutputStream(outFile).use { it.write(buffer.toByteArray()) }
    }

    /**
     * Writes a crisp, clean, reflowed multi-page vector text PDF directly from the user's reviewed
     * and edited OCR text so every line is fully selectable and text-editable.
     */
    private suspend fun writeEditableVectorTextPdf(
        pages: List<ScannedOcrPage>,
        outFile: File,
        onProgress: (Float, String) -> Unit,
    ) {
        onProgress(0.35f, "Formatting clean vector typography pages…")
        val allWrappedLines = mutableListOf<String>()
        pages.forEachIndexed { idx, page ->
            if (pages.size > 1) {
                if (idx > 0) allWrappedLines.add("")
                allWrappedLines.add("--- Page ${idx + 1}: ${page.label} ---")
            }
            val rawLines = page.editedText.lines().ifEmpty { listOf("(No recognized text on this page)") }
            rawLines.forEach { line ->
                wrapAsciiLine(sanitizeWinAnsi(line), maxChars = 78).forEach { wrapped ->
                    allWrappedLines.add(wrapped)
                }
            }
        }

        val linesPerPage = 44
        val pageChunks = allWrappedLines.chunked(linesPerPage).ifEmpty { listOf(listOf(" ")) }

        val buffer = ByteArrayOutputStream()
        fun writeAscii(s: String) = buffer.write(s.toByteArray(Charsets.US_ASCII))

        writeAscii("%PDF-1.4\n")
        val totalObjects = 3 + pageChunks.size * 2 + 1
        val offsets = LongArray(totalObjects + 1)
        fun beginObj(id: Int) {
            offsets[id] = buffer.size().toLong()
            writeAscii("$id 0 obj\n")
        }

        beginObj(1)
        writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        val kids = (0 until pageChunks.size).joinToString(" ") { "${4 + it * 2} 0 R" }
        beginObj(2)
        writeAscii("<< /Type /Pages /Count ${pageChunks.size} /Kids [$kids] >>\nendobj\n")

        beginObj(3)
        writeAscii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n")

        pageChunks.forEachIndexed { idx, chunk ->
            coroutineContext.ensureActive()
            onProgress(0.45f + 0.42f * ((idx + 1f) / pageChunks.size), "Writing text page ${idx + 1} of ${pageChunks.size}…")
            val pageObjId = 4 + idx * 2
            val contentObjId = pageObjId + 1

            beginObj(pageObjId)
            writeAscii(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $A4_WIDTH_PT $A4_HEIGHT_PT] " +
                    "/Resources << /Font << /F1 3 0 R >> /ProcSet [/PDF /Text] >> " +
                    "/Contents $contentObjId 0 R >>\nendobj\n",
            )

            val streamCmd = buildString {
                append("BT\n0 Tr\n0.08 0.11 0.18 rg\n/F1 11.5 Tf\n")
                var y = A4_HEIGHT_PT - 54f
                chunk.forEach { line ->
                    if (line.isNotEmpty()) {
                        append(String.format(Locale.US, "1 0 0 1 44.00 %.2f Tm\n", y))
                        append("(${escapePdfLiteral(line)}) Tj\n")
                    }
                    y -= 16.5f
                }
                append("0.42 0.48 0.56 rg\n/F1 9 Tf\n")
                append(String.format(Locale.US, "1 0 0 1 44.00 28.00 Tm\n(Page %d of %d - EveryTool Offline OCR) Tj\n", idx + 1, pageChunks.size))
                append("ET\n")
            }
            val deflated = deflate(streamCmd.toByteArray(Charsets.ISO_8859_1))
            beginObj(contentObjId)
            writeAscii("<< /Filter /FlateDecode /Length ${deflated.size} >>\nstream\n")
            buffer.write(deflated)
            writeAscii("\nendstream\nendobj\n")
        }

        val infoObjId = totalObjects
        beginObj(infoObjId)
        writeAscii("<< /Title (OCR Editable Document) /Creator (EveryTool Offline OCR Scanner) /Producer (EveryTool On-Device PDF Engine) >>\nendobj\n")

        val xrefOffset = buffer.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n0000000000 65535 f \n")
        for (id in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[id]))
        }
        writeAscii("trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R /Info $infoObjId 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")

        FileOutputStream(outFile).use { it.write(buffer.toByteArray()) }
    }

    private fun syncEditedTextToLineBoxes(editedText: String, originalBoxes: List<OcrLineBox>): List<OcrLineBox> {
        val editedLines = editedText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (editedLines.isEmpty()) return emptyList()
        if (originalBoxes.isEmpty()) {
            val step = (0.84f / max(1, editedLines.size)).coerceIn(0.018f, 0.045f)
            return editedLines.mapIndexed { idx, txt ->
                val top = (0.08f + idx * step).coerceAtMost(0.94f)
                OcrLineBox(txt, 0.07f, top, 0.93f, (top + step * 0.8f).coerceAtMost(0.97f))
            }
        }
        return editedLines.mapIndexed { idx, txt ->
            if (idx < originalBoxes.size) {
                originalBoxes[idx].copy(text = txt)
            } else {
                val last = originalBoxes.last()
                val extraOffset = ((idx - originalBoxes.size + 1) * 0.025f)
                val top = (last.normBottom + extraOffset).coerceAtMost(0.95f)
                OcrLineBox(txt, last.normLeft, top, last.normRight, (top + 0.022f).coerceAtMost(0.98f))
            }
        }
    }

    private fun applyScanFilter(source: Bitmap, filter: OcrScanFilter): Bitmap {
        if (filter == OcrScanFilter.ORIGINAL) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = ColorMatrix()
        when (filter) {
            OcrScanFilter.DOCUMENT_ENHANCE -> {
                matrix.set(
                    floatArrayOf(
                        1.22f, 0f, 0f, 0f, -18f,
                        0f, 1.22f, 0f, 0f, -18f,
                        0f, 0f, 1.22f, 0f, -18f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
            }
            OcrScanFilter.CRISP_BW -> {
                matrix.setSaturation(0f)
                val highContrast = ColorMatrix(
                    floatArrayOf(
                        1.75f, 0f, 0f, 0f, -95f,
                        0f, 1.75f, 0f, 0f, -95f,
                        0f, 0f, 1.75f, 0f, -95f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(highContrast)
            }
            OcrScanFilter.ORIGINAL -> Unit
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (longest / (sample * 2) >= maxEdge) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null
        return if (max(decoded.width, decoded.height) > maxEdge) {
            val scale = maxEdge.toFloat() / max(decoded.width, decoded.height).toFloat()
            val m = Matrix().apply { postScale(scale, scale) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
    }

    private fun renderPdfPreviews(file: File, maxPages: Int): Pair<Int, List<Bitmap>> {
        val previews = mutableListOf<Bitmap>()
        var count = 0
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    count = renderer.pageCount
                    for (i in 0 until min(count, maxPages)) {
                        renderer.openPage(i).use { page ->
                            val targetW = 420
                            val scale = targetW.toFloat() / max(1, page.width).toFloat()
                            val targetH = max(120, (page.height * scale).roundToInt())
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            previews.add(bmp)
                        }
                    }
                }
            }
        }
        return count to previews
    }

    private fun sanitizeWinAnsi(raw: String): String = raw
        .replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201C', '"')
        .replace('\u201D', '"')
        .replace('\u2013', '-')
        .replace('\u2014', '-')
        .replace('\u2022', '*')
        .map { ch -> if (ch.code in 32..126 || ch.code in 160..255) ch else ' ' }
        .joinToString("")
        .trim()

    private fun escapePdfLiteral(value: String): String = value
        .replace("\\", "\\\\")
        .replace("(", "\\(")
        .replace(")", "\\)")

    private fun wrapAsciiLine(line: String, maxChars: Int): List<String> {
        if (line.length <= maxChars) return listOf(line)
        val result = mutableListOf<String>()
        val words = line.split(" ")
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                result.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun createNamedTempPdf(context: Context, baseName: String): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val clean = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(56).ifBlank { "EveryTool_OCR_Scan" }
        return File(dir, "${clean}.pdf")
    }
}
