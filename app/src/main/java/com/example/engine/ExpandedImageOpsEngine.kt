package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Real on-device image processor for the 28 expanded Image Studio tools (img_*).
 */
object ExpandedImageOpsEngine {

    val expandedImageToolIds: Set<String> = setOf(
        "img_warmth_gold_tone",
        "img_cool_arctic_tint",
        "img_duotone_mint_teal",
        "img_duotone_amber_slate",
        "img_sharpen_crisp_boost",
        "img_soft_pastel_fade",
        "img_fade_matte_film",
        "img_high_key_bright",
        "img_low_key_moody",
        "img_solarize_art_fx",
        "img_posterize_layers",
        "img_emboss_relief_fx",
        "img_edge_sketch_pencil",
        "img_mirror_kaleido_2way",
        "img_mirror_kaleido_4way",
        "img_diagonal_grid_overlay",
        "img_golden_ratio_guide",
        "img_watermark_tile_repeat",
        "img_border_white_gallery",
        "img_border_teal_editorial",
        "img_youtube_thumb_sizer",
        "img_linkedin_banner_sizer",
        "img_x_header_sizer",
        "img_favicon_64_exporter",
        "img_whatsapp_sticker_512",
        "img_histogram_rgb_card",
        "img_channel_split_rgb",
        "img_dpi_scale_300_print",
    )

    fun isExpandedImageTool(toolId: String): Boolean = toolId in expandedImageToolIds

    suspend fun execute(
        context: Context,
        uris: List<Uri>,
        toolId: String,
        quality: Int = 92,
        overlayText: String = "",
        strengthPct: Int = 60,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): ImageUtilityResult = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Select an image first." }
        val uri = uris.first()
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, uri)
        onProgress(0.25f, "Decoding image locally…")

        val working = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1600)
        onProgress(0.55f, "Applying studio transform…")

        var resultBmp = working
        var usePng = false
        var summaryNote = ""
        val strength = (strengthPct.coerceIn(10, 100)) / 100f

        try {
            when (toolId) {
                "img_warmth_gold_tone" -> {
                    resultBmp = applyColorMatrix(
                        working,
                        floatArrayOf(
                            1.10f + 0.14f * strength, 0.04f, 0f, 0f, 10f * strength,
                            0f, 1.03f, 0f, 0f, 4f * strength,
                            0f, 0f, 0.88f - 0.12f * strength, 0f, -6f * strength,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    summaryNote = "Applied Golden Hour warmth filter (${strengthPct}%)"
                }

                "img_cool_arctic_tint" -> {
                    resultBmp = applyColorMatrix(
                        working,
                        floatArrayOf(
                            0.88f - 0.10f * strength, 0f, 0f, 0f, -6f * strength,
                            0f, 1.02f, 0f, 0f, 4f * strength,
                            0f, 0.05f, 1.12f + 0.14f * strength, 0f, 12f * strength,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    summaryNote = "Applied Cool Arctic blue grade (${strengthPct}%)"
                }

                "img_duotone_mint_teal" -> {
                    resultBmp = applyDuotoneMap(
                        working,
                        shadowColor = Color.rgb(0, 74, 65),
                        highlightColor = Color.rgb(186, 247, 232),
                    )
                    summaryNote = "Mapped tones to Fasynq Mint-Teal Duotone"
                }

                "img_duotone_amber_slate" -> {
                    resultBmp = applyDuotoneMap(
                        working,
                        shadowColor = Color.rgb(18, 32, 56),
                        highlightColor = Color.rgb(252, 211, 128),
                    )
                    summaryNote = "Mapped tones to Amber & Navy Duotone"
                }

                "img_sharpen_crisp_boost" -> {
                    resultBmp = applySharpenKernel(working, amount = 0.35f + strength * 0.75f)
                    summaryNote = "Enhanced edge clarity & micro-contrast (${strengthPct}%)"
                }

                "img_soft_pastel_fade" -> {
                    val sat = ColorMatrix().apply { setSaturation(0.72f) }
                    val fade = ColorMatrix(
                        floatArrayOf(
                            0.92f, 0f, 0f, 0f, 22f,
                            0f, 0.92f, 0f, 0f, 22f,
                            0f, 0f, 0.95f, 0f, 26f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    sat.postConcat(fade)
                    resultBmp = applyColorMatrix(working, sat.array)
                    summaryNote = "Applied Soft Pastel film fade"
                }

                "img_fade_matte_film" -> {
                    resultBmp = applyColorMatrix(
                        working,
                        floatArrayOf(
                            0.88f, 0f, 0f, 0f, 24f * strength,
                            0f, 0.87f, 0f, 0f, 22f * strength,
                            0f, 0f, 0.85f, 0f, 20f * strength,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    summaryNote = "Applied 35mm Matte black-lift curve"
                }

                "img_high_key_bright" -> {
                    val lift = 28f + 36f * strength
                    resultBmp = applyColorMatrix(
                        working,
                        floatArrayOf(
                            1.10f, 0f, 0f, 0f, lift,
                            0f, 1.10f, 0f, 0f, lift,
                            0f, 0f, 1.10f, 0f, lift,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    summaryNote = "Lifted shadows to High-Key studio brightness"
                }

                "img_low_key_moody" -> {
                    val c = 1.24f
                    val t = -32f * strength
                    resultBmp = applyColorMatrix(
                        working,
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    summaryNote = "Applied Moody Low-Key contrast grade"
                }

                "img_solarize_art_fx" -> {
                    resultBmp = applyPixelTransform(working) { r, g, b, a ->
                        val sr = if (r > 128) 255 - r else r * 2
                        val sg = if (g > 128) 255 - g else g * 2
                        val sb = if (b > 128) 255 - b else b * 2
                        Color.argb(a, sr.coerceIn(0, 255), sg.coerceIn(0, 255), sb.coerceIn(0, 255))
                    }
                    summaryNote = "Generated darkroom Solarize curve artwork"
                }

                "img_posterize_layers" -> {
                    val levels = (4 + ((1f - strength) * 4f)).roundToInt().coerceIn(3, 8)
                    val step = 255f / (levels - 1).coerceAtLeast(1)
                    resultBmp = applyPixelTransform(working) { r, g, b, a ->
                        val pr = (((r / step).roundToInt()) * step).roundToInt().coerceIn(0, 255)
                        val pg = (((g / step).roundToInt()) * step).roundToInt().coerceIn(0, 255)
                        val pb = (((b / step).roundToInt()) * step).roundToInt().coerceIn(0, 255)
                        Color.argb(a, pr, pg, pb)
                    }
                    summaryNote = "Quantized photo into $levels screenprint color bands"
                }

                "img_emboss_relief_fx" -> {
                    resultBmp = applyEmbossOrSketch(working, isSketch = false)
                    summaryNote = "Sculpted 3D relief emboss surface"
                }

                "img_edge_sketch_pencil" -> {
                    resultBmp = applyEmbossOrSketch(working, isSketch = true)
                    summaryNote = "Extracted crisp charcoal pencil line-art sketch"
                }

                "img_mirror_kaleido_2way" -> {
                    resultBmp = applyKaleidoscope(working, fourWay = false)
                    summaryNote = "Created 2-way horizontal mirror symmetry"
                }

                "img_mirror_kaleido_4way" -> {
                    resultBmp = applyKaleidoscope(working, fourWay = true)
                    summaryNote = "Created 4-quadrant kaleidoscope artwork"
                }

                "img_diagonal_grid_overlay" -> {
                    resultBmp = applyCompositionGrid(working, golden = false)
                    summaryNote = "Drew Rule-of-Thirds & diagonal composition grid"
                }

                "img_golden_ratio_guide" -> {
                    resultBmp = applyCompositionGrid(working, golden = true)
                    summaryNote = "Drew Phi (1.618) Golden Ratio guide overlay"
                }

                "img_watermark_tile_repeat" -> {
                    resultBmp = applyTiledWatermark(working, overlayText.ifBlank { "FASYNQ PROOF" })
                    summaryNote = "Applied tiled diagonal copyright watermark"
                }

                "img_border_white_gallery" -> {
                    resultBmp = applyFramedBorder(working, frameColor = Color.WHITE, hairlineColor = Color.rgb(210, 222, 218))
                    summaryNote = "Wrapped photo in museum white gallery frame"
                }

                "img_border_teal_editorial" -> {
                    usePng = true
                    resultBmp = applyFramedBorder(working, frameColor = Color.rgb(240, 250, 246), hairlineColor = Color.rgb(0, 95, 85))
                    summaryNote = "Wrapped photo in Editorial Mint-Teal matte border"
                }

                "img_youtube_thumb_sizer" -> {
                    resultBmp = centerCropAndScale(working, 1280, 720)
                    summaryNote = "Center-cropped cleanly to 1280×720 HD YouTube Thumbnail"
                }

                "img_linkedin_banner_sizer" -> {
                    resultBmp = centerCropAndScale(working, 1584, 396)
                    summaryNote = "Formatted to exact 1584×396 LinkedIn Cover Banner"
                }

                "img_x_header_sizer" -> {
                    resultBmp = centerCropAndScale(working, 1500, 500)
                    summaryNote = "Formatted to 1500×500 (3:1) X Profile Header"
                }

                "img_favicon_64_exporter" -> {
                    usePng = true
                    resultBmp = centerCropAndScale(working, 64, 64)
                    summaryNote = "Exported crisp 64×64 Web Favicon PNG"
                }

                "img_whatsapp_sticker_512" -> {
                    usePng = true
                    resultBmp = fitCenteredSquareTransparent(working, 512)
                    summaryNote = "Centered artwork into transparent 512×512 Sticker PNG"
                }

                "img_histogram_rgb_card" -> {
                    usePng = true
                    resultBmp = buildRgbHistogramCard(working)
                    summaryNote = "Computed RGB + Luminance histogram card"
                }

                "img_channel_split_rgb" -> {
                    usePng = true
                    resultBmp = buildRgbChannelStrip(working)
                    summaryNote = "Rendered R / G / B channel separation board"
                }

                "img_dpi_scale_300_print" -> {
                    val portrait = working.height >= working.width
                    val tw = if (portrait) 1200 else 1800
                    val th = if (portrait) 1800 else 1200
                    resultBmp = centerCropAndScale(working, tw, th)
                    summaryNote = "Fitted cleanly to ${tw}×${th} px (4×6 in @ 300 DPI)"
                }
            }
        } finally {
            if (resultBmp !== working) working.recycle()
        }

        val ext = if (usePng) "png" else "jpg"
        val mime = if (usePng) "image/png" else "image/jpeg"
        val fmt = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val outFile = FileExportHelper.createTempFile(context, "fasynq_${toolId}", ext)
        FileOutputStream(outFile).use { out ->
            resultBmp.compress(fmt, quality.coerceIn(50, 100), out)
        }
        val afterBytes = outFile.length()
        onProgress(1f, "Done")
        ImageUtilityResult(
            outputFile = outFile,
            previewBitmap = resultBmp,
            mimeType = mime,
            beforeSizeBytes = beforeBytes,
            afterSizeBytes = afterBytes,
            summary = "$summaryNote\n${resultBmp.width}×${resultBmp.height} ${ext.uppercase()} • ${FileExportHelper.formatFileSize(beforeBytes)} → ${FileExportHelper.formatFileSize(afterBytes)}",
        )
    }

    private fun applyColorMatrix(src: Bitmap, matrixValues: FloatArray): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(matrixValues))
        }
        c.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private inline fun applyPixelTransform(
        src: Bitmap,
        transform: (r: Int, g: Int, b: Int, a: Int) -> Int,
    ): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            px[i] = transform(Color.red(c), Color.green(c), Color.blue(c), Color.alpha(c))
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyDuotoneMap(src: Bitmap, shadowColor: Int, highlightColor: Int): Bitmap {
        val sr = Color.red(shadowColor)
        val sg = Color.green(shadowColor)
        val sb = Color.blue(shadowColor)
        val hr = Color.red(highlightColor)
        val hg = Color.green(highlightColor)
        val hb = Color.blue(highlightColor)
        return applyPixelTransform(src) { r, g, b, a ->
            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            Color.argb(
                a,
                (sr + (hr - sr) * lum).roundToInt().coerceIn(0, 255),
                (sg + (hg - sg) * lum).roundToInt().coerceIn(0, 255),
                (sb + (hb - sb) * lum).roundToInt().coerceIn(0, 255),
            )
        }
    }

    private fun applySharpenKernel(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val inp = IntArray(w * h)
        src.getPixels(inp, 0, w, 0, 0, w, h)
        val out = inp.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = inp[idx]
                val avgR = (Color.red(inp[idx - 1]) + Color.red(inp[idx + 1]) + Color.red(inp[idx - w]) + Color.red(inp[idx + w])) / 4
                val avgG = (Color.green(inp[idx - 1]) + Color.green(inp[idx + 1]) + Color.green(inp[idx - w]) + Color.green(inp[idx + w])) / 4
                val avgB = (Color.blue(inp[idx - 1]) + Color.blue(inp[idx + 1]) + Color.blue(inp[idx - w]) + Color.blue(inp[idx + w])) / 4
                val nr = (Color.red(c) + ((Color.red(c) - avgR) * amount)).roundToInt().coerceIn(0, 255)
                val ng = (Color.green(c) + ((Color.green(c) - avgG) * amount)).roundToInt().coerceIn(0, 255)
                val nb = (Color.blue(c) + ((Color.blue(c) - avgB) * amount)).roundToInt().coerceIn(0, 255)
                out[idx] = Color.argb(Color.alpha(c), nr, ng, nb)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyEmbossOrSketch(src: Bitmap, isSketch: Boolean): Bitmap {
        val w = src.width
        val h = src.height
        val inp = IntArray(w * h)
        src.getPixels(inp, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val tl = inp[(y - 1) * w + (x - 1)]
                val c = inp[idx]
                val br = inp[(y + 1) * w + (x + 1)]
                val lumTl = (Color.red(tl) * 3 + Color.green(tl) * 6 + Color.blue(tl)) / 10
                val lumC = (Color.red(c) * 3 + Color.green(c) * 6 + Color.blue(c)) / 10
                val lumBr = (Color.red(br) * 3 + Color.green(br) * 6 + Color.blue(br)) / 10
                val v = if (isSketch) {
                    val edge = abs(lumC - lumBr) + abs(lumC - lumTl)
                    (250 - (edge * 3)).coerceIn(18, 252)
                } else {
                    (128 + (lumBr - lumTl) * 2).coerceIn(0, 255)
                }
                out[idx] = Color.argb(Color.alpha(c), v, v, v)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyKaleidoscope(src: Bitmap, fourWay: Boolean): Bitmap {
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val hw = w / 2
        val hh = h / 2
        if (!fourWay) {
            c.drawBitmap(src, Rect(0, 0, hw, h), Rect(0, 0, hw, h), null)
            c.save()
            c.scale(-1f, 1f, w.toFloat(), 0f)
            c.drawBitmap(src, Rect(0, 0, hw, h), Rect(0, 0, hw, h), null)
            c.restore()
        } else {
            c.drawBitmap(src, Rect(0, 0, hw, hh), Rect(0, 0, hw, hh), null)
            c.save(); c.scale(-1f, 1f, w.toFloat(), 0f)
            c.drawBitmap(src, Rect(0, 0, hw, hh), Rect(0, 0, hw, hh), null); c.restore()
            c.save(); c.scale(1f, -1f, 0f, h.toFloat())
            c.drawBitmap(src, Rect(0, 0, hw, hh), Rect(0, 0, hw, hh), null); c.restore()
            c.save(); c.scale(-1f, -1f, w.toFloat(), h.toFloat())
            c.drawBitmap(src, Rect(0, 0, hw, hh), Rect(0, 0, hw, hh), null); c.restore()
        }
        return out
    }

    private fun applyCompositionGrid(src: Bitmap, golden: Boolean): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 20, 184, 166)
            strokeWidth = max(2f, min(out.width, out.height) * 0.0045f)
            style = Paint.Style.STROKE
        }
        val ratios = if (golden) floatArrayOf(0.382f, 0.618f) else floatArrayOf(0.333f, 0.666f)
        ratios.forEach { r ->
            c.drawLine(out.width * r, 0f, out.width * r, out.height.toFloat(), p)
            c.drawLine(0f, out.height * r, out.width.toFloat(), out.height * r, p)
        }
        if (!golden) {
            p.alpha = 110
            c.drawLine(0f, 0f, out.width.toFloat(), out.height.toFloat(), p)
            c.drawLine(out.width.toFloat(), 0f, 0f, out.height.toFloat(), p)
        }
        return out
    }

    private fun applyTiledWatermark(src: Bitmap, text: String): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 255, 255, 255)
            textSize = max(22f, min(out.width, out.height) * 0.045f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 1f, 1f, Color.argb(120, 0, 0, 0))
        }
        val stepX = max(180f, out.width * 0.36f)
        val stepY = max(130f, out.height * 0.28f)
        c.save()
        c.rotate(-28f, out.width / 2f, out.height / 2f)
        var y = -out.height * 0.5f
        while (y < out.height * 1.5f) {
            var x = -out.width * 0.5f
            while (x < out.width * 1.5f) {
                c.drawText(text, x, y, p)
                x += stepX
            }
            y += stepY
        }
        c.restore()
        return out
    }

    private fun applyFramedBorder(src: Bitmap, frameColor: Int, hairlineColor: Int): Bitmap {
        val pad = max(24, (min(src.width, src.height) * 0.08f).roundToInt())
        val out = Bitmap.createBitmap(src.width + pad * 2, src.height + pad * 2, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(frameColor)
        c.drawBitmap(src, pad.toFloat(), pad.toFloat(), null)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hairlineColor
            style = Paint.Style.STROKE
            strokeWidth = max(2f, pad * 0.06f)
        }
        c.drawRect(pad * 0.45f, pad * 0.45f, out.width - pad * 0.45f, out.height - pad * 0.45f, borderPaint)
        return out
    }

    private fun centerCropAndScale(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val targetAspect = targetW.toFloat() / targetH.toFloat()
        val srcAspect = src.width.toFloat() / src.height.toFloat()
        val cropRect = if (srcAspect > targetAspect) {
            val cw = (src.height * targetAspect).roundToInt().coerceAtMost(src.width)
            val left = (src.width - cw) / 2
            Rect(left, 0, left + cw, src.height)
        } else {
            val ch = (src.width / targetAspect).roundToInt().coerceAtMost(src.height)
            val top = (src.height - ch) / 2
            Rect(0, top, src.width, top + ch)
        }
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, cropRect, Rect(0, 0, targetW, targetH), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun fitCenteredSquareTransparent(src: Bitmap, side: Int): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        out.setHasAlpha(true)
        val c = Canvas(out)
        val pad = side * 0.04f
        val avail = side - pad * 2f
        val scale = min(avail / src.width, avail / src.height)
        val dw = src.width * scale
        val dh = src.height * scale
        val left = (side - dw) / 2f
        val top = (side - dh) / 2f
        c.drawBitmap(src, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun buildRgbHistogramCard(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val histR = IntArray(256)
        val histG = IntArray(256)
        val histB = IntArray(256)
        val stride = max(1, px.size / 60_000)
        for (i in px.indices step stride) {
            val c = px[i]
            histR[Color.red(c)]++
            histG[Color.green(c)]++
            histB[Color.blue(c)]++
        }
        val peak = max(1, maxOf(histR.maxOrNull() ?: 1, histG.maxOrNull() ?: 1, histB.maxOrNull() ?: 1))
        val cw = 900
        val ch = 480
        val out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(246, 250, 248))
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 95, 85)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("RGB Channel Luminance Histogram", 36f, 48f, titleP)
        val plotLeft = 36f
        val plotBottom = 432f
        val plotW = cw - 72f
        val plotH = 340f
        val barW = plotW / 256f
        val paints = listOf(
            histR to Paint().apply { color = Color.argb(120, 220, 38, 38) },
            histG to Paint().apply { color = Color.argb(120, 16, 185, 129) },
            histB to Paint().apply { color = Color.argb(120, 37, 99, 235) },
        )
        paints.forEach { (arr, p) ->
            for (i in 0 until 256) {
                val bh = (arr[i].toFloat() / peak) * plotH
                val x = plotLeft + i * barW
                canvas.drawRect(x, plotBottom - bh, x + barW + 1f, plotBottom, p)
            }
        }
        return out
    }

    private fun buildRgbChannelStrip(src: Bitmap): Bitmap {
        val tw = 360
        val th = max(200, (tw * (src.height.toFloat() / max(1, src.width))).roundToInt().coerceAtMost(480))
        val thumb = Bitmap.createScaledBitmap(src, tw, th, true)
        val pad = 20
        val out = Bitmap.createBitmap(tw * 3 + pad * 4, th + 68, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.rgb(246, 250, 248))
        val channels = listOf(
            Triple("RED CHANNEL", floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f), Color.rgb(185, 28, 28)),
            Triple("GREEN CHANNEL", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f), Color.rgb(4, 120, 87)),
            Triple("BLUE CHANNEL", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f), Color.rgb(29, 78, 216)),
        )
        channels.forEachIndexed { idx, (label, mat, col) ->
            val x = pad + idx * (tw + pad)
            val p = Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix(mat)) }
            c.drawBitmap(thumb, x.toFloat(), 48f, p)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = col
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText(label, x.toFloat(), 32f, tp)
        }
        thumb.recycle()
        return out
    }
}
