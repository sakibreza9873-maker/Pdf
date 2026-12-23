package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class ViralImageOutput(
    val primaryBitmap: Bitmap,
    val primaryFile: File,
    val extraFiles: List<File> = emptyList(),
    val slideBitmaps: List<Bitmap> = emptyList(),
    val paletteHexes: List<String> = emptyList(),
    val summary: String,
)

data class TripParticipantExpense(
    val name: String,
    val paidAmount: Double,
)

data class TripSettlementTransfer(
    val from: String,
    val to: String,
    val amount: Double,
)

data class TripSplitSummary(
    val totalSpend: Double,
    val perPersonShare: Double,
    val transfers: List<TripSettlementTransfer>,
    val shareableReport: String,
)

enum class AmbientNoisePreset(
    val id: String,
    val title: String,
    val subtitle: String,
) {
    BROWN("brown", "Warm Brown Noise", "Deep waterfall rumble for laser focus"),
    PINK("pink", "Soft Pink Noise", "Balanced acoustic hush for reading & sleep"),
    RAIN("rain", "Gentle Rain Pulse", "Soft pattering rainfall ambience"),
    WHITE("white", "Crisp White Noise", "Classic fan & background distraction mask"),
}

private data class QuoteCardPalette(
    val c1: Int,
    val c2: Int,
    val cardBg: Int,
    val textMain: Int,
    val textSub: Int,
    val accent: Int,
)

/**
 * Pure-Kotlin + Android Graphics / AudioTrack engine powering Fasynq's
 * 12 high-virality creator, utility, payment-QR, privacy-redaction, and study tools.
 */
object ViralStudioEngine {

    val allViralToolIds: Set<String> = setOf(
        "viral_nocrop_blur_dp",
        "viral_carousel_slicer",
        "viral_signature_extractor",
        "viral_id_privacy_masker",
        "viral_color_palette_card",
        "viral_quote_card_maker",
        "viral_reels_thumbnail_safezone",
        "viral_upi_collect_poster",
        "viral_wifi_guest_card",
        "viral_vcard_bio_card",
        "viral_trip_bill_splitter",
        "viral_focus_sound_mixer",
    )

    fun isViralTool(toolId: String): Boolean = toolId in allViralToolIds

    // -------------------------------------------------------------------------
    // 1. NO-CROP BLUR DP & ASPECT FIT STUDIO
    // -------------------------------------------------------------------------
    suspend fun renderNoCropBlurDp(
        context: Context,
        uri: Uri,
        aspectMode: String = "1:1",
        backdropStyle: String = "BLUR",
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val src = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1600)
        val (outW, outH) = when (aspectMode) {
            "4:5" -> 1080 to 1350
            "9:16" -> 1080 to 1920
            else -> 1080 to 1080
        }
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        if (backdropStyle == "BLUR") {
            val cover = centerCropScale(src, outW, outH)
            val blurred = fastDownUpBlur(cover, factor = 18)
            canvas.drawBitmap(blurred, 0f, 0f, null)
            val dim = Paint().apply { color = Color.argb(42, 8, 12, 18) }
            canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), dim)
            if (blurred !== cover) blurred.recycle()
            if (cover !== src) cover.recycle()
        } else {
            val bgColor = when (backdropStyle) {
                "DARK" -> Color.parseColor("#0B0F17")
                "TEAL" -> Color.parseColor("#005F55")
                "MINT" -> Color.parseColor("#E6F4F1")
                else -> Color.WHITE
            }
            canvas.drawColor(bgColor)
        }

        val padding = if (backdropStyle == "BLUR") 36f else 64f
        val availW = outW - padding * 2f
        val availH = outH - padding * 2f
        val scale = min(availW / src.width.toFloat(), availH / src.height.toFloat())
        val drawW = src.width * scale
        val drawH = src.height * scale
        val left = (outW - drawW) / 2f
        val top = (outH - drawH) / 2f

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(64, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(left + 6f, top + 10f, left + drawW + 6f, top + drawH + 10f),
            24f,
            24f,
            shadowPaint,
        )
        canvas.drawBitmap(
            src,
            null,
            RectF(left, top, left + drawW, top + drawH),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )

        val file = saveBitmapPng(context, out, "fasynq_nocrop_dp")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Created zero-crop $aspectMode (${outW}×${outH}px) frame with $backdropStyle backdrop.",
        )
    }

    // -------------------------------------------------------------------------
    // 2. SEAMLESS PANORAMA CAROUSEL SLICER (2, 3, OR 4 SLIDES + ZIP)
    // -------------------------------------------------------------------------
    suspend fun sliceCarouselSlides(
        context: Context,
        uri: Uri,
        slideCount: Int = 3,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val count = slideCount.coerceIn(2, 4)
        val src = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 2400)
        val tileSize = 1080
        val totalW = tileSize * count
        val resized = centerCropScale(src, totalW, tileSize)

        val slides = mutableListOf<Bitmap>()
        val files = mutableListOf<File>()
        val stamp = System.currentTimeMillis()
        for (i in 0 until count) {
            val slide = Bitmap.createBitmap(resized, i * tileSize, 0, tileSize, tileSize)
            slides += slide
            val f = File(context.cacheDir, "fasynq_slide_${i + 1}_$stamp.png")
            FileOutputStream(f).use { fos ->
                slide.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            files += f
        }
        if (resized !== src) resized.recycle()

        // Create composite ZIP of all slides as primary shareable pack
        val zipFile = File(context.cacheDir, "fasynq_carousel_${count}slides_$stamp.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            files.forEachIndexed { idx, f ->
                zos.putNextEntry(ZipEntry("slide_${idx + 1}.png"))
                f.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }

        // Build clean preview strip bitmap for display
        val previewH = 420
        val previewW = previewH * count
        val preview = Bitmap.createBitmap(previewW, previewH, Bitmap.Config.ARGB_8888)
        val c = Canvas(preview)
        slides.forEachIndexed { idx, s ->
            c.drawBitmap(
                s,
                null,
                RectF(idx * previewH.toFloat(), 0f, (idx + 1) * previewH.toFloat(), previewH.toFloat()),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
            if (idx > 0) {
                val sep = Paint().apply {
                    color = Color.argb(190, 255, 255, 255)
                    strokeWidth = 4f
                }
                c.drawLine(idx * previewH.toFloat(), 0f, idx * previewH.toFloat(), previewH.toFloat(), sep)
            }
        }

        ViralImageOutput(
            primaryBitmap = preview,
            primaryFile = files.first(),
            extraFiles = files + zipFile,
            slideBitmaps = slides,
            summary = "Sliced into $count seamless 1080×1080 carousel slides (+ ZIP bundle ready).",
        )
    }

    // -------------------------------------------------------------------------
    // 3. PAPER SIGNATURE TO TRANSPARENT INK PNG EXTRACTOR
    // -------------------------------------------------------------------------
    suspend fun extractTransparentSignature(
        context: Context,
        uri: Uri,
        inkPreset: String = "BLACK",
        thresholdBias: Int = 185,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val src = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1400)
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val inkRgb = when (inkPreset) {
            "BLUE" -> Color.rgb(12, 62, 168)
            "TEAL" -> Color.rgb(0, 95, 85)
            "WHITE" -> Color.WHITE
            else -> Color.rgb(15, 20, 28)
        }
        val targetR = Color.red(inkRgb)
        val targetG = Color.green(inkRgb)
        val targetB = Color.blue(inkRgb)

        val outPixels = IntArray(w * h)
        var minX = w
        var maxX = -1
        var minY = h
        var maxY = -1
        val thr = thresholdBias.coerceIn(90, 235)

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val p = pixels[rowOff + x]
                val luma = (Color.red(p) * 3 + Color.green(p) * 6 + Color.blue(p)) / 10
                if (luma < thr) {
                    val intensity = ((thr - luma).toFloat() / thr.toFloat()).coerceIn(0f, 1f)
                    val alpha = (intensity * 320f).roundToInt().coerceIn(0, 255)
                    if (alpha > 20) {
                        outPixels[rowOff + x] = Color.argb(alpha, targetR, targetG, targetB)
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    } else {
                        outPixels[rowOff + x] = Color.TRANSPARENT
                    }
                } else {
                    outPixels[rowOff + x] = Color.TRANSPARENT
                }
            }
        }

        val fullBmp = Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
        val finalBmp = if (maxX > minX && maxY > minY) {
            val pad = 20
            val cLeft = max(0, minX - pad)
            val cTop = max(0, minY - pad)
            val cRight = min(w, maxX + pad + 1)
            val cBottom = min(h, maxY + pad + 1)
            val cropped = Bitmap.createBitmap(fullBmp, cLeft, cTop, cRight - cLeft, cBottom - cTop)
            fullBmp.recycle()
            cropped
        } else {
            fullBmp
        }

        val file = saveBitmapPng(context, finalBmp, "fasynq_signature_png")
        ViralImageOutput(
            primaryBitmap = finalBmp,
            primaryFile = file,
            summary = "Extracted crisp transparent signature (${finalBmp.width}×${finalBmp.height}px, $inkPreset ink).",
        )
    }

    // -------------------------------------------------------------------------
    // 4. ID PRIVACY MASKER & REDACTOR (BLACK BAR / MOSAIC BAND)
    // -------------------------------------------------------------------------
    suspend fun redactPrivacyBands(
        context: Context,
        uri: Uri,
        topBandYFrac: Float = 0.56f,
        bandHeightFrac: Float = 0.14f,
        bandWidthFrac: Float = 0.68f,
        bandCenterXFrac: Float = 0.50f,
        useMosaic: Boolean = true,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val src = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1600)
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)

        val bandW = (out.width * bandWidthFrac.coerceIn(0.18f, 0.96f)).roundToInt()
        val bandH = (out.height * bandHeightFrac.coerceIn(0.05f, 0.40f)).roundToInt()
        val left = ((out.width * bandCenterXFrac) - bandW / 2f).roundToInt().coerceIn(0, max(0, out.width - bandW))
        val top = ((out.height * topBandYFrac) - bandH / 2f).roundToInt().coerceIn(0, max(0, out.height - bandH))
        val rect = Rect(left, top, min(out.width, left + bandW), min(out.height, top + bandH))

        if (useMosaic && rect.width() > 4 && rect.height() > 4) {
            val crop = Bitmap.createBitmap(out, rect.left, rect.top, rect.width(), rect.height())
            val block = max(10, min(rect.width(), rect.height()) / 6)
            val sw = max(2, crop.width / block)
            val sh = max(2, crop.height / block)
            val tiny = Bitmap.createScaledBitmap(crop, sw, sh, false)
            val pixelated = Bitmap.createScaledBitmap(tiny, crop.width, crop.height, false)
            canvas.drawBitmap(pixelated, rect.left.toFloat(), rect.top.toFloat(), null)
            crop.recycle()
            tiny.recycle()
            pixelated.recycle()
        } else {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 16, 24) }
            canvas.drawRoundRect(RectF(rect), 12f, 12f, p)
        }

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(140, 20, 184, 166)
        }
        canvas.drawRoundRect(RectF(rect), 12f, 12f, border)

        val file = saveBitmapPng(context, out, "fasynq_masked_id")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Applied ${if (useMosaic) "pixel-mosaic" else "solid-black"} privacy mask (${rect.width()}×${rect.height()}px).",
        )
    }

    // -------------------------------------------------------------------------
    // 5. PHOTO BRAND COLOR PALETTE EXTRACTOR & SWATCH CARD
    // -------------------------------------------------------------------------
    fun extractDominantHexPalette(bitmap: Bitmap, count: Int = 6): List<String> {
        val sampleW = 64
        val sampleH = 64
        val tiny = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)
        val pixels = IntArray(sampleW * sampleH)
        tiny.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
        if (tiny !== bitmap) tiny.recycle()

        // Bucket RGB into 5-bit quantized bins (32x32x32)
        val counts = HashMap<Int, Int>()
        val rSum = HashMap<Int, Long>()
        val gSum = HashMap<Int, Long>()
        val bSum = HashMap<Int, Long>()

        for (p in pixels) {
            if (Color.alpha(p) < 128) continue
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
            counts[key] = (counts[key] ?: 0) + 1
            rSum[key] = (rSum[key] ?: 0L) + r
            gSum[key] = (gSum[key] ?: 0L) + g
            bSum[key] = (bSum[key] ?: 0L) + b
        }

        val sorted = counts.entries.sortedByDescending { it.value }
        val chosenRgb = mutableListOf<Triple<Int, Int, Int>>()
        for ((key, _) in sorted) {
            val c = counts[key] ?: 1
            val r = ((rSum[key] ?: 0L) / c).toInt().coerceIn(0, 255)
            val g = ((gSum[key] ?: 0L) / c).toInt().coerceIn(0, 255)
            val b = ((bSum[key] ?: 0L) / c).toInt().coerceIn(0, 255)
            val tooClose = chosenRgb.any { (er, eg, eb) ->
                abs(r - er) + abs(g - eg) + abs(b - eb) < 88
            }
            if (!tooClose) {
                chosenRgb.add(Triple(r, g, b))
                if (chosenRgb.size >= count) break
            }
        }
        if (chosenRgb.isEmpty()) {
            chosenRgb.add(Triple(0, 95, 85))
        }
        return chosenRgb.map { (r, g, b) -> String.format(Locale.US, "#%02X%02X%02X", r, g, b) }
    }

    suspend fun generateColorPaletteCard(
        context: Context,
        uri: Uri,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val src = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1200)
        val hexes = extractDominantHexPalette(src, count = 6)

        val outW = 1080
        val outH = 1350
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#F5FBF9"))

        // Top photo preview
        val heroRect = RectF(60f, 60f, outW - 60f, 760f)
        val cover = centerCropScale(src, heroRect.width().toInt(), heroRect.height().toInt())
        val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.save()
        val path = android.graphics.Path().apply { addRoundRect(heroRect, 34f, 34f, android.graphics.Path.Direction.CW) }
        canvas.clipPath(path)
        canvas.drawBitmap(cover, heroRect.left, heroRect.top, clipPaint)
        canvas.restore()
        if (cover !== src) cover.recycle()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0F17")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("COLOR PALETTE STUDIO", 64f, 832f, titlePaint)

        // Swatch grid (2 rows x 3 columns)
        val cardW = (outW - 120f - 40f) / 3f
        val cardH = 190f
        hexes.forEachIndexed { idx, hex ->
            val col = idx % 3
            val row = idx / 3
            val x = 60f + col * (cardW + 20f)
            val y = 868f + row * (cardH + 22f)
            val cardRect = RectF(x, y, x + cardW, y + cardH)

            val whiteBox = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(cardRect, 24f, 24f, whiteBox)

            val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(hex) }
            canvas.drawRoundRect(RectF(x + 12f, y + 12f, x + cardW - 12f, y + 132f), 18f, 18f, swatchPaint)

            val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B0F17")
                textSize = 26f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(hex, x + cardW / 2f, y + 170f, hexPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#005F55")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Fasynq Studio · Minesaf.in", 64f, outH - 36f, footerPaint)

        val file = saveBitmapPng(context, out, "fasynq_palette_card")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            paletteHexes = hexes,
            summary = "Extracted ${hexes.size} dominant colors: ${hexes.joinToString(", ")}",
        )
    }

    // -------------------------------------------------------------------------
    // 6. VIRAL EDITORIAL QUOTE & THREAD CARD MAKER
    // -------------------------------------------------------------------------
    suspend fun renderQuoteCard(
        context: Context,
        quote: String,
        author: String,
        handle: String,
        themeId: String = "TEAL_GLASS",
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val outW = 1080
        val outH = 1350
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val palette = when (themeId) {
            "MIDNIGHT" -> QuoteCardPalette(
                c1 = Color.parseColor("#090E1A"),
                c2 = Color.parseColor("#112236"),
                cardBg = Color.parseColor("#141B29"),
                textMain = Color.parseColor("#F8FAFC"),
                textSub = Color.parseColor("#94A3B8"),
                accent = Color.parseColor("#14B8A6"),
            )
            "PAPER_SERIF" -> QuoteCardPalette(
                c1 = Color.parseColor("#FAF6EE"),
                c2 = Color.parseColor("#EFE5D2"),
                cardBg = Color.parseColor("#FFFDF9"),
                textMain = Color.parseColor("#1F1B16"),
                textSub = Color.parseColor("#6E6254"),
                accent = Color.parseColor("#B45309"),
            )
            "CYAN_CYBER" -> QuoteCardPalette(
                c1 = Color.parseColor("#042F2E"),
                c2 = Color.parseColor("#0F172A"),
                cardBg = Color.parseColor("#0B1324"),
                textMain = Color.parseColor("#F0FDFA"),
                textSub = Color.parseColor("#5EEAD4"),
                accent = Color.parseColor("#3B82F6"),
            )
            else -> QuoteCardPalette(
                c1 = Color.parseColor("#005F55"),
                c2 = Color.parseColor("#0B7A6E"),
                cardBg = Color.parseColor("#FFFFFF"),
                textMain = Color.parseColor("#0B0F17"),
                textSub = Color.parseColor("#475569"),
                accent = Color.parseColor("#005F55"),
            )
        }
        val c1 = palette.c1
        val c2 = palette.c2
        val cardBg = palette.cardBg
        val textMain = palette.textMain
        val textSub = palette.textSub
        val accent = palette.accent

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bgPaint)

        val cardRect = RectF(84f, 150f, outW - 84f, outH - 150f)
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 0, 0) }
        canvas.drawRoundRect(RectF(cardRect.left, cardRect.top + 18f, cardRect.right, cardRect.bottom + 18f), 46f, 46f, shadow)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        canvas.drawRoundRect(cardRect, 46f, 46f, cardPaint)

        val quoteMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 150f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", 142f, 328f, quoteMarkPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMain
            textSize = if (quote.length > 160) 42f else 52f
            typeface = if (themeId == "PAPER_SERIF") {
                Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            } else {
                Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        }
        val cleanQuote = quote.trim().ifBlank { "Build tools that save people time every single day." }
        val lines = wrapTextLines(cleanQuote, bodyPaint, cardRect.width() - 128f, maxLines = 11)
        var cursorY = 415f
        val lineStep = bodyPaint.textSize * 1.38f
        lines.forEach { line ->
            canvas.drawText(line, 148f, cursorY, bodyPaint)
            cursorY += lineStep
        }

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(RectF(148f, cardRect.bottom - 180f, 240f, cardRect.bottom - 172f), 4f, 4f, barPaint)

        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMain
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(author.ifBlank { "Fasynq Creator" }, 148f, cardRect.bottom - 115f, authorPaint)

        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSub
            textSize = 28f
        }
        canvas.drawText(handle.ifBlank { "@minesaf.in" }, 148f, cardRect.bottom - 72f, handlePaint)

        val file = saveBitmapPng(context, out, "fasynq_quote_card")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Rendered 1080×1350 quote card ($themeId theme).",
        )
    }

    // -------------------------------------------------------------------------
    // 7. YOUTUBE / REELS SAFE-ZONE OVERLAY PREVIEW & EXPORT
    // -------------------------------------------------------------------------
    suspend fun renderThumbnailSafeZoneExport(
        context: Context,
        uri: Uri,
        formatMode: String = "REELS_9_16",
        badgeText: String = "",
        includeSafeGuides: Boolean = false,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val src = ImageProcessingEngine.decodeWorkingBitmap(context, uri, 1920)
        val isReels = formatMode == "REELS_9_16"
        val outW = if (isReels) 1080 else 1280
        val outH = if (isReels) 1920 else 720

        val out = centerCropScale(src, outW, outH)
        val canvas = Canvas(out)

        if (badgeText.isNotBlank()) {
            val cleanBadge = badgeText.trim().take(18).uppercase(Locale.US)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (isReels) 46f else 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bw = badgePaint.measureText(cleanBadge) + 56f
            val bh = if (isReels) 82f else 74f
            val bx = 48f
            val by = if (isReels) 180f else 42f
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E11D48") }
            canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 20f, 20f, bg)
            canvas.drawText(cleanBadge, bx + 28f, by + bh * 0.66f, badgePaint)
        }

        if (includeSafeGuides) {
            val dangerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, 225, 29, 72)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            if (isReels) {
                // Top safe margin, right action icons bar, bottom caption overlay
                canvas.drawRect(0f, 0f, outW.toFloat(), 210f, dangerPaint)
                canvas.drawRect(outW - 180f, 760f, outW.toFloat(), outH - 360f, dangerPaint)
                canvas.drawRect(0f, outH - 360f, outW.toFloat(), outH.toFloat(), dangerPaint)
                canvas.drawText("REELS SAFE ZONE: KEEP FACES & TEXT CLEAR", 48f, outH - 180f, labelPaint)
            } else {
                // YouTube timestamp corner
                canvas.drawRect(outW - 220f, outH - 110f, outW - 24f, outH - 24f, dangerPaint)
                canvas.drawText("08:42", outW - 165f, outH - 54f, labelPaint)
            }
        }

        val file = saveBitmapPng(context, out, "fasynq_creator_frame")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Exported ${outW}×${outH} ${if (isReels) "Reels/Shorts 9:16" else "YouTube 16:9"} frame.",
        )
    }

    // -------------------------------------------------------------------------
    // 8. UPI STORE COLLECT QR POSTER
    // -------------------------------------------------------------------------
    suspend fun renderUpiCollectPoster(
        context: Context,
        upiId: String,
        merchantName: String,
        amount: String,
        note: String,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val cleanPa = upiId.trim().ifBlank { "fasynq@upi" }
        val cleanPn = merchantName.trim().ifBlank { "Fasynq Store" }.take(28)
        val cleanAm = amount.trim().filter { it.isDigit() || it == '.' }
        val payload = buildString {
            append("upi://pay?pa=").append(Uri.encode(cleanPa))
            append("&pn=").append(Uri.encode(cleanPn))
            if (cleanAm.isNotBlank()) append("&am=").append(cleanAm)
            append("&cu=INR")
        }
        val qr = QrBarcodeEngine.generateQrBitmap(payload, sizePx = 620)
        val out = renderBrandedQrPoster(
            headerEyebrow = "SCAN & PAY WITH ANY UPI APP",
            title = cleanPn,
            subtitle = if (cleanAm.isNotBlank()) "Pay ₹$cleanAm · $cleanPa" else cleanPa,
            footer = note.trim().ifBlank { "Powered by Fasynq · Instant Zero-Fee UPI" },
            qrBitmap = qr,
            accentHex = "#005F55",
        )
        qr.recycle()
        val file = saveBitmapPng(context, out, "fasynq_upi_poster")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Generated scannable UPI Collect poster for $cleanPa.",
        )
    }

    // -------------------------------------------------------------------------
    // 9. GUEST WI-FI PRINTABLE QR CARD
    // -------------------------------------------------------------------------
    suspend fun renderWifiQrCard(
        context: Context,
        ssid: String,
        password: String,
        security: String = "WPA",
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val cleanSsid = ssid.trim().ifBlank { "Fasynq_Guest_5G" }.take(32)
        val cleanPass = password.trim().take(36)
        val enc = when (security.uppercase(Locale.US)) {
            "WEP" -> "WEP"
            "NONE", "NOPASS" -> "nopass"
            else -> "WPA"
        }
        val payload = if (enc == "nopass") {
            "WIFI:T:nopass;S:$cleanSsid;;"
        } else {
            "WIFI:T:$enc;S:$cleanSsid;P:$cleanPass;;"
        }
        val qr = QrBarcodeEngine.generateQrBitmap(payload, sizePx = 620)
        val out = renderBrandedQrPoster(
            headerEyebrow = "SCAN TO CONNECT WI-FI",
            title = cleanSsid,
            subtitle = if (enc == "nopass") "Open Guest Network" else "Security: $enc · Pass: ${cleanPass.ifBlank { "—" }}",
            footer = "Point camera to join instantly · Fasynq",
            qrBitmap = qr,
            accentHex = "#0284C7",
        )
        qr.recycle()
        val file = saveBitmapPng(context, out, "fasynq_wifi_card")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Generated Wi-Fi Quick-Connect QR Card for $cleanSsid.",
        )
    }

    // -------------------------------------------------------------------------
    // 10. DIGITAL BUSINESS CARD (MECARD CONTACT QR POSTER)
    // -------------------------------------------------------------------------
    suspend fun renderBusinessContactCard(
        context: Context,
        fullName: String,
        roleCompany: String,
        phone: String,
        emailOrWeb: String,
    ): ViralImageOutput = withContext(Dispatchers.IO) {
        val name = fullName.trim().ifBlank { "Aarav Sharma" }.take(28)
        val role = roleCompany.trim().ifBlank { "Product Studio · Minesaf.in" }.take(36)
        val cleanPhone = phone.trim().take(18)
        val cleanWeb = emailOrWeb.trim().take(36)
        // Compact MECARD keeps UTF-8 length <= 104 bytes so Version 1-6 pure-Kotlin QR stays 100% lossless
        val payload = buildString {
            append("MECARD:N:").append(name.take(24)).append(";")
            if (cleanPhone.isNotBlank()) append("TEL:").append(cleanPhone).append(";")
            if (cleanWeb.contains("@")) {
                append("EMAIL:").append(cleanWeb.take(30)).append(";")
            } else if (cleanWeb.isNotBlank()) {
                append("URL:").append(cleanWeb.take(30)).append(";")
            }
            append(";")
        }.take(102)
        val qr = QrBarcodeEngine.generateQrBitmap(payload, sizePx = 620)
        val out = renderBrandedQrPoster(
            headerEyebrow = "DIGITAL BUSINESS CARD",
            title = name,
            subtitle = role,
            footer = listOf(cleanPhone, cleanWeb).filter { it.isNotBlank() }.joinToString("  •  ").ifBlank { "Scan to save contact" },
            qrBitmap = qr,
            accentHex = "#4F46E5",
        )
        qr.recycle()
        val file = saveBitmapPng(context, out, "fasynq_business_card")
        ViralImageOutput(
            primaryBitmap = out,
            primaryFile = file,
            summary = "Generated scannable Contact Card QR for $name.",
        )
    }

    // -------------------------------------------------------------------------
    // 11. GROUP TRIP / DINNER BILL SPLITTER (MINIMUM SETTLEMENT TRANSFERS)
    // -------------------------------------------------------------------------
    fun settleTripExpenses(participants: List<TripParticipantExpense>): TripSplitSummary {
        val valid = participants.filter { it.name.isNotBlank() && it.paidAmount >= 0.0 }
        if (valid.isEmpty()) {
            return TripSplitSummary(0.0, 0.0, emptyList(), "Add participants to settle expenses.")
        }
        val total = valid.sumOf { it.paidAmount }
        val share = total / valid.size.toDouble()

        val debtors = valid.map { it.name to (it.paidAmount - share) }
            .filter { it.second < -0.01 }
            .map { it.first to abs(it.second) }
            .sortedByDescending { it.second }
            .toMutableList()
        val creditors = valid.map { it.name to (it.paidAmount - share) }
            .filter { it.second > 0.01 }
            .sortedByDescending { it.second }
            .toMutableList()

        val transfers = mutableListOf<TripSettlementTransfer>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (dName, dAmt) = debtors[i]
            val (cName, cAmt) = creditors[j]
            val pay = min(dAmt, cAmt)
            if (pay >= 0.01) {
                transfers += TripSettlementTransfer(
                    from = dName,
                    to = cName,
                    amount = (pay * 100.0).roundToInt() / 100.0,
                )
            }
            val dRem = dAmt - pay
            val cRem = cAmt - pay
            if (dRem < 0.01) i++ else debtors[i] = dName to dRem
            if (cRem < 0.01) j++ else creditors[j] = cName to cRem
        }

        val report = buildString {
            appendLine("Trip Split Settlement (Fasynq)")
            appendLine("Total Spend: ₹${String.format(Locale.US, "%,.2f", total)} (${valid.size} people)")
            appendLine("Per-Person Share: ₹${String.format(Locale.US, "%,.2f", share)}")
            appendLine()
            if (transfers.isEmpty()) {
                append("Everyone is already settled cleanly!")
            } else {
                appendLine("Minimal Transfers (${transfers.size}):")
                transfers.forEachIndexed { idx, t ->
                    appendLine("${idx + 1}. ${t.from} pays ${t.to} ₹${String.format(Locale.US, "%,.2f", t.amount)}")
                }
            }
        }.trim()

        return TripSplitSummary(
            totalSpend = total,
            perPersonShare = share,
            transfers = transfers,
            shareableReport = report,
        )
    }

    // -------------------------------------------------------------------------
    // 12. OFFLINE AMBIENT FOCUS SOUND SYNTHESIZER (BROWN / PINK / RAIN / WHITE)
    // -------------------------------------------------------------------------
    fun generateAmbientNoiseBuffer(
        preset: AmbientNoisePreset,
        sampleRateHz: Int = 22050,
        durationSeconds: Int = 2,
        includeFocusPulse: Boolean = false,
    ): ShortArray {
        val len = sampleRateHz * durationSeconds
        val out = ShortArray(len)
        val rng = Random(42)
        var lastBrown = 0.0
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0

        for (i in 0 until len) {
            val white = rng.nextDouble(-1.0, 1.0)
            var sample = when (preset) {
                AmbientNoisePreset.BROWN -> {
                    lastBrown = (lastBrown + 0.04 * white) / 1.04
                    lastBrown * 3.4
                }
                AmbientNoisePreset.PINK -> {
                    b0 = 0.997 * b0 + white * 0.029
                    b1 = 0.985 * b1 + white * 0.032
                    b2 = 0.950 * b2 + white * 0.048
                    (b0 + b1 + b2 + white * 0.08) * 1.4
                }
                AmbientNoisePreset.RAIN -> {
                    lastBrown = (lastBrown + 0.07 * white) / 1.07
                    val droplet = if (rng.nextInt(140) == 0) rng.nextDouble(-0.45, 0.45) else 0.0
                    (lastBrown * 2.2 + white * 0.16 + droplet) * 0.85
                }
                AmbientNoisePreset.WHITE -> white * 0.35
            }
            if (includeFocusPulse) {
                sample += 0.045 * sin(2.0 * PI * 140.0 * i / sampleRateHz) *
                    (0.5 + 0.5 * sin(2.0 * PI * 40.0 * i / sampleRateHz))
            }
            // Seamless fade-in / fade-out across loop edges (256 samples)
            val edge = 256
            val env = when {
                i < edge -> i.toDouble() / edge
                i > len - edge -> (len - i).toDouble() / edge
                else -> 1.0
            }
            out[i] = (sample.coerceIn(-0.95, 0.95) * env * 12000.0).roundToInt().toShort()
        }
        return out
    }

    fun createLoopingAmbientTrack(
        preset: AmbientNoisePreset,
        includeFocusPulse: Boolean = false,
    ): AudioTrack? = runCatching {
        val sampleRate = 22050
        val pcm = generateAmbientNoiseBuffer(preset, sampleRate, durationSeconds = 2, includeFocusPulse = includeFocusPulse)
        val byteLen = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(byteLen)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setLoopPoints(0, pcm.size, -1)
        track
    }.getOrNull()

    // -------------------------------------------------------------------------
    // SHARED HELPER BITMAP & FILE RENDERERS
    // -------------------------------------------------------------------------
    private fun renderBrandedQrPoster(
        headerEyebrow: String,
        title: String,
        subtitle: String,
        footer: String,
        qrBitmap: Bitmap,
        accentHex: String,
    ): Bitmap {
        val outW = 1080
        val outH = 1350
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val accentColor = Color.parseColor(accentHex)

        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, outH.toFloat(),
                accentColor,
                Color.parseColor("#0B0F17"),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bg)

        val card = RectF(84f, 108f, outW - 84f, outH - 108f)
        canvas.drawRoundRect(card, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        val pillRect = RectF(180f, 168f, outW - 180f, 234f)
        canvas.drawRoundRect(pillRect, 33f, 33f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(26, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)) })

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(headerEyebrow, outW / 2f, 211f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0F17")
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title.take(26), outW / 2f, 316f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subtitle.take(42), outW / 2f, 370f, subPaint)

        val qrFrame = RectF(230f, 430f, outW - 230f, outW - 230f + 200f)
        val qrSize = 620f
        val qrLeft = (outW - qrSize) / 2f
        val qrTop = 435f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f), 32f, 32f, borderPaint)
        canvas.drawBitmap(qrBitmap, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)
        @Suppress("UNUSED_VARIABLE")
        val unused = qrFrame

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#005F55")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(footer.take(48), outW / 2f, card.bottom - 72f, footerPaint)
        return out
    }

    private fun centerCropScale(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val scale = max(targetW.toFloat() / src.width.toFloat(), targetH.toFloat() / src.height.toFloat())
        val sw = (src.width * scale).roundToInt().coerceAtLeast(targetW)
        val sh = (src.height * scale).roundToInt().coerceAtLeast(targetH)
        val scaled = Bitmap.createScaledBitmap(src, sw, sh, true)
        val x = ((sw - targetW) / 2).coerceIn(0, max(0, sw - targetW))
        val y = ((sh - targetH) / 2).coerceIn(0, max(0, sh - targetH))
        val cropped = Bitmap.createBitmap(scaled, x, y, targetW, targetH)
        if (scaled !== src && scaled !== cropped) scaled.recycle()
        return cropped
    }

    private fun fastDownUpBlur(src: Bitmap, factor: Int): Bitmap {
        val dw = max(12, src.width / factor)
        val dh = max(12, src.height / factor)
        val small = Bitmap.createScaledBitmap(src, dw, dh, true)
        val blur = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        if (small !== src && small !== blur) small.recycle()
        return blur
    }

    private fun wrapTextLines(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxLines: Int,
    ): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                current = word
                if (lines.size >= maxLines) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines += current
        }
        return lines
    }

    private fun saveBitmapPng(context: Context, bmp: Bitmap, prefix: String): File {
        val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        return file
    }
}
