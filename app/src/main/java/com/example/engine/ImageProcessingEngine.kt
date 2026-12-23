package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import com.example.core.RuntimeSafetyGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PgCutoutSession(
    val originalBitmap: Bitmap,
    val alphaMask: IntArray, // 0..255 per pixel
    val width: Int,
    val height: Int,
    val sourceUri: Uri? = null,
    val sourceWidth: Int = width,
    val sourceHeight: Int = height,
)

enum class PgBackgroundMode {
    TRANSPARENT,
    BLUR_ORIGINAL,
    SOLID_COLOR,
    TEMPLATE_PASSPORT_WHITE,
    TEMPLATE_VISA_BLUE,
    TEMPLATE_ECOM_PODIUM,
    TEMPLATE_LINKEDIN_EXEC,
    TEMPLATE_EDITORIAL_CREAM,
    TEMPLATE_BOTANICAL_MINT,
    TEMPLATE_NEON_RIM,
    TEMPLATE_STUDIO,
    TEMPLATE_GRADIENT,
    TEMPLATE_SLATE_GRADIENT,
    TEMPLATE_SUNSET_GLOW,
    TEMPLATE_SOFT_DAYLIGHT,
    TEMPLATE_ARCHITECTURAL,
    CUSTOM_IMAGE,
}

data class ImageUtilityResult(
    val outputFile: File?,
    val previewBitmap: Bitmap?,
    val mimeType: String,
    val beforeSizeBytes: Long,
    val afterSizeBytes: Long,
    val summary: String,
)

object ImageProcessingEngine {

    /**
     * Reads true oriented source pixel dimensions (respecting EXIF rotation) without decoding full bitmap.
     */
    suspend fun readOrientedImageBounds(context: Context, uri: Uri): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            }
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val rawW = bounds.outWidth
                val rawH = bounds.outHeight
                val orientation = readExifOrientation(context, uri)
                return@withContext if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                    orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                    orientation == ExifInterface.ORIENTATION_TRANSVERSE
                ) {
                    rawH to rawW
                } else {
                    rawW to rawH
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                var headerDims: Pair<Int, Int>? = null
                runCatching {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        headerDims = info.size.width.coerceAtLeast(1) to info.size.height.coerceAtLeast(1)
                        decoder.setTargetSize(16, 16)
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }.recycle()
                }
                if (headerDims != null) return@withContext headerDims!!
            }
            1 to 1
        }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun ensureSoftwareArgb8888(bitmap: Bitmap, maxDim: Int): Bitmap {
        val currentMax = max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val scale = min(1f, maxDim.toFloat() / currentMax.toFloat())
        var result = bitmap
        if (scale < 0.99f) {
            val w = max(1, (result.width * scale).roundToInt())
            val h = max(1, (result.height * scale).roundToInt())
            val scaled = Bitmap.createScaledBitmap(result, w, h, true)
            if (scaled !== result) result.recycle()
            result = scaled
        }
        val needsCopy = result.config != Bitmap.Config.ARGB_8888 ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && result.config == Bitmap.Config.HARDWARE)
        if (needsCopy) {
            val converted = result.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("Unable to normalize image pixel format for alpha editing.")
            if (converted !== result) result.recycle()
            result = converted
        }
        result.setHasAlpha(true)
        return result
    }

    suspend fun decodeWorkingBitmap(context: Context, uri: Uri, maxDim: Int = 960): Bitmap =
        withContext(Dispatchers.IO) {
            RuntimeSafetyGuard.validateUriReadable(context, uri)
            val effectiveMaxDim = if (maxDim >= 2000) {
                if (RuntimeSafetyGuard.isLowMemoryTier(context)) 1600 else maxDim.coerceAtMost(2400)
            } else {
                RuntimeSafetyGuard.recommendedPreviewMaxDim(context, maxDim)
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            }

            // Fallback to ImageDecoder (API 28+) for HEIF/HEIC, animated WebP, or formats BitmapFactory bounds misses
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val modernDecoded = try {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val srcW = info.size.width.coerceAtLeast(1)
                            val srcH = info.size.height.coerceAtLeast(1)
                            val sc = min(1f, effectiveMaxDim.toFloat() / max(srcW, srcH).toFloat())
                            if (sc < 0.99f) {
                                decoder.setTargetSize(
                                    max(1, (srcW * sc).roundToInt()),
                                    max(1, (srcH * sc).roundToInt()),
                                )
                            }
                        }
                    } catch (_: OutOfMemoryError) {
                        System.gc()
                        throw IllegalStateException("Image is too large for device memory. Try a smaller photo.")
                    } catch (e: Exception) {
                        throw IllegalArgumentException(
                            "Unsupported or corrupted image format. Please choose a JPG, PNG, WebP, or HEIC photo.",
                            e,
                        )
                    }
                    return@withContext ensureSoftwareArgb8888(modernDecoded, effectiveMaxDim)
                }
                throw IllegalArgumentException(
                    "Unsupported or corrupted image file. Please select a valid JPG, PNG, or WebP image.",
                )
            }

            val orientation = readExifOrientation(context, uri)
            var sample = 1
            while (bounds.outWidth / sample > effectiveMaxDim * 2 || bounds.outHeight / sample > effectiveMaxDim * 2) {
                sample *= 2
            }

            fun decodeAttempt(sampleSize: Int, preferredConfig: Bitmap.Config): Bitmap {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize.coerceAtLeast(1)
                    inPreferredConfig = preferredConfig
                    inMutable = false
                }
                return context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: throw IllegalStateException("Could not decode image stream.")
            }

            var targetCap = effectiveMaxDim
            val rawDecoded = try {
                decodeAttempt(sample, Bitmap.Config.ARGB_8888)
            } catch (_: OutOfMemoryError) {
                System.gc()
                targetCap = min(effectiveMaxDim, 768)
                try {
                    decodeAttempt(sample * 2, Bitmap.Config.RGB_565)
                } catch (_: OutOfMemoryError) {
                    throw IllegalStateException("Image is too large for device memory. Try a smaller photo.")
                }
            }

            val decoded = try {
                applyExifOrientation(rawDecoded, orientation)
            } catch (_: OutOfMemoryError) {
                rawDecoded
            }

            try {
                ensureSoftwareArgb8888(decoded, targetCap)
            } catch (_: OutOfMemoryError) {
                System.gc()
                try {
                    ensureSoftwareArgb8888(decoded, min(targetCap, 640))
                } catch (_: OutOfMemoryError) {
                    throw IllegalStateException("Not enough free memory to prepare this image. Try a smaller photo.")
                }
            }
        }

    /**
     * Computes exact crop rectangle inside [srcW] x [srcH] given [aspectRatio], [cropZoom] (1f..2.5f),
     * and normalized pan offsets [cropOffsetX], [cropOffsetY] (-1f..1f).
     * Shared by both bitmap compositing and interactive brush coordinate mapping.
     */
    fun computeCropRect(
        srcW: Int,
        srcH: Int,
        aspectRatio: String = "ORIGINAL",
        cropZoom: Float = 1f,
        cropOffsetX: Float = 0f,
        cropOffsetY: Float = 0f,
    ): Rect {
        val safeW = srcW.coerceAtLeast(1)
        val safeH = srcH.coerceAtLeast(1)
        val targetRatio = when (aspectRatio) {
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            "3:4" -> 3f / 4f
            "9:16" -> 9f / 16f
            else -> safeW.toFloat() / safeH.toFloat()
        }
        val curRatio = safeW.toFloat() / safeH.toFloat()
        val baseW: Float
        val baseH: Float
        if (curRatio > targetRatio) {
            baseH = safeH.toFloat()
            baseW = (safeH * targetRatio).coerceAtMost(safeW.toFloat())
        } else {
            baseW = safeW.toFloat()
            baseH = (safeW / targetRatio).coerceAtMost(safeH.toFloat())
        }

        val zoom = cropZoom.coerceIn(1f, 2.5f)
        val cropW = (baseW / zoom).roundToInt().coerceIn(16.coerceAtMost(safeW), safeW)
        val cropH = (baseH / zoom).roundToInt().coerceIn(16.coerceAtMost(safeH), safeH)

        val maxShiftX = ((safeW - cropW) / 2f).coerceAtLeast(0f)
        val maxShiftY = ((safeH - cropH) / 2f).coerceAtLeast(0f)
        val centerX = safeW / 2f + cropOffsetX.coerceIn(-1f, 1f) * maxShiftX
        val centerY = safeH / 2f + cropOffsetY.coerceIn(-1f, 1f) * maxShiftY

        val left = (centerX - cropW / 2f).roundToInt().coerceIn(0, safeW - cropW)
        val top = (centerY - cropH / 2f).roundToInt().coerceIn(0, safeH - cropH)
        return Rect(left, top, left + cropW, top + cropH)
    }

    /**
     * On-device subject/saliency segmentation & background matte engine for BG Remover.
     *
     * 1) Analyzes the input bitmap using multi-cue subject/saliency segmentation:
     *    - Builds perimeter background color clusters (bgAnchors) and interior foreground subject
     *      color clusters (fgAnchors).
     *    - Computes a Sobel contour edge map and runs an edge-barrier geodesic distance transform
     *      from the outer image perimeter inward so any subject contour blocks backdrop flood leakage.
     *    - Combines geodesic edge isolation, color contrast vs. background clusters, foreground
     *      cluster affinity, and connected-component subject hole-filling into a continuous
     *      per-pixel foreground confidence mask in [0.0f, 1.0f].
     * 2) Preserves all foreground pixels where confidence >= 0.5f, applies smooth Hermite + edge-aware
     *    alpha feathering across the [0.2f, 0.8f] boundary range to eliminate jagged borders, and sets
     *    alpha = 0 only on confirmed background pixels (confidence <= 0.2f).
     * 3) Validation Guard: If the detected foreground mask covers < 2% (or < 10%) of the image,
     *    automatically runs a conservative border-connected color/edge fallback cutout with a
     *    protected subject core so it never outputs an empty blank/transparent canvas.
     */
    suspend fun removeBackgroundOnDevice(
        source: Bitmap,
        sensitivity: Float = 0.34f,
        edgeSmooth: Int = 1,
        sourceUri: Uri? = null,
        sourceWidth: Int = source.width,
        sourceHeight: Int = source.height,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PgCutoutSession = withContext(Dispatchers.Default) {
        require(!source.isRecycled && source.width > 0 && source.height > 0) {
            "Selected image is invalid or unavailable. Please pick another image."
        }

        // Normalize oversized or non-ARGB_8888 bitmaps defensively before pixel allocation
        val workingBitmap = normalizeCutoutSource(source, maxDim = 1200)
        val w = workingBitmap.width
        val h = workingBitmap.height
        val total = w * h
        val pixels = IntArray(total)
        workingBitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        onProgress(0.18f, "Analyzing subject contours & backdrop saliency…")
        var preTransparentCount = 0
        for (i in 0 until total) {
            if (Color.alpha(pixels[i]) < 128) preTransparentCount++
        }
        val opaqueTotal = max(1, total - preTransparentCount)

        val edgeMag = computeSobelEdgeMagnitude(pixels, w, h)

        // Multi-ring perimeter sampling (outer border + subtle inset ring) across top, sides, and bottom corners
        val borderSamples = mutableListOf<Int>()
        val stepX = max(1, w / 42)
        val stepY = max(1, h / 42)
        val sideMaxY = max(1, (h * 0.88f).roundToInt())
        val cornerSpanX = max(1, (w * 0.24f).roundToInt())
        val inset = max(2, min(w, h) / 64).coerceAtMost(max(2, min(w, h) / 6))

        fun addOpaqueSample(c: Int) {
            if (Color.alpha(c) >= 128) borderSamples.add(c)
        }

        for (x in 0 until w step stepX) {
            addOpaqueSample(pixels[x])
            addOpaqueSample(pixels[inset * w + x])
            if (x <= cornerSpanX || x >= w - 1 - cornerSpanX) {
                addOpaqueSample(pixels[(h - 1) * w + x])
                addOpaqueSample(pixels[(h - 1 - inset).coerceAtLeast(0) * w + x])
            }
        }
        for (y in 0 until sideMaxY step stepY) {
            addOpaqueSample(pixels[y * w])
            addOpaqueSample(pixels[y * w + inset.coerceAtMost(w - 1)])
            addOpaqueSample(pixels[y * w + (w - 1)])
            addOpaqueSample(pixels[y * w + (w - 1 - inset).coerceAtLeast(0)])
        }

        val bgAnchors = buildBackdropAnchors(pixels, w, h, borderSamples)
        val fgAnchors = buildForegroundSubjectAnchors(pixels, w, h, bgAnchors)

        onProgress(0.45f, "Generating per-pixel subject confidence mask (0.0–1.0)…")
        val confidenceMask = computeSubjectConfidenceMask(
            pixels = pixels,
            edgeMag = edgeMag,
            w = w,
            h = h,
            bgAnchors = bgAnchors,
            fgAnchors = fgAnchors,
            sensitivity = sensitivity,
        )

        onProgress(0.72f, "Applying 0.2–0.8 edge feathering & foreground preservation…")
        var alpha = convertConfidenceMaskToFeatheredAlpha(
            pixels = pixels,
            confidence = confidenceMask,
            w = w,
            h = h,
        )

        fun countForegroundPixels(mask: IntArray): Int {
            var fgCount = 0
            for (i in 0 until total) {
                if (mask[i] >= 128) fgCount++
            }
            return fgCount
        }

        var foregroundCount = countForegroundPixels(alpha)
        val foregroundRatio = foregroundCount.toFloat() / opaqueTotal.toFloat()

        // Step 3 Validation Guard: if detected foreground covers < 2% (or < 10% due to low-contrast edges),
        // run fallback border-connected color/edge background removal so the image NEVER disappears.
        if (foregroundRatio < 0.10f) {
            onProgress(0.82f, "Running fallback border-connected subject guard…")
            val fallbackConfidence = fallbackBorderConnectedConfidence(
                pixels = pixels,
                edgeMag = edgeMag,
                w = w,
                h = h,
                bgAnchors = bgAnchors,
                sensitivity = sensitivity,
            )
            val fallbackAlpha = convertConfidenceMaskToFeatheredAlpha(
                pixels = pixels,
                confidence = fallbackConfidence,
                w = w,
                h = h,
            )
            val fallbackFgCount = countForegroundPixels(fallbackAlpha)
            if (fallbackFgCount > foregroundCount) {
                alpha = fallbackAlpha
                foregroundCount = fallbackFgCount
            }
        }

        // Ultimate non-empty guarantee: if the image is a solid uniform color where even the
        // conservative border fallback leaves < 2% foreground, preserve the primary central subject
        // region with smooth feathered edges so the output is NEVER a blank canvas.
        if (foregroundCount < (opaqueTotal * 0.02f).roundToInt().coerceAtLeast(1)) {
            val safeConfidence = buildGuaranteedSubjectConfidence(pixels, w, h)
            alpha = convertConfidenceMaskToFeatheredAlpha(
                pixels = pixels,
                confidence = safeConfidence,
                w = w,
                h = h,
            )
        }

        // Clean isolated 1-pixel stray speckles and pinholes
        alpha = despeckleAlphaPass(alpha, w, h)

        // Edge smoothing & anti-aliased feather refinement along the 0.2..0.8 transition band
        repeat(edgeSmooth.coerceIn(1, 4)) {
            alpha = smoothAlphaPass(alpha, w, h)
        }

        workingBitmap.setHasAlpha(true)
        onProgress(1f, "Subject extracted cleanly")
        PgCutoutSession(
            originalBitmap = workingBitmap,
            alphaMask = alpha,
            width = w,
            height = h,
            sourceUri = sourceUri,
            sourceWidth = sourceWidth.coerceAtLeast(w),
            sourceHeight = sourceHeight.coerceAtLeast(h),
        )
    }

    private fun normalizeCutoutSource(source: Bitmap, maxDim: Int): Bitmap {
        val currentMax = max(source.width, source.height).coerceAtLeast(1)
        val scale = min(1f, maxDim.toFloat() / currentMax.toFloat())
        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE
        if (scale >= 0.99f && source.config == Bitmap.Config.ARGB_8888 && !isHardware) {
            source.setHasAlpha(true)
            return source
        }
        val safeCopy = if (isHardware || source.config != Bitmap.Config.ARGB_8888) {
            source.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("Could not normalize image for background removal.")
        } else {
            source
        }
        val normalized = if (scale < 0.99f) {
            val nw = max(1, (safeCopy.width * scale).roundToInt())
            val nh = max(1, (safeCopy.height * scale).roundToInt())
            Bitmap.createScaledBitmap(safeCopy, nw, nh, true).also {
                if (safeCopy !== source) safeCopy.recycle()
            }
        } else {
            safeCopy
        }
        normalized.setHasAlpha(true)
        return normalized
    }

    private fun computeSobelEdgeMagnitude(pixels: IntArray, w: Int, h: Int): FloatArray {
        val total = w * h
        val luma = FloatArray(total) { i ->
            val c = pixels[i]
            0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
        }
        val mag = FloatArray(total)
        for (y in 1 until h - 1) {
            val row = y * w
            val prevRow = row - w
            val nextRow = row + w
            for (x in 1 until w - 1) {
                val gx = -luma[prevRow + x - 1] + luma[prevRow + x + 1] -
                    2f * luma[row + x - 1] + 2f * luma[row + x + 1] -
                    luma[nextRow + x - 1] + luma[nextRow + x + 1]
                val gy = -luma[prevRow + x - 1] - 2f * luma[prevRow + x] - luma[prevRow + x + 1] +
                    luma[nextRow + x - 1] + 2f * luma[nextRow + x] + luma[nextRow + x + 1]
                // Compute combined luminance + chrominance gradient so subtle color edges are captured too
                val cLeft = pixels[row + x - 1]
                val cRight = pixels[row + x + 1]
                val cUp = pixels[prevRow + x]
                val cDown = pixels[nextRow + x]
                val colorGrad = (perceptualDistance(cLeft, cRight) + perceptualDistance(cUp, cDown)) * 0.5f
                val lumaGrad = (abs(gx) + abs(gy)) * 0.25f
                mag[row + x] = max(lumaGrad, colorGrad * 0.85f)
            }
        }
        return mag
    }

    private fun buildBackdropAnchors(
        pixels: IntArray,
        w: Int,
        h: Int,
        borderSamples: List<Int>,
    ): IntArray {
        val anchorList = mutableListOf<Int>()
        if (borderSamples.isNotEmpty()) {
            // Quantize into 5-bit RGB buckets and keep up to 6 dominant perimeter backdrop clusters
            // so natural bokeh, studio gradients, and multi-tone walls are captured cleanly
            val buckets = HashMap<Int, MutableList<Int>>()
            for (c in borderSamples) {
                val key = ((Color.red(c) shr 3) shl 10) or ((Color.green(c) shr 3) shl 5) or (Color.blue(c) shr 3)
                buckets.getOrPut(key) { mutableListOf() }.add(c)
            }
            val totalSamples = borderSamples.size.coerceAtLeast(1)
            val topBuckets = buckets.values
                .sortedByDescending { it.size }
                .filterIndexed { index, list -> index == 0 || list.size >= totalSamples * 0.04f }
                .take(6)
            for (bucket in topBuckets) {
                var rSum = 0L
                var gSum = 0L
                var bSum = 0L
                for (c in bucket) {
                    rSum += Color.red(c)
                    gSum += Color.green(c)
                    bSum += Color.blue(c)
                }
                val n = bucket.size
                anchorList.add(Color.rgb((rSum / n).toInt(), (gSum / n).toInt(), (bSum / n).toInt()))
            }
        }
        val topLeft = pixels[0]
        val topRight = pixels[w - 1]
        if (Color.alpha(topLeft) >= 128 && anchorList.none { perceptualDistance(it, topLeft) < 14f }) {
            anchorList.add(topLeft)
        }
        if (Color.alpha(topRight) >= 128 && anchorList.none { perceptualDistance(it, topRight) < 14f }) {
            anchorList.add(topRight)
        }
        if (anchorList.isEmpty()) {
            anchorList.add(Color.WHITE)
        }
        return anchorList.take(7).toIntArray()
    }

    private fun buildForegroundSubjectAnchors(
        pixels: IntArray,
        w: Int,
        h: Int,
        bgAnchors: IntArray,
    ): IntArray {
        val fgSamples = mutableListOf<Int>()
        val xStart = (w * 0.22f).roundToInt().coerceIn(0, w - 1)
        val xEnd = (w * 0.78f).roundToInt().coerceIn(xStart + 1, w)
        val yStart = (h * 0.16f).roundToInt().coerceIn(0, h - 1)
        val yEnd = (h * 0.86f).roundToInt().coerceIn(yStart + 1, h)
        val stepX = max(1, (xEnd - xStart) / 28)
        val stepY = max(1, (yEnd - yStart) / 28)

        for (y in yStart until yEnd step stepY) {
            val row = y * w
            for (x in xStart until xEnd step stepX) {
                val c = pixels[row + x]
                if (Color.alpha(c) >= 128 && minColorDistance(c, bgAnchors) > 20f) {
                    fgSamples.add(c)
                }
            }
        }

        if (fgSamples.isEmpty()) {
            val centerColor = pixels[(h / 2) * w + (w / 2)]
            return intArrayOf(centerColor)
        }

        val buckets = HashMap<Int, MutableList<Int>>()
        for (c in fgSamples) {
            val key = ((Color.red(c) shr 3) shl 10) or ((Color.green(c) shr 3) shl 5) or (Color.blue(c) shr 3)
            buckets.getOrPut(key) { mutableListOf() }.add(c)
        }
        val topBuckets = buckets.values.sortedByDescending { it.size }.take(6)
        val result = IntArray(topBuckets.size)
        for ((idx, bucket) in topBuckets.withIndex()) {
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            for (c in bucket) {
                rSum += Color.red(c)
                gSum += Color.green(c)
                bSum += Color.blue(c)
            }
            val n = bucket.size
            result[idx] = Color.rgb((rSum / n).toInt(), (gSum / n).toInt(), (bSum / n).toInt())
        }
        return result
    }

    /**
     * Computes a per-pixel foreground confidence mask in [0.0f, 1.0f]:
     * - Runs an edge-stopped border flood + geodesic contour barrier analysis from the outer perimeter.
     * - Evaluates per-pixel color contrast against perimeter background clusters (bgAnchors) and
     *   affinity to interior subject clusters (fgAnchors).
     * - Extracts connected foreground subject components and fills interior holes so the subject
     *   interior remains solid (>= 0.85f), edge transition pixels lie smoothly in [0.2f, 0.8f],
     *   and confirmed background pixels are <= 0.2f.
     */
    private fun computeSubjectConfidenceMask(
        pixels: IntArray,
        edgeMag: FloatArray,
        w: Int,
        h: Int,
        bgAnchors: IntArray,
        fgAnchors: IntArray,
        sensitivity: Float,
    ): FloatArray {
        val total = w * h
        val clampedSens = sensitivity.coerceIn(0.05f, 0.95f)
        // Tight color distance threshold so flood-fill never swallows distinct foreground colors
        val bgColorThreshold = 20f + clampedSens * 36f // ~32.2f at default sensitivity=0.34
        val stepLimit = 10f + clampedSens * 12f        // max neighbor color jump (~14.1f)
        val contourEdgeBarrier = 24f                   // Sobel/color gradient that blocks border flood

        val borderFloodBg = BooleanArray(total)
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun trySeedBorder(idx: Int) {
            if (!visited[idx]) {
                val c = pixels[idx]
                if (Color.alpha(c) < 128 || minColorDistance(c, bgAnchors) <= bgColorThreshold * 1.15f) {
                    visited[idx] = true
                    borderFloodBg[idx] = true
                    queue[tail++] = idx
                }
            }
        }

        // Seed top edge, upper 90% of left/right edges, and outer 30% + flat-bg spans of bottom edge
        val sideSeedMaxY = max(1, (h * 0.90f).roundToInt())
        val bottomCornerSpan = max(1, (w * 0.30f).roundToInt())
        for (x in 0 until w) {
            trySeedBorder(x)
            val bottomIdx = (h - 1) * w + x
            if (x <= bottomCornerSpan || x >= w - 1 - bottomCornerSpan) {
                trySeedBorder(bottomIdx)
            } else {
                val bc = pixels[bottomIdx]
                if (edgeMag[bottomIdx] < 16f && minColorDistance(bc, bgAnchors) <= bgColorThreshold * 0.72f) {
                    trySeedBorder(bottomIdx)
                }
            }
        }
        for (y in 0 until sideSeedMaxY) {
            trySeedBorder(y * w)
            trySeedBorder(y * w + (w - 1))
        }

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)

        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % w
            val cy = cur / w
            val curColor = pixels[cur]
            val curTransparent = Color.alpha(curColor) < 128

            for (d in 0 until 4) {
                val nx = cx + dx[d]
                val ny = cy + dy[d]
                if (nx in 0 until w && ny in 0 until h) {
                    val nIdx = ny * w + nx
                    if (!visited[nIdx]) {
                        val nc = pixels[nIdx]
                        if (Color.alpha(nc) < 128) {
                            visited[nIdx] = true
                            borderFloodBg[nIdx] = true
                            queue[tail++] = nIdx
                        } else {
                            val distBg = minColorDistance(nc, bgAnchors)
                            val distFg = minColorDistance(nc, fgAnchors)
                            val distStep = if (curTransparent) distBg else perceptualDistance(curColor, nc)
                            val edge = edgeMag[nIdx]

                            // Hard stop at subject contour edge or when pixel is closer to foreground model
                            val hitsContour = edge >= contourEdgeBarrier
                            val looksLikeSubject = distFg + 8f < distBg && distBg > bgColorThreshold * 0.65f
                            val isSmoothGradient = edge < 18f
                            val allowedBgDist = if (isSmoothGradient) bgColorThreshold * 1.18f else bgColorThreshold
                            val allowedStep = if (isSmoothGradient) stepLimit * 1.45f else stepLimit
                            if (!hitsContour && !looksLikeSubject &&
                                distBg <= allowedBgDist &&
                                distStep <= allowedStep
                            ) {
                                visited[nIdx] = true
                                borderFloodBg[nIdx] = true
                                queue[tail++] = nIdx
                            }
                        }
                    }
                }
            }
        }

        // Fill enclosed interior background pockets (e.g. gap between arm and waist) ONLY if they
        // strongly match the primary perimeter background anchor and have low edge gradient.
        val primaryBg = bgAnchors.first()
        val pocketTol = bgColorThreshold * 0.65f
        for (y in 2 until h - 2) {
            val row = y * w
            for (x in 2 until w - 2) {
                val idx = row + x
                if (!borderFloodBg[idx] && edgeMag[idx] < 16f) {
                    val c = pixels[idx]
                    val distPrimary = perceptualDistance(c, primaryBg)
                    val distFg = minColorDistance(c, fgAnchors)
                    if (Color.alpha(c) >= 128 && distPrimary <= pocketTol && distFg > distPrimary + 18f) {
                        val matchingNeighbors =
                            (if (perceptualDistance(pixels[idx - 1], primaryBg) <= pocketTol) 1 else 0) +
                            (if (perceptualDistance(pixels[idx + 1], primaryBg) <= pocketTol) 1 else 0) +
                            (if (perceptualDistance(pixels[idx - w], primaryBg) <= pocketTol) 1 else 0) +
                            (if (perceptualDistance(pixels[idx + w], primaryBg) <= pocketTol) 1 else 0)
                        if (matchingNeighbors == 4) {
                            borderFloodBg[idx] = true
                        }
                    }
                }
            }
        }

        // Keep significant connected foreground components and remove tiny floating background noise
        var cleanedFg = retainPrimaryForegroundComponents(borderFloodBg, pixels, w, h)

        // Pass 2 GrabCut-style empirical refinement: sample interior FG & exterior BG clusters
        // directly from the Pass-1 mask and trim halo fringes or rescue subject edges smoothly.
        val empiricalFg = sampleClustersFromMask(pixels, cleanedFg, wantTrue = true, maxClusters = 7, step = max(2, min(w, h) / 48), w = w, h = h)
        val empiricalBg = sampleClustersFromMask(pixels, cleanedFg, wantTrue = false, maxClusters = 7, step = max(2, min(w, h) / 48), w = w, h = h)
        if (empiricalFg.isNotEmpty() && empiricalBg.isNotEmpty()) {
            val refinedBg = BooleanArray(total) { i -> !cleanedFg[i] }
            for (y in 2 until h - 2) {
                val row = y * w
                for (x in 2 until w - 2) {
                    val idx = row + x
                    val c = pixels[idx]
                    if (Color.alpha(c) < 128) continue
                    val nearContour =
                        (cleanedFg[idx - 1] != cleanedFg[idx]) || (cleanedFg[idx + 1] != cleanedFg[idx]) ||
                            (cleanedFg[idx - w] != cleanedFg[idx]) || (cleanedFg[idx + w] != cleanedFg[idx]) ||
                            (cleanedFg[idx - 2] != cleanedFg[idx]) || (cleanedFg[idx + 2] != cleanedFg[idx]) ||
                            (cleanedFg[idx - 2 * w] != cleanedFg[idx]) || (cleanedFg[idx + 2 * w] != cleanedFg[idx])
                    if (nearContour) {
                        val dFg = minColorDistance(c, empiricalFg)
                        val dBg = minColorDistance(c, empiricalBg)
                        if (cleanedFg[idx] && dBg + 12f < dFg && edgeMag[idx] < contourEdgeBarrier * 1.15f) {
                            refinedBg[idx] = true
                        } else if (!cleanedFg[idx] && dFg + 14f < dBg) {
                            refinedBg[idx] = false
                        }
                    }
                }
            }
            cleanedFg = retainPrimaryForegroundComponents(refinedBg, pixels, w, h)
        }

        // Compute continuous confidence score in [0.0f, 1.0f] with smooth 0.2..0.8 boundary feathering
        val rawConfidence = FloatArray(total)
        for (i in 0 until total) {
            val c = pixels[i]
            if (Color.alpha(c) < 128) {
                rawConfidence[i] = 0f
            } else if (cleanedFg[i]) {
                val distBg = minColorDistance(c, bgAnchors)
                val distFg = if (empiricalFg.isNotEmpty()) minColorDistance(c, empiricalFg) else minColorDistance(c, fgAnchors)
                val marginBoost = ((distBg - distFg) * 0.012f).coerceIn(-0.08f, 0.22f)
                val colorConf = (((distBg - bgColorThreshold * 0.42f) / (bgColorThreshold * 0.90f)) + marginBoost)
                    .coerceIn(0.62f, 1.0f)
                rawConfidence[i] = colorConf
            } else {
                val distBg = minColorDistance(c, bgAnchors)
                // Confirmed background pixels stay in [0.0f, 0.22f]
                val residual = ((distBg - bgColorThreshold) / (bgColorThreshold * 1.4f))
                    .coerceIn(0f, 0.22f)
                rawConfidence[i] = residual
            }
        }

        // Edge-aware color-guided filter across the boundary band to create a clean [0.2f..0.8f] ramp
        return smoothConfidenceBoundary(rawConfidence, cleanedFg, pixels, bgAnchors, bgColorThreshold, w, h)
    }

    private fun sampleClustersFromMask(
        pixels: IntArray,
        mask: BooleanArray,
        wantTrue: Boolean,
        maxClusters: Int,
        step: Int,
        w: Int,
        h: Int,
    ): IntArray {
        val buckets = HashMap<Int, MutableList<Int>>()
        for (y in 2 until h - 2 step step) {
            val row = y * w
            for (x in 2 until w - 2 step step) {
                val idx = row + x
                // Only sample confident interior pixels (4 neighbors agree)
                if (mask[idx] == wantTrue &&
                    mask[idx - 1] == wantTrue && mask[idx + 1] == wantTrue &&
                    mask[idx - w] == wantTrue && mask[idx + w] == wantTrue
                ) {
                    val c = pixels[idx]
                    if (Color.alpha(c) >= 200) {
                        val key = ((Color.red(c) shr 3) shl 10) or ((Color.green(c) shr 3) shl 5) or (Color.blue(c) shr 3)
                        buckets.getOrPut(key) { mutableListOf() }.add(c)
                    }
                }
            }
        }
        val topBuckets = buckets.values.sortedByDescending { it.size }.take(maxClusters)
        if (topBuckets.isEmpty()) return IntArray(0)
        return IntArray(topBuckets.size) { bIdx ->
            val list = topBuckets[bIdx]
            var r = 0L
            var g = 0L
            var b = 0L
            for (c in list) {
                r += Color.red(c)
                g += Color.green(c)
                b += Color.blue(c)
            }
            val n = list.size.coerceAtLeast(1)
            Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
        }
    }

    /**
     * Retains primary connected foreground subject component(s) and fills small internal pinholes
     * inside the subject so eyes, buttons, highlights, or shirt patterns are never hollowed out.
     */
    private fun retainPrimaryForegroundComponents(
        isBg: BooleanArray,
        pixels: IntArray,
        w: Int,
        h: Int,
    ): BooleanArray {
        val total = w * h
        val isFg = BooleanArray(total) { i -> !isBg[i] && Color.alpha(pixels[i]) >= 128 }
        val labels = IntArray(total)
        val queue = IntArray(total)
        var currentLabel = 0
        val componentSizes = ArrayList<Int>()
        val componentCentroidsScore = ArrayList<Float>()
        componentSizes.add(0)
        componentCentroidsScore.add(0f)

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)
        val centerX = w * 0.5f
        val centerY = h * 0.52f

        for (i in 0 until total) {
            if (isFg[i] && labels[i] == 0) {
                currentLabel++
                var head = 0
                var tail = 0
                labels[i] = currentLabel
                queue[tail++] = i
                var sumX = 0L
                var sumY = 0L

                while (head < tail) {
                    val cur = queue[head++]
                    val cx = cur % w
                    val cy = cur / w
                    sumX += cx
                    sumY += cy
                    for (d in 0 until 4) {
                        val nx = cx + dx[d]
                        val ny = cy + dy[d]
                        if (nx in 0 until w && ny in 0 until h) {
                            val nIdx = ny * w + nx
                            if (isFg[nIdx] && labels[nIdx] == 0) {
                                labels[nIdx] = currentLabel
                                queue[tail++] = nIdx
                            }
                        }
                    }
                }
                val size = tail
                val avgX = sumX.toFloat() / size.toFloat()
                val avgY = sumY.toFloat() / size.toFloat()
                val normDist = hypot((avgX - centerX) / max(1f, w.toFloat()), (avgY - centerY) / max(1f, h.toFloat()))
                val centerWeight = (1.15f - normDist).coerceIn(0.35f, 1.15f)
                componentSizes.add(size)
                componentCentroidsScore.add(size * centerWeight)
            }
        }

        if (currentLabel == 0) return isFg

        var maxScore = 0f
        var maxSize = 0
        for (lbl in 1..currentLabel) {
            if (componentCentroidsScore[lbl] > maxScore) {
                maxScore = componentCentroidsScore[lbl]
            }
            if (componentSizes[lbl] > maxSize) {
                maxSize = componentSizes[lbl]
            }
        }

        // Keep any foreground component that is at least 3.5% of the primary subject component
        val minKeepSize = max(24, (maxSize * 0.035f).roundToInt())
        val filteredFg = BooleanArray(total) { i ->
            val lbl = labels[i]
            lbl > 0 && componentSizes[lbl] >= minKeepSize
        }

        // Fill small interior holes inside the foreground that are NOT connected to the image border
        val bgVisited = BooleanArray(total)
        var head = 0
        var tail = 0
        for (x in 0 until w) {
            val top = x
            val bottom = (h - 1) * w + x
            if (!filteredFg[top] && !bgVisited[top]) {
                bgVisited[top] = true
                queue[tail++] = top
            }
            if (!filteredFg[bottom] && !bgVisited[bottom]) {
                bgVisited[bottom] = true
                queue[tail++] = bottom
            }
        }
        for (y in 0 until h) {
            val left = y * w
            val right = y * w + (w - 1)
            if (!filteredFg[left] && !bgVisited[left]) {
                bgVisited[left] = true
                queue[tail++] = left
            }
            if (!filteredFg[right] && !bgVisited[right]) {
                bgVisited[right] = true
                queue[tail++] = right
            }
        }
        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % w
            val cy = cur / w
            for (d in 0 until 4) {
                val nx = cx + dx[d]
                val ny = cy + dy[d]
                if (nx in 0 until w && ny in 0 until h) {
                    val nIdx = ny * w + nx
                    if (!filteredFg[nIdx] && !bgVisited[nIdx]) {
                        bgVisited[nIdx] = true
                        queue[tail++] = nIdx
                    }
                }
            }
        }

        // Any unvisited non-foreground pocket is completely enclosed inside the subject:
        // fill pockets smaller than 1.8% of total image area so internal subject details stay intact.
        val holeLimit = max(32, (total * 0.018f).roundToInt())
        val holeChecked = BooleanArray(total)
        val holeMembers = IntArray(holeLimit + 2)
        for (i in 0 until total) {
            if (!filteredFg[i] && !bgVisited[i] && !holeChecked[i]) {
                var hHead = 0
                var hTail = 0
                holeChecked[i] = true
                queue[hTail++] = i
                var memberCount = 0
                while (hHead < hTail) {
                    val cur = queue[hHead++]
                    if (memberCount <= holeLimit) {
                        holeMembers[memberCount++] = cur
                    }
                    val cx = cur % w
                    val cy = cur / w
                    for (d in 0 until 4) {
                        val nx = cx + dx[d]
                        val ny = cy + dy[d]
                        if (nx in 0 until w && ny in 0 until h) {
                            val nIdx = ny * w + nx
                            if (!filteredFg[nIdx] && !bgVisited[nIdx] && !holeChecked[nIdx]) {
                                holeChecked[nIdx] = true
                                queue[hTail++] = nIdx
                            }
                        }
                    }
                }
                if (hTail <= holeLimit) {
                    for (k in 0 until memberCount) {
                        filteredFg[holeMembers[k]] = true
                    }
                }
            }
        }

        return filteredFg
    }

    /**
     * Refines the confidence mask along the subject contour so that:
     * - Interior subject pixels have confidence >= 0.82f (solid alpha = 255).
     * - Exterior background pixels have confidence <= 0.18f (transparent alpha = 0).
     * - Boundary pixels within 2px of the subject contour smoothly transition across [0.2f, 0.8f]
     *   weighted by color distance from the background model, preventing jagged stair-stepping.
     */
    private fun smoothConfidenceBoundary(
        rawConfidence: FloatArray,
        isFg: BooleanArray,
        pixels: IntArray,
        bgAnchors: IntArray,
        bgColorThreshold: Float,
        w: Int,
        h: Int,
    ): FloatArray {
        val pass1 = rawConfidence.copyOf()
        val offsets = intArrayOf(-w - 1, -w, -w + 1, -1, 1, w - 1, w, w + 1)
        val baseWeights = floatArrayOf(0.7f, 1f, 0.7f, 1f, 1f, 0.7f, 1f, 0.7f)

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val fg = isFg[idx]
                val hasOppositeNeighbor =
                    (isFg[idx - 1] != fg) || (isFg[idx + 1] != fg) ||
                        (isFg[idx - w] != fg) || (isFg[idx + w] != fg) ||
                        (isFg[idx - w - 1] != fg) || (isFg[idx - w + 1] != fg) ||
                        (isFg[idx + w - 1] != fg) || (isFg[idx + w + 1] != fg)

                if (hasOppositeNeighbor) {
                    val centerColor = pixels[idx]
                    var weightedSum = rawConfidence[idx] * 2.2f
                    var totalWeight = 2.2f
                    for (k in offsets.indices) {
                        val nIdx = idx + offsets[k]
                        val colDist = perceptualDistance(centerColor, pixels[nIdx])
                        val simWeight = baseWeights[k] * (1f / (1f + (colDist / 16f) * (colDist / 16f)))
                        weightedSum += rawConfidence[nIdx] * simWeight
                        totalWeight += simWeight
                    }
                    val bilateralAvg = (weightedSum / totalWeight.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                    val distBg = minColorDistance(centerColor, bgAnchors)
                    val colorRatio = (distBg / (bgColorThreshold * 1.10f)).coerceIn(0.12f, 0.96f)
                    pass1[idx] = if (fg) {
                        (bilateralAvg * 0.60f + colorRatio * 0.40f).coerceIn(0.36f, 0.94f)
                    } else {
                        (bilateralAvg * 0.55f + colorRatio * 0.25f).coerceIn(0.06f, 0.44f)
                    }
                } else if (fg) {
                    pass1[idx] = max(0.86f, rawConfidence[idx])
                } else {
                    pass1[idx] = min(0.14f, rawConfidence[idx])
                }
            }
        }
        return pass1
    }

    /**
     * Converts the per-pixel foreground confidence mask (0.0f..1.0f) into an 8-bit alpha channel:
     * - Preserves all foreground pixels where confidence >= 0.5f (with smooth feathering in 0.5..0.8
     *   and full opacity 255 for confidence >= 0.8f).
     * - Applies smooth alpha feathering along object edges in the [0.2f, 0.8f] range.
     * - Sets alpha = 0 only on confirmed background pixels (confidence <= 0.2f).
     */
    private fun convertConfidenceMaskToFeatheredAlpha(
        pixels: IntArray,
        confidence: FloatArray,
        w: Int,
        h: Int,
    ): IntArray {
        val total = w * h
        return IntArray(total) { i ->
            if (Color.alpha(pixels[i]) < 128) {
                0
            } else {
                val conf = confidence[i].coerceIn(0f, 1f)
                when {
                    conf <= 0.20f -> 0
                    conf >= 0.80f -> 255
                    conf >= 0.50f -> {
                        // Foreground pixel (confidence >= 0.5): preserve with smooth upper feather [140..255]
                        val t = ((conf - 0.50f) / 0.30f).coerceIn(0f, 1f)
                        val smooth = t * t * (3f - 2f * t)
                        (140f + smooth * 115f).roundToInt().coerceIn(140, 255)
                    }
                    else -> {
                        // Outer edge feathering band (0.20 < conf < 0.50): smooth ramp [12..139]
                        val t = ((conf - 0.20f) / 0.30f).coerceIn(0f, 1f)
                        val smooth = t * t * (3f - 2f * t)
                        (12f + smooth * 127f).roundToInt().coerceIn(1, 139)
                    }
                }
            }
        }
    }

    /**
     * Conservative fallback border-connected background removal used if the primary segmentation
     * leaves < 2% (or < 10%) foreground coverage. Protects the central subject core and uses a
     * strict color/edge threshold so the subject is never erased.
     */
    private fun fallbackBorderConnectedConfidence(
        pixels: IntArray,
        edgeMag: FloatArray,
        w: Int,
        h: Int,
        bgAnchors: IntArray,
        sensitivity: Float,
    ): FloatArray {
        val total = w * h
        val tightThreshold = (16f + sensitivity.coerceIn(0.05f, 0.95f) * 20f)
        val isBg = BooleanArray(total)
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        val centerX = w * 0.5f
        val centerY = h * 0.52f
        val coreRx = max(1f, w * 0.28f)
        val coreRy = max(1f, h * 0.32f)

        fun inProtectedCore(x: Int, y: Int): Boolean {
            val rx = (x - centerX) / coreRx
            val ry = (y - centerY) / coreRy
            return (rx * rx + ry * ry) <= 1f
        }

        fun tryEnqueue(idx: Int) {
            val x = idx % w
            val y = idx / w
            if (!visited[idx] && !inProtectedCore(x, y)) {
                val c = pixels[idx]
                if (Color.alpha(c) < 128 || minColorDistance(c, bgAnchors) <= tightThreshold) {
                    visited[idx] = true
                    isBg[idx] = true
                    queue[tail++] = idx
                }
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)

        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % w
            val cy = cur / w
            val curColor = pixels[cur]
            for (d in 0 until 4) {
                val nx = cx + dx[d]
                val ny = cy + dy[d]
                if (nx in 0 until w && ny in 0 until h) {
                    val nIdx = ny * w + nx
                    if (!visited[nIdx] && !inProtectedCore(nx, ny)) {
                        val nc = pixels[nIdx]
                        val distBg = minColorDistance(nc, bgAnchors)
                        val distNeighbor = perceptualDistance(curColor, nc)
                        if (edgeMag[nIdx] < 22f && distBg <= tightThreshold && distNeighbor <= 10f) {
                            visited[nIdx] = true
                            isBg[nIdx] = true
                            queue[tail++] = nIdx
                        }
                    }
                }
            }
        }

        val cleanedFg = retainPrimaryForegroundComponents(isBg, pixels, w, h)
        val conf = FloatArray(total) { i ->
            if (Color.alpha(pixels[i]) < 128) 0f
            else if (cleanedFg[i]) 0.90f
            else 0.10f
        }
        return smoothConfidenceBoundary(conf, cleanedFg, pixels, bgAnchors, tightThreshold, w, h)
    }

    /**
     * Last-resort subject confidence generator for uniform/low-contrast images so that the
     * background remover NEVER outputs a blank canvas (< 2% foreground).
     */
    private fun buildGuaranteedSubjectConfidence(
        pixels: IntArray,
        w: Int,
        h: Int,
    ): FloatArray {
        val total = w * h
        val centerX = w * 0.5f
        val centerY = h * 0.52f
        val rx = max(1f, w * 0.36f)
        val ry = max(1f, h * 0.40f)
        return FloatArray(total) { i ->
            if (Color.alpha(pixels[i]) < 128) {
                0f
            } else {
                val x = i % w
                val y = i / w
                val nx = (x - centerX) / rx
                val ny = (y - centerY) / ry
                val d = sqrt(nx * nx + ny * ny)
                when {
                    d <= 0.88f -> 0.92f
                    d >= 1.16f -> 0.08f
                    else -> {
                        val t = ((1.16f - d) / 0.28f).coerceIn(0f, 1f)
                        (0.20f + t * 0.65f).coerceIn(0.20f, 0.85f)
                    }
                }
            }
        }
    }

    private fun despeckleAlphaPass(alpha: IntArray, w: Int, h: Int): IntArray {
        val out = alpha.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = alpha[idx]
                val up = alpha[idx - w]
                val down = alpha[idx + w]
                val left = alpha[idx - 1]
                val right = alpha[idx + 1]
                if (c >= 200 && up == 0 && down == 0 && left == 0 && right == 0) {
                    out[idx] = 0
                } else if (c == 0 && up >= 200 && down >= 200 && left >= 200 && right >= 200) {
                    out[idx] = 255
                }
            }
        }
        return out
    }

    /**
     * Distinct Edge Smoothing (anti-aliased contour cleanup keeping edges crisp) and
     * Edge Feathering (separable multi-pixel alpha falloff blur for seamless background blending).
     */
    fun applyFeatherAndSmooth(
        baseMask: IntArray,
        width: Int,
        height: Int,
        smoothIterations: Int,
        featherLevel: Int,
    ): IntArray {
        var current = baseMask.copyOf()
        val smoothPasses = smoothIterations.coerceIn(0, 4)
        repeat(smoothPasses) {
            current = smoothAlphaPass(current, width, height)
        }
        val radius = featherLevel.coerceIn(0, 6)
        if (radius > 0) {
            current = separableAlphaBlur(current, width, height, radius)
        }
        return current
    }

    private fun separableAlphaBlur(src: IntArray, w: Int, h: Int, radius: Int): IntArray {
        val r = radius.coerceIn(1, 8)
        val tmp = IntArray(w * h)
        val out = IntArray(w * h)
        val window = r * 2 + 1

        // Horizontal sliding-window pass
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (dx in -r..r) {
                sum += src[row + dx.coerceIn(0, w - 1)]
            }
            tmp[row] = sum / window
            for (x in 1 until w) {
                val addIdx = (x + r).coerceAtMost(w - 1)
                val subIdx = (x - r - 1).coerceAtLeast(0)
                sum += src[row + addIdx] - src[row + subIdx]
                tmp[row + x] = sum / window
            }
        }

        // Vertical sliding-window pass
        for (x in 0 until w) {
            var sum = 0
            for (dy in -r..r) {
                sum += tmp[dy.coerceIn(0, h - 1) * w + x]
            }
            out[x] = sum / window
            for (y in 1 until h) {
                val addY = (y + r).coerceAtMost(h - 1)
                val subY = (y - r - 1).coerceAtLeast(0)
                sum += tmp[addY * w + x] - tmp[subY * w + x]
                out[y * w + x] = (sum / window).coerceIn(0, 255)
            }
        }
        return out
    }

    /**
     * Bilinear upscaling of an alpha mask from [srcW]x[srcH] to [dstW]x[dstH] for full-HD export.
     */
    private fun scaleAlphaMaskBilinear(
        mask: IntArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int,
    ): IntArray {
        if (srcW == dstW && srcH == dstH) return mask
        val out = IntArray(dstW * dstH)
        val xRatio = if (dstW > 1) (srcW - 1).toFloat() / (dstW - 1).toFloat() else 0f
        val yRatio = if (dstH > 1) (srcH - 1).toFloat() / (dstH - 1).toFloat() else 0f
        for (y in 0 until dstH) {
            val sy = y * yRatio
            val y0 = sy.toInt().coerceIn(0, srcH - 1)
            val y1 = (y0 + 1).coerceAtMost(srcH - 1)
            val fy = sy - y0
            val row0 = y0 * srcW
            val row1 = y1 * srcW
            val outRow = y * dstW
            for (x in 0 until dstW) {
                val sx = x * xRatio
                val x0 = sx.toInt().coerceIn(0, srcW - 1)
                val x1 = (x0 + 1).coerceAtMost(srcW - 1)
                val fx = sx - x0
                val a00 = mask[row0 + x0]
                val a10 = mask[row0 + x1]
                val a01 = mask[row1 + x0]
                val a11 = mask[row1 + x1]
                val top = a00 + (a10 - a00) * fx
                val bot = a01 + (a11 - a01) * fx
                out[outRow + x] = (top + (bot - top) * fy).roundToInt().coerceIn(0, 255)
            }
        }
        return out
    }

    fun applyBrushToMask(
        mask: IntArray,
        width: Int,
        height: Int,
        centerX: Float,
        centerY: Float,
        radiusPx: Float,
        hardness: Float,
        isErase: Boolean,
    ): IntArray = applyBrushSegmentToMask(
        mask = mask,
        width = width,
        height = height,
        startX = centerX,
        startY = centerY,
        endX = centerX,
        endY = centerY,
        radiusPx = radiusPx,
        hardness = hardness,
        isErase = isErase,
    )

    fun applyBrushSegmentToMask(
        mask: IntArray,
        width: Int,
        height: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        radiusPx: Float,
        hardness: Float,
        isErase: Boolean,
    ): IntArray {
        val updated = mask.copyOf()
        val r = radiusPx.coerceAtLeast(3f)
        val innerR = r * hardness.coerceIn(0.1f, 0.98f)
        val featherSpan = max(1f, r - innerR)
        val segDist = hypot((endX - startX).toDouble(), (endY - startY).toDouble()).toFloat()
        val stepPx = max(2f, r * 0.32f)
        val steps = max(1, (segDist / stepPx).roundToInt())

        for (step in 0..steps) {
            val t = if (steps == 0) 1f else step.toFloat() / steps.toFloat()
            val cx = startX + (endX - startX) * t
            val cy = startY + (endY - startY) * t
            val minX = max(0, (cx - r).toInt())
            val maxX = min(width - 1, (cx + r).toInt())
            val minY = max(0, (cy - r).toInt())
            val maxY = min(height - 1, (cy + r).toInt())

            for (y in minY..maxY) {
                val rowOffset = y * width
                val dy = (y - cy).toDouble()
                for (x in minX..maxX) {
                    val dist = hypot((x - cx).toDouble(), dy).toFloat()
                    if (dist <= r) {
                        val strength = if (dist <= innerR) {
                            1f
                        } else {
                            ((r - dist) / featherSpan).coerceIn(0f, 1f)
                        }
                        val idx = rowOffset + x
                        val cur = updated[idx]
                        updated[idx] = if (isErase) {
                            (cur * (1f - strength)).roundToInt().coerceIn(0, 255)
                        } else {
                            (cur + (255 - cur) * strength).roundToInt().coerceIn(0, 255)
                        }
                    }
                }
            }
        }
        return updated
    }

    fun composePgBitmap(
        context: Context,
        original: Bitmap,
        alphaMask: IntArray,
        bgMode: PgBackgroundMode,
        solidColor: Int = Color.WHITE,
        @DrawableRes templateResId: Int? = null,
        customBgBitmap: Bitmap? = null,
        bgBlurRadius: Float = 16f,
        subjectShadowEnabled: Boolean = false,
        aspectRatio: String = "ORIGINAL",
        scalePercent: Int = 100,
        cropZoom: Float = 1f,
        cropOffsetX: Float = 0f,
        cropOffsetY: Float = 0f,
    ): Bitmap {
        require(!original.isRecycled && original.width > 0 && original.height > 0) {
            "Cutout source image is no longer available."
        }
        val safeOriginal = if (
            original.config != Bitmap.Config.ARGB_8888 ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && original.config == Bitmap.Config.HARDWARE)
        ) {
            original.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("Could not prepare ARGB_8888 canvas for cutout.")
        } else {
            original
        }
        val w = safeOriginal.width
        val h = safeOriginal.height
        val total = w * h
        val srcPixels = IntArray(total)
        safeOriginal.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val fgPixels = decontaminateForegroundEdges(
            srcPixels = srcPixels,
            alphaMask = alphaMask,
            w = w,
            h = h,
        )
        val fgBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setHasAlpha(true)
            setPixels(fgPixels, 0, w, 0, 0, w, h)
        }

        val isTransparentOutput = bgMode == PgBackgroundMode.TRANSPARENT
        val composed = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setHasAlpha(isTransparentOutput)
            if (isTransparentOutput) eraseColor(Color.TRANSPARENT)
        }
        val canvas = Canvas(composed)

        drawPgBackdrop(
            context = context,
            canvas = canvas,
            w = w,
            h = h,
            bgMode = bgMode,
            solidColor = solidColor,
            templateResId = templateResId,
            customBgBitmap = customBgBitmap,
            originalForBlur = if (bgMode == PgBackgroundMode.BLUR_ORIGINAL) safeOriginal else null,
            bgBlurRadius = bgBlurRadius,
        )

        if (safeOriginal !== original) safeOriginal.recycle()

        if (!isTransparentOutput && subjectShadowEnabled) {
            drawSubjectDropShadow(canvas, alphaMask, w, h)
        }

        canvas.drawBitmap(fgBitmap, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        fgBitmap.recycle()

        val cropRect = computeCropRect(
            srcW = w,
            srcH = h,
            aspectRatio = aspectRatio,
            cropZoom = cropZoom,
            cropOffsetX = cropOffsetX,
            cropOffsetY = cropOffsetY,
        )
        val cropped = if (cropRect.left == 0 && cropRect.top == 0 && cropRect.width() == w && cropRect.height() == h) {
            composed
        } else {
            Bitmap.createBitmap(composed, cropRect.left, cropRect.top, cropRect.width(), cropRect.height()).also {
                it.setHasAlpha(isTransparentOutput)
                composed.recycle()
            }
        }

        val pct = scalePercent.coerceIn(25, 100)
        return if (pct < 100) {
            val nw = max(32, (cropped.width * pct / 100f).roundToInt())
            val nh = max(32, (cropped.height * pct / 100f).roundToInt())
            Bitmap.createScaledBitmap(cropped, nw, nh, true).also {
                it.setHasAlpha(isTransparentOutput)
                cropped.recycle()
            }
        } else {
            cropped.setHasAlpha(isTransparentOutput)
            cropped
        }
    }

    /**
     * Suppresses background color halo on semi-transparent boundary pixels (alpha in 8..236)
     * by gently blending fringe RGB toward nearby solid foreground pixels (alpha >= 238).
     */
    private fun decontaminateForegroundEdges(
        srcPixels: IntArray,
        alphaMask: IntArray,
        w: Int,
        h: Int,
    ): IntArray {
        val total = w * h
        val out = IntArray(total) { idx ->
            val c = srcPixels[idx]
            val a = if (idx < alphaMask.size) alphaMask[idx].coerceIn(0, 255) else Color.alpha(c)
            if (a == 0) {
                Color.TRANSPARENT
            } else {
                Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))
            }
        }
        val radius = 3
        for (y in radius until h - radius) {
            val row = y * w
            for (x in radius until w - radius) {
                val idx = row + x
                val a = Color.alpha(out[idx])
                if (a in 8..236) {
                    var sumR = 0
                    var sumG = 0
                    var sumB = 0
                    var count = 0
                    for (dy in -radius..radius step 2) {
                        val nRow = (y + dy) * w
                        for (dx in -radius..radius step 2) {
                            val nIdx = nRow + x + dx
                            val na = if (nIdx < alphaMask.size) alphaMask[nIdx] else 255
                            if (na >= 238) {
                                val nc = srcPixels[nIdx]
                                sumR += Color.red(nc)
                                sumG += Color.green(nc)
                                sumB += Color.blue(nc)
                                count++
                            }
                        }
                    }
                    if (count > 0) {
                        val fgR = sumR / count
                        val fgG = sumG / count
                        val fgB = sumB / count
                        val c = srcPixels[idx]
                        val blend = ((255 - a) / 255f * 0.72f).coerceIn(0.15f, 0.78f)
                        val nr = (Color.red(c) + (fgR - Color.red(c)) * blend).roundToInt().coerceIn(0, 255)
                        val ng = (Color.green(c) + (fgG - Color.green(c)) * blend).roundToInt().coerceIn(0, 255)
                        val nb = (Color.blue(c) + (fgB - Color.blue(c)) * blend).roundToInt().coerceIn(0, 255)
                        out[idx] = Color.argb(a, nr, ng, nb)
                    }
                }
            }
        }
        return out
    }

    private fun drawSubjectDropShadow(
        canvas: Canvas,
        alphaMask: IntArray,
        w: Int,
        h: Int,
    ) {
        val dsW = max(24, w / 4)
        val dsH = max(24, h / 4)
        val shadowPixels = IntArray(dsW * dsH)
        for (y in 0 until dsH) {
            val sy = (y * h / dsH).coerceIn(0, h - 1)
            val sRow = sy * w
            val dRow = y * dsW
            for (x in 0 until dsW) {
                val sx = (x * w / dsW).coerceIn(0, w - 1)
                val a = if (sRow + sx < alphaMask.size) alphaMask[sRow + sx] else 0
                shadowPixels[dRow + x] = a
            }
        }
        val blurredShadowAlpha = separableAlphaBlur(shadowPixels, dsW, dsH, radius = 5)
        val argbShadow = IntArray(blurredShadowAlpha.size) { i ->
            val sa = (blurredShadowAlpha[i] * 0.34f).roundToInt().coerceIn(0, 120)
            Color.argb(sa, 8, 12, 22)
        }
        val shadowBmp = Bitmap.createBitmap(dsW, dsH, Bitmap.Config.ARGB_8888).apply {
            setHasAlpha(true)
            setPixels(argbShadow, 0, dsW, 0, 0, dsW, dsH)
        }
        val dst = Rect(
            (w * 0.008f).roundToInt(),
            (h * 0.018f).roundToInt(),
            w + (w * 0.008f).roundToInt(),
            h + (h * 0.018f).roundToInt(),
        )
        canvas.drawBitmap(shadowBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        shadowBmp.recycle()
    }

    /**
     * Generates a soft DSLR / portrait-mode blurred version of [src] safe on API 24+.
     */
    fun blurBitmapForBackdrop(src: Bitmap, blurRadius: Float): Bitmap {
        val safeR = blurRadius.coerceIn(2f, 32f)
        val maxDim = max(src.width, src.height).coerceAtLeast(1)
        val downFactor = (2f + safeR * 0.14f).coerceIn(2f, 7f)
        val bw = max(24, (src.width / downFactor).roundToInt()).coerceAtMost(maxDim)
        val bh = max(24, (src.height / downFactor).roundToInt()).coerceAtMost(maxDim)
        val small = Bitmap.createScaledBitmap(src, bw, bh, true)
        val pixels = IntArray(bw * bh)
        small.getPixels(pixels, 0, bw, 0, 0, bw, bh)
        small.recycle()

        val passRadius = (safeR / 5f).roundToInt().coerceIn(2, 6)
        val rArr = IntArray(pixels.size) { Color.red(pixels[it]) }
        val gArr = IntArray(pixels.size) { Color.green(pixels[it]) }
        val bArr = IntArray(pixels.size) { Color.blue(pixels[it]) }

        val rBlur = separableAlphaBlur(rArr, bw, bh, passRadius)
        val gBlur = separableAlphaBlur(gArr, bw, bh, passRadius)
        val bBlur = separableAlphaBlur(bArr, bw, bh, passRadius)

        val outPixels = IntArray(pixels.size) { i ->
            Color.rgb(rBlur[i], gBlur[i], bBlur[i])
        }
        return Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).apply {
            setHasAlpha(false)
            setPixels(outPixels, 0, bw, 0, 0, bw, bh)
        }
    }

    /**
     * Full-HD on-device export compositor: decodes the original image up to [hdMaxDim] (2400px),
     * smoothly upscales the user's edited & refined alpha mask to match the HD source resolution,
     * and composites backdrop + crop + resize strictly on-device with zero upload.
     */
    suspend fun composePgHdBitmap(
        context: Context,
        session: PgCutoutSession,
        refinedWorkingMask: IntArray,
        bgMode: PgBackgroundMode,
        solidColor: Int = Color.WHITE,
        @DrawableRes templateResId: Int? = null,
        customBgBitmap: Bitmap? = null,
        bgBlurRadius: Float = 16f,
        subjectShadowEnabled: Boolean = false,
        aspectRatio: String = "ORIGINAL",
        scalePercent: Int = 100,
        cropZoom: Float = 1f,
        cropOffsetX: Float = 0f,
        cropOffsetY: Float = 0f,
        hdMaxDim: Int = 2400,
    ): Bitmap = withContext(Dispatchers.Default) {
        val uri = session.sourceUri
        val hdSource = if (uri != null && max(session.sourceWidth, session.sourceHeight) > max(session.width, session.height)) {
            runCatching { decodeWorkingBitmap(context, uri, maxDim = hdMaxDim) }.getOrNull()
        } else {
            null
        }
        val useSource = hdSource ?: session.originalBitmap
        val scaledMask = scaleAlphaMaskBilinear(
            mask = refinedWorkingMask,
            srcW = session.width,
            srcH = session.height,
            dstW = useSource.width,
            dstH = useSource.height,
        )
        try {
            composePgBitmap(
                context = context,
                original = useSource,
                alphaMask = scaledMask,
                bgMode = bgMode,
                solidColor = solidColor,
                templateResId = templateResId,
                customBgBitmap = customBgBitmap,
                bgBlurRadius = bgBlurRadius,
                subjectShadowEnabled = subjectShadowEnabled,
                aspectRatio = aspectRatio,
                scalePercent = scalePercent,
                cropZoom = cropZoom,
                cropOffsetX = cropOffsetX,
                cropOffsetY = cropOffsetY,
            )
        } finally {
            if (hdSource != null && hdSource !== session.originalBitmap) {
                hdSource.recycle()
            }
        }
    }

    private fun drawPgBackdrop(
        context: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        bgMode: PgBackgroundMode,
        solidColor: Int,
        @DrawableRes templateResId: Int?,
        customBgBitmap: Bitmap?,
        originalForBlur: Bitmap? = null,
        bgBlurRadius: Float = 16f,
    ) {
        when (bgMode) {
            PgBackgroundMode.TRANSPARENT -> { /* Leave alpha transparent */ }
            PgBackgroundMode.BLUR_ORIGINAL -> {
                if (originalForBlur != null && !originalForBlur.isRecycled) {
                    val blurred = blurBitmapForBackdrop(originalForBlur, bgBlurRadius)
                    canvas.drawBitmap(blurred, null, Rect(0, 0, w, h), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    blurred.recycle()
                    // Subtle studio spotlight vignette so isolated foreground pops off blurred backdrop
                    val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = android.graphics.RadialGradient(
                            w * 0.5f,
                            h * 0.46f,
                            max(w, h) * 0.75f,
                            intArrayOf(Color.TRANSPARENT, Color.argb(68, 8, 12, 20)),
                            floatArrayOf(0.55f, 1f),
                            android.graphics.Shader.TileMode.CLAMP,
                        )
                    }
                    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignette)
                } else {
                    canvas.drawColor(Color.parseColor("#E2E8F0"))
                }
            }
            PgBackgroundMode.SOLID_COLOR -> canvas.drawColor(solidColor)
            PgBackgroundMode.TEMPLATE_PASSPORT_WHITE -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.RadialGradient(
                        w * 0.5f,
                        h * 0.42f,
                        max(w, h) * 0.85f,
                        intArrayOf(Color.WHITE, Color.parseColor("#F8FAFC"), Color.parseColor("#F1F5F9")),
                        floatArrayOf(0f, 0.72f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            PgBackgroundMode.TEMPLATE_VISA_BLUE -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        0f,
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#DBEAFE"), Color.parseColor("#93C5FD"), Color.parseColor("#60A5FA")),
                        floatArrayOf(0f, 0.6f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            PgBackgroundMode.TEMPLATE_ECOM_PODIUM -> {
                val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        0f,
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#F8FAFC"), Color.parseColor("#E2E8F0"), Color.parseColor("#CBD5E1")),
                        floatArrayOf(0f, 0.72f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), wallPaint)
                val floorY = h * 0.74f
                val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        floorY,
                        0f,
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#CBD5E1"), Color.parseColor("#F1F5F9")),
                        null,
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, floorY, w.toFloat(), h.toFloat(), floorPaint)
                // Soft elliptical podium disc highlight
                val podiumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.RadialGradient(
                        w * 0.5f,
                        floorY + h * 0.04f,
                        w * 0.42f,
                        intArrayOf(Color.WHITE, Color.parseColor("#E2E8F0"), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.55f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.save()
                canvas.scale(1f, 0.38f, w * 0.5f, floorY + h * 0.04f)
                canvas.drawCircle(w * 0.5f, floorY + h * 0.04f, w * 0.42f, podiumPaint)
                canvas.restore()
            }
            PgBackgroundMode.TEMPLATE_LINKEDIN_EXEC -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.RadialGradient(
                        w * 0.5f,
                        h * 0.36f,
                        max(w, h) * 0.78f,
                        intArrayOf(Color.parseColor("#334155"), Color.parseColor("#1E293B"), Color.parseColor("#0F172A")),
                        floatArrayOf(0f, 0.55f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            PgBackgroundMode.TEMPLATE_EDITORIAL_CREAM -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        w.toFloat(),
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#FFFDF8"), Color.parseColor("#F6EFE2"), Color.parseColor("#EADBC8")),
                        floatArrayOf(0f, 0.55f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            PgBackgroundMode.TEMPLATE_BOTANICAL_MINT -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        w.toFloat(),
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#ECFDF5"), Color.parseColor("#D1FAE5"), Color.parseColor("#A7F3D0")),
                        floatArrayOf(0f, 0.52f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            PgBackgroundMode.TEMPLATE_NEON_RIM -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        w.toFloat(),
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#09051A"), Color.parseColor("#2E1065"), Color.parseColor("#0E7490")),
                        floatArrayOf(0f, 0.58f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.RadialGradient(
                        w * 0.5f,
                        h * 0.42f,
                        max(w, h) * 0.45f,
                        intArrayOf(Color.argb(110, 34, 211, 238), Color.TRANSPARENT),
                        null,
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
            }
            PgBackgroundMode.TEMPLATE_STUDIO, PgBackgroundMode.TEMPLATE_GRADIENT -> {
                if (templateResId != null) {
                    val tpl = BitmapFactory.decodeResource(context.resources, templateResId)
                    if (tpl != null) {
                        drawCenterCrop(canvas, tpl, w, h)
                        tpl.recycle()
                    }
                }
            }
            PgBackgroundMode.TEMPLATE_SLATE_GRADIENT -> {
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        w.toFloat(),
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#0B0F17"), Color.parseColor("#132A38"), Color.parseColor("#14B8A6")),
                        floatArrayOf(0f, 0.65f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), gradPaint)
            }
            PgBackgroundMode.TEMPLATE_SUNSET_GLOW -> {
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        w.toFloat(),
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#1E1B4B"), Color.parseColor("#9D174D"), Color.parseColor("#F59E0B")),
                        floatArrayOf(0f, 0.55f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), gradPaint)
            }
            PgBackgroundMode.TEMPLATE_SOFT_DAYLIGHT -> {
                val radPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.RadialGradient(
                        w * 0.5f,
                        h * 0.38f,
                        max(w, h) * 0.78f,
                        intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#E0F2FE"), Color.parseColor("#CBD5E1")),
                        floatArrayOf(0f, 0.58f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), radPaint)
            }
            PgBackgroundMode.TEMPLATE_ARCHITECTURAL -> {
                val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        0f,
                        0f,
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#F8FAFC"), Color.parseColor("#E2E8F0"), Color.parseColor("#CBD5E1")),
                        floatArrayOf(0f, 0.72f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), archPaint)
                // Clean floor horizon shadow line
                val horizonY = h * 0.76f
                val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        horizonY,
                        0f,
                        h.toFloat(),
                        intArrayOf(Color.parseColor("#94A3B8"), Color.parseColor("#E2E8F0")),
                        null,
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, horizonY, w.toFloat(), h.toFloat(), floorPaint)
            }
            PgBackgroundMode.CUSTOM_IMAGE -> {
                if (customBgBitmap != null) {
                    drawCenterCrop(canvas, customBgBitmap, w, h)
                }
            }
        }
    }

    suspend fun exportPgBitmap(
        context: Context,
        bitmap: Bitmap,
        asPng: Boolean,
        whiteBgForJpg: Boolean = true,
        quality: Int = 95,
    ): File = withContext(Dispatchers.IO) {
        require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            "Cutout preview is not ready to export. Please retry."
        }
        val ext = if (asPng) "png" else "jpg"
        val outFile = FileExportHelper.createTempFile(context, "pg_remover", ext)
        val finalBmp = if (!asPng && whiteBgForJpg) {
            Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888).also { flat ->
                flat.setHasAlpha(false)
                val c = Canvas(flat)
                c.drawColor(Color.WHITE)
                c.drawBitmap(bitmap, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
        } else if (asPng && bitmap.config != Bitmap.Config.ARGB_8888) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)?.apply { setHasAlpha(true) }
                ?: throw IllegalStateException("Unable to preserve PNG alpha channel during export.")
        } else {
            if (asPng) bitmap.setHasAlpha(true)
            bitmap
        }
        var compressedOk = false
        try {
            FileOutputStream(outFile).use { out ->
                val fmt = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                compressedOk = finalBmp.compress(fmt, quality.coerceIn(50, 100), out)
                out.flush()
            }
        } finally {
            if (finalBmp !== bitmap) finalBmp.recycle()
        }
        if (!compressedOk || !outFile.exists() || outFile.length() <= 0L) {
            outFile.delete()
            throw IllegalStateException("Could not save output image file. Check available storage and retry.")
        }
        outFile
    }

    /**
     * Persists a local re-editable snapshot in app-private filesDir so its file path
     * can be recorded in the local Room database for the 'Recent Processed' strip.
     */
    suspend fun saveRecentCutoutSnapshot(
        context: Context,
        bitmap: Bitmap,
        asPng: Boolean = true,
    ): File = withContext(Dispatchers.IO) {
        val recentDir = FileExportHelper.getRecentCutoutsDir(context)
        val ext = if (asPng) "png" else "jpg"
        val outFile = File(recentDir, "pg_recent_${System.currentTimeMillis()}.$ext")
        val maxDim = 640
        val scale = min(1f, maxDim.toFloat() / max(1, max(bitmap.width, bitmap.height)).toFloat())
        val targetW = max(1, (bitmap.width * scale).roundToInt())
        val targetH = max(1, (bitmap.height * scale).roundToInt())
        val scaled = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        FileOutputStream(outFile).use { out ->
            val fmt = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            scaled.compress(fmt, 92, out)
        }
        if (scaled !== bitmap) scaled.recycle()
        outFile
    }

    fun loadRecentPgThumbnails(context: Context): List<File> {
        val dir = FileExportHelper.getRecentCutoutsDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0 }
            ?.sortedByDescending { it.lastModified() }
            ?.take(8)
            ?: emptyList()
    }

    /**
     * Cleans up stale temporary PG Remover camera captures and prior export temp files
     * while preserving [keepFile] so an immediate Share intent continues working cleanly.
     */
    fun cleanupStalePgTempFiles(context: Context, keepFile: File? = null) {
        runCatching {
            val cacheDir = File(context.cacheDir, "everytool_temp")
            if (!cacheDir.exists()) return
            cacheDir.listFiles()?.forEach { f ->
                val isPgTemp = f.name.startsWith("pg_cam_") ||
                    f.name.startsWith("pg_remover_") ||
                    f.name.startsWith("pg_hd_")
                if (isPgTemp && f.absolutePath != keepFile?.absolutePath) {
                    f.delete()
                }
            }
        }
    }

    suspend fun processImageUtility(
        context: Context,
        uris: List<Uri>,
        toolId: String,
        quality: Int = 80,
        targetFormat: String = "JPG",
        resizePercent: Int = 75,
        aspectRatio: String = "1:1",
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        photoFilter: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
        rotationDeg: Int = 0,
        flipHorizontal: Boolean = false,
        overlayText: String = "",
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): ImageUtilityResult = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Select at least one image." }
        val beforeBytes = uris.sumOf { FileExportHelper.getFileSizeBytes(context, it) }
        onProgress(0.25f, "Decoding image locally…")

        if (toolId == "image_metadata_viewer") {
            val uri = uris.first()
            val bmp = decodeWorkingBitmap(context, uri, 1200)
            val name = FileExportHelper.getDisplayName(context, uri)
            val mime = context.contentResolver.getType(uri) ?: "image/*"
            val report = buildString {
                appendLine("File Name: $name")
                appendLine("File Size: ${FileExportHelper.formatFileSize(beforeBytes)}")
                appendLine("MIME Type: $mime")
                appendLine("Decoded Dimensions: ${bmp.width} × ${bmp.height} px")
                appendLine("Color Config: ${bmp.config?.name ?: "ARGB_8888"}")
                appendLine("Has Alpha Channel: ${bmp.hasAlpha()}")
                appendLine("Storage Location: Local Device Only (Zero Cloud Upload)")
            }
            onProgress(1f, "Inspected")
            return@withContext ImageUtilityResult(
                outputFile = null,
                previewBitmap = bmp,
                mimeType = mime,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = beforeBytes,
                summary = report.trim(),
            )
        }

        if (toolId == "image_collage_maker") {
            onProgress(0.5f, "Arranging studio collage grid…")
            val bitmaps = uris.take(4).map { decodeWorkingBitmap(context, it, 900) }
            val canvasSize = 1200
            val pad = 18
            val collage = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(collage)
            canvas.drawColor(Color.parseColor("#0E1117"))

            val count = bitmaps.size
            if (count == 1) {
                drawCenterCropInRect(canvas, bitmaps[0], Rect(pad, pad, canvasSize - pad, canvasSize - pad))
            } else if (count == 2) {
                val half = (canvasSize - pad * 3) / 2
                drawCenterCropInRect(canvas, bitmaps[0], Rect(pad, pad, pad + half, canvasSize - pad))
                drawCenterCropInRect(canvas, bitmaps[1], Rect(pad * 2 + half, pad, canvasSize - pad, canvasSize - pad))
            } else {
                val cell = (canvasSize - pad * 3) / 2
                val rects = listOf(
                    Rect(pad, pad, pad + cell, pad + cell),
                    Rect(pad * 2 + cell, pad, canvasSize - pad, pad + cell),
                    Rect(pad, pad * 2 + cell, pad + cell, canvasSize - pad),
                    Rect(pad * 2 + cell, pad * 2 + cell, canvasSize - pad, canvasSize - pad),
                )
                bitmaps.forEachIndexed { idx, bmp ->
                    drawCenterCropInRect(canvas, bmp, rects[idx])
                }
            }
            bitmaps.forEach { it.recycle() }
            val outFile = FileExportHelper.createTempFile(context, "everytool_collage", "jpg")
            FileOutputStream(outFile).use { collage.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            onProgress(1f, "Done")
            return@withContext ImageUtilityResult(
                outputFile = outFile,
                previewBitmap = collage,
                mimeType = "image/jpeg",
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                summary = "Created ${count}-photo grid collage (${collage.width}×${collage.height}, ${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        }

        if (toolId == "id_card_a4_combiner") {
            onProgress(0.45f, "Building ID Card Front + Back 1-Page Print Sheet…")
            val bitmaps = uris.take(2).map { decodeWorkingBitmap(context, it, 1200) }
            val sheetW = 1240
            val sheetH = 1754 // A4 150-DPI fast print ratio
            val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheet)
            canvas.drawColor(Color.WHITE)

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }

            val titleLabel = overlayText.ifBlank { "ID CARD VERIFICATION SHEET (FRONT & BACK)" }
            canvas.drawText(titleLabel, sheetW / 2f, 88f, headerPaint)
            canvas.drawText("Print-Ready A4 Alignment • 100% On-Device Processed", sheetW / 2f, 122f, subPaint)

            val cardW = 860
            val cardH = 540
            val left = (sheetW - cardW) / 2
            val frontTop = 190
            val backTop = 860

            val frontRect = Rect(left, frontTop, left + cardW, frontTop + cardH)
            val backRect = Rect(left, backTop, left + cardW, backTop + cardH)

            canvas.drawText("FRONT SIDE", sheetW / 2f, frontTop - 16f, subPaint)
            drawCenterCropInRect(canvas, bitmaps[0], frontRect)
            canvas.drawRect(RectF(frontRect), borderPaint)

            canvas.drawText("BACK SIDE", sheetW / 2f, backTop - 16f, subPaint)
            val secondBmp = if (bitmaps.size > 1) bitmaps[1] else bitmaps[0]
            drawCenterCropInRect(canvas, secondBmp, backRect)
            canvas.drawRect(RectF(backRect), borderPaint)

            val footerY = sheetH - 90f
            canvas.drawText("Self-Attested Signature: _______________________________     Date: ____/____/2026", sheetW / 2f, footerY, subPaint)

            bitmaps.forEach { it.recycle() }
            val outFile = FileExportHelper.createTempFile(context, "everytool_id_sheet", "jpg")
            FileOutputStream(outFile).use { sheet.compress(Bitmap.CompressFormat.JPEG, 94, it) }
            onProgress(1f, "Done")
            return@withContext ImageUtilityResult(
                outputFile = outFile,
                previewBitmap = sheet,
                mimeType = "image/jpeg",
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                summary = "Created A4 ID Card Front + Back print sheet (${sheet.width}×${sheet.height} px · ${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        }

        var working = decodeWorkingBitmap(context, uris.first(), 1600)
        onProgress(0.55f, "Processing image on-device…")

        when (toolId) {
            "image_resizer" -> {
                val scale = resizePercent.coerceIn(15, 100) / 100f
                val nw = max(32, (working.width * scale).roundToInt())
                val nh = max(32, (working.height * scale).roundToInt())
                working = Bitmap.createScaledBitmap(working, nw, nh, true).also { working.recycle() }
            }
            "image_cropper" -> {
                working = cropToAspectRatio(working, aspectRatio).also { if (it !== working) working.recycle() }
            }
            "image_editor" -> {
                val edited = PhotoFilterEngine.applyToBitmap(
                    source = working,
                    preset = photoFilter,
                    brightness = brightness,
                    contrast = contrast,
                    saturation = saturation,
                )
                working.recycle()
                working = edited
                if (rotationDeg % 360 != 0 || flipHorizontal) {
                    val m = Matrix().apply {
                        if (flipHorizontal) postScale(-1f, 1f, working.width / 2f, working.height / 2f)
                        if (rotationDeg % 360 != 0) postRotate(rotationDeg.toFloat())
                    }
                    working = Bitmap.createBitmap(working, 0, 0, working.width, working.height, m, true).also { working.recycle() }
                }
            }
            "photo_name_date_stamper" -> {
                val copy = working.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(copy)
                val rawParts = overlayText.split("|").map { it.trim() }
                val candidateName = rawParts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "CANDIDATE NAME"
                val dopDate = rawParts.getOrNull(1)?.takeIf { it.isNotBlank() }
                    ?: java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(java.util.Date())
                val slateH = (copy.height * 0.19f).coerceIn(68f, 180f)
                val slateTop = copy.height - slateH

                val whiteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, copy.width * 0.006f)
                }
                canvas.drawRect(0f, slateTop, copy.width.toFloat(), copy.height.toFloat(), whiteBg)
                canvas.drawLine(0f, slateTop, copy.width.toFloat(), slateTop, borderPaint)
                canvas.drawRect(
                    borderPaint.strokeWidth / 2f,
                    borderPaint.strokeWidth / 2f,
                    copy.width - borderPaint.strokeWidth / 2f,
                    copy.height - borderPaint.strokeWidth / 2f,
                    borderPaint,
                )

                val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = (slateH * 0.34f).coerceIn(18f, 52f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = (slateH * 0.29f).coerceIn(16f, 44f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(candidateName.uppercase(), copy.width / 2f, slateTop + slateH * 0.44f, namePaint)
                canvas.drawText("DOP: $dopDate", copy.width / 2f, slateTop + slateH * 0.84f, datePaint)
                working.recycle()
                working = copy
            }
            "add_text_to_image", "image_watermark" -> {
                val copy = working.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(copy)
                val label = overlayText.ifBlank { if (toolId == "image_watermark") "EveryTool • Minesaf.in" else "EveryTool Studio" }
                if (toolId == "image_watermark") {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(115, 255, 255, 255)
                        textSize = (copy.width * 0.065f).coerceIn(24f, 72f)
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.save()
                    canvas.rotate(-28f, copy.width / 2f, copy.height / 2f)
                    canvas.drawText(label, copy.width / 2f, copy.height / 2f, paint)
                    canvas.restore()
                } else {
                    val barH = (copy.height * 0.14f).coerceIn(56f, 140f)
                    val bg = Paint().apply { color = Color.argb(175, 14, 17, 23) }
                    canvas.drawRect(0f, copy.height - barH, copy.width.toFloat(), copy.height.toFloat(), bg)
                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = (barH * 0.42f).coerceIn(22f, 54f)
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(label, copy.width / 2f, copy.height - barH * 0.35f, txt)
                }
                working.recycle()
                working = copy
            }
        }

        val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        val (ext, mime, fmt) = when (if (toolId in setOf("image_converter", "image_format_converter")) targetFormat.uppercase() else "JPG") {
            "PNG" -> Triple("png", "image/png", Bitmap.CompressFormat.PNG)
            "WEBP" -> Triple("webp", "image/webp", webpFormat)
            else -> Triple("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG)
        }

        val outFile = FileExportHelper.createTempFile(context, "everytool_${toolId}", ext)
        FileOutputStream(outFile).use { out ->
            working.compress(fmt, quality.coerceIn(25, 100), out)
        }
        val afterBytes = outFile.length()
        val savedPct = if (beforeBytes > 0) (((beforeBytes - afterBytes).toDouble() / beforeBytes) * 100).roundToInt() else 0
        onProgress(1f, "Done")
        ImageUtilityResult(
            outputFile = outFile,
            previewBitmap = working,
            mimeType = mime,
            beforeSizeBytes = beforeBytes,
            afterSizeBytes = afterBytes,
            summary = buildString {
                append("${working.width}×${working.height} ${ext.uppercase()}  •  ${FileExportHelper.formatFileSize(beforeBytes)} → ${FileExportHelper.formatFileSize(afterBytes)}")
                if (savedPct > 0) append(" (Saved $savedPct%)")
            },
        )
    }

    private fun minColorDistance(color: Int, anchors: IntArray): Float {
        var best = Float.MAX_VALUE
        for (a in anchors) {
            val d = perceptualDistance(color, a)
            if (d < best) best = d
        }
        return best
    }

    private fun perceptualDistance(c1: Int, c2: Int): Float {
        val dr = Color.red(c1) - Color.red(c2)
        val dg = Color.green(c1) - Color.green(c2)
        val db = Color.blue(c1) - Color.blue(c2)
        return sqrt((2 * dr * dr + 4 * dg * dg + 3 * db * db) / 9.0).toFloat()
    }

    private fun smoothAlphaPass(alpha: IntArray, w: Int, h: Int): IntArray {
        val out = alpha.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = alpha[idx]
                // Only smooth boundary pixels so solid interior/exterior stay razor sharp
                if (c in 1..254 ||
                    abs(c - alpha[idx - 1]) > 40 ||
                    abs(c - alpha[idx + 1]) > 40 ||
                    abs(c - alpha[idx - w]) > 40 ||
                    abs(c - alpha[idx + w]) > 40
                ) {
                    val sum = alpha[idx - w - 1] + alpha[idx - w] * 2 + alpha[idx - w + 1] +
                        alpha[idx - 1] * 2 + c * 4 + alpha[idx + 1] * 2 +
                        alpha[idx + w - 1] + alpha[idx + w] * 2 + alpha[idx + w + 1]
                    out[idx] = (sum / 16).coerceIn(0, 255)
                }
            }
        }
        return out
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, destW: Int, destH: Int) {
        drawCenterCropInRect(canvas, src, Rect(0, 0, destW, destH))
    }

    private fun drawCenterCropInRect(canvas: Canvas, src: Bitmap, dst: Rect) {
        val dstRatio = dst.width().toFloat() / max(1, dst.height()).toFloat()
        val srcRatio = src.width.toFloat() / max(1, src.height).toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).roundToInt()
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).roundToInt()
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun cropToAspectRatio(src: Bitmap, ratio: String): Bitmap {
        val target = when (ratio) {
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            "3:4" -> 3f / 4f
            "9:16" -> 9f / 16f
            else -> return src
        }
        val cur = src.width.toFloat() / max(1, src.height).toFloat()
        return if (cur > target) {
            val nw = max(1, (src.height * target).roundToInt())
            Bitmap.createBitmap(src, (src.width - nw) / 2, 0, nw, src.height)
        } else {
            val nh = max(1, (src.width / target).roundToInt())
            Bitmap.createBitmap(src, 0, (src.height - nh) / 2, src.width, nh)
        }
    }
}
