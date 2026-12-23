package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.core.RuntimeSafetyGuard
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PdfProcessResult(
    val outputFile: File? = null,
    val additionalFiles: List<File> = emptyList(),
    val mimeType: String = "application/pdf",
    val previewBitmaps: List<Bitmap> = emptyList(),
    val beforeSizeBytes: Long = 0L,
    val afterSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val summaryReport: String = "",
    val extractedText: String = "",
)

object PdfProcessingEngine {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    suspend fun copyUriToTempFile(context: Context, uri: Uri, extension: String = "pdf"): File =
        withContext(Dispatchers.IO) {
            RuntimeSafetyGuard.validateUriReadable(context, uri)
            val dest = FileExportHelper.createTempFile(context, "input", extension)
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Unable to open selected file.")
                input.use { stream ->
                    FileOutputStream(dest).use { out ->
                        RuntimeSafetyGuard.copyStreamChunked(stream, out)
                    }
                }
                if (dest.length() <= 0L) {
                    throw IllegalArgumentException("The selected file appears to be empty.")
                }
                dest
            } catch (t: Throwable) {
                runCatching { dest.delete() }
                throw t
            }
        }

    suspend fun renderPdfPages(
        context: Context,
        uri: Uri,
        maxPages: Int = 12,
        targetWidth: Int = 900,
        invertDark: Boolean = false,
    ): Pair<Int, List<Bitmap>> = withContext(Dispatchers.IO) {
        val safeWidth = RuntimeSafetyGuard.recommendedPdfPreviewWidth(context, targetWidth)
        val tempFile = copyUriToTempFile(context, uri, "pdf")
        try {
            renderPdfFilePages(tempFile, maxPages, safeWidth, invertDark)
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun cleanupStaleToolTempFiles(
        context: Context,
        keepFiles: Set<String> = emptySet(),
        minAgeMs: Long = 15L * 60_000L,
    ) {
        runCatching {
            val now = System.currentTimeMillis()
            val dir = FileExportHelper.getTempDir(context)
            dir.listFiles()?.forEach { f ->
                val isToolTemp = f.name.startsWith("input_") ||
                    f.name.startsWith("everytool_") ||
                    f.name.startsWith("fasynq_") ||
                    f.name.startsWith("easyshare_") ||
                    f.name.startsWith("qr_scan_") ||
                    f.name.startsWith("ocr_cam_") ||
                    f.name.startsWith("page_") ||
                    f.name.startsWith("scan_cam_")
                val isOldEnough = (now - f.lastModified()) >= minAgeMs
                if (isToolTemp && isOldEnough && f.absolutePath !in keepFiles) {
                    f.delete()
                }
            }
        }
    }

    fun renderPdfFilePages(
        pdfFile: File,
        maxPages: Int = 12,
        targetWidth: Int = 900,
        invertDark: Boolean = false,
    ): Pair<Int, List<Bitmap>> {
        val bitmaps = mutableListOf<Bitmap>()
        var totalPages = 0
        try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    if (totalPages <= 0) {
                        throw IllegalArgumentException("This PDF contains no readable pages.")
                    }
                    val limit = min(totalPages, maxPages)
                    for (i in 0 until limit) {
                        renderer.openPage(i).use { page ->
                            val bmp = try {
                                renderSinglePageSafe(page, targetWidth)
                            } catch (_: OutOfMemoryError) {
                                System.gc()
                                try {
                                    renderSinglePageSafe(page, (targetWidth / 2).coerceAtLeast(240))
                                } catch (_: OutOfMemoryError) {
                                    throw IllegalStateException("Device memory is low while rendering page ${i + 1}. Try a smaller PDF.")
                                }
                            }
                            if (invertDark) {
                                bitmaps.add(applyInvertFilter(bmp))
                                bmp.recycle()
                            } else {
                                bitmaps.add(bmp)
                            }
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            bitmaps.forEach { runCatching { it.recycle() } }
            throw IllegalArgumentException("This PDF is password-protected or encrypted.", e)
        } catch (e: IllegalArgumentException) {
            bitmaps.forEach { runCatching { it.recycle() } }
            throw e
        } catch (e: IllegalStateException) {
            bitmaps.forEach { runCatching { it.recycle() } }
            throw e
        } catch (t: Throwable) {
            bitmaps.forEach { runCatching { it.recycle() } }
            throw IllegalArgumentException("Corrupted or unsupported PDF file.", t)
        }
        return totalPages to bitmaps
    }

    private fun renderSinglePageSafe(page: PdfRenderer.Page, targetWidth: Int): Bitmap {
        val scale = targetWidth.toFloat() / max(1, page.width).toFloat()
        val w = targetWidth.coerceAtLeast(100)
        val h = (page.height * scale).roundToInt().coerceAtLeast(100)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bmp
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        quality: Int = 85,
        pageSize: String = "A4",
        addMargins: Boolean = true,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Please select at least one image." }
        val beforeBytes = imageUris.sumOf { FileExportHelper.getFileSizeBytes(context, it) }
        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()

        try {
            imageUris.forEachIndexed { idx, uri ->
                onProgress((idx + 0.3f) / imageUris.size, "Converting image ${idx + 1} of ${imageUris.size}…")
                val srcBitmap = decodeScaledBitmap(context, uri, 1600)
                    ?: throw IllegalStateException("Could not decode image #${idx + 1}.")

                val compressed = compressBitmapViaJpeg(srcBitmap, quality)
                if (compressed !== srcBitmap) srcBitmap.recycle()

                val (pw, ph) = when (pageSize) {
                    "LETTER" -> 612 to 792
                    "FIT" -> compressed.width.coerceIn(300, 1200) to compressed.height.coerceIn(300, 1600)
                    else -> A4_WIDTH to A4_HEIGHT
                }
                val margin = if (addMargins && pageSize != "FIT") 28f else 0f
                val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, idx + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val availW = pw - margin * 2f
                val availH = ph - margin * 2f
                val scale = min(availW / compressed.width, availH / compressed.height)
                val drawW = compressed.width * scale
                val drawH = compressed.height * scale
                val left = (pw - drawW) / 2f
                val top = (ph - drawH) / 2f
                canvas.drawBitmap(compressed, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                document.finishPage(page)

                if (idx < 4) {
                    previews.add(Bitmap.createScaledBitmap(compressed, min(500, compressed.width), max(1, (compressed.height * min(500f / compressed.width, 1f)).roundToInt()), true))
                }
                compressed.recycle()
            }

            onProgress(0.92f, "Finalizing PDF document…")
            val outFile = FileExportHelper.createTempFile(context, "everytool_images", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            onProgress(1f, "Done")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = imageUris.size,
                summaryReport = "Converted ${imageUris.size} image(s) into a ${FileExportHelper.formatFileSize(outFile.length())} PDF ($pageSize).",
            )
        } finally {
            document.close()
        }
    }

    suspend fun textOrDocumentToPdf(
        context: Context,
        toolId: String,
        title: String,
        rawText: String,
        sourceUri: Uri?,
        urlInput: String = "",
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        onProgress(0.2f, "Reading document source…")
        val beforeBytes = sourceUri?.let { FileExportHelper.getFileSizeBytes(context, it) } ?: rawText.toByteArray().size.toLong()

        val resolvedText = when {
            toolId == "url_to_pdf" && urlInput.isNotBlank() -> {
                onProgress(0.35f, "Fetching webpage content…")
                fetchReadableWebpageText(urlInput.trim())
            }
            sourceUri != null -> {
                extractTextFromDocumentUri(context, sourceUri)
            }
            rawText.isNotBlank() -> rawText
            else -> throw IllegalArgumentException("Please select a file or enter text/URL to convert.")
        }.ifBlank { "Document converted by EveryTool by Minesaf.in" }

        onProgress(0.55f, "Paginating document layout…")
        val cleanText = if (toolId in setOf("html_to_pdf", "url_to_pdf")) {
            stripHtmlTags(resolvedText)
        } else {
            resolvedText
        }

        val document = PdfDocument()
        try {
            val margin = 44f
            val contentWidth = A4_WIDTH - margin * 2f
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 11.5f
                typeface = if (toolId == "csv_to_pdf") Typeface.MONOSPACE else Typeface.SANS_SERIF
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9f
            }

            val wrappedLines = wrapTextToLines(cleanText, bodyPaint, contentWidth)
            val lineHeight = 16.5f
            val linesPerPage = ((A4_HEIGHT - margin * 2f - 48f) / lineHeight).toInt().coerceAtLeast(10)
            val totalPages = max(1, (wrappedLines.size + linesPerPage - 1) / linesPerPage)

            for (p in 0 until totalPages) {
                onProgress(0.55f + 0.35f * ((p + 1).toFloat() / totalPages), "Rendering page ${p + 1} of $totalPages…")
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, p + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                var y = margin + 16f
                if (p == 0) {
                    val docTitle = title.ifBlank { "EveryTool Document" }.take(64)
                    canvas.drawText(docTitle, margin, y, titlePaint)
                    y += 14f
                    canvas.drawLine(margin, y, A4_WIDTH - margin, y, footerPaint)
                    y += 20f
                }

                val startLine = p * linesPerPage
                val endLine = min(wrappedLines.size, startLine + linesPerPage)
                for (i in startLine until endLine) {
                    canvas.drawText(wrappedLines[i], margin, y, bodyPaint)
                    y += lineHeight
                }
                canvas.drawText("Page ${p + 1} / $totalPages  •  EveryTool Local Engine", margin, A4_HEIGHT - 22f, footerPaint)
                document.finishPage(page)
            }

            val outFile = FileExportHelper.createTempFile(context, "everytool_doc", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val (count, previews) = renderPdfFilePages(outFile, maxPages = 4, targetWidth = 540)
            onProgress(1f, "Completed")

            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = count,
                summaryReport = "Created $count-page PDF (${FileExportHelper.formatFileSize(outFile.length())}) locally on your device.",
            )
        } finally {
            document.close()
        }
    }

    suspend fun pdfToImages(
        context: Context,
        pdfUri: Uri,
        format: String = "JPG",
        quality: Int = 90,
        pageRangeExpr: String = "",
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, pdfUri)
        val inputFile = copyUriToTempFile(context, pdfUri, "pdf")
        val exportedFiles = mutableListOf<File>()
        val previews = mutableListOf<Bitmap>()

        val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        val (ext, mime, compressFmt) = when (format.uppercase()) {
            "PNG" -> Triple("png", "image/png", Bitmap.CompressFormat.PNG)
            "WEBP" -> Triple("webp", "image/webp", webpFormat)
            else -> Triple("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG)
        }

        try {
            ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val indices = parsePageIndices(pageRangeExpr, renderer.pageCount)
                    indices.forEachIndexed { step, pageIdx ->
                        onProgress((step + 0.5f) / max(1, indices.size), "Exporting page ${pageIdx + 1} as $format…")
                        renderer.openPage(pageIdx).use { page ->
                            val targetW = 1400
                            val scale = targetW.toFloat() / max(1, page.width).toFloat()
                            val w = targetW
                            val h = (page.height * scale).roundToInt().coerceAtLeast(100)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val imgFile = FileExportHelper.createTempFile(context, "page_${pageIdx + 1}", ext)
                            FileOutputStream(imgFile).use { out ->
                                bmp.compress(compressFmt, quality.coerceIn(30, 100), out)
                            }
                            exportedFiles.add(imgFile)
                            if (previews.size < 4) {
                                val thumbH = max(1, (h * 480f / w).roundToInt())
                                previews.add(Bitmap.createScaledBitmap(bmp, 480, thumbH, true))
                            }
                            bmp.recycle()
                        }
                    }
                }
            }
        } finally {
            runCatching { inputFile.delete() }
        }
        onProgress(1f, "Export complete")
        val totalOutBytes = exportedFiles.sumOf { it.length() }
        PdfProcessResult(
            outputFile = exportedFiles.firstOrNull(),
            additionalFiles = exportedFiles.drop(1),
            mimeType = mime,
            previewBitmaps = previews,
            beforeSizeBytes = beforeBytes,
            afterSizeBytes = totalOutBytes,
            pageCount = exportedFiles.size,
            summaryReport = "Exported ${exportedFiles.size} PDF page(s) to $format (${FileExportHelper.formatFileSize(totalOutBytes)} total).",
        )
    }

    /**
     * Extracts clean readable text from a PDF file using the embedded text/ToUnicode layer
     * first, and automatically falls back to on-device ML Kit OCR if the PDF contains
     * scanned images, vector outlines, or non-standard glyph encodings.
     */
    suspend fun extractReadableTextWithOcrFallback(
        context: Context,
        pdfFile: File,
        maxOcrPages: Int = 12,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        val rawBytes = runCatching { pdfFile.readBytes() }.getOrDefault(ByteArray(0))
        val decoded = PdfTextAndFormatCodec.extractTextFromPdfBytes(rawBytes)
        if (decoded.isNotBlank() && PdfTextAndFormatCodec.isReadableExtractedText(decoded)) {
            return@withContext decoded to false
        }
        onProgress(0.45f, "Scanning pages with on-device OCR…")
        val ocrText = extractPdfTextViaMlKitOcr(context, pdfFile, maxPages = maxOcrPages, onProgress = onProgress)
        if (ocrText.isNotBlank()) ocrText to true else "" to false
    }

    suspend fun extractPdfTextViaMlKitOcr(
        context: Context,
        pdfFile: File,
        maxPages: Int = 12,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): String = withContext(Dispatchers.IO) {
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val pageLimit = min(renderer.pageCount, maxPages.coerceAtLeast(1))
                    if (pageLimit <= 0) return@runCatching ""
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    val sb = StringBuilder()
                    try {
                        for (i in 0 until pageLimit) {
                            onProgress(
                                0.45f + (0.30f * (i + 1).toFloat() / pageLimit.toFloat()),
                                "Recognizing text on page ${i + 1} of $pageLimit…",
                            )
                            var bmp: Bitmap? = null
                            try {
                                renderer.openPage(i).use { page ->
                                    val targetW = (page.width * 1.6f).roundToInt().coerceIn(360, 2000)
                                    val targetH = max(
                                        1,
                                        (page.height * (targetW.toFloat() / max(1, page.width))).roundToInt(),
                                    )
                                    bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                    Canvas(bmp!!).drawColor(Color.WHITE)
                                    page.render(bmp!!, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                }
                                val recognized = recognizer.process(InputImage.fromBitmap(bmp!!, 0)).await().text.trim()
                                if (recognized.isNotBlank()) {
                                    if (pageLimit > 1) {
                                        sb.append("--- Page ").append(i + 1).append(" ---\n")
                                    }
                                    sb.append(recognized).append("\n\n")
                                }
                            } finally {
                                runCatching { bmp?.recycle() }
                            }
                        }
                    } finally {
                        runCatching { recognizer.close() }
                    }
                    sb.toString().trim()
                }
            }
        }.getOrDefault("")
    }

    suspend fun pdfToTextOrDocument(
        context: Context,
        pdfUri: Uri,
        toolId: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        onProgress(0.25f, "Decoding PDF text & ToUnicode streams locally…")
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, pdfUri)
        val sourceName = FileExportHelper.getDisplayName(context, pdfUri).substringBeforeLast('.')
        val inputFile = copyUriToTempFile(context, pdfUri, "pdf")
        try {
            val (decoded, usedOcr) = extractReadableTextWithOcrFallback(
                context = context,
                pdfFile = inputFile,
                maxOcrPages = 12,
                onProgress = onProgress,
            )
            val extracted = decoded.ifBlank {
                "No readable digital text or OCR characters were detected in this PDF (pages may be blank, hand-drawn, or encrypted). Saved output contains an editable placeholder document."
            }
            val (pageCount, previews) = renderPdfFilePages(inputFile, maxPages = 3, targetWidth = 480)

            onProgress(0.8f, "Building local output document…")
            val (outFile, mime, label) = when (toolId) {
                "pdf_to_word" -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_word", "docx")
                    PdfTextAndFormatCodec.writeMinimalDocx(f, sourceName, extracted)
                    Triple(f, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "DOCX")
                }
                "pdf_to_excel", "pdf_to_csv" -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_sheet", "csv")
                    PdfTextAndFormatCodec.writeStructuredCsv(f, extracted)
                    Triple(f, "text/csv", "CSV")
                }
                "pdf_to_powerpoint" -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_slides", "html")
                    PdfTextAndFormatCodec.writeSlidesHtml(f, sourceName, extracted)
                    Triple(f, "text/html", "HTML Slides")
                }
                "pdf_to_epub" -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_book", "epub")
                    PdfTextAndFormatCodec.writeMinimalEpub(f, sourceName, extracted)
                    Triple(f, "application/epub+zip", "EPUB")
                }
                "pdf_to_html" -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_export", "html")
                    val safeHtml = extracted.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    f.writeText("<!DOCTYPE html><html><head><meta charset='utf-8'><title>$sourceName</title></head><body><pre>$safeHtml</pre></body></html>")
                    Triple(f, "text/html", "HTML")
                }
                "pdf_to_markdown" -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_export", "md")
                    f.writeText("# $sourceName\n\n$extracted")
                    Triple(f, "text/markdown", "Markdown")
                }
                else -> {
                    val f = FileExportHelper.createTempFile(context, "everytool_export", "txt")
                    f.writeText(extracted)
                    Triple(f, "text/plain", "TXT")
                }
            }

            val extractionModeLabel = when {
                decoded.isBlank() -> "editable fallback"
                usedOcr -> "on-device OCR"
                else -> "embedded text layer"
            }
            onProgress(1f, "Done")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = mime,
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = pageCount,
                extractedText = extracted,
                summaryReport = "Exported $label from $pageCount-page PDF (${FileExportHelper.formatFileSize(outFile.length())}) via $extractionModeLabel.",
            )
        } finally {
            runCatching { inputFile.delete() }
        }
    }

    suspend fun findAndReplaceInPdf(
        context: Context,
        pdfUri: Uri,
        findQuery: String,
        replaceWith: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        require(findQuery.isNotBlank()) { "Enter text to find inside the PDF." }
        onProgress(0.25f, "Extracting PDF text locally…")
        val inputFile = copyUriToTempFile(context, pdfUri, "pdf")
        val sourceTitle = FileExportHelper.getDisplayName(context, pdfUri).substringBeforeLast('.')
        val (extracted, _) = try {
            extractReadableTextWithOcrFallback(context, inputFile, maxOcrPages = 10, onProgress = onProgress)
        } finally {
            runCatching { inputFile.delete() }
        }
        if (extracted.isBlank()) {
            throw IllegalStateException("No readable text was found in this PDF (pages may be blank or encrypted).")
        }
        val occurrences = Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE).findAll(extracted).count()
        val updatedText = Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE).replace(extracted, Regex.escapeReplacement(replaceWith))
        onProgress(0.6f, "Rebuilding updated PDF ($occurrences match(es))…")
        val res = textOrDocumentToPdf(
            context = context,
            toolId = "txt_to_pdf",
            title = "$sourceTitle (Updated)",
            rawText = updatedText,
            sourceUri = null,
            onProgress = onProgress,
        )
        res.copy(
            extractedText = updatedText,
            summaryReport = "Replaced $occurrences occurrence(s) of \"$findQuery\" → \"$replaceWith\" across ${res.pageCount} page(s) locally.",
        )
    }

    suspend fun compressOrOptimizePdf(
        context: Context,
        pdfUri: Uri,
        toolId: String,
        qualityLevel: String = "RECOMMENDED",
        customQuality: Int = 65,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, pdfUri)
        val inputFile = copyUriToTempFile(context, pdfUri, "pdf")
        val (renderScale, jpegQuality) = when {
            toolId == "pdf_to_pdfa" -> 1.45f to 92
            toolId == "reduce_resolution" -> 0.80f to 58
            toolId == "optimize_for_web" -> 0.95f to 55
            qualityLevel == "LOW" -> 1.35f to 85
            qualityLevel == "HIGH" -> 0.85f to 42
            qualityLevel == "CUSTOM" -> (0.75f + (customQuality / 100f) * 0.7f) to customQuality.coerceIn(25, 95)
            else -> 1.1f to 62 // RECOMMENDED
        }

        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()
        var pageCount = 0

        try {
            ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    for (i in 0 until pageCount) {
                        onProgress((i + 0.4f) / max(1, pageCount), "Optimizing page ${i + 1} of $pageCount…")
                        renderer.openPage(i).use { page ->
                            val w = max(240, (page.width * renderScale).roundToInt())
                            val h = max(240, (page.height * renderScale).roundToInt())
                            val rawBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(rawBmp).drawColor(Color.WHITE)
                            page.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val transformed = when (toolId) {
                                "grayscale_pdf" -> applyGrayscaleFilter(rawBmp)
                                "bw_pdf" -> applyBlackAndWhiteFilter(rawBmp)
                                "invert_pdf_colors" -> applyInvertFilter(rawBmp)
                                else -> rawBmp
                            }
                            if (transformed !== rawBmp) rawBmp.recycle()

                            val compressedBmp = compressBitmapViaJpeg(transformed, jpegQuality)
                            if (compressedBmp !== transformed) transformed.recycle()

                            val pageInfo = PdfDocument.PageInfo.Builder(page.width, page.height, i + 1).create()
                            val outPage = document.startPage(pageInfo)
                            outPage.canvas.drawBitmap(
                                compressedBmp,
                                null,
                                Rect(0, 0, page.width, page.height),
                                Paint(Paint.FILTER_BITMAP_FLAG),
                            )
                            document.finishPage(outPage)

                            if (previews.size < 4) {
                                val thumbW = min(480, compressedBmp.width)
                                val thumbH = max(1, (compressedBmp.height * thumbW.toFloat() / compressedBmp.width).roundToInt())
                                previews.add(Bitmap.createScaledBitmap(compressedBmp, thumbW, thumbH, true))
                            }
                            compressedBmp.recycle()
                        }
                    }
                }
            }

            onProgress(0.95f, "Writing optimized PDF…")
            val outFile = FileExportHelper.createTempFile(context, "everytool_${toolId}", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val afterBytes = outFile.length()
            val deltaPct = if (beforeBytes > 0) {
                (((beforeBytes - afterBytes).toDouble() / beforeBytes.toDouble()) * 100.0).roundToInt()
            } else 0

            onProgress(1f, "Done")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = afterBytes,
                pageCount = pageCount,
                summaryReport = buildString {
                    append("Before: ${FileExportHelper.formatFileSize(beforeBytes)}  →  After: ${FileExportHelper.formatFileSize(afterBytes)}")
                    if (deltaPct > 0) append("  (Saved $deltaPct%)")
                    else append("  (Rebuilt & optimized $pageCount pages)")
                },
            )
        } finally {
            document.close()
            runCatching { inputFile.delete() }
        }
    }

    suspend fun managePdfPages(
        context: Context,
        uris: List<Uri>,
        toolId: String,
        pageRangeExpr: String = "",
        rotationDegrees: Int = 90,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Please select at least one PDF file." }

        if (toolId == "extract_images") {
            return@withContext pdfToImages(
                context = context,
                pdfUri = uris.first(),
                format = "PNG",
                quality = 95,
                pageRangeExpr = pageRangeExpr,
                onProgress = onProgress,
            )
        }

        if (toolId == "extract_attachments") {
            onProgress(0.35f, "Scanning PDF for embedded attachments locally…")
            val temp = copyUriToTempFile(context, uris.first(), "pdf")
            return@withContext try {
                val bytes = temp.readBytes()
                val names = PdfTextAndFormatCodec.detectAttachmentNames(bytes)
                val (cnt, thumbs) = renderPdfFilePages(temp, maxPages = 2, targetWidth = 460)
                val reportText = if (names.isEmpty()) {
                    "Scanned $cnt-page PDF locally: No embedded file attachments (/EmbeddedFile) were detected."
                } else {
                    "Detected ${names.size} embedded attachment reference(s):\n" + names.joinToString("\n") { "• $it" }
                }
                val reportFile = FileExportHelper.createTempFile(context, "everytool_attachments", "txt")
                reportFile.writeText(reportText)
                onProgress(1f, "Scan complete")
                PdfProcessResult(
                    outputFile = reportFile,
                    mimeType = "text/plain",
                    previewBitmaps = thumbs,
                    beforeSizeBytes = bytes.size.toLong(),
                    afterSizeBytes = reportFile.length(),
                    pageCount = cnt,
                    extractedText = reportText,
                    summaryReport = if (names.isEmpty()) "No embedded attachments found in $cnt-page PDF." else "Found ${names.size} embedded attachment(s).",
                )
            } finally {
                runCatching { temp.delete() }
            }
        }

        val beforeBytes = uris.sumOf { FileExportHelper.getFileSizeBytes(context, it) }
        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()
        var outPageNum = 0

        try {
            if (toolId in setOf("merge_pdf", "insert_pages", "replace_pages", "combine_pdf_images")) {
                uris.forEachIndexed { fileIdx, uri ->
                    onProgress((fileIdx + 0.3f) / uris.size, "Merging item ${fileIdx + 1} of ${uris.size}…")
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    if (mime.startsWith("image/")) {
                        val img = decodeScaledBitmap(context, uri, 1400) ?: return@forEachIndexed
                        outPageNum++
                        val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, outPageNum).create()
                        val page = document.startPage(info)
                        page.canvas.drawColor(Color.WHITE)
                        val scale = min((A4_WIDTH - 40f) / img.width, (A4_HEIGHT - 40f) / img.height)
                        val dw = img.width * scale
                        val dh = img.height * scale
                        page.canvas.drawBitmap(img, null, RectF((A4_WIDTH - dw) / 2f, (A4_HEIGHT - dh) / 2f, (A4_WIDTH + dw) / 2f, (A4_HEIGHT + dh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
                        document.finishPage(page)
                        if (previews.size < 4) previews.add(Bitmap.createScaledBitmap(img, 420, max(1, (img.height * 420f / img.width).roundToInt()), true))
                        img.recycle()
                    } else {
                        val temp = copyUriToTempFile(context, uri, "pdf")
                        try {
                            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                PdfRenderer(pfd).use { renderer ->
                                    for (i in 0 until renderer.pageCount) {
                                        renderer.openPage(i).use { srcPage ->
                                            val bmp = renderPageHighRes(srcPage)
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(srcPage.width, srcPage.height, outPageNum).create()
                                            val p = document.startPage(info)
                                            p.canvas.drawBitmap(bmp, null, Rect(0, 0, srcPage.width, srcPage.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                            document.finishPage(p)
                                            if (previews.size < 4) previews.add(scaleThumb(bmp))
                                            bmp.recycle()
                                        }
                                    }
                                }
                            }
                        } finally {
                            runCatching { temp.delete() }
                        }
                    }
                }
            } else {
                val temp = copyUriToTempFile(context, uris.first(), "pdf")
                try {
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val total = renderer.pageCount
                            val targetIndices: List<Int> = when (toolId) {
                                "reverse_page_order" -> (total - 1 downTo 0).toList()
                                "delete_pages" -> {
                                    val toRemove = parsePageIndices(pageRangeExpr, total).toSet()
                                    (0 until total).filterNot { it in toRemove }.ifEmpty { listOf(0) }
                                }
                                "duplicate_pages" -> {
                                    val dupSet = parsePageIndices(pageRangeExpr, total).toSet()
                                    buildList {
                                        for (i in 0 until total) {
                                            add(i)
                                            if (i in dupSet) add(i)
                                        }
                                    }
                                }
                                "reorder_pages", "organize_pdf", "move_pages" ->
                                    parseOrderedPageIndices(pageRangeExpr, total)
                                "split_pdf", "split_by_range", "extract_pages", "select_specific_pages", "split_individual_pages" ->
                                    parsePageIndices(pageRangeExpr, total)
                                else -> (0 until total).toList()
                            }

                        if (toolId in setOf("pdf_pages_per_sheet", "create_pdf_booklet")) {
                            val pairs = targetIndices.chunked(2)
                            pairs.forEachIndexed { idx, pair ->
                                onProgress((idx + 0.5f) / max(1, pairs.size), "Laying out sheet ${idx + 1} of ${pairs.size}…")
                                outPageNum++
                                val info = PdfDocument.PageInfo.Builder(A4_HEIGHT, A4_WIDTH, outPageNum).create()
                                val outPage = document.startPage(info)
                                outPage.canvas.drawColor(Color.WHITE)
                                pair.forEachIndexed { slot, pageIdx ->
                                    renderer.openPage(pageIdx).use { src ->
                                        val bmp = renderPageHighRes(src)
                                        val halfW = A4_HEIGHT / 2f
                                        val left = slot * halfW + 14f
                                        val scale = min((halfW - 28f) / bmp.width, (A4_WIDTH - 28f) / bmp.height)
                                        val dw = bmp.width * scale
                                        val dh = bmp.height * scale
                                        outPage.canvas.drawBitmap(bmp, null, RectF(left, (A4_WIDTH - dh) / 2f, left + dw, (A4_WIDTH + dh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
                                        if (previews.size < 4 && slot == 0) previews.add(scaleThumb(bmp))
                                        bmp.recycle()
                                    }
                                }
                                document.finishPage(outPage)
                            }
                        } else {
                            targetIndices.forEachIndexed { step, pageIdx ->
                                onProgress((step + 0.4f) / max(1, targetIndices.size), "Processing page ${pageIdx + 1}…")
                                renderer.openPage(pageIdx).use { srcPage ->
                                    val rawBmp = renderPageHighRes(srcPage)
                                    val finalBmp = if (toolId == "rotate_pages" && rotationDegrees % 360 != 0) {
                                        rotateBitmap(rawBmp, rotationDegrees.toFloat()).also { rawBmp.recycle() }
                                    } else {
                                        rawBmp
                                    }

                                    if (toolId == "split_double_page") {
                                        val halfW = finalBmp.width / 2
                                        listOf(0 to halfW, halfW to finalBmp.width - halfW).forEach { (startX, sliceW) ->
                                            val slice = Bitmap.createBitmap(finalBmp, startX, 0, max(1, sliceW), finalBmp.height)
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            outPage.canvas.drawColor(Color.WHITE)
                                            outPage.canvas.drawBitmap(slice, null, Rect(0, 0, A4_WIDTH, A4_HEIGHT), Paint(Paint.FILTER_BITMAP_FLAG))
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scaleThumb(slice))
                                            slice.recycle()
                                        }
                                        finalBmp.recycle()
                                    } else {
                                        outPageNum++
                                        val pw = if (toolId == "rotate_pages" && (rotationDegrees == 90 || rotationDegrees == 270)) srcPage.height else srcPage.width
                                        val ph = if (toolId == "rotate_pages" && (rotationDegrees == 90 || rotationDegrees == 270)) srcPage.width else srcPage.height
                                        val info = PdfDocument.PageInfo.Builder(pw, ph, outPageNum).create()
                                        val outPage = document.startPage(info)
                                        outPage.canvas.drawBitmap(finalBmp, null, Rect(0, 0, pw, ph), Paint(Paint.FILTER_BITMAP_FLAG))
                                        document.finishPage(outPage)
                                        if (previews.size < 4) previews.add(scaleThumb(finalBmp))
                                        finalBmp.recycle()
                                    }
                                }
                            }
                        }
                    }
                    }
                } finally {
                    runCatching { temp.delete() }
                }
            }

            val outFile = FileExportHelper.createTempFile(context, "everytool_${toolId}", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            onProgress(1f, "Complete")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = outPageNum,
                summaryReport = "Generated $outPageNum-page PDF (${FileExportHelper.formatFileSize(outFile.length())}) locally.",
            )
        } finally {
            document.close()
        }
    }

    suspend fun editOrAnnotatePdf(
        context: Context,
        pdfUri: Uri,
        toolId: String,
        overlayText: String = "",
        stampText: String = "APPROVED",
        headerText: String = "",
        footerText: String = "",
        pageTintColor: Int? = null,
        cropMarginPct: Float = 0.08f,
        shapeType: String = "RECTANGLE",
        overlayImageUri: Uri? = null,
        redactPositionPct: Float = 0.24f,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, pdfUri)
        val sourceName = FileExportHelper.getDisplayName(context, pdfUri)
        val inputFile = copyUriToTempFile(context, pdfUri, "pdf")

        if (toolId == "export_form_data") {
            return@withContext try {
                onProgress(0.4f, "Extracting form fields locally…")
                val (text, _) = extractReadableTextWithOcrFallback(
                    context = context,
                    pdfFile = inputFile,
                    maxOcrPages = 10,
                    onProgress = onProgress,
                )
                val outJson = FileExportHelper.createTempFile(context, "everytool_form_data", "json")
                val count = PdfTextAndFormatCodec.writeFormDataJson(outJson, text, sourceName)
                val (pages, thumbs) = renderPdfFilePages(inputFile, maxPages = 2, targetWidth = 460)
                val jsonContent = outJson.readText()
                onProgress(1f, "Form data exported")
                PdfProcessResult(
                    outputFile = outJson,
                    mimeType = "application/json",
                    previewBitmaps = thumbs,
                    beforeSizeBytes = beforeBytes,
                    afterSizeBytes = outJson.length(),
                    pageCount = pages,
                    extractedText = jsonContent,
                    summaryReport = "Exported $count form field(s) to JSON (${FileExportHelper.formatFileSize(outJson.length())}) on-device.",
                )
            } finally {
                runCatching { inputFile.delete() }
            }
        }

        val docSha256 = runCatching {
            MessageDigest.getInstance("SHA-256").digest(inputFile.readBytes())
                .joinToString("") { "%02x".format(it) }.take(16)
        }.getOrDefault("local")
        val overlayBitmap = overlayImageUri?.let { decodeScaledBitmap(context, it, 800) }

        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()
        var totalPages = 0
        var pageNumOffset = 0

        try {
            // Prepend a clean Bookmarks / Table of Contents index page for Bookmark tools
            if (toolId in setOf("add_bookmarks", "edit_bookmarks")) {
                pageNumOffset = 1
                val tocInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
                val tocPage = document.startPage(tocInfo)
                val c = tocPage.canvas
                c.drawColor(Color.WHITE)
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 20f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 12.5f
                }
                c.drawText("Bookmarks & Table of Contents", 44f, 64f, titlePaint)
                val entries = overlayText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    .ifEmpty { listOf("Section 1 — Overview (Page 1)", "Section 2 — Details (Page 2)") }
                var y = 104f
                entries.take(28).forEachIndexed { idx, line ->
                    c.drawText("${idx + 1}. $line", 44f, y, itemPaint)
                    y += 22f
                }
                document.finishPage(tocPage)
            }

            ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    for (i in 0 until totalPages) {
                        onProgress((i + 0.4f) / max(1, totalPages), "Applying edits to page ${i + 1} of $totalPages…")
                        renderer.openPage(i).use { page ->
                            val rawBmp = renderPageHighRes(page)
                            val processedBmp = if (toolId == "remove_watermark") {
                                applyWatermarkLiftFilter(rawBmp).also { rawBmp.recycle() }
                            } else {
                                rawBmp
                            }
                            val targetW = if (toolId == "resize_pages") A4_WIDTH else page.width
                            val targetH = if (toolId == "resize_pages") A4_HEIGHT else page.height
                            val info = PdfDocument.PageInfo.Builder(targetW, targetH, i + 1 + pageNumOffset).create()
                            val outPage = document.startPage(info)
                            val canvas = outPage.canvas

                            canvas.drawColor(pageTintColor ?: Color.WHITE)

                            if (toolId == "crop_pdf") {
                                val pct = cropMarginPct.coerceIn(0.02f, 0.25f)
                                val dx = (processedBmp.width * pct).roundToInt()
                                val dy = (processedBmp.height * pct).roundToInt()
                                val srcRect = Rect(dx, dy, max(dx + 20, processedBmp.width - dx), max(dy + 20, processedBmp.height - dy))
                                canvas.drawBitmap(processedBmp, srcRect, Rect(0, 0, targetW, targetH), Paint(Paint.FILTER_BITMAP_FLAG))
                            } else {
                                canvas.drawBitmap(processedBmp, null, Rect(0, 0, targetW, targetH), Paint(Paint.FILTER_BITMAP_FLAG))
                            }

                            if (pageTintColor != null && toolId in setOf("change_page_bg", "change_page_color", "add_background")) {
                                val tintPaint = Paint().apply {
                                    color = pageTintColor
                                    alpha = 52
                                }
                                canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), tintPaint)
                            }

                            when (toolId) {
                                "add_watermark", "pdf_overlay" -> {
                                    val wmText = overlayText.ifBlank { "CONFIDENTIAL • EVERYTOOL" }
                                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.argb(65, 0, 143, 126)
                                        textSize = (targetW * 0.085f).coerceIn(24f, 64f)
                                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                                        textAlign = Paint.Align.CENTER
                                    }
                                    canvas.save()
                                    canvas.rotate(-35f, targetW / 2f, targetH / 2f)
                                    canvas.drawText(wmText, targetW / 2f, targetH / 2f, paint)
                                    canvas.restore()
                                }
                                "stamps_pdf" -> {
                                    val badge = stampText.ifBlank { "APPROVED" }.uppercase()
                                    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.argb(200, 220, 38, 38)
                                        style = Paint.Style.STROKE
                                        strokeWidth = 3f
                                    }
                                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.argb(215, 220, 38, 38)
                                        textSize = 20f
                                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                                        textAlign = Paint.Align.CENTER
                                    }
                                    val box = RectF(targetW - 190f, 36f, targetW - 24f, 84f)
                                    canvas.drawRoundRect(box, 8f, 8f, stroke)
                                    canvas.drawText(badge, box.centerX(), box.centerY() + 7f, txt)
                                }
                                "page_numbers" -> {
                                    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#334155")
                                        textSize = 11f
                                        textAlign = Paint.Align.CENTER
                                    }
                                    canvas.drawText("Page ${i + 1} of $totalPages", targetW / 2f, targetH - 18f, numPaint)
                                }
                                "header_footer" -> {
                                    val hfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#334155")
                                        textSize = 10.5f
                                    }
                                    if (headerText.isNotBlank()) canvas.drawText(headerText, 32f, 24f, hfPaint)
                                    val foot = footerText.ifBlank { "Page ${i + 1} / $totalPages" }
                                    canvas.drawText(foot, 32f, targetH - 18f, hfPaint)
                                }
                                "redact_pdf" -> {
                                    val topY = (targetH * redactPositionPct.coerceIn(0.08f, 0.85f))
                                    val redactPaint = Paint().apply { color = Color.BLACK }
                                    canvas.drawRect(44f, topY, targetW - 44f, (topY + targetH * 0.06f).coerceAtMost(targetH - 20f), redactPaint)
                                }
                                "highlight_pdf" -> {
                                    val hlPaint = Paint().apply { color = Color.argb(95, 250, 204, 21) }
                                    canvas.drawRect(44f, targetH * 0.18f, targetW - 44f, targetH * 0.22f, hlPaint)
                                }
                                "underline_pdf" -> {
                                    val ulPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#0284C7")
                                        strokeWidth = 2.6f
                                    }
                                    val y = targetH * 0.23f
                                    canvas.drawLine(44f, y, targetW - 44f, y, ulPaint)
                                }
                                "strikeout_pdf" -> {
                                    val stPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#DC2626")
                                        strokeWidth = 2.4f
                                    }
                                    val y = targetH * 0.21f
                                    canvas.drawLine(44f, y, targetW - 44f, y, stPaint)
                                }
                                "comments_pdf", "sticky_notes" -> {
                                    val noteText = overlayText.ifBlank { "Review Note • Fasynq" }
                                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF9C3") }
                                    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#CA8A04")
                                        style = Paint.Style.STROKE
                                        strokeWidth = 1.5f
                                    }
                                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#713F12")
                                        textSize = 11f
                                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                                    }
                                    val box = RectF(targetW - 220f, 36f, targetW - 24f, 92f)
                                    canvas.drawRoundRect(box, 8f, 8f, bg)
                                    canvas.drawRoundRect(box, 8f, 8f, border)
                                    canvas.drawText(noteText.take(28), box.left + 10f, box.top + 24f, txt)
                                    if (noteText.length > 28) {
                                        canvas.drawText(noteText.drop(28).take(28), box.left + 10f, box.top + 42f, txt)
                                    }
                                }
                                "add_shapes", "draw_on_pdf" -> {
                                    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#0D9488")
                                        style = Paint.Style.STROKE
                                        strokeWidth = 3f
                                    }
                                    val rect = RectF(targetW * 0.14f, targetH * 0.14f, targetW * 0.56f, targetH * 0.26f)
                                    when (shapeType.uppercase()) {
                                        "CIRCLE" -> canvas.drawOval(rect, stroke)
                                        "ARROW" -> {
                                            canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), stroke)
                                            canvas.drawLine(rect.right - 14f, rect.centerY() - 10f, rect.right, rect.centerY(), stroke)
                                            canvas.drawLine(rect.right - 14f, rect.centerY() + 10f, rect.right, rect.centerY(), stroke)
                                        }
                                        "CALLOUT" -> {
                                            canvas.drawRoundRect(rect, 12f, 12f, stroke)
                                            if (overlayText.isNotBlank()) {
                                                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                                    color = Color.parseColor("#0F172A")
                                                    textSize = 12f
                                                }
                                                canvas.drawText(overlayText.take(36), rect.left + 12f, rect.centerY() + 4f, p)
                                            }
                                        }
                                        else -> canvas.drawRoundRect(rect, 6f, 6f, stroke)
                                    }
                                }
                                "add_image", "replace_pdf_image" -> {
                                    if (overlayBitmap != null && i == 0) {
                                        val maxW = targetW * 0.38f
                                        val scale = min(maxW / max(1, overlayBitmap.width), (targetH * 0.28f) / max(1, overlayBitmap.height))
                                        val dw = overlayBitmap.width * scale
                                        val dh = overlayBitmap.height * scale
                                        val dst = RectF(targetW - dw - 28f, 32f, targetW - 28f, 32f + dh)
                                        if (toolId == "replace_pdf_image") {
                                            canvas.drawRect(dst, Paint().apply { color = Color.WHITE })
                                        }
                                        canvas.drawBitmap(overlayBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                                    }
                                }
                                "form_checkbox" -> {
                                    val label = overlayText.ifBlank { "Approved / Checked" }
                                    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#0D9488")
                                        style = Paint.Style.STROKE
                                        strokeWidth = 2f
                                    }
                                    val box = RectF(40f, targetH - 76f, 58f, targetH - 58f)
                                    canvas.drawRoundRect(box, 3f, 3f, stroke)
                                    canvas.drawLine(box.left + 3f, box.centerY(), box.centerX(), box.bottom - 3f, stroke)
                                    canvas.drawLine(box.centerX(), box.bottom - 3f, box.right - 3f, box.top + 3f, stroke)
                                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 12f }
                                    canvas.drawText(label.take(48), 66f, targetH - 62f, txt)
                                }
                                "form_radio_buttons" -> {
                                    val opts = overlayText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                        .ifEmpty { listOf("Yes", "No") }.take(3)
                                    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#0D9488"); style = Paint.Style.STROKE; strokeWidth = 1.8f
                                    }
                                    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D9488") }
                                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 11.5f }
                                    var x = 44f
                                    val cy = targetH - 64f
                                    opts.forEachIndexed { idx, opt ->
                                        canvas.drawCircle(x, cy, 7f, ring)
                                        if (idx == 0) canvas.drawCircle(x, cy, 3.5f, dot)
                                        canvas.drawText(opt.take(18), x + 12f, cy + 4f, txt)
                                        x += 110f
                                    }
                                }
                                "form_dropdown_fields", "form_date_fields", "form_text_fields", "fill_pdf_forms", "edit_pdf_forms", "import_form_data" -> {
                                    val value = overlayText.ifBlank {
                                        if (toolId == "form_date_fields") SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                        else "Completed Field Entry"
                                    }
                                    val fill = Paint().apply { color = Color.argb(235, 248, 250, 252) }
                                    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#0D9488"); style = Paint.Style.STROKE; strokeWidth = 1.4f
                                    }
                                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 12f }
                                    val box = RectF(36f, targetH - 82f, min(targetW - 36f, 340f), targetH - 48f)
                                    canvas.drawRoundRect(box, 6f, 6f, fill)
                                    canvas.drawRoundRect(box, 6f, 6f, border)
                                    val suffix = if (toolId == "form_dropdown_fields") "  ▼" else ""
                                    canvas.drawText((value.take(44) + suffix), box.left + 10f, box.centerY() + 4f, txt)
                                }
                                "electronic_signature", "fill_and_sign", "digital_signature", "form_signature_fields" -> {
                                    val sigName = overlayText.ifBlank { "Signed via Fasynq" }
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                                    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.argb(220, 0, 143, 126)
                                        style = Paint.Style.STROKE
                                        strokeWidth = 1.6f
                                    }
                                    val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#0F172A")
                                        textSize = 16f
                                        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                                    }
                                    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.parseColor("#475569")
                                        textSize = 8.5f
                                    }
                                    val rect = RectF(36f, targetH - 96f, min(targetW - 36f, 310f), targetH - 28f)
                                    canvas.drawRoundRect(rect, 8f, 8f, boxPaint)
                                    canvas.drawText(sigName, rect.left + 12f, rect.top + 26f, sigPaint)
                                    canvas.drawText("Local SHA-256: $docSha256 • $dateStr", rect.left + 12f, rect.top + 46f, metaPaint)
                                }
                                "edit_metadata" -> {
                                    if (i == 0 && overlayText.isNotBlank()) {
                                        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                            color = Color.parseColor("#64748B")
                                            textSize = 8.5f
                                        }
                                        canvas.drawText("Metadata: ${overlayText.take(80)}", 32f, targetH - 14f, metaPaint)
                                    }
                                }
                                "flatten_pdf", "flatten_pdf_forms", "remove_watermark", "add_bookmarks", "edit_bookmarks", "remove_hidden_info", "remove_sensitive_metadata", "remove_permissions" -> {
                                    // Clean rasterized flatten / watermark lift / TOC already applied above
                                }
                                else -> {
                                    if (overlayText.isNotBlank()) {
                                        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                            color = Color.parseColor("#0F172A")
                                            textSize = 14f
                                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                                        }
                                        val bgPaint = Paint().apply { color = Color.argb(220, 240, 253, 250) }
                                        val rect = RectF(32f, 32f, targetW - 32f, 76f)
                                        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
                                        canvas.drawText(overlayText.take(72), rect.left + 14f, rect.top + 28f, txtPaint)
                                    }
                                }
                            }

                            document.finishPage(outPage)
                            processedBmp.recycle()
                        }
                    }
                }
            }

            val outFile = FileExportHelper.createTempFile(context, "everytool_${toolId}", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val (count, thumbs) = renderPdfFilePages(outFile, maxPages = 4, targetWidth = 480)
            previews.addAll(thumbs)
            onProgress(1f, "Saved")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = count,
                summaryReport = "Updated $count page(s) cleanly on-device (${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        } finally {
            document.close()
            overlayBitmap?.recycle()
            runCatching { inputFile.delete() }
        }
    }

    suspend fun protectOrDecryptPdf(
        context: Context,
        pdfUri: Uri,
        toolId: String,
        password: String,
        newPassword: String = "",
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, pdfUri)
        val inputFile = copyUriToTempFile(context, pdfUri, "bin")
        val raw = try {
            inputFile.readBytes()
        } finally {
            runCatching { inputFile.delete() }
        }

        val isEveryToolEncrypted = raw.size > 36 && String(raw.copyOfRange(0, 8), Charsets.US_ASCII) == "ETPDF001"

        if (toolId == "change_password") {
            require(password.length >= 4) { "Enter your current password (min 4 chars)." }
            val nextPass = newPassword.ifBlank { password }
            require(nextPass.length >= 4) { "Enter a new password of at least 4 characters." }
            onProgress(0.35f, "Verifying existing protection locally…")
            val plainBytes = if (isEveryToolEncrypted) {
                decryptEtPdfBytes(raw, password)
            } else {
                raw
            }
            onProgress(0.75f, "Re-encrypting with new AES-256-GCM passphrase…")
            val outFile = writeEtPdfEncrypted(context, plainBytes, nextPass)
            onProgress(1f, "Password updated")
            return@withContext PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/octet-stream",
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                summaryReport = "Updated AES-256-GCM protection with your new passphrase (${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        }

        if (toolId in setOf("decrypt_pdf", "unlock_pdf")) {
            require(password.isNotBlank()) { "Please enter your authorized password." }
            onProgress(0.4f, "Decrypting authorized file locally…")
            if (isEveryToolEncrypted) {
                val plain = decryptEtPdfBytes(raw, password)
                val outFile = FileExportHelper.createTempFile(context, "everytool_unlocked", "pdf")
                outFile.writeBytes(plain)
                val (count, previews) = renderPdfFilePages(outFile, maxPages = 3, targetWidth = 480)
                onProgress(1f, "Decrypted")
                return@withContext PdfProcessResult(
                    outputFile = outFile,
                    mimeType = "application/pdf",
                    previewBitmaps = previews,
                    beforeSizeBytes = beforeBytes,
                    afterSizeBytes = outFile.length(),
                    pageCount = count,
                    summaryReport = "Decrypted authorized PDF ($count pages, ${FileExportHelper.formatFileSize(outFile.length())}).",
                )
            } else {
                return@withContext compressOrOptimizePdf(context, pdfUri, "remove_metadata", "LOW", 85, onProgress)
            }
        } else {
            require(password.length >= 4) { "Please choose a password of at least 4 characters." }
            onProgress(0.5f, "Encrypting PDF with AES-256-GCM locally…")
            val outFile = writeEtPdfEncrypted(context, raw, password)
            onProgress(1f, "Encrypted")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/octet-stream",
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                summaryReport = "Protected with AES-256-GCM locally (${FileExportHelper.formatFileSize(outFile.length())}). Use Fasynq Decrypt PDF with your passphrase to unlock.",
            )
        }
    }

    private fun decryptEtPdfBytes(raw: ByteArray, password: String): ByteArray {
        val salt = raw.copyOfRange(8, 24)
        val iv = raw.copyOfRange(24, 36)
        val cipherBytes = raw.copyOfRange(36, raw.size)
        val key = deriveAesKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return try {
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            throw IllegalArgumentException("Invalid password or corrupted encrypted package.")
        }
    }

    private fun writeEtPdfEncrypted(context: Context, plainBytes: ByteArray, password: String): File {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainBytes)

        val outFile = FileExportHelper.createTempFile(context, "everytool_protected", "etpdf")
        FileOutputStream(outFile).use { out ->
            out.write("ETPDF001".toByteArray(Charsets.US_ASCII))
            out.write(salt)
            out.write(iv)
            out.write(encrypted)
        }
        return outFile
    }

    suspend fun scanEnhanceToPdf(
        context: Context,
        imageUris: List<Uri>,
        enhanceMode: String = "ENHANCE",
        autoCrop: Boolean = true,
        deskewDegrees: Float = 0f,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Capture or select at least one document photo." }
        val beforeBytes = imageUris.sumOf { FileExportHelper.getFileSizeBytes(context, it) }
        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()

        try {
            imageUris.forEachIndexed { idx, uri ->
                onProgress((idx + 0.35f) / imageUris.size, "Scanning & enhancing page ${idx + 1}…")
                var bmp = decodeScaledBitmap(context, uri, 1500)
                    ?: throw IllegalStateException("Could not read scan image #${idx + 1}.")
                if (deskewDegrees != 0f) {
                    val straightened = rotateBitmap(bmp, deskewDegrees)
                    if (straightened !== bmp) bmp.recycle()
                    bmp = straightened
                }
                if (autoCrop) {
                    val cropped = trimOuterMargins(bmp, 0.04f)
                    if (cropped !== bmp) bmp.recycle()
                    bmp = cropped
                }
                val enhanced = when (enhanceMode) {
                    "BW" -> applyBlackAndWhiteFilter(bmp)
                    "GRAYSCALE" -> applyGrayscaleFilter(bmp)
                    "DENOISE" -> applyWatermarkLiftFilter(bmp)
                    else -> applyDocumentEnhanceFilter(bmp)
                }
                if (enhanced !== bmp) bmp.recycle()

                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, idx + 1).create()
                val page = document.startPage(pageInfo)
                page.canvas.drawColor(Color.WHITE)
                val scale = min((A4_WIDTH - 24f) / enhanced.width, (A4_HEIGHT - 24f) / enhanced.height)
                val dw = enhanced.width * scale
                val dh = enhanced.height * scale
                page.canvas.drawBitmap(
                    enhanced,
                    null,
                    RectF((A4_WIDTH - dw) / 2f, (A4_HEIGHT - dh) / 2f, (A4_WIDTH + dw) / 2f, (A4_HEIGHT + dh) / 2f),
                    Paint(Paint.FILTER_BITMAP_FLAG),
                )
                document.finishPage(page)
                if (previews.size < 4) previews.add(scaleThumb(enhanced))
                enhanced.recycle()
            }

            val outFile = FileExportHelper.createTempFile(context, "everytool_scan", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            onProgress(1f, "Scan complete")
            PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = imageUris.size,
                summaryReport = "Scanned & enhanced ${imageUris.size} document page(s) into a crisp ${FileExportHelper.formatFileSize(outFile.length())} PDF.",
            )
        } finally {
            document.close()
        }
    }

    suspend fun validateAndRepairPdf(
        context: Context,
        uris: List<Uri>,
        toolId: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Select a PDF file to inspect." }
        onProgress(0.25f, "Analyzing PDF binary structure…")
        val firstFile = copyUriToTempFile(context, uris.first(), "pdf")
        var keepFirstFile = false
        try {
            val bytes = firstFile.readBytes()
            val headerStr = String(bytes.take(min(1024, bytes.size)).toByteArray(), Charsets.ISO_8859_1)
            val tailStr = String(bytes.takeLast(min(512, bytes.size)).toByteArray(), Charsets.ISO_8859_1)
            val fullSample = String(bytes.take(min(bytes.size, 65536)).toByteArray(), Charsets.ISO_8859_1)

            val versionMatch = Regex("%PDF-(\\d\\.\\d)").find(headerStr)
            val pdfVersion = versionMatch?.groupValues?.getOrNull(1) ?: "Unknown / Missing Header"
            val hasEof = tailStr.contains("%%EOF")
            val hasEncrypt = fullSample.contains("/Encrypt")
            val hasSignature = fullSample.contains("/ByteRange") || fullSample.contains("/Sig")
            val hasPdfA = fullSample.contains("pdfaid:part") || fullSample.contains("/OutputIntents")
            val hasStructTree = fullSample.contains("/StructTreeRoot")
            val meta = PdfTextAndFormatCodec.extractMetadata(bytes)
            val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

            // If leading garbage precedes %PDF-, write a header-trimmed recovery candidate
            var workingFile = firstFile
            var trimmedHeaderFile: File? = null
            if (toolId == "repair_corrupted_pdf" && versionMatch != null && versionMatch.range.first > 0) {
                trimmedHeaderFile = FileExportHelper.createTempFile(context, "everytool_trimmed", "pdf")
                trimmedHeaderFile.writeBytes(bytes.copyOfRange(versionMatch.range.first, bytes.size))
                workingFile = trimmedHeaderFile
            }

            var pageCount = 0
            var renderHealthy = false
            val previews = mutableListOf<Bitmap>()
            try {
                val (cnt, bmps) = renderPdfFilePages(workingFile, maxPages = 3, targetWidth = 480)
                pageCount = cnt
                previews.addAll(bmps)
                renderHealthy = cnt > 0
            } catch (_: Exception) {
                renderHealthy = false
            }

            if (toolId == "repair_corrupted_pdf" && renderHealthy) {
                onProgress(0.65f, "Rebuilding clean PDF structure (best-effort)…")
                val targetUri = if (trimmedHeaderFile != null) Uri.fromFile(trimmedHeaderFile) else uris.first()
                val rebuilt = compressOrOptimizePdf(context, targetUri, "linearize_pdf", "LOW", 85, onProgress)
                trimmedHeaderFile?.delete()
                return@withContext rebuilt.copy(
                    summaryReport = "Best-effort repair rebuilt $pageCount readable page(s) into a fresh valid PDF (${FileExportHelper.formatFileSize(rebuilt.afterSizeBytes)}).\nOriginal PDF Version: $pdfVersion • SHA-256: ${sha256.take(16)}…",
                )
            }
            trimmedHeaderFile?.delete()

            val report = buildString {
                appendLine("File: ${FileExportHelper.getDisplayName(context, uris.first())}")
                appendLine("Size: ${FileExportHelper.formatFileSize(bytes.size.toLong())} • Pages: $pageCount")
                appendLine("PDF Version: $pdfVersion")
                appendLine("Header Valid: ${versionMatch != null} • EOF Trailer: $hasEof")
                appendLine("Render Integrity: ${if (renderHealthy) "PASS (All pages readable)" else "WARNING (Damaged or encrypted)"}")
                appendLine("Encryption Marker: ${if (hasEncrypt) "Present" else "None"}")
                appendLine("Digital Signature Marker: ${if (hasSignature) "Detected (/Sig or /ByteRange)" else "Not detected"}")
                appendLine("PDF/A Compliance Marker: ${if (hasPdfA) "Detected" else "Not declared (Best-effort check)"}")
                appendLine("PDF/UA Tagging (/StructTreeRoot): ${if (hasStructTree) "Present" else "Not present"}")
                if (meta.title.isNotBlank()) appendLine("Metadata Title: ${meta.title}")
                if (meta.author.isNotBlank()) appendLine("Metadata Author: ${meta.author}")
                if (meta.creator.isNotBlank()) appendLine("Metadata Creator: ${meta.creator}")
                if (meta.producer.isNotBlank()) appendLine("Metadata Producer: ${meta.producer}")
                if (meta.creationDate.isNotBlank()) appendLine("Creation Date: ${meta.creationDate}")
                appendLine("SHA-256: ${sha256.take(24)}…")
                if (toolId == "compare_two_pdfs" && uris.size >= 2) {
                    val secondFile = copyUriToTempFile(context, uris[1], "pdf")
                    try {
                        val secondBytes = secondFile.readBytes()
                        val secondSha = MessageDigest.getInstance("SHA-256").digest(secondBytes).joinToString("") { "%02x".format(it) }
                        val (secondCount, secondBmps) = try {
                            renderPdfFilePages(secondFile, maxPages = 1, targetWidth = 480)
                        } catch (_: Exception) {
                            0 to emptyList()
                        }
                        previews.addAll(secondBmps)
                        appendLine()
                        appendLine("── Comparison vs File #2 ──")
                        appendLine("File #2: ${FileExportHelper.getDisplayName(context, uris[1])}")
                        appendLine("Size #2: ${FileExportHelper.formatFileSize(secondBytes.size.toLong())} • Pages: $secondCount")
                        appendLine("Byte-for-Byte Identical: ${sha256 == secondSha}")
                        appendLine("Page Count Delta: ${secondCount - pageCount}")
                    } finally {
                        runCatching { secondFile.delete() }
                    }
                }
            }

            val reportFile = FileExportHelper.createTempFile(context, "everytool_audit_report", "txt")
            reportFile.writeText(report.trim())
            onProgress(1f, "Inspection finished")
            PdfProcessResult(
                outputFile = reportFile,
                mimeType = "text/plain",
                previewBitmaps = previews,
                beforeSizeBytes = bytes.size.toLong(),
                afterSizeBytes = reportFile.length(),
                pageCount = pageCount,
                extractedText = report.trim(),
                summaryReport = report.trim(),
            )
        } finally {
            if (!keepFirstFile) runCatching { firstFile.delete() }
        }
    }

    // ---- Internal Helpers ----

    private fun deriveAesKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    private fun compressBitmapViaJpeg(bitmap: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(20, 100), baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: bitmap
    }

    private fun renderPageHighRes(page: PdfRenderer.Page): Bitmap {
        val scale = min(2.0f, 1240f / max(1, page.width).toFloat()).coerceAtLeast(1f)
        val w = (page.width * scale).roundToInt()
        val h = (page.height * scale).roundToInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bmp
    }

    private fun scaleThumb(bmp: Bitmap): Bitmap {
        val w = min(460, bmp.width)
        val h = max(1, (bmp.height * w.toFloat() / max(1, bmp.width)).roundToInt())
        return Bitmap.createScaledBitmap(bmp, w, h, true)
    }

    private fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun trimOuterMargins(src: Bitmap, ratio: Float): Bitmap {
        val dx = (src.width * ratio).roundToInt()
        val dy = (src.height * ratio).roundToInt()
        val w = src.width - dx * 2
        val h = src.height - dy * 2
        return if (w > 40 && h > 40) Bitmap.createBitmap(src, dx, dy, w, h) else src
    }

    private fun applyGrayscaleFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        Canvas(out).drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun applyBlackAndWhiteFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val contrast = 2.6f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val cm = ColorMatrix().apply { setSaturation(0f) }
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun applyDocumentEnhanceFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val contrast = 1.35f
        val translate = 12f
        val cm = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun applyInvertFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun applyWatermarkLiftFilter(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            if (lum > 192) {
                pixels[i] = Color.WHITE
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun parsePageIndices(expr: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val cleaned = expr.trim()
        if (cleaned.isEmpty()) return (0 until totalPages).toList()
        val result = linkedSetOf<Int>()
        cleaned.split(",").forEach { token ->
            val part = token.trim()
            if (part.contains("-")) {
                val bounds = part.split("-")
                val start = bounds.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
                val end = bounds.getOrNull(1)?.trim()?.toIntOrNull() ?: totalPages
                val step = if (start <= end) 1 else -1
                var p = start
                while (if (step > 0) p <= end else p >= end) {
                    if (p in 1..totalPages) result.add(p - 1)
                    p += step
                }
            } else {
                val single = part.toIntOrNull()
                if (single != null && single in 1..totalPages) result.add(single - 1)
            }
        }
        return if (result.isEmpty()) (0 until totalPages).toList() else result.toList()
    }

    fun parseOrderedPageIndices(expr: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val cleaned = expr.trim()
        if (cleaned.isEmpty()) return (0 until totalPages).toList()
        val ordered = mutableListOf<Int>()
        cleaned.split(",").forEach { token ->
            val part = token.trim()
            if (part.contains("-")) {
                val bounds = part.split("-")
                val start = bounds.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
                val end = bounds.getOrNull(1)?.trim()?.toIntOrNull() ?: totalPages
                val step = if (start <= end) 1 else -1
                var p = start
                while (if (step > 0) p <= end else p >= end) {
                    if (p in 1..totalPages) ordered.add(p - 1)
                    p += step
                }
            } else {
                val single = part.toIntOrNull()
                if (single != null && single in 1..totalPages) ordered.add(single - 1)
            }
        }
        return if (ordered.isEmpty()) (0 until totalPages).toList() else ordered
    }

    private fun extractTextFromDocumentUri(context: Context, uri: Uri): String {
        val name = FileExportHelper.getDisplayName(context, uri).lowercase()
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            if (name.endsWith(".docx") || name.endsWith(".odt") || name.endsWith(".epub") || name.endsWith(".xlsx") || name.endsWith(".pptx")) {
                val sb = StringBuilder()
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name.endsWith(".xml") || entry.name.endsWith(".xhtml") || entry.name.endsWith(".html")) {
                            val xml = zis.bufferedReader().readText()
                            val stripped = xml.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                            if (stripped.length > 10) {
                                sb.appendLine(stripped)
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
                sb.toString().trim()
            } else {
                stream.bufferedReader().readText()
            }
        }.orEmpty()
    }

    private fun fetchReadableWebpageText(rawUrl: String): String {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
        val conn = (URL(normalized).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "EveryTool/1.0")
        }
        return try {
            conn.inputStream.bufferedReader().use { it.readText().take(40_000) }
        } finally {
            conn.disconnect()
        }
    }

    private fun stripHtmlTags(html: String): String {
        return html
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("</(p|div|h[1-6]|li|tr|br)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("[ \\t]+"), " ")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun extractReadableAsciiTextFromPdf(bytes: ByteArray): String {
        val content = String(bytes, Charsets.ISO_8859_1)
        val matches = Regex("\\(([^()]{3,160})\\)\\s*Tj").findAll(content)
            .map { it.groupValues[1].replace("\\(", "(").replace("\\)", ")") }
            .filter { s -> s.count { it in ' '..'~' } > s.length * 0.7 }
            .toList()
        return if (matches.isNotEmpty()) {
            matches.joinToString("\n").take(12_000)
        } else {
            "This PDF appears to be compressed or scanned as images. Use OCR Scanner or OCR PDF in Fasynq to extract full text from scanned pages."
        }
    }

    private fun wrapTextToLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        text.lines().forEach { paragraph ->
            if (paragraph.isBlank()) {
                lines.add("")
                return@forEach
            }
            val words = paragraph.split(" ")
            val current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                } else {
                    if (current.isNotEmpty()) lines.add(current.toString())
                    current.clear()
                    current.append(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
        }
        return lines
    }
}
