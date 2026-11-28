package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class TextDetectionGranularity(val label: String) {
    WORDS("Word / Token"),
    LINES("Full Line"),
}

enum class TextEditFontFamily(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
}

data class DetectedTextRegion(
    val id: String,
    val originalText: String,
    val replacementText: String,
    val boundingBox: Rect,
    val granularity: TextDetectionGranularity,
    val originalInkColor: Int,
    val customInkColor: Int,
    val bgTopColor: Int,
    val bgBottomColor: Int,
    val estimatedTextSizePx: Float,
    val customTextSizePx: Float,
    val isBold: Boolean,
    val isItalic: Boolean = false,
    val fontFamily: TextEditFontFamily = TextEditFontFamily.SANS,
    val nudgeX: Int = 0,
    val nudgeY: Int = 0,
    val isModified: Boolean = false,
)

/**
 * 100% On-Device In-Image Text Replacement Engine.
 * Uses bundled offline ML Kit Text Recognition to detect exact word/line bounding boxes,
 * cleans/inpaints the background using perimeter luminance-filtered gradient sampling,
 * recovers original ink color & weight, and renders replacement text with fine X/Y nudge control.
 */
object InImageTextEngine {

    private data class SampledStyle(
        val inkColor: Int,
        val bgTopColor: Int,
        val bgBottomColor: Int,
        val isBold: Boolean,
    )

    suspend fun detectTextRegions(
        bitmap: Bitmap,
        granularity: TextDetectionGranularity,
    ): List<DetectedTextRegion> = withContext(Dispatchers.Default) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val visionText = suspendCancellableCoroutine { cont ->
            recognizer.process(inputImage)
                .addOnSuccessListener { result -> cont.resume(result) }
                .addOnFailureListener { err -> cont.resumeWithException(err) }
        }

        val regions = mutableListOf<DetectedTextRegion>()
        var idx = 0
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                if (granularity == TextDetectionGranularity.LINES) {
                    val box = line.boundingBox ?: continue
                    val clamped = clampRect(box, bitmap.width, bitmap.height)
                    if (clamped.width() < 6 || clamped.height() < 6) continue
                    val style = sampleInkAndBackground(bitmap, clamped)
                    val estSize = (clamped.height() * 0.84f).coerceIn(10f, 180f)
                    regions.add(
                        DetectedTextRegion(
                            id = "line_${idx++}",
                            originalText = line.text,
                            replacementText = line.text,
                            boundingBox = clamped,
                            granularity = granularity,
                            originalInkColor = style.inkColor,
                            customInkColor = style.inkColor,
                            bgTopColor = style.bgTopColor,
                            bgBottomColor = style.bgBottomColor,
                            estimatedTextSizePx = estSize,
                            customTextSizePx = estSize,
                            isBold = style.isBold,
                        ),
                    )
                } else {
                    for (element in line.elements) {
                        val box = element.boundingBox ?: continue
                        val clamped = clampRect(box, bitmap.width, bitmap.height)
                        if (clamped.width() < 4 || clamped.height() < 6) continue
                        val style = sampleInkAndBackground(bitmap, clamped)
                        val estSize = (clamped.height() * 0.86f).coerceIn(10f, 180f)
                        regions.add(
                            DetectedTextRegion(
                                id = "word_${idx++}",
                                originalText = element.text,
                                replacementText = element.text,
                                boundingBox = clamped,
                                granularity = granularity,
                                originalInkColor = style.inkColor,
                                customInkColor = style.inkColor,
                                bgTopColor = style.bgTopColor,
                                bgBottomColor = style.bgBottomColor,
                                estimatedTextSizePx = estSize,
                                customTextSizePx = estSize,
                                isBold = style.isBold,
                            ),
                        )
                    }
                }
            }
        }
        regions
    }

    /**
     * Re-samples the exact original ink color from a region's bounding box for One-Tap Color Picker.
     */
    fun sampleOriginalInkColor(bitmap: Bitmap, box: Rect): Int {
        val clamped = clampRect(box, bitmap.width, bitmap.height)
        return sampleInkAndBackground(bitmap, clamped).inkColor
    }

    /**
     * Renders all modified text regions onto a crisp copy of the source bitmap:
     * 1. Cleans/inpaints the bounding area using gradient perimeter color matching + feathered halo
     * 2. Draws the replacement text with matched/tuned font, size, color, and exact X/Y pixel nudge.
     */
    suspend fun renderEditedBitmap(
        source: Bitmap,
        regions: List<DetectedTextRegion>,
    ): Bitmap = withContext(Dispatchers.Default) {
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val modified = regions.filter { it.isModified }

        for (region in modified) {
            inpaintRegionBackground(canvas, source, region)
            if (region.replacementText.isNotEmpty()) {
                drawReplacementText(canvas, region)
            }
        }
        output
    }

    private fun inpaintRegionBackground(
        canvas: Canvas,
        source: Bitmap,
        region: DetectedTextRegion,
    ) {
        val padX = max(2, (region.boundingBox.height() * 0.14f).roundToInt())
        val padY = max(2, (region.boundingBox.height() * 0.16f).roundToInt())
        val eraseRect = RectF(
            max(0f, (region.boundingBox.left - padX).toFloat()),
            max(0f, (region.boundingBox.top - padY).toFloat()),
            min(source.width.toFloat(), (region.boundingBox.right + padX).toFloat()),
            min(source.height.toFloat(), (region.boundingBox.bottom + padY).toFloat()),
        )

        // Vertical linear gradient matching top & bottom clean perimeter colors
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                eraseRect.left,
                eraseRect.top,
                eraseRect.left,
                eraseRect.bottom,
                region.bgTopColor,
                region.bgBottomColor,
                Shader.TileMode.CLAMP,
            )
            style = Paint.Style.FILL
        }

        val cornerRadius = min(4f, region.boundingBox.height() * 0.14f)
        canvas.drawRoundRect(eraseRect, cornerRadius, cornerRadius, fillPaint)

        // Subtle feathered outer blend stroke for seamless transition on textured paper/photos
        val blendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                eraseRect.left,
                eraseRect.top,
                eraseRect.left,
                eraseRect.bottom,
                Color.argb(120, Color.red(region.bgTopColor), Color.green(region.bgTopColor), Color.blue(region.bgTopColor)),
                Color.argb(120, Color.red(region.bgBottomColor), Color.green(region.bgBottomColor), Color.blue(region.bgBottomColor)),
                Shader.TileMode.CLAMP,
            )
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(eraseRect, cornerRadius, cornerRadius, blendPaint)
    }

    private fun drawReplacementText(
        canvas: Canvas,
        region: DetectedTextRegion,
    ) {
        val baseFamily = when (region.fontFamily) {
            TextEditFontFamily.SANS -> Typeface.SANS_SERIF
            TextEditFontFamily.SERIF -> Typeface.SERIF
            TextEditFontFamily.MONO -> Typeface.MONOSPACE
        }
        val styleInt = when {
            region.isBold && region.isItalic -> Typeface.BOLD_ITALIC
            region.isBold -> Typeface.BOLD
            region.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = region.customInkColor
            textSize = region.customTextSizePx.coerceIn(8f, 240f)
            typeface = Typeface.create(baseFamily, styleInt)
            isFakeBoldText = region.isBold && styleInt == Typeface.NORMAL
        }

        // Auto-fit slightly if user hasn't manually changed size and replacement is much wider
        val boxWidth = region.boundingBox.width().toFloat().coerceAtLeast(12f)
        val measured = paint.measureText(region.replacementText)
        val isAutoSized = abs(region.customTextSizePx - region.estimatedTextSizePx) < 0.5f
        if (isAutoSized && measured > boxWidth * 1.18f && measured > 0f) {
            val scaleFactor = (boxWidth * 1.12f / measured).coerceIn(0.62f, 1.0f)
            paint.textSize = (paint.textSize * scaleFactor).coerceAtLeast(8f)
        }

        val fm = paint.fontMetrics
        val textCenterY = region.boundingBox.exactCenterY()
        val baselineY = textCenterY - ((fm.ascent + fm.descent) / 2f) + region.nudgeY
        val startX = region.boundingBox.left.toFloat() + region.nudgeX

        canvas.drawText(region.replacementText, startX, baselineY, paint)
    }

    private fun sampleInkAndBackground(bitmap: Bitmap, box: Rect): SampledStyle {
        val w = bitmap.width
        val h = bitmap.height
        val ringMargin = max(2, min(6, box.height() / 5))

        val topSamples = mutableListOf<Int>()
        val bottomSamples = mutableListOf<Int>()
        val sideSamples = mutableListOf<Int>()

        val xStart = (box.left - ringMargin).coerceIn(0, w - 1)
        val xEnd = (box.right + ringMargin).coerceIn(0, w - 1)
        val stepX = max(1, (xEnd - xStart) / 18)

        val topY = (box.top - ringMargin).coerceIn(0, h - 1)
        val bottomY = (box.bottom + ringMargin).coerceIn(0, h - 1)
        var x = xStart
        while (x <= xEnd) {
            topSamples.add(bitmap.getPixel(x, topY))
            bottomSamples.add(bitmap.getPixel(x, bottomY))
            x += stepX
        }

        val yStart = box.top.coerceIn(0, h - 1)
        val yEnd = box.bottom.coerceIn(0, h - 1)
        val stepY = max(1, (yEnd - yStart) / 8)
        val leftX = (box.left - ringMargin).coerceIn(0, w - 1)
        val rightX = (box.right + ringMargin).coerceIn(0, w - 1)
        var y = yStart
        while (y <= yEnd) {
            sideSamples.add(bitmap.getPixel(leftX, y))
            sideSamples.add(bitmap.getPixel(rightX, y))
            y += stepY
        }

        val bgTop = medianRgbColor(topSamples + sideSamples.take(4))
        val bgBottom = medianRgbColor(bottomSamples + sideSamples.takeLast(4))
        val bgMid = averageTwoColors(bgTop, bgBottom)
        val bgLuma = luminance(bgMid)

        // Sample interior pixels and collect high-contrast ink candidates
        val interior = mutableListOf<Pair<Int, Float>>()
        val ixStep = max(1, box.width() / 22)
        val iyStep = max(1, box.height() / 12)
        var iy = box.top.coerceIn(0, h - 1)
        while (iy < box.bottom.coerceAtMost(h)) {
            var ix = box.left.coerceIn(0, w - 1)
            while (ix < box.right.coerceAtMost(w)) {
                val px = bitmap.getPixel(ix, iy)
                val dist = colorDist(px, bgMid)
                interior.add(px to dist)
                ix += ixStep
            }
            iy += iyStep
        }

        val sortedByContrast = interior.sortedByDescending { it.second }
        val inkCount = max(4, (sortedByContrast.size * 0.22f).roundToInt())
        val topInkPixels = sortedByContrast.take(inkCount).filter { it.second > 28f }.map { it.first }
        val inkColor = if (topInkPixels.isNotEmpty()) {
            medianRgbColor(topInkPixels)
        } else {
            if (bgLuma > 128f) Color.rgb(24, 28, 36) else Color.WHITE
        }

        // Heuristic boldness: fraction of interior pixels strongly matching ink vs background
        val strongInkPixels = interior.count { it.second > 52f }
        val inkRatio = if (interior.isNotEmpty()) strongInkPixels.toFloat() / interior.size else 0.2f
        val isBold = inkRatio > 0.36f

        return SampledStyle(
            inkColor = inkColor,
            bgTopColor = bgTop,
            bgBottomColor = bgBottom,
            isBold = isBold,
        )
    }

    private fun medianRgbColor(colors: List<Int>): Int {
        if (colors.isEmpty()) return Color.WHITE
        val rs = colors.map { Color.red(it) }.sorted()
        val gs = colors.map { Color.green(it) }.sorted()
        val bs = colors.map { Color.blue(it) }.sorted()
        val mid = colors.size / 2
        return Color.rgb(rs[mid], gs[mid], bs[mid])
    }

    private fun averageTwoColors(c1: Int, c2: Int): Int {
        return Color.rgb(
            (Color.red(c1) + Color.red(c2)) / 2,
            (Color.green(c1) + Color.green(c2)) / 2,
            (Color.blue(c1) + Color.blue(c2)) / 2,
        )
    }

    private fun luminance(color: Int): Float {
        return 0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)
    }

    private fun colorDist(c1: Int, c2: Int): Float {
        val dr = abs(Color.red(c1) - Color.red(c2))
        val dg = abs(Color.green(c1) - Color.green(c2))
        val db = abs(Color.blue(c1) - Color.blue(c2))
        return (dr + dg + db) / 3f
    }

    private fun clampRect(rect: Rect, width: Int, height: Int): Rect {
        return Rect(
            rect.left.coerceIn(0, (width - 1).coerceAtLeast(0)),
            rect.top.coerceIn(0, (height - 1).coerceAtLeast(0)),
            rect.right.coerceIn(0, width),
            rect.bottom.coerceIn(0, height),
        )
    }
}
