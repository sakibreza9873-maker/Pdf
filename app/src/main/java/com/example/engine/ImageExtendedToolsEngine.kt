package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Extended 13 Image tools:
 * image_blur_pixelate, image_circle_avatar_crop, image_rounded_corner_frame,
 * image_polaroid_frame, image_palette_extractor, image_aspect_padding,
 * image_flip_rotate_studio, image_grayscale_sepia, image_vignette_enhancer,
 * image_split_tiles_grid, image_exif_stripper, image_meme_captioner, image_dpi_print_checker
 */
object ImageExtendedToolsEngine {

    val allExtendedImageToolIds: Set<String> = setOf(
        "image_blur_pixelate",
        "image_circle_avatar_crop",
        "image_rounded_corner_frame",
        "image_polaroid_frame",
        "image_palette_extractor",
        "image_aspect_padding",
        "image_flip_rotate_studio",
        "image_grayscale_sepia",
        "image_vignette_enhancer",
        "image_split_tiles_grid",
        "image_exif_stripper",
        "image_meme_captioner",
        "image_dpi_print_checker",
    )

    fun isExtendedImageTool(toolId: String): Boolean = toolId in allExtendedImageToolIds

    suspend fun execute(
        context: Context,
        uris: List<Uri>,
        toolId: String,
        quality: Int = 90,
        aspectRatio: String = "1:1",
        rotationDeg: Int = 0,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        overlayText: String = "",
        modeOption: String = "",
        strengthPct: Int = 55,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): ImageUtilityResult = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Select an image first." }
        val uri = uris.first()
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, uri)
        onProgress(0.25f, "Decoding image locally…")

        if (toolId == "image_dpi_print_checker") {
            return@withContext runPrintDpiCheck(context, uri, beforeBytes, onProgress)
        }

        val working = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1600)
        onProgress(0.55f, "Applying studio transformation…")

        var resultBmp = working
        var usePng = false
        var summaryNote = ""

        try {
            when (toolId) {
                "image_blur_pixelate" -> {
                    val block = ((strengthPct.coerceIn(10, 100) / 100f) * 36f).roundToInt().coerceIn(4, 48)
                    val pixelated = applyMosaicPixelate(working, block)
                    resultBmp = pixelated
                    summaryNote = "Applied privacy mosaic (${block}px pixel blocks)"
                }

                "image_circle_avatar_crop" -> {
                    usePng = true
                    resultBmp = applyCircleAvatar(working, addRing = modeOption != "NO_RING")
                    summaryNote = "Cropped transparent Circle Avatar PNG"
                }

                "image_rounded_corner_frame" -> {
                    usePng = true
                    val rad = (strengthPct.coerceIn(10, 100) / 100f) * 0.25f
                    resultBmp = applyRoundedFrame(working, rad)
                    summaryNote = "Applied crisp rounded corner studio frame (PNG)"
                }

                "image_polaroid_frame" -> {
                    resultBmp = applyPolaroidFrame(working, overlayText.ifBlank { "Captured with Fasynq" })
                    summaryNote = "Rendered Polaroid instant print frame"
                }

                "image_palette_extractor" -> {
                    usePng = true
                    val (swatchBmp, hexList) = buildPaletteStrip(working)
                    resultBmp = swatchBmp
                    summaryNote = "Dominant Palette HEX:\n" + hexList.joinToString("  •  ")
                }

                "image_aspect_padding" -> {
                    resultBmp = applyAspectRatioPadding(
                        src = working,
                        targetAspect = aspectRatio,
                        blurBackground = modeOption != "SOLID",
                    )
                    summaryNote = "Padded full image cleanly into $aspectRatio frame (no cropping)"
                }

                "image_flip_rotate_studio" -> {
                    resultBmp = applyRotateAndFlip(working, rotationDeg, flipHorizontal, flipVertical)
                    summaryNote = "Rotated ${rotationDeg}°" +
                        (if (flipHorizontal) " + Horizontal Flip" else "") +
                        (if (flipVertical) " + Vertical Flip" else "")
                }

                "image_grayscale_sepia" -> {
                    val tone = modeOption.ifBlank { "BW" }.uppercase()
                    resultBmp = applyClassicTone(working, tone)
                    summaryNote = "Applied $tone tonal filter"
                }

                "image_vignette_enhancer" -> {
                    resultBmp = applyVignetteFilter(working, (strengthPct / 100f).coerceIn(0.2f, 0.95f))
                    summaryNote = "Applied radial studio vignette (${strengthPct}%)"
                }

                "image_split_tiles_grid" -> {
                    usePng = true
                    val mode = if (modeOption.equals("3X1", ignoreCase = true)) "3X1" else "2X2"
                    resultBmp = buildSplitTileGuideSheet(working, mode)
                    summaryNote = "Generated $mode tile grid split preview (${resultBmp.width}×${resultBmp.height})"
                }

                "image_exif_stripper" -> {
                    resultBmp = working.copy(Bitmap.Config.ARGB_8888, false)
                    summaryNote = "Stripped EXIF, GPS location, camera model & embedded metadata tags cleanly."
                }

                "image_meme_captioner" -> {
                    val parts = overlayText.split("|")
                    val topTxt = parts.getOrNull(0)?.trim().orEmpty().ifBlank { "TOP CAPTION" }
                    val botTxt = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "BOTTOM CAPTION" }
                    resultBmp = applyMemeCaptions(working, topTxt, botTxt)
                    summaryNote = "Stamped stroked Meme captions onto photo"
                }
            }
        } finally {
            if (resultBmp !== working) working.recycle()
        }

        val ext = if (usePng) "png" else "jpg"
        val mime = if (usePng) "image/png" else "image/jpeg"
        val fmt = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val outFile = FileExportHelper.createTempFile(context, "everytool_${toolId}", ext)
        FileOutputStream(outFile).use { out ->
            resultBmp.compress(fmt, quality.coerceIn(45, 100), out)
        }
        val afterBytes = outFile.length()
        onProgress(1f, "Done")
        return@withContext ImageUtilityResult(
            outputFile = outFile,
            previewBitmap = resultBmp,
            mimeType = mime,
            beforeSizeBytes = beforeBytes,
            afterSizeBytes = afterBytes,
            summary = "$summaryNote\n${resultBmp.width}×${resultBmp.height} ${ext.uppercase()} • ${FileExportHelper.formatFileSize(beforeBytes)} → ${FileExportHelper.formatFileSize(afterBytes)}",
        )
    }

    private suspend fun runPrintDpiCheck(
        context: Context,
        uri: Uri,
        beforeBytes: Long,
        onProgress: (Float, String) -> Unit,
    ): ImageUtilityResult {
        val (w, h) = ImageProcessingEngine.readOrientedImageBounds(context, uri)
        val thumb = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 960)
        onProgress(0.75f, "Computing print DPI matrix…")

        fun fmtInches(px: Int, dpi: Int): String = String.format("%.1f\"", px.toFloat() / dpi)
        fun fmtCm(px: Int, dpi: Int): String = String.format("%.1f cm", (px.toFloat() / dpi) * 2.54f)

        val mp = (w.toLong() * h.toLong()) / 1_000_000.0
        val report = buildString {
            appendLine("=== Print DPI & Resolution Readiness ===")
            appendLine("Natural Pixels: $w × $h px (${String.format("%.2f", mp)} MP)")
            appendLine("Original Size: ${FileExportHelper.formatFileSize(beforeBytes)}")
            appendLine("• 300 DPI (Pro Photo/Passport Print): ${fmtInches(w, 300)} × ${fmtInches(h, 300)}  (${fmtCm(w, 300)} × ${fmtCm(h, 300)})")
            appendLine("• 150 DPI (Poster / Brochure Print): ${fmtInches(w, 150)} × ${fmtInches(h, 150)}  (${fmtCm(w, 150)} × ${fmtCm(h, 150)})")
            appendLine("• 72 DPI (Screen / Large Banner): ${fmtInches(w, 72)} × ${fmtInches(h, 72)}")
        }.trim()

        val outFile = FileExportHelper.createTempFile(context, "everytool_dpi_report", "txt")
        outFile.writeText(report)
        onProgress(1f, "Inspected")
        return ImageUtilityResult(
            outputFile = outFile,
            previewBitmap = thumb,
            mimeType = "text/plain",
            beforeSizeBytes = beforeBytes,
            afterSizeBytes = outFile.length(),
            summary = report,
        )
    }

    private fun applyMosaicPixelate(src: Bitmap, blockSize: Int): Bitmap {
        val sw = max(4, src.width / blockSize)
        val sh = max(4, src.height / blockSize)
        val tiny = Bitmap.createScaledBitmap(src, sw, sh, false)
        val out = Bitmap.createScaledBitmap(tiny, src.width, src.height, false)
        tiny.recycle()
        return out
    }

    private fun applyCircleAvatar(src: Bitmap, addRing: Boolean): Bitmap {
        val side = min(src.width, src.height)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        out.setHasAlpha(true)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val r = side / 2f
        c.drawCircle(r, r, r, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(src, Rect(left, top, left + side, top + side), Rect(0, 0, side, side), paint)
        paint.xfermode = null
        if (addRing) {
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B7A6E")
                style = Paint.Style.STROKE
                strokeWidth = max(4f, side * 0.025f)
            }
            c.drawCircle(r, r, r - ring.strokeWidth / 2f, ring)
        }
        return out
    }

    private fun applyRoundedFrame(src: Bitmap, radiusFraction: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        out.setHasAlpha(true)
        val c = Canvas(out)
        val r = min(src.width, src.height) * radiusFraction
        val path = Path().apply {
            addRoundRect(RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()), r, r, Path.Direction.CW)
        }
        c.clipPath(path)
        c.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun applyPolaroidFrame(src: Bitmap, caption: String): Bitmap {
        val border = max(24, (src.width * 0.07f).roundToInt())
        val bottomPad = max(72, (src.height * 0.22f).roundToInt())
        val outW = src.width + border * 2
        val outH = src.height + border + bottomPad
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.parseColor("#FAFAFA"))
        c.drawBitmap(src, border.toFloat(), border.toFloat(), Paint(Paint.FILTER_BITMAP_FLAG))
        val borderPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        c.drawRect(border.toFloat(), border.toFloat(), (border + src.width).toFloat(), (border + src.height).toFloat(), borderPaint)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = (bottomPad * 0.34f).coerceIn(18f, 52f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(caption.take(40), outW / 2f, outH - bottomPad * 0.38f, txt)
        return out
    }

    private fun buildPaletteStrip(src: Bitmap): Pair<Bitmap, List<String>> {
        val thumb = Bitmap.createScaledBitmap(src, 36, 36, true)
        val pixels = IntArray(thumb.width * thumb.height)
        thumb.getPixels(pixels, 0, thumb.width, 0, 0, thumb.width, thumb.height)
        thumb.recycle()

        val buckets = HashMap<Int, Int>()
        for (px in pixels) {
            val r = (Color.red(px) / 32) * 32 + 16
            val g = (Color.green(px) / 32) * 32 + 16
            val b = (Color.blue(px) / 32) * 32 + 16
            val key = Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
            buckets[key] = (buckets[key] ?: 0) + 1
        }
        val topColors = buckets.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .distinct()
            .take(5)
            .ifEmpty { listOf(Color.parseColor("#0B7A6E")) }

        val hexes = topColors.map { String.format("#%06X", 0xFFFFFF and it) }
        val stripH = max(120, (src.height * 0.2f).roundToInt())
        val out = Bitmap.createBitmap(src.width, src.height + stripH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(src, 0f, 0f, null)

        val cellW = out.width.toFloat() / topColors.size
        topColors.forEachIndexed { idx, col ->
            val left = idx * cellW
            val swatchPaint = Paint().apply { color = col }
            c.drawRect(left, src.height.toFloat(), left + cellW, out.height.toFloat(), swatchPaint)
            val lum = Color.red(col) * 0.299 + Color.green(col) * 0.587 + Color.blue(col) * 0.114
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (lum > 140) Color.BLACK else Color.WHITE
                textSize = (stripH * 0.24f).coerceIn(16f, 34f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(hexes[idx], left + cellW / 2f, src.height + stripH * 0.58f, labelPaint)
        }
        return out to hexes
    }

    private fun applyAspectRatioPadding(src: Bitmap, targetAspect: String, blurBackground: Boolean): Bitmap {
        val ratio = when (targetAspect) {
            "4:5" -> 4f / 5f
            "16:9" -> 16f / 9f
            "9:16" -> 9f / 16f
            else -> 1f
        }
        val base = max(src.width, src.height).coerceIn(600, 1440)
        val outW: Int
        val outH: Int
        if (ratio >= 1f) {
            outW = base
            outH = (base / ratio).roundToInt()
        } else {
            outH = base
            outW = (base * ratio).roundToInt()
        }
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        if (blurBackground) {
            val tiny = Bitmap.createScaledBitmap(src, 28, 28, true)
            c.drawBitmap(tiny, null, Rect(0, 0, outW, outH), Paint(Paint.FILTER_BITMAP_FLAG))
            tiny.recycle()
            c.drawColor(Color.argb(65, 15, 23, 42))
        } else {
            c.drawColor(Color.WHITE)
        }
        val sc = min((outW * 0.92f) / src.width, (outH * 0.92f) / src.height)
        val dw = src.width * sc
        val dh = src.height * sc
        c.drawBitmap(src, null, RectF((outW - dw) / 2f, (outH - dh) / 2f, (outW + dw) / 2f, (outH + dh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun applyRotateAndFlip(src: Bitmap, deg: Int, flipH: Boolean, flipV: Boolean): Bitmap {
        val m = Matrix()
        if (flipH || flipV) {
            m.postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f, src.width / 2f, src.height / 2f)
        }
        if (deg % 360 != 0) {
            m.postRotate(deg.toFloat())
        }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    private fun applyClassicTone(src: Bitmap, mode: String): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val cm = when (mode) {
            "SEPIA" -> ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            "NEGATIVE" -> ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            else -> ColorMatrix().apply { setSaturation(0f) }
        }
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun applyVignetteFilter(src: Bitmap, strength: Float): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val radius = max(src.width, src.height) * 0.72f
        val alpha = (210 * strength).roundToInt().coerceIn(30, 220)
        val grad = RadialGradient(
            src.width / 2f,
            src.height / 2f,
            radius,
            intArrayOf(Color.TRANSPARENT, Color.argb(alpha / 3, 0, 0, 0), Color.argb(alpha, 0, 0, 0)),
            floatArrayOf(0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, src.width.toFloat(), src.height.toFloat(), Paint().apply { shader = grad })
        return out
    }

    private fun buildSplitTileGuideSheet(src: Bitmap, mode: String): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = max(4f, src.width * 0.008f)
        }
        if (mode == "3X1") {
            val x1 = src.width / 3f
            val x2 = (src.width * 2f) / 3f
            c.drawLine(x1, 0f, x1, src.height.toFloat(), line)
            c.drawLine(x2, 0f, x2, src.height.toFloat(), line)
        } else {
            val mx = src.width / 2f
            val my = src.height / 2f
            c.drawLine(mx, 0f, mx, src.height.toFloat(), line)
            c.drawLine(0f, my, src.width.toFloat(), my, line)
        }
        return out
    }

    private fun applyMemeCaptions(src: Bitmap, topText: String, bottomText: String): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val textSize = (src.width * 0.085f).coerceIn(24f, 84f)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.textSize = textSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = max(4f, textSize * 0.14f)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cx = src.width / 2f
        val topY = textSize + 18f
        c.drawText(topText.uppercase(), cx, topY, stroke)
        c.drawText(topText.uppercase(), cx, topY, fill)
        val botY = src.height - 24f
        c.drawText(bottomText.uppercase(), cx, botY, stroke)
        c.drawText(bottomText.uppercase(), cx, botY, fill)
        return out
    }
}
