package com.example.pdfwatermark

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.engine.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Strictly local, zero-network PDF Watermarking engine.
 * Renders custom text or image overlays with exact transparency, positioning (9-point grid or
 * tiled repeat), and rotation directly onto PDF pages on-device.
 */
object PdfWatermarkEngine {

    private const val RENDER_SCALE = 2.0f
    private const val MAX_RENDER_EDGE_PX = 2000

    suspend fun inspectPdf(
        context: Context,
        uri: Uri,
    ): PdfWatermarkSourceInfo = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val displayName = FileExportHelper.getDisplayName(appContext, uri)
        val sizeBytes = FileExportHelper.getFileSizeBytes(appContext, uri)
        val tempFile = copyUriToTemp(appContext, uri)
        try {
            var pageCount = 0
            var coverBitmap: Bitmap? = null
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val targetW = 640
                            val scale = targetW.toFloat() / max(1, page.width).toFloat()
                            val targetH = max(200, (page.height * scale).roundToInt())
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
            PdfWatermarkSourceInfo(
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

    suspend fun decodeOverlayImage(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = 900,
    ): Pair<Bitmap, String> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val name = FileExportHelper.getDisplayName(appContext, uri)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val longest = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (longest / (sampleSize * 2) >= maxEdgePx) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalStateException("Could not decode the selected watermark image.")
        decoded to name
    }

    /**
     * Deterministic WYSIWYG overlay renderer shared by both live previews and final PDF output.
     */
    fun drawWatermarkOnCanvas(
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        config: PdfWatermarkConfig,
        overlayBitmap: Bitmap?,
    ) {
        val alphaInt = (config.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
        val anchors: List<Pair<Float, Float>> = if (config.position == WatermarkPosition.TILED) {
            listOf(
                0.24f to 0.20f,
                0.76f to 0.20f,
                0.50f to 0.50f,
                0.24f to 0.80f,
                0.76f to 0.80f,
            )
        } else {
            listOf(config.position.normX to config.position.normY)
        }

        val tileScaleBoost = if (config.position == WatermarkPosition.TILED) 0.72f else 1f

        when (config.overlayType) {
            WatermarkOverlayType.TEXT -> {
                val label = config.text.trim()
                if (label.isEmpty()) return
                val baseTextSize = (pageWidth * (config.fontSizePt / 595f) * tileScaleBoost).coerceIn(10f, pageWidth * 0.24f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = config.colorArgb
                    alpha = alphaInt
                    textSize = baseTextSize
                    textAlign = Paint.Align.CENTER
                    typeface = if (config.isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                }
                val fm = paint.fontMetrics
                val verticalCenterOffset = -(fm.ascent + fm.descent) / 2f

                anchors.forEach { (nx, ny) ->
                    val cx = pageWidth * nx
                    val cy = pageHeight * ny
                    canvas.save()
                    canvas.rotate(config.rotationDegrees, cx, cy)
                    canvas.drawText(label, cx, cy + verticalCenterOffset, paint)
                    canvas.restore()
                }
            }

            WatermarkOverlayType.IMAGE -> {
                val bmp = overlayBitmap ?: return
                if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return
                val targetW = (pageWidth * config.imageScaleFraction.coerceIn(0.12f, 0.85f) * tileScaleBoost)
                    .coerceAtLeast(24f)
                val aspect = bmp.height.toFloat() / bmp.width.toFloat()
                val targetH = (targetW * aspect).coerceAtMost(pageHeight * 0.75f)
                val finalW = targetH / aspect

                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = alphaInt
                }

                anchors.forEach { (nx, ny) ->
                    val cx = pageWidth * nx
                    val cy = pageHeight * ny
                    val dst = RectF(
                        cx - finalW / 2f,
                        cy - targetH / 2f,
                        cx + finalW / 2f,
                        cy + targetH / 2f,
                    )
                    canvas.save()
                    canvas.rotate(config.rotationDegrees, cx, cy)
                    canvas.drawBitmap(bmp, null, dst, paint)
                    canvas.restore()
                }
            }
        }
    }

    suspend fun applyWatermark(
        context: Context,
        pdfUri: Uri,
        config: PdfWatermarkConfig,
        outputBaseName: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfWatermarkResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val tempInput = copyUriToTemp(appContext, pdfUri)
        val safeName = outputBaseName.trim().removeSuffix(".pdf").ifBlank { "EveryTool_Watermarked" }
        var overlayBmp: Bitmap? = null
        val document = PdfDocument()
        val previews = mutableListOf<Bitmap>()

        try {
            if (config.overlayType == WatermarkOverlayType.IMAGE && config.imageUri != null) {
                onProgress(0.06f, "Preparing image watermark…")
                overlayBmp = decodeOverlayImage(appContext, config.imageUri, maxEdgePx = 1100).first
            }

            var totalPages = 0
            var watermarkedCount = 0

            ParcelFileDescriptor.open(tempInput, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    if (totalPages <= 0) {
                        throw IllegalArgumentException("Selected PDF contains no pages.")
                    }

                    for (i in 0 until totalPages) {
                        coroutineContext.ensureActive()
                        val pageNumber = i + 1
                        val progressFraction = 0.10f + 0.80f * (pageNumber.toFloat() / totalPages.toFloat())
                        onProgress(progressFraction, "Watermarking page $pageNumber of $totalPages…")

                        renderer.openPage(i).use { srcPage ->
                            val pageW = max(72, srcPage.width)
                            val pageH = max(72, srcPage.height)
                            val rawW = (pageW * RENDER_SCALE).roundToInt()
                            val rawH = (pageH * RENDER_SCALE).roundToInt()
                            val clampScale = min(1f, MAX_RENDER_EDGE_PX.toFloat() / max(1, max(rawW, rawH)).toFloat())
                            val bmpW = max(240, (rawW * clampScale).roundToInt())
                            val bmpH = max(240, (rawH * clampScale).roundToInt())

                            val rendered = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            Canvas(rendered).drawColor(Color.WHITE)
                            srcPage.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val shouldStamp = when (config.pageScope) {
                                WatermarkPageScope.ALL_PAGES -> true
                                WatermarkPageScope.FIRST_PAGE -> pageNumber == 1
                                WatermarkPageScope.ODD_PAGES -> pageNumber % 2 == 1
                                WatermarkPageScope.EVEN_PAGES -> pageNumber % 2 == 0
                            }
                            if (shouldStamp) {
                                drawWatermarkOnCanvas(
                                    canvas = Canvas(rendered),
                                    pageWidth = bmpW.toFloat(),
                                    pageHeight = bmpH.toFloat(),
                                    config = config,
                                    overlayBitmap = overlayBmp,
                                )
                                watermarkedCount++
                            }

                            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
                            val outPage = document.startPage(pageInfo)
                            outPage.canvas.drawBitmap(
                                rendered,
                                null,
                                Rect(0, 0, pageW, pageH),
                                Paint(Paint.FILTER_BITMAP_FLAG),
                            )
                            document.finishPage(outPage)

                            if (previews.size < 4) {
                                val thumbW = min(460, rendered.width)
                                val thumbH = max(1, (rendered.height * thumbW.toFloat() / rendered.width).roundToInt())
                                previews.add(Bitmap.createScaledBitmap(rendered, thumbW, thumbH, true))
                            }
                            rendered.recycle()
                        }
                    }
                }
            }

            onProgress(0.94f, "Finalizing watermarked PDF…")
            val outFile = createNamedTempPdf(appContext, safeName)
            FileOutputStream(outFile).use { document.writeTo(it) }
            onProgress(1f, "Complete")

            PdfWatermarkResult(
                outputFile = outFile,
                pageCount = totalPages,
                watermarkedPages = watermarkedCount,
                sizeBytes = outFile.length(),
                previewBitmaps = previews,
            )
        } finally {
            document.close()
            overlayBmp?.let { if (!it.isRecycled) it.recycle() }
            runCatching { tempInput.delete() }
        }
    }

    suspend fun createSamplePdf(context: Context): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Sample_Contract_Draft.pdf")
        val doc = PdfDocument()
        try {
            val headings = listOf(
                "Service Agreement — Draft",
                "Scope of Work & Deliverables",
                "Confidentiality & Signatures",
            )
            headings.forEachIndexed { idx, heading ->
                val info = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 23, 42) }
                canvas.drawRect(0f, 0f, 595f, 88f, headerPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 21f
                    isFakeBoldText = true
                }
                canvas.drawText(heading, 38f, 54f, titlePaint)

                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 14f
                }
                val lines = listOf(
                    "Document Reference: ET-2026-0${idx + 1}",
                    "Prepared locally inside EveryTool PDF Watermarking Studio.",
                    "",
                    "Use the live controls below to customize text or logo overlays,",
                    "adjust transparency, snap to any position on the 3x3 grid or tiled",
                    "repeat layout, and rotate freely from -180° to +180°.",
                    "",
                    "All processing runs strictly on your device with zero uploads.",
                )
                var y = 146f
                lines.forEach { line ->
                    canvas.drawText(line, 38f, y, bodyPaint)
                    y += 30f
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 11f
                }
                canvas.drawText("EveryTool Sample Document · Page ${idx + 1} of ${headings.size}", 38f, 804f, footerPaint)
                doc.finishPage(page)
            }
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        file
    }

    private fun copyUriToTemp(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val temp = File(dir, "pdfwm_in_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Could not read the selected PDF file.")
        return temp
    }

    private fun createNamedTempPdf(context: Context, baseName: String): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val clean = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(56).ifBlank { "EveryTool_Watermarked" }
        return File(dir, "${clean}.pdf")
    }
}
