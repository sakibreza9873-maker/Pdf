package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Extended 15 PDF tools:
 * - Page/Visual Transforms (11): pdf_blank_page_remover, pdf_split_even_odd, pdf_n_up_2page,
 *   pdf_mirror_flip, pdf_margins_adder, pdf_bates_numbering, pdf_word_stats, pdf_split_half_page,
 *   pdf_poster_tile_splitter, pdf_sepia_reading_tint, pdf_high_contrast_boost
 * - Zero-input A4 Generators (4): pdf_grid_lined_paper_gen, pdf_invoice_receipt_maker,
 *   pdf_certificate_maker, pdf_resume_layout_builder
 */
object PdfExtendedToolsEngine {

    private const val A4_W = 595
    private const val A4_H = 842

    val allExtendedPdfToolIds: Set<String> = setOf(
        "pdf_blank_page_remover",
        "pdf_split_even_odd",
        "pdf_n_up_2page",
        "pdf_mirror_flip",
        "pdf_margins_adder",
        "pdf_bates_numbering",
        "pdf_word_stats",
        "pdf_split_half_page",
        "pdf_poster_tile_splitter",
        "pdf_sepia_reading_tint",
        "pdf_high_contrast_boost",
        "pdf_grid_lined_paper_gen",
        "pdf_invoice_receipt_maker",
        "pdf_certificate_maker",
        "pdf_resume_layout_builder",
    )

    val noInputGeneratorIds: Set<String> = setOf(
        "pdf_grid_lined_paper_gen",
        "pdf_invoice_receipt_maker",
        "pdf_certificate_maker",
        "pdf_resume_layout_builder",
    )

    fun isExtendedPdfTool(toolId: String): Boolean = toolId in allExtendedPdfToolIds
    fun isNoInputGenerator(toolId: String): Boolean = toolId in noInputGeneratorIds

    suspend fun execute(
        context: Context,
        toolId: String,
        uris: List<Uri>,
        overlayText: String = "",
        modeOption: String = "",
        marginPts: Int = 36,
        pagesToGenerate: Int = 2,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        if (toolId in noInputGeneratorIds) {
            return@withContext when (toolId) {
                "pdf_grid_lined_paper_gen" -> generateGridOrRuledPaperPdf(
                    context = context,
                    style = modeOption.ifBlank { "RULED" },
                    pages = pagesToGenerate.coerceIn(1, 10),
                    title = overlayText.trim(),
                    onProgress = onProgress,
                )
                "pdf_invoice_receipt_maker" -> generateInvoicePdf(
                    context = context,
                    rawSpec = overlayText,
                    onProgress = onProgress,
                )
                "pdf_certificate_maker" -> generateCertificatePdf(
                    context = context,
                    rawSpec = overlayText,
                    onProgress = onProgress,
                )
                else -> generateResumePdf(
                    context = context,
                    rawSpec = overlayText,
                    onProgress = onProgress,
                )
            }
        }

        require(uris.isNotEmpty()) { "Select a PDF file first." }
        val pdfUri = uris.first()
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, pdfUri)
        val inputFile = PdfProcessingEngine.copyUriToTempFile(context, pdfUri, "pdf")

        try {
            if (toolId == "pdf_word_stats") {
                return@withContext analyzePdfWordStats(context, inputFile, pdfUri, beforeBytes, onProgress)
            }
            transformPdfPages(
                context = context,
                toolId = toolId,
                inputFile = inputFile,
                beforeBytes = beforeBytes,
                overlayText = overlayText,
                modeOption = modeOption,
                marginPts = marginPts.coerceIn(16, 84),
                onProgress = onProgress,
            )
        } finally {
            runCatching { inputFile.delete() }
        }
    }

    private suspend fun analyzePdfWordStats(
        context: Context,
        inputFile: File,
        sourceUri: Uri,
        beforeBytes: Long,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        onProgress(0.35f, "Inspecting PDF text streams & page metrics…")
        val (text, _) = PdfProcessingEngine.extractReadableTextWithOcrFallback(
            context = context,
            pdfFile = inputFile,
            maxOcrPages = 8,
            onProgress = onProgress,
        )
        val (pageCount, previews) = PdfProcessingEngine.renderPdfFilePages(inputFile, maxPages = 3, targetWidth = 460)
        val stats = computeTextStats(text)
        val readingMin = max(1, (stats.words / 200.0).roundToInt())

        val report = buildString {
            appendLine("=== Fasynq PDF Word & Reading Stats ===")
            appendLine("File: ${FileExportHelper.getDisplayName(context, sourceUri)}")
            appendLine("Size: ${FileExportHelper.formatFileSize(beforeBytes)}")
            appendLine("Pages: $pageCount")
            appendLine("Estimated Words: ${stats.words}")
            appendLine("Characters (with spaces): ${stats.charsWithSpaces}")
            appendLine("Characters (no spaces): ${stats.charsNoSpaces}")
            appendLine("Non-empty Lines: ${stats.lines}")
            appendLine("Sentences: ${stats.sentences}")
            appendLine("Estimated Reading Time (~200 wpm): ~$readingMin min")
            if (stats.words == 0) {
                appendLine()
                appendLine("Note: No selectable ASCII text stream detected (likely a scanned image PDF). Use Instant Copy OCR to extract text from scanned pages.")
            } else {
                appendLine()
                appendLine("--- Sample Extracted Text ---")
                appendLine(text.take(800))
            }
        }.trim()

        val reportFile = FileExportHelper.createTempFile(context, "everytool_pdf_word_stats", "txt")
        reportFile.writeText(report)
        onProgress(1f, "Analysis ready")
        return PdfProcessResult(
            outputFile = reportFile,
            mimeType = "text/plain",
            previewBitmaps = previews,
            beforeSizeBytes = beforeBytes,
            afterSizeBytes = reportFile.length(),
            pageCount = pageCount,
            extractedText = report,
            summaryReport = "$pageCount pages • ${stats.words} words • ~${readingMin}m read time (${stats.lines} lines).",
        )
    }

    internal data class TextStats(
        val words: Int,
        val charsWithSpaces: Int,
        val charsNoSpaces: Int,
        val lines: Int,
        val sentences: Int,
    )

    internal fun computeTextStats(text: String): TextStats {
        val clean = text.trim()
        val words = if (clean.isEmpty()) 0 else clean.split(Regex("\\s+")).count { it.isNotBlank() }
        val lines = if (clean.isEmpty()) 0 else clean.lines().count { it.isNotBlank() }
        val sentences = if (clean.isEmpty()) 0 else Regex("[.!?]+").findAll(clean).count().coerceAtLeast(if (words > 0) 1 else 0)
        val noSpaces = clean.count { !it.isWhitespace() }
        return TextStats(words, clean.length, noSpaces, lines, sentences)
    }

    private fun transformPdfPages(
        context: Context,
        toolId: String,
        inputFile: File,
        beforeBytes: Long,
        overlayText: String,
        modeOption: String,
        marginPts: Int,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()
        var outPageNum = 0
        var removedBlankCount = 0
        var totalSourcePages = 0

        try {
            ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalSourcePages = renderer.pageCount
                    if (totalSourcePages <= 0) {
                        throw IllegalArgumentException("This PDF has no readable pages.")
                    }

                    when (toolId) {
                        "pdf_n_up_2page" -> {
                            val pairs = (0 until totalSourcePages).chunked(2)
                            pairs.forEachIndexed { idx, pair ->
                                onProgress((idx + 0.4f) / max(1, pairs.size), "Composing 2-Up sheet ${idx + 1} of ${pairs.size}…")
                                outPageNum++
                                val info = PdfDocument.PageInfo.Builder(A4_H, A4_W, outPageNum).create()
                                val outPage = document.startPage(info)
                                val canvas = outPage.canvas
                                canvas.drawColor(Color.WHITE)
                                val halfW = A4_H / 2f
                                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = Color.parseColor("#CBD5E1")
                                    strokeWidth = 1f
                                }
                                canvas.drawLine(halfW, 18f, halfW, A4_W - 18f, divider)
                                pair.forEachIndexed { slot, srcIdx ->
                                    renderer.openPage(srcIdx).use { src ->
                                        val bmp = renderHiRes(src)
                                        val left = slot * halfW + 14f
                                        val sc = min((halfW - 28f) / bmp.width, (A4_W - 28f) / bmp.height)
                                        val dw = bmp.width * sc
                                        val dh = bmp.height * sc
                                        canvas.drawBitmap(
                                            bmp,
                                            null,
                                            RectF(left + ((halfW - 28f) - dw) / 2f, (A4_W - dh) / 2f, left + ((halfW - 28f) - dw) / 2f + dw, (A4_W + dh) / 2f),
                                            Paint(Paint.FILTER_BITMAP_FLAG),
                                        )
                                        if (previews.size < 4 && slot == 0) previews.add(scalePreview(bmp))
                                        bmp.recycle()
                                    }
                                }
                                document.finishPage(outPage)
                            }
                        }

                        "pdf_split_even_odd" -> {
                            val keepEven = modeOption.equals("EVEN", ignoreCase = true)
                            var kept = (0 until totalSourcePages).filter { idx ->
                                val oneBased = idx + 1
                                if (keepEven) oneBased % 2 == 0 else oneBased % 2 != 0
                            }
                            if (kept.isEmpty()) kept = listOf(0)
                            kept.forEachIndexed { step, idx ->
                                onProgress((step + 0.4f) / kept.size, "Keeping page ${idx + 1}…")
                                renderer.openPage(idx).use { src ->
                                    val bmp = renderHiRes(src)
                                    outPageNum++
                                    val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                    val outPage = document.startPage(info)
                                    outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                    document.finishPage(outPage)
                                    if (previews.size < 4) previews.add(scalePreview(bmp))
                                    bmp.recycle()
                                }
                            }
                        }

                        "pdf_blank_page_remover" -> {
                            val nonBlank = mutableListOf<Int>()
                            for (i in 0 until totalSourcePages) {
                                onProgress((i + 0.3f) / (totalSourcePages * 2f), "Checking page ${i + 1} for ink density…")
                                renderer.openPage(i).use { src ->
                                    val probe = Bitmap.createBitmap(160, 220, Bitmap.Config.ARGB_8888)
                                    Canvas(probe).drawColor(Color.WHITE)
                                    src.render(probe, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    if (isMostlyBlankBitmap(probe)) {
                                        removedBlankCount++
                                    } else {
                                        nonBlank.add(i)
                                    }
                                    probe.recycle()
                                }
                            }
                            val indices = nonBlank.ifEmpty {
                                removedBlankCount = 0
                                (0 until totalSourcePages).toList()
                            }
                            indices.forEachIndexed { step, i ->
                                onProgress(0.5f + (step + 0.5f) / (indices.size * 2f), "Copying non-blank page ${i + 1}…")
                                renderer.openPage(i).use { src ->
                                    val bmp = renderHiRes(src)
                                    outPageNum++
                                    val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                    val outPage = document.startPage(info)
                                    outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                    document.finishPage(outPage)
                                    if (previews.size < 4) previews.add(scalePreview(bmp))
                                    bmp.recycle()
                                }
                            }
                        }

                        else -> {
                            for (i in 0 until totalSourcePages) {
                                onProgress((i + 0.4f) / totalSourcePages, "Processing page ${i + 1} of $totalSourcePages…")
                                renderer.openPage(i).use { src ->
                                    val raw = renderHiRes(src)
                                    when (toolId) {
                                        "pdf_split_half_page" -> {
                                            val halfW = max(1, raw.width / 2)
                                            val slices = listOf(0 to halfW, halfW to raw.width - halfW)
                                            slices.forEach { (sx, sw) ->
                                                val slice = Bitmap.createBitmap(raw, sx, 0, max(1, sw), raw.height)
                                                outPageNum++
                                                val info = PdfDocument.PageInfo.Builder(A4_W, A4_H, outPageNum).create()
                                                val outPage = document.startPage(info)
                                                outPage.canvas.drawColor(Color.WHITE)
                                                val sc = min((A4_W - 24f) / slice.width, (A4_H - 24f) / slice.height)
                                                val dw = slice.width * sc
                                                val dh = slice.height * sc
                                                outPage.canvas.drawBitmap(slice, null, RectF((A4_W - dw) / 2f, (A4_H - dh) / 2f, (A4_W + dw) / 2f, (A4_H + dh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
                                                document.finishPage(outPage)
                                                if (previews.size < 4) previews.add(scalePreview(slice))
                                                slice.recycle()
                                            }
                                            raw.recycle()
                                        }

                                        "pdf_poster_tile_splitter" -> {
                                            val hw = max(1, raw.width / 2)
                                            val hh = max(1, raw.height / 2)
                                            val quadrants = listOf(
                                                Rect(0, 0, hw, hh),
                                                Rect(hw, 0, raw.width, hh),
                                                Rect(0, hh, hw, raw.height),
                                                Rect(hw, hh, raw.width, raw.height),
                                            )
                                            quadrants.forEachIndexed { qIdx, qRect ->
                                                val tile = Bitmap.createBitmap(raw, qRect.left, qRect.top, max(1, qRect.width()), max(1, qRect.height()))
                                                outPageNum++
                                                val info = PdfDocument.PageInfo.Builder(A4_W, A4_H, outPageNum).create()
                                                val outPage = document.startPage(info)
                                                outPage.canvas.drawColor(Color.WHITE)
                                                val sc = min((A4_W - 28f) / tile.width, (A4_H - 42f) / tile.height)
                                                val dw = tile.width * sc
                                                val dh = tile.height * sc
                                                outPage.canvas.drawBitmap(tile, null, RectF((A4_W - dw) / 2f, (A4_H - dh) / 2f, (A4_W + dw) / 2f, (A4_H + dh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
                                                val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 9f }
                                                outPage.canvas.drawText("Poster Tile ${qIdx + 1}/4 • Source Page ${i + 1}", 16f, A4_H - 12f, lblPaint)
                                                document.finishPage(outPage)
                                                if (previews.size < 4) previews.add(scalePreview(tile))
                                                tile.recycle()
                                            }
                                            raw.recycle()
                                        }

                                        "pdf_mirror_flip" -> {
                                            val vertical = modeOption.equals("VERTICAL", ignoreCase = true)
                                            val m = Matrix().apply {
                                                if (vertical) postScale(1f, -1f, raw.width / 2f, raw.height / 2f)
                                                else postScale(-1f, 1f, raw.width / 2f, raw.height / 2f)
                                            }
                                            val flipped = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                                            raw.recycle()
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            outPage.canvas.drawBitmap(flipped, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scalePreview(flipped))
                                            flipped.recycle()
                                        }

                                        "pdf_margins_adder" -> {
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            outPage.canvas.drawColor(Color.WHITE)
                                            val pad = marginPts.toFloat().coerceAtMost(min(src.width, src.height) * 0.28f)
                                            val availW = max(40f, src.width - pad * 2f)
                                            val availH = max(40f, src.height - pad * 2f)
                                            val sc = min(availW / raw.width, availH / raw.height)
                                            val dw = raw.width * sc
                                            val dh = raw.height * sc
                                            outPage.canvas.drawBitmap(
                                                raw,
                                                null,
                                                RectF((src.width - dw) / 2f, (src.height - dh) / 2f, (src.width + dw) / 2f, (src.height + dh) / 2f),
                                                Paint(Paint.FILTER_BITMAP_FLAG),
                                            )
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scalePreview(raw))
                                            raw.recycle()
                                        }

                                        "pdf_bates_numbering" -> {
                                            val prefix = overlayText.trim().ifBlank { "DOC" }.uppercase().take(16)
                                            val batesCode = "$prefix-${String.format("%06d", i + 1)}"
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            val canvas = outPage.canvas
                                            canvas.drawBitmap(raw, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                            val pill = Paint().apply { color = Color.argb(230, 241, 245, 249) }
                                            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                                color = Color.parseColor("#0D9488")
                                                style = Paint.Style.STROKE
                                                strokeWidth = 1f
                                            }
                                            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                                color = Color.parseColor("#0F172A")
                                                textSize = 10.5f
                                                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                                                textAlign = Paint.Align.RIGHT
                                            }
                                            val tw = txt.measureText(batesCode)
                                            val box = RectF(src.width - tw - 34f, src.height - 30f, src.width - 14f, src.height - 10f)
                                            canvas.drawRoundRect(box, 4f, 4f, pill)
                                            canvas.drawRoundRect(box, 4f, 4f, stroke)
                                            canvas.drawText(batesCode, src.width - 22f, src.height - 16f, txt)
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scalePreview(raw))
                                            raw.recycle()
                                        }

                                        "pdf_sepia_reading_tint" -> {
                                            val sepia = applySepiaReadingFilter(raw)
                                            raw.recycle()
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            outPage.canvas.drawBitmap(sepia, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scalePreview(sepia))
                                            sepia.recycle()
                                        }

                                        "pdf_high_contrast_boost" -> {
                                            val crisp = applyHighContrastBoostFilter(raw)
                                            raw.recycle()
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            outPage.canvas.drawBitmap(crisp, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scalePreview(crisp))
                                            crisp.recycle()
                                        }

                                        else -> {
                                            outPageNum++
                                            val info = PdfDocument.PageInfo.Builder(src.width, src.height, outPageNum).create()
                                            val outPage = document.startPage(info)
                                            outPage.canvas.drawBitmap(raw, null, Rect(0, 0, src.width, src.height), Paint(Paint.FILTER_BITMAP_FLAG))
                                            document.finishPage(outPage)
                                            if (previews.size < 4) previews.add(scalePreview(raw))
                                            raw.recycle()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            onProgress(0.94f, "Saving transformed PDF…")
            val outFile = FileExportHelper.createTempFile(context, "everytool_${toolId}", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val detail = when (toolId) {
                "pdf_blank_page_remover" -> if (removedBlankCount > 0) "Removed $removedBlankCount blank page(s); kept $outPageNum pages." else "All $outPageNum pages contain content (no blank pages found)."
                "pdf_split_even_odd" -> "Extracted $outPageNum ${if (modeOption.equals("EVEN", true)) "even" else "odd"} page(s) from $totalSourcePages pages."
                "pdf_n_up_2page" -> "Arranged $totalSourcePages pages into $outPageNum 2-up landscape sheets."
                "pdf_poster_tile_splitter" -> "Split $totalSourcePages page(s) into $outPageNum printable 2×2 poster sheets."
                "pdf_split_half_page" -> "Split $totalSourcePages spread(s) into $outPageNum sequential A4 pages."
                "pdf_bates_numbering" -> "Stamped sequential Bates IDs (${overlayText.ifBlank { "DOC" }.uppercase()}-000001…) on $outPageNum pages."
                else -> "Processed $outPageNum page(s) on-device (${FileExportHelper.formatFileSize(outFile.length())})."
            }
            onProgress(1f, "Done")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = outPageNum,
                summaryReport = detail,
            )
        } finally {
            document.close()
        }
    }

    private fun generateGridOrRuledPaperPdf(
        context: Context,
        style: String,
        pages: Int,
        title: String,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        onProgress(0.35f, "Drawing printable A4 ${style.lowercase()} paper…")
        val document = PdfDocument()
        try {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 0.8f
            }
            val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCA5A5")
                strokeWidth = 1.2f
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            for (p in 1..pages) {
                val page = document.startPage(PdfDocument.PageInfo.Builder(A4_W, A4_H, p).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)
                if (title.isNotBlank()) {
                    c.drawText("$title — Page $p", 36f, 32f, headerPaint)
                }
                when (style.uppercase()) {
                    "GRID", "GRAPH" -> {
                        val step = 18f
                        var x = 24f
                        while (x <= A4_W - 24f) {
                            c.drawLine(x, 36f, x, A4_H - 24f, linePaint)
                            x += step
                        }
                        var y = 36f
                        while (y <= A4_H - 24f) {
                            c.drawLine(24f, y, A4_W - 24f, y, linePaint)
                            y += step
                        }
                    }
                    "DOT", "DOTS", "DOT_GRID" -> {
                        val step = 18f
                        var y = 42f
                        while (y <= A4_H - 24f) {
                            var x = 28f
                            while (x <= A4_W - 24f) {
                                c.drawCircle(x, y, 1.15f, dotPaint)
                                x += step
                            }
                            y += step
                        }
                    }
                    else -> {
                        var y = 64f
                        while (y <= A4_H - 32f) {
                            c.drawLine(28f, y, A4_W - 28f, y, linePaint)
                            y += 24f
                        }
                        c.drawLine(72f, 44f, 72f, A4_H - 28f, marginPaint)
                    }
                }
                document.finishPage(page)
            }

            val outFile = FileExportHelper.createTempFile(context, "everytool_printable_${style.lowercase()}", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val (cnt, previews) = PdfProcessingEngine.renderPdfFilePages(outFile, maxPages = 3, targetWidth = 480)
            onProgress(1f, "Ready")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = 0L,
                afterSizeBytes = outFile.length(),
                pageCount = cnt,
                summaryReport = "Generated $cnt-page A4 printable ${style.lowercase()} paper (${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        } finally {
            document.close()
        }
    }

    /**
     * Format parsed from [rawSpec]: "Seller|Client|Item|Qty|UnitPrice|TaxPercent|InvoiceNo"
     */
    private fun generateInvoicePdf(
        context: Context,
        rawSpec: String,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        onProgress(0.4f, "Formatting itemized GST invoice PDF…")
        val parts = rawSpec.split("|").map { it.trim() }
        val seller = parts.getOrNull(0)?.ifBlank { "Minesaf Digital Services" } ?: "Minesaf Digital Services"
        val client = parts.getOrNull(1)?.ifBlank { "Valued Customer" } ?: "Valued Customer"
        val itemDesc = parts.getOrNull(2)?.ifBlank { "Creative Design & Document Suite" } ?: "Creative Design & Document Suite"
        val qty = (parts.getOrNull(3)?.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
        val unitPrice = (parts.getOrNull(4)?.toDoubleOrNull() ?: 499.0).coerceAtLeast(0.0)
        val gstPct = (parts.getOrNull(5)?.toDoubleOrNull() ?: 18.0).coerceIn(0.0, 50.0)
        val invoiceNo = parts.getOrNull(6)?.ifBlank { "INV-2026-001" } ?: "INV-2026-001"

        val subtotal = qty * unitPrice
        val taxAmount = subtotal * (gstPct / 100.0)
        val grandTotal = subtotal + taxAmount

        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(A4_W, A4_H, 1).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)

            val tealPaint = Paint().apply { color = Color.parseColor("#005F55") }
            c.drawRect(0f, 0f, A4_W.toFloat(), 110f, tealPaint)

            val h1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CCFBF1")
                textSize = 11.5f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 12.5f
            }
            val boldDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            c.drawText("TAX INVOICE", 36f, 48f, h1)
            c.drawText("Invoice #: $invoiceNo", 36f, 74f, subWhite)
            val dateStr = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(java.util.Date())
            c.drawText("Date: $dateStr", 36f, 92f, subWhite)

            c.drawText("FROM", 36f, 148f, labelPaint)
            c.drawText(seller, 36f, 168f, boldDark)

            c.drawText("BILL TO", 320f, 148f, labelPaint)
            c.drawText(client, 320f, 168f, boldDark)

            // Table Header
            val tableTop = 218f
            val rowBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
            val line = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }
            c.drawRect(36f, tableTop, A4_W - 36f, tableTop + 32f, rowBg)
            c.drawText("Description", 48f, tableTop + 20f, labelPaint)
            c.drawText("Qty", 340f, tableTop + 20f, labelPaint)
            c.drawText("Rate", 400f, tableTop + 20f, labelPaint)
            c.drawText("Amount", 485f, tableTop + 20f, labelPaint)

            val itemY = tableTop + 56f
            c.drawText(itemDesc.take(40), 48f, itemY, bodyPaint)
            c.drawText(String.format("%.0f", qty), 340f, itemY, bodyPaint)
            c.drawText(String.format("₹%.2f", unitPrice), 400f, itemY, bodyPaint)
            c.drawText(String.format("₹%.2f", subtotal), 485f, itemY, bodyPaint)
            c.drawLine(36f, itemY + 20f, A4_W - 36f, itemY + 20f, line)

            val sumY = itemY + 60f
            c.drawText("Subtotal:", 360f, sumY, labelPaint)
            c.drawText(String.format("₹%.2f", subtotal), 485f, sumY, bodyPaint)
            c.drawText("Tax / GST (${String.format("%.1f", gstPct)}%):", 360f, sumY + 24f, labelPaint)
            c.drawText(String.format("₹%.2f", taxAmount), 485f, sumY + 24f, bodyPaint)

            c.drawRect(350f, sumY + 40f, A4_W - 36f, sumY + 76f, rowBg)
            c.drawText("GRAND TOTAL", 360f, sumY + 63f, boldDark)
            c.drawText(String.format("₹%.2f", grandTotal), 485f, sumY + 63f, boldDark)

            c.drawText("Generated locally with Fasynq Invoice Maker • Zero cloud upload", 36f, A4_H - 36f, labelPaint)
            document.finishPage(page)

            val outFile = FileExportHelper.createTempFile(context, "everytool_invoice", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val (_, previews) = PdfProcessingEngine.renderPdfFilePages(outFile, maxPages = 1, targetWidth = 480)
            onProgress(1f, "Invoice generated")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = 0L,
                afterSizeBytes = outFile.length(),
                pageCount = 1,
                summaryReport = "Invoice $invoiceNo for $client • Grand Total ₹${String.format("%.2f", grandTotal)} (${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        } finally {
            document.close()
        }
    }

    /**
     * Format parsed from [rawSpec]: "RecipientName|CourseOrAward|Issuer|Date"
     */
    private fun generateCertificatePdf(
        context: Context,
        rawSpec: String,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        onProgress(0.4f, "Composing landscape A4 certificate…")
        val parts = rawSpec.split("|").map { it.trim() }
        val recipient = parts.getOrNull(0)?.ifBlank { "Aarav Sharma" } ?: "Aarav Sharma"
        val course = parts.getOrNull(1)?.ifBlank { "Full-Stack Android & Kotlin Mastery" } ?: "Full-Stack Android & Kotlin Mastery"
        val issuer = parts.getOrNull(2)?.ifBlank { "Minesaf.in Academy" } ?: "Minesaf.in Academy"
        val dateText = parts.getOrNull(3)?.ifBlank {
            java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(java.util.Date())
        } ?: java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(java.util.Date())

        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(A4_H, A4_W, 1).create())
            val c = page.canvas
            c.drawColor(Color.parseColor("#FFFDF7"))

            val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#005F55")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D97706")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            c.drawRect(24f, 24f, A4_H - 24f, A4_W - 24f, outer)
            c.drawRect(34f, 34f, A4_H - 34f, A4_W - 34f, inner)

            val center = A4_H / 2f
            val kPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#005F55")
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 36f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B7A6E")
                textSize = 34f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                textAlign = Paint.Align.CENTER
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 16f
                textAlign = Paint.Align.CENTER
            }
            val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            c.drawText(issuer.uppercase(), center, 108f, kPaint)
            c.drawText("CERTIFICATE OF ACHIEVEMENT", center, 162f, titlePaint)
            c.drawText("This is proudly presented to", center, 220f, bodyPaint)
            c.drawText(recipient, center, 286f, namePaint)
            c.drawLine(center - 180f, 304f, center + 180f, 304f, inner)
            c.drawText("for successfully completing", center, 348f, bodyPaint)
            c.drawText(course, center, 388f, coursePaint)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 12f
                textAlign = Paint.Align.CENTER
            }
            c.drawText("Issued on $dateText", 180f, A4_W - 76f, footerPaint)
            c.drawText("Authorized Signatory ($issuer)", A4_H - 180f, A4_W - 76f, footerPaint)

            document.finishPage(page)
            val outFile = FileExportHelper.createTempFile(context, "everytool_certificate", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val (_, previews) = PdfProcessingEngine.renderPdfFilePages(outFile, maxPages = 1, targetWidth = 480)
            onProgress(1f, "Certificate generated")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = 0L,
                afterSizeBytes = outFile.length(),
                pageCount = 1,
                summaryReport = "Created Achievement Certificate for $recipient ($course).",
            )
        } finally {
            document.close()
        }
    }

    /**
     * Format parsed from [rawSpec]: "FullName|Role|Contact|Skills|Summary"
     */
    private fun generateResumePdf(
        context: Context,
        rawSpec: String,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        onProgress(0.4f, "Building crisp 1-page A4 Resume PDF…")
        val parts = rawSpec.split("|").map { it.trim() }
        val fullName = parts.getOrNull(0)?.ifBlank { "Rohan Verma" } ?: "Rohan Verma"
        val role = parts.getOrNull(1)?.ifBlank { "Android Engineer • Kotlin & Jetpack Compose" } ?: "Android Engineer • Kotlin & Jetpack Compose"
        val contact = parts.getOrNull(2)?.ifBlank { "rohan@minesaf.in • +91 98765 43210 • Bengaluru, IN" } ?: "rohan@minesaf.in • +91 98765 43210 • Bengaluru, IN"
        val skills = parts.getOrNull(3)?.ifBlank { "Kotlin, Jetpack Compose, Coroutines, Firebase, Room, Git" } ?: "Kotlin, Jetpack Compose, Coroutines, Firebase, Room, Git"
        val summary = parts.getOrNull(4)?.ifBlank {
            "Results-driven mobile developer experienced in shipping clean, offline-first Material 3 Android apps with high reliability, smooth animations, and strong unit test coverage."
        } ?: "Results-driven mobile developer experienced in shipping clean, offline-first Material 3 Android apps."

        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(A4_W, A4_H, 1).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)

            val headerBg = Paint().apply { color = Color.parseColor("#0F172A") }
            c.drawRect(0f, 0f, A4_W.toFloat(), 124f, headerBg)

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5EEAD4")
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 11f
            }
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#005F55")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 11.5f
            }
            val rulePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }

            c.drawText(fullName, 36f, 48f, namePaint)
            c.drawText(role, 36f, 74f, rolePaint)
            c.drawText(contact, 36f, 98f, contactPaint)

            var y = 162f
            c.drawText("PROFESSIONAL SUMMARY", 36f, y, secPaint)
            c.drawLine(36f, y + 6f, A4_W - 36f, y + 6f, rulePaint)
            y += 26f
            wrapWords(summary, bodyPaint, A4_W - 72f).forEach { line ->
                c.drawText(line, 36f, y, bodyPaint)
                y += 17f
            }

            y += 16f
            c.drawText("CORE SKILLS", 36f, y, secPaint)
            c.drawLine(36f, y + 6f, A4_W - 36f, y + 6f, rulePaint)
            y += 26f
            skills.split(",").map { it.trim() }.filter { it.isNotEmpty() }.chunked(3).forEach { chunk ->
                c.drawText(chunk.joinToString("   •   "), 36f, y, bodyPaint)
                y += 18f
            }

            y += 16f
            c.drawText("EXPERIENCE & HIGHLIGHTS", 36f, y, secPaint)
            c.drawLine(36f, y + 6f, A4_W - 36f, y + 6f, rulePaint)
            y += 26f
            c.drawText("• Delivered high-performance client applications with clean MVVM architecture.", 36f, y, bodyPaint)
            y += 20f
            c.drawText("• Reduced crash rates and improved UI responsiveness across devices.", 36f, y, bodyPaint)
            y += 20f
            c.drawText("• Built offline-first storage, automated test suites, and clean Material 3 UI.", 36f, y, bodyPaint)

            document.finishPage(page)
            val outFile = FileExportHelper.createTempFile(context, "everytool_resume", "pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            val (_, previews) = PdfProcessingEngine.renderPdfFilePages(outFile, maxPages = 1, targetWidth = 480)
            onProgress(1f, "Resume built")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = 0L,
                afterSizeBytes = outFile.length(),
                pageCount = 1,
                summaryReport = "Built 1-page A4 Resume for $fullName (${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        } finally {
            document.close()
        }
    }

    private fun wrapWords(text: String, paint: Paint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.lines().forEach { para ->
            if (para.isBlank()) {
                out.add("")
                return@forEach
            }
            val cur = StringBuilder()
            para.split(Regex("\\s+")).forEach { word ->
                val cand = if (cur.isEmpty()) word else "$cur $word"
                if (paint.measureText(cand) <= maxW) {
                    if (cur.isNotEmpty()) cur.append(' ')
                    cur.append(word)
                } else {
                    if (cur.isNotEmpty()) out.add(cur.toString())
                    cur.clear()
                    cur.append(word)
                }
            }
            if (cur.isNotEmpty()) out.add(cur.toString())
        }
        return out
    }

    private fun isMostlyBlankBitmap(bmp: Bitmap): Boolean {
        val total = bmp.width * bmp.height
        if (total == 0) return true
        val px = IntArray(total)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        var inkCount = 0
        for (c in px) {
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            if (r < 244 || g < 244 || b < 244) {
                inkCount++
                if (inkCount > (total * 0.0045)) return false
            }
        }
        return true
    }

    private fun renderHiRes(page: PdfRenderer.Page): Bitmap {
        val sc = min(2.0f, 1200f / max(1, page.width).toFloat()).coerceAtLeast(1f)
        val w = (page.width * sc).roundToInt()
        val h = (page.height * sc).roundToInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bmp
    }

    private fun scalePreview(bmp: Bitmap): Bitmap {
        val w = min(460, bmp.width)
        val h = max(1, (bmp.height * w.toFloat() / max(1, bmp.width)).roundToInt())
        return Bitmap.createScaledBitmap(bmp, w, h, true)
    }

    private fun applySepiaReadingFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix(
            floatArrayOf(
                0.96f, 0.04f, 0f, 0f, 8f,
                0.02f, 0.90f, 0.02f, 0f, 2f,
                0f, 0.03f, 0.72f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun applyHighContrastBoostFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = 1.65f
        val t = (-0.5f * c + 0.5f) * 255f
        val cm = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }
}
