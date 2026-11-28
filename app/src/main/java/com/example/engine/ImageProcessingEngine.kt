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
    SOLID_COLOR,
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
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val rawW = bounds.outWidth.coerceAtLeast(1)
            val rawH = bounds.outHeight.coerceAtLeast(1)
            val orientation = readExifOrientation(context, uri)
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE
            ) {
                rawH to rawW
            } else {
                rawW to rawH
            }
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

    suspend fun decodeWorkingBitmap(context: Context, uri: Uri, maxDim: Int = 960): Bitmap =
        withContext(Dispatchers.IO) {
            RuntimeSafetyGuard.validateUriReadable(context, uri)
            val effectiveMaxDim = if (maxDim >= 2000) {
                if (RuntimeSafetyGuard.isLowMemoryTier(context)) 1600 else maxDim.coerceAtMost(2400)
            } else {
                RuntimeSafetyGuard.recommendedPreviewMaxDim(context, maxDim)
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("Unsupported or corrupted image file.")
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
                }
                return context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: throw IllegalStateException("Could not decode image.")
            }

            val rawDecoded = try {
                decodeAttempt(sample, Bitmap.Config.ARGB_8888)
            } catch (_: OutOfMemoryError) {
                System.gc()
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

            val scale = min(1f, effectiveMaxDim.toFloat() / max(decoded.width, decoded.height).toFloat())
            try {
                if (scale < 0.99f) {
                    val w = max(1, (decoded.width * scale).roundToInt())
                    val h = max(1, (decoded.height * scale).roundToInt())
                    Bitmap.createScaledBitmap(decoded, w, h, true).also { decoded.recycle() }
                } else if (decoded.config != Bitmap.Config.ARGB_8888) {
                    decoded.copy(Bitmap.Config.ARGB_8888, false).also { decoded.recycle() }
                } else {
                    decoded
                }
            } catch (_: OutOfMemoryError) {
                decoded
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
     * Real on-device edge-aware subject segmentation & background matte generator for PG Remover.
     * Samples multi-cluster perimeter background colors (avoiding bottom-center subject bias),
     * respects pre-existing alpha transparency, flood-fills connected backdrop regions + clean
     * enclosed backdrop pockets with gradient stopping & an over-removal safety fallback,
     * cleans stray speckles, and refines anti-aliased edges strictly offline.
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
        val w = source.width
        val h = source.height
        val total = w * h
        val pixels = IntArray(total)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        onProgress(0.20f, "Analyzing perimeter backdrop colors…")
        var preTransparentCount = 0
        for (i in 0 until total) {
            if (Color.alpha(pixels[i]) < 128) preTransparentCount++
        }

        // Sample perimeter colors (full top, upper 82% of left/right, outer 18% of bottom corners)
        val borderSamples = mutableListOf<Int>()
        val stepX = max(1, w / 32)
        val stepY = max(1, h / 32)
        val sideMaxY = max(1, (h * 0.82f).roundToInt())
        val cornerSpanX = max(1, (w * 0.18f).roundToInt())

        fun addOpaqueSample(c: Int) {
            if (Color.alpha(c) >= 128) borderSamples.add(c)
        }

        for (x in 0 until w step stepX) {
            addOpaqueSample(pixels[x])
            if (x <= cornerSpanX || x >= w - 1 - cornerSpanX) {
                addOpaqueSample(pixels[(h - 1) * w + x])
            }
        }
        for (y in 0 until sideMaxY step stepY) {
            addOpaqueSample(pixels[y * w])
            addOpaqueSample(pixels[y * w + (w - 1)])
        }

        val anchors = buildBackdropAnchors(pixels, w, h, borderSamples)

        onProgress(0.44f, "Detecting subject contour & removing background…")
        var isBg = floodFillBackdrop(
            pixels = pixels,
            w = w,
            h = h,
            anchors = anchors,
            sensitivity = sensitivity,
        )

        // Over-removal guard: if >92% of opaque pixels were erased, retry once with tighter tolerance
        val opaqueTotal = max(1, total - preTransparentCount)
        var removedOpaque = 0
        for (i in 0 until total) {
            if (isBg[i] && Color.alpha(pixels[i]) >= 128) removedOpaque++
        }
        if (removedOpaque > opaqueTotal * 0.92f && sensitivity > 0.14f) {
            onProgress(0.60f, "Protecting subject details & recalibrating mask…")
            isBg = floodFillBackdrop(
                pixels = pixels,
                w = w,
                h = h,
                anchors = anchors,
                sensitivity = (sensitivity * 0.45f).coerceAtLeast(0.10f),
            )
        } else if (removedOpaque > opaqueTotal * 0.12f) {
            // Detect clean enclosed interior background pockets (e.g. between arm & torso)
            onProgress(0.64f, "Cleaning enclosed background pockets…")
            val pocketThreshold = (20f + sensitivity.coerceIn(0.05f, 0.95f) * 42f)
            val primaryAnchor = anchors.first()
            for (y in 2 until h - 2) {
                val row = y * w
                for (x in 2 until w - 2) {
                    val idx = row + x
                    if (!isBg[idx]) {
                        val c = pixels[idx]
                        if (Color.alpha(c) >= 128 && perceptualDistance(c, primaryAnchor) <= pocketThreshold) {
                            // Ensure it belongs to a uniform interior region matching the dominant backdrop
                            val similarNeighbors =
                                (if (perceptualDistance(pixels[idx - 1], primaryAnchor) <= pocketThreshold) 1 else 0) +
                                (if (perceptualDistance(pixels[idx + 1], primaryAnchor) <= pocketThreshold) 1 else 0) +
                                (if (perceptualDistance(pixels[idx - w], primaryAnchor) <= pocketThreshold) 1 else 0) +
                                (if (perceptualDistance(pixels[idx + w], primaryAnchor) <= pocketThreshold) 1 else 0)
                            if (similarNeighbors >= 3) {
                                isBg[idx] = true
                            }
                        }
                    }
                }
            }
        }

        onProgress(0.80f, "Refining alpha edges & anti-aliasing…")
        var alpha = IntArray(total) { idx ->
            when {
                Color.alpha(pixels[idx]) < 128 -> 0
                isBg[idx] -> 0
                else -> 255
            }
        }

        // Remove isolated 1-pixel stray speckles and pinholes before anti-aliased smoothing
        alpha = despeckleAlphaPass(alpha, w, h)

        // Subtle fringe softness for pixels right along the contour that partially resemble backdrop
        val fringeThreshold = (48f + sensitivity.coerceIn(0.05f, 0.95f) * 70f)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (alpha[idx] == 255) {
                    val touchesBg = alpha[idx - 1] == 0 || alpha[idx + 1] == 0 ||
                        alpha[idx - w] == 0 || alpha[idx + w] == 0
                    if (touchesBg) {
                        val d = minColorDistance(pixels[idx], anchors)
                        if (d < fringeThreshold) {
                            val ratio = (d / fringeThreshold).coerceIn(0.18f, 1f)
                            alpha[idx] = (ratio * 255f).roundToInt()
                        }
                    }
                }
            }
        }

        // Edge smoothing passes
        repeat(edgeSmooth.coerceIn(0, 4)) {
            alpha = smoothAlphaPass(alpha, w, h)
        }

        onProgress(1f, "Background removed cleanly")
        PgCutoutSession(
            originalBitmap = source,
            alphaMask = alpha,
            width = w,
            height = h,
            sourceUri = sourceUri,
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight,
        )
    }

    private fun buildBackdropAnchors(
        pixels: IntArray,
        w: Int,
        h: Int,
        borderSamples: List<Int>,
    ): IntArray {
        val anchorList = mutableListOf<Int>()
        if (borderSamples.isNotEmpty()) {
            // Quantize into 5-bit RGB buckets to extract up to 5 dominant backdrop tones
            val buckets = HashMap<Int, MutableList<Int>>()
            for (c in borderSamples) {
                val key = ((Color.red(c) shr 3) shl 10) or ((Color.green(c) shr 3) shl 5) or (Color.blue(c) shr 3)
                buckets.getOrPut(key) { mutableListOf() }.add(c)
            }
            val topBuckets = buckets.values.sortedByDescending { it.size }.take(5)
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
        val cornerIndices = intArrayOf(0, w - 1, (h - 1) * w, w * h - 1)
        for (idx in cornerIndices) {
            val c = pixels[idx]
            if (Color.alpha(c) >= 128) anchorList.add(c)
        }
        if (anchorList.isEmpty()) {
            anchorList.add(Color.WHITE)
        }
        return anchorList.toIntArray()
    }

    private fun floodFillBackdrop(
        pixels: IntArray,
        w: Int,
        h: Int,
        anchors: IntArray,
        sensitivity: Float,
    ): BooleanArray {
        val total = w * h
        val threshold = (38f + sensitivity.coerceIn(0.05f, 0.95f) * 114f)
        val localEdgeLimit = 44f
        val visited = BooleanArray(total)
        val isBg = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun enqueueIfBg(idx: Int) {
            if (!visited[idx]) {
                val c = pixels[idx]
                if (Color.alpha(c) < 128 || minColorDistance(c, anchors) <= threshold * 1.15f) {
                    visited[idx] = true
                    isBg[idx] = true
                    queue[tail++] = idx
                }
            }
        }

        for (x in 0 until w) {
            enqueueIfBg(x)
            enqueueIfBg((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueueIfBg(y * w)
            enqueueIfBg(y * w + (w - 1))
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
                            isBg[nIdx] = true
                            queue[tail++] = nIdx
                        } else {
                            val distAnchor = minColorDistance(nc, anchors)
                            val distNeighbor = if (curTransparent) distAnchor else perceptualDistance(curColor, nc)
                            if (distAnchor <= threshold ||
                                (distNeighbor <= localEdgeLimit * 0.45f && distAnchor <= threshold * 1.35f)
                            ) {
                                visited[nIdx] = true
                                isBg[nIdx] = true
                                queue[tail++] = nIdx
                            }
                        }
                    }
                }
            }
        }
        return isBg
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
        aspectRatio: String = "ORIGINAL",
        scalePercent: Int = 100,
        cropZoom: Float = 1f,
        cropOffsetX: Float = 0f,
        cropOffsetY: Float = 0f,
    ): Bitmap {
        val w = original.width
        val h = original.height
        val srcPixels = IntArray(w * h)
        original.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val fgPixels = IntArray(w * h) { idx ->
            val c = srcPixels[idx]
            val a = alphaMask[idx].coerceIn(0, 255)
            Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))
        }
        val fgBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        fgBitmap.setPixels(fgPixels, 0, w, 0, 0, w, h)

        val composed = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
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
        )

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
                composed.recycle()
            }
        }

        val pct = scalePercent.coerceIn(25, 100)
        return if (pct < 100) {
            val nw = max(32, (cropped.width * pct / 100f).roundToInt())
            val nh = max(32, (cropped.height * pct / 100f).roundToInt())
            Bitmap.createScaledBitmap(cropped, nw, nh, true).also { cropped.recycle() }
        } else {
            cropped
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
    ) {
        when (bgMode) {
            PgBackgroundMode.TRANSPARENT -> { /* Leave alpha transparent */ }
            PgBackgroundMode.SOLID_COLOR -> canvas.drawColor(solidColor)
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
        val ext = if (asPng) "png" else "jpg"
        val outFile = FileExportHelper.createTempFile(context, "pg_remover", ext)
        val finalBmp = if (!asPng && whiteBgForJpg) {
            Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888).also { flat ->
                val c = Canvas(flat)
                c.drawColor(Color.WHITE)
                c.drawBitmap(bitmap, 0f, 0f, null)
            }
        } else {
            bitmap
        }
        FileOutputStream(outFile).use { out ->
            val fmt = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            finalBmp.compress(fmt, quality.coerceIn(50, 100), out)
        }
        if (finalBmp !== bitmap) finalBmp.recycle()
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
                val edited = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
                val cm = ColorMatrix().apply { setSaturation(saturation) }
                val c = contrast.coerceIn(0.4f, 2.0f)
                val b = brightness * 100f
                val t = (-0.5f * c + 0.5f) * 255f + b
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
                Canvas(edited).drawBitmap(working, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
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
