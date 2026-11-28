package com.example.pdfcompressor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.engine.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.Deflater
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Strictly local, zero-network PDF compression engine.
 *
 * Uses Android's native PdfRenderer paired with readability-preserving text contrast/white-point
 * enhancement and a lightweight PDF 1.4 native `/DCTDecode` + `/FlateDecode` writer.
 * Writing JPEG streams directly into PDF XObjects avoids bitmap re-inflation and delivers real,
 * substantial file-size savings while keeping text crisp and readable.
 */
object PdfCompressorEngine {

    private const val PDF_POINTS_PER_INCH = 72f
    private const val MAX_RENDER_EDGE_PX = 2400

    suspend fun inspectPdf(
        context: Context,
        uri: Uri,
    ): PdfDocumentInfo = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val displayName = FileExportHelper.getDisplayName(appContext, uri)
        val sizeBytes = FileExportHelper.getFileSizeBytes(appContext, uri)
        val tempFile = copyUriToLocalTemp(appContext, uri)
        try {
            var pageCount = 0
            var coverBitmap: Bitmap? = null
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val targetW = 360
                            val scale = targetW.toFloat() / max(1, page.width).toFloat()
                            val targetH = max(120, (page.height * scale).roundToInt())
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            coverBitmap = bmp
                        }
                    }
                }
            }
            if (pageCount <= 0) {
                throw IllegalArgumentException("The selected PDF has no readable pages.")
            }
            PdfDocumentInfo(
                uri = uri,
                displayName = displayName,
                pageCount = pageCount,
                sizeBytes = max(sizeBytes, tempFile.length()),
                coverPreview = coverBitmap,
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    suspend fun compressPdf(
        context: Context,
        uri: Uri,
        config: PdfCompressionConfig,
        outputBaseName: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfCompressionReport = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val tempInput = copyUriToLocalTemp(appContext, uri)
        val originalBytes = max(FileExportHelper.getFileSizeBytes(appContext, uri), tempInput.length())
        val safeName = outputBaseName.trim().removeSuffix(".pdf").ifBlank { "EveryTool_Compressed" }

        try {
            onProgress(0.05f, "Analyzing local PDF structure…")
            var activeDpi = config.effectiveDpi
            var activeQuality = config.effectiveQuality

            // If Target Size mode is enabled, adapt starting DPI & quality based on page count and budget
            val pageCount = countPages(tempInput)
            if (pageCount <= 0) {
                throw IllegalArgumentException("Unable to read pages from the selected PDF.")
            }

            val targetBytes = if (config.useTargetSize) config.targetSizeKb.coerceAtLeast(60) * 1024L else null
            if (targetBytes != null) {
                val budgetPerPage = targetBytes / max(1, pageCount)
                when {
                    budgetPerPage < 45_000L -> {
                        activeDpi = min(activeDpi, 110)
                        activeQuality = min(activeQuality, 46)
                    }
                    budgetPerPage < 90_000L -> {
                        activeDpi = min(activeDpi, 130)
                        activeQuality = min(activeQuality, 58)
                    }
                    else -> {
                        activeDpi = min(activeDpi, 155)
                        activeQuality = min(activeQuality, 70)
                    }
                }
            }

            var passResult = runCompressionPass(
                context = appContext,
                inputFile = tempInput,
                dpi = activeDpi,
                quality = activeQuality,
                colorMode = config.colorMode,
                stripMetadata = config.stripMetadata,
                outputBaseName = safeName,
                progressStart = 0.08f,
                progressEnd = if (targetBytes != null) 0.72f else 0.94f,
                onProgress = onProgress,
            )

            // Optional adaptive second pass when target size wasn't met yet (preserving readability floor)
            if (targetBytes != null && passResult.file.length() > targetBytes) {
                coroutineContext.ensureActive()
                onProgress(0.74f, "Refining compression to approach target size…")
                val ratio = targetBytes.toFloat() / max(1L, passResult.file.length()).toFloat()
                val refinedQuality = (activeQuality * ratio.coerceIn(0.55f, 0.88f)).roundToInt().coerceIn(38, activeQuality - 4)
                val refinedDpi = if (ratio < 0.7f) max(96, (activeDpi * 0.85f).roundToInt()) else activeDpi

                val secondPass = runCompressionPass(
                    context = appContext,
                    inputFile = tempInput,
                    dpi = refinedDpi,
                    quality = refinedQuality,
                    colorMode = config.colorMode,
                    stripMetadata = config.stripMetadata,
                    outputBaseName = safeName,
                    progressStart = 0.75f,
                    progressEnd = 0.94f,
                    onProgress = onProgress,
                )
                if (secondPass.file.length() < passResult.file.length()) {
                    passResult.previews.forEach { if (!it.isRecycled) it.recycle() }
                    runCatching { passResult.file.delete() }
                    passResult = secondPass
                    activeDpi = refinedDpi
                    activeQuality = refinedQuality
                } else {
                    secondPass.previews.forEach { if (!it.isRecycled) it.recycle() }
                    runCatching { secondPass.file.delete() }
                }
            }

            // Smart Safeguard: if the source is an already tiny pure-vector PDF and rasterizing made it
            // larger (in Original/Crisp mode), preserve the ultra-compact original instead of inflating it.
            var finalFile = passResult.file
            var keptCompactOriginal = false
            if (
                config.colorMode != PdfColorMode.GRAYSCALE &&
                finalFile.length() >= originalBytes &&
                originalBytes > 0L
            ) {
                val safeCopy = createNamedTempPdf(appContext, safeName)
                tempInput.copyTo(safeCopy, overwrite = true)
                if (safeCopy.absolutePath != finalFile.absolutePath) {
                    runCatching { finalFile.delete() }
                }
                finalFile = safeCopy
                keptCompactOriginal = true
            }

            onProgress(1f, "Compression complete")
            val readabilityLabel = when {
                keptCompactOriginal -> "Original Vector Text"
                activeDpi >= 180 && activeQuality >= 75 -> "Ultra Sharp"
                activeDpi >= 135 && activeQuality >= 58 -> "High Readability"
                else -> "Balanced Clarity"
            }

            PdfCompressionReport(
                outputFile = finalFile,
                originalBytes = originalBytes,
                compressedBytes = finalFile.length(),
                pageCount = pageCount,
                effectiveDpi = activeDpi,
                effectiveQuality = activeQuality,
                readabilityLabel = readabilityLabel,
                previewBitmaps = passResult.previews,
                keptCompactOriginal = keptCompactOriginal,
            )
        } finally {
            runCatching { tempInput.delete() }
        }
    }

    /**
     * Generates a rich multi-page local sample PDF containing text and dense color graphics so users
     * can test real on-device compression savings immediately without uploading anything.
     */
    suspend fun createSamplePdf(context: Context): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Sample_Rich_Report.pdf")
        val doc = PdfDocument()
        try {
            val pages = listOf(
                Triple("Quarterly Product Report", Color.rgb(15, 118, 110), "Executive Summary & Key Metrics"),
                Triple("Architecture & Privacy", Color.rgb(37, 99, 235), "100% On-Device Local Processing"),
                Triple("Performance Benchmarks", Color.rgb(124, 58, 237), "Readability-First DCT Stream Compression"),
            )
            pages.forEachIndexed { idx, (title, accent, subtitle) ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                // Embed a realistic raster chart graphic so compression shows genuine size reduction
                val chartBmp = Bitmap.createBitmap(520, 260, Bitmap.Config.ARGB_8888)
                val c = Canvas(chartBmp)
                c.drawColor(Color.rgb(241, 245, 249))
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (b in 0 until 10) {
                    barPaint.color = Color.rgb(
                        (Color.red(accent) + b * 11).coerceAtMost(235),
                        (Color.green(accent) + b * 7).coerceAtMost(225),
                        (Color.blue(accent) + b * 9).coerceAtMost(245),
                    )
                    val top = 40f + ((b * 37 + idx * 29) % 140)
                    c.drawRect(24f + b * 48f, top, 58f + b * 48f, 236f, barPaint)
                }

                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawRect(0f, 0f, 595f, 108f, headerPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 24f
                    isFakeBoldText = true
                }
                canvas.drawText(title, 38f, 56f, titlePaint)

                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 255, 255, 255)
                    textSize = 13f
                }
                canvas.drawText(subtitle, 38f, 84f, subPaint)

                canvas.drawBitmap(chartBmp, 38f, 136f, Paint(Paint.FILTER_BITMAP_FLAG))
                chartBmp.recycle()

                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 14f
                }
                val lines = listOf(
                    "Page ${idx + 1} — Readability Verification Paragraph",
                    "EveryTool compresses embedded page raster streams using native PDF DCTDecode",
                    "compression and white-point normalization while keeping small typography sharp.",
                    "• Smart DPI scaling preserves character edges at 115–200 DPI.",
                    "• Crisp Text mode lifts dull backgrounds to pure white for higher contrast.",
                    "• Zero cloud uploads: temporary caches are automatically scrubbed on exit.",
                )
                var y = 436f
                lines.forEach { line ->
                    canvas.drawText(line, 38f, y, bodyPaint)
                    y += 30f
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 11f
                }
                canvas.drawText("EveryTool Local PDF Compressor · Page ${idx + 1} of ${pages.size}", 38f, 804f, footerPaint)
                doc.finishPage(page)
            }
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        file
    }

    private data class CompressionPassResult(
        val file: File,
        val previews: List<Bitmap>,
    )

    private suspend fun runCompressionPass(
        context: Context,
        inputFile: File,
        dpi: Int,
        quality: Int,
        colorMode: PdfColorMode,
        stripMetadata: Boolean,
        outputBaseName: String,
        progressStart: Float,
        progressEnd: Float,
        onProgress: (Float, String) -> Unit,
    ): CompressionPassResult {
        val outFile = createNamedTempPdf(context, "${outputBaseName}_${dpi}dpi")
        val previews = mutableListOf<Bitmap>()
        val writer = CompactPdfStreamWriter(stripMetadata = stripMetadata)

        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                val scaleFactor = dpi.toFloat() / PDF_POINTS_PER_INCH
                for (i in 0 until total) {
                    coroutineContext.ensureActive()
                    val fraction = progressStart + (progressEnd - progressStart) * ((i + 0.5f) / max(1, total))
                    onProgress(fraction, "Compressing page ${i + 1} of $total ($dpi DPI)…")

                    renderer.openPage(i).use { page ->
                        val pageW = max(72, page.width)
                        val pageH = max(72, page.height)
                        val rawW = (pageW * scaleFactor).roundToInt()
                        val rawH = (pageH * scaleFactor).roundToInt()
                        val clampScale = min(1f, MAX_RENDER_EDGE_PX.toFloat() / max(1, max(rawW, rawH)).toFloat())
                        val bmpW = max(220, (rawW * clampScale).roundToInt())
                        val bmpH = max(220, (rawH * clampScale).roundToInt())

                        val rendered = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        Canvas(rendered).drawColor(Color.WHITE)
                        page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val enhanced = applyReadabilityFilter(rendered, colorMode)
                        if (enhanced !== rendered) rendered.recycle()

                        val jpegBytes = ByteArrayOutputStream().use { bos ->
                            enhanced.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(35, 95), bos)
                            bos.toByteArray()
                        }

                        if (previews.size < 4) {
                            val thumbW = min(460, enhanced.width)
                            val thumbH = max(1, (enhanced.height * thumbW.toFloat() / enhanced.width).roundToInt())
                            previews.add(Bitmap.createScaledBitmap(enhanced, thumbW, thumbH, true))
                        }

                        val imgW = enhanced.width
                        val imgH = enhanced.height
                        enhanced.recycle()

                        writer.addJpegPage(
                            pageWidthPt = pageW,
                            pageHeightPt = pageH,
                            imageWidthPx = imgW,
                            imageHeightPx = imgH,
                            jpegBytes = jpegBytes,
                        )
                    }
                }
            }
        }

        FileOutputStream(outFile).use { fos ->
            writer.writeTo(fos)
        }
        return CompressionPassResult(file = outFile, previews = previews)
    }

    /**
     * Hardware-friendly ColorMatrix filter preserving dark typography while lifting dull paper
     * backgrounds to clean white (which simultaneously improves readability and DCT compressibility).
     */
    private fun applyReadabilityFilter(source: Bitmap, mode: PdfColorMode): Bitmap {
        if (mode == PdfColorMode.ORIGINAL) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = ColorMatrix()
        when (mode) {
            PdfColorMode.GRAYSCALE -> {
                matrix.setSaturation(0f)
                val contrast = ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, -14f,
                        0f, 1.18f, 0f, 0f, -14f,
                        0f, 0f, 1.18f, 0f, -14f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(contrast)
            }
            PdfColorMode.CRISP_TEXT -> {
                // Gentle readability boost: deepens dark ink and snaps light gray paper to pure white
                matrix.set(
                    floatArrayOf(
                        1.12f, 0f, 0f, 0f, -8f,
                        0f, 1.12f, 0f, 0f, -8f,
                        0f, 0f, 1.12f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
            }
            PdfColorMode.ORIGINAL -> Unit
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun countPages(file: File): Int = try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    } catch (_: Exception) {
        0
    }

    private fun copyUriToLocalTemp(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val temp = File(dir, "pdfcomp_in_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Could not open the selected PDF file.")
        return temp
    }

    private fun createNamedTempPdf(context: Context, baseName: String): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val clean = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(56).ifBlank { "EveryTool_Compressed" }
        return File(dir, "${clean}.pdf")
    }
}

/**
 * Compact, standards-compliant PDF 1.4 writer that embeds pre-compressed JPEG streams natively via
 * `/DCTDecode` and compresses page drawing commands via `/FlateDecode`.
 */
private class CompactPdfStreamWriter(
    private val stripMetadata: Boolean,
) {
    private data class PageEntry(
        val pageWidthPt: Int,
        val pageHeightPt: Int,
        val imageWidthPx: Int,
        val imageHeightPx: Int,
        val jpegBytes: ByteArray,
    )

    private val pages = mutableListOf<PageEntry>()

    fun addJpegPage(
        pageWidthPt: Int,
        pageHeightPt: Int,
        imageWidthPx: Int,
        imageHeightPx: Int,
        jpegBytes: ByteArray,
    ) {
        pages.add(PageEntry(pageWidthPt, pageHeightPt, imageWidthPx, imageHeightPx, jpegBytes))
    }

    fun writeTo(out: FileOutputStream) {
        val buffer = ByteArrayOutputStream()
        fun writeAscii(s: String) = buffer.write(s.toByteArray(Charsets.US_ASCII))

        // PDF 1.4 header + binary marker
        writeAscii("%PDF-1.4\n")
        buffer.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        // Object IDs:
        // 1 = Catalog, 2 = Pages, per page i: (3 + 3*i) = Page, (4 + 3*i) = Image XObject, (5 + 3*i) = Content stream
        val totalObjects = 2 + pages.size * 3 + if (stripMetadata) 0 else 1
        val offsets = LongArray(totalObjects + 1)

        fun beginObject(objId: Int) {
            offsets[objId] = buffer.size().toLong()
            writeAscii("$objId 0 obj\n")
        }

        // 1: Catalog
        beginObject(1)
        writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // 2: Pages
        val kidsRefs = (0 until pages.size).joinToString(" ") { idx -> "${3 + idx * 3} 0 R" }
        beginObject(2)
        writeAscii("<< /Type /Pages /Count ${pages.size} /Kids [$kidsRefs] >>\nendobj\n")

        pages.forEachIndexed { idx, p ->
            val pageObjId = 3 + idx * 3
            val imgObjId = pageObjId + 1
            val contentObjId = pageObjId + 2

            // Page dictionary
            beginObject(pageObjId)
            writeAscii(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${p.pageWidthPt} ${p.pageHeightPt}] " +
                    "/Resources << /XObject << /Im0 $imgObjId 0 R >> /ProcSet [/PDF /ImageC] >> " +
                    "/Contents $contentObjId 0 R >>\nendobj\n",
            )

            // Native /DCTDecode JPEG Image XObject
            beginObject(imgObjId)
            writeAscii(
                "<< /Type /XObject /Subtype /Image /Width ${p.imageWidthPx} /Height ${p.imageHeightPx} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${p.jpegBytes.size} >>\nstream\n",
            )
            buffer.write(p.jpegBytes)
            writeAscii("\nendstream\nendobj\n")

            // Deflated drawing content stream
            val rawCmd = "q ${p.pageWidthPt} 0 0 ${p.pageHeightPt} 0 0 cm /Im0 Do Q\n".toByteArray(Charsets.US_ASCII)
            val deflatedCmd = deflateBytes(rawCmd)
            beginObject(contentObjId)
            writeAscii("<< /Filter /FlateDecode /Length ${deflatedCmd.size} >>\nstream\n")
            buffer.write(deflatedCmd)
            writeAscii("\nendstream\nendobj\n")
        }

        val infoObjId = if (!stripMetadata) totalObjects else -1
        if (infoObjId > 0) {
            beginObject(infoObjId)
            writeAscii("<< /Producer (EveryTool Local PDF Compressor) >>\nendobj\n")
        }

        val xrefOffset = buffer.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (id in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[id]))
        }

        val infoRef = if (infoObjId > 0) " /Info $infoObjId 0 R" else ""
        writeAscii("trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R$infoRef >>\nstartxref\n$xrefOffset\n%%EOF\n")

        out.write(buffer.toByteArray())
        out.flush()
    }

    private fun deflateBytes(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val bos = ByteArrayOutputStream(input.size)
        val chunk = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(chunk)
            if (count <= 0) break
            bos.write(chunk, 0, count)
        }
        deflater.end()
        return bos.toByteArray()
    }
}
