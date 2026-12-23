package com.example.engine

import android.graphics.Bitmap
import android.graphics.Matrix
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE("1:1", 1f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f),
    FREE("Free", null),
}

/**
 * Normalized crop rectangle in [0f..1f] coordinates relative to the rotated/flipped image.
 */
data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceIn(0f, 1f)
    val height: Float get() = (bottom - top).coerceIn(0f, 1f)

    val isFullFrame: Boolean
        get() = left <= 0.002f && top <= 0.002f && right >= 0.998f && bottom >= 0.998f
}

/**
 * Pure-Kotlin geometry calculations and Android Bitmap rotation, flip, and crop engine
 * for non-destructive pre-compression editing.
 */
object ImageTransformEngine {

    const val MIN_CROP_FRACTION = 0.15f

    fun normalizeRotation(degrees: Int): Int {
        val mod = ((degrees % 360) + 360) % 360
        return when {
            mod in 45..134 -> 90
            mod in 135..224 -> 180
            mod in 225..314 -> 270
            else -> 0
        }
    }

    fun rotatedDimensions(srcWidth: Int, srcHeight: Int, rotationDegrees: Int): Pair<Int, Int> {
        val norm = normalizeRotation(rotationDegrees)
        return if (norm == 90 || norm == 270) {
            srcHeight to srcWidth
        } else {
            srcWidth to srcHeight
        }
    }

    fun hasTransform(
        rotationDegrees: Int,
        flipHorizontal: Boolean,
        cropRect: NormalizedCropRect,
    ): Boolean = normalizeRotation(rotationDegrees) != 0 || flipHorizontal || !cropRect.isFullFrame

    /**
     * Computes the largest centered [NormalizedCropRect] matching [targetRatio] (width / height)
     * inside an image of size [imageWidth] x [imageHeight].
     */
    fun computeAspectCropRect(
        imageWidth: Int,
        imageHeight: Int,
        targetRatio: Float,
    ): NormalizedCropRect {
        if (imageWidth <= 0 || imageHeight <= 0 || targetRatio <= 0f) return NormalizedCropRect()
        val imgRatio = imageWidth.toFloat() / imageHeight.toFloat()
        return if (imgRatio > targetRatio) {
            // Image is wider than target -> fit height, crop left/right symmetrically
            val normW = (targetRatio / imgRatio).coerceIn(MIN_CROP_FRACTION, 1f)
            val marginX = (1f - normW) / 2f
            NormalizedCropRect(
                left = marginX,
                top = 0f,
                right = 1f - marginX,
                bottom = 1f,
            )
        } else {
            // Image is taller than target -> fit width, crop top/bottom symmetrically
            val normH = (imgRatio / targetRatio).coerceIn(MIN_CROP_FRACTION, 1f)
            val marginY = (1f - normH) / 2f
            NormalizedCropRect(
                left = 0f,
                top = marginY,
                right = 1f,
                bottom = 1f - marginY,
            )
        }
    }

    /**
     * Clamps a normalized crop rectangle within [0f..1f] while guaranteeing at least [minSize] width & height.
     */
    fun clampCropRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        minSize: Float = MIN_CROP_FRACTION,
    ): NormalizedCropRect {
        val safeMin = minSize.coerceIn(0.05f, 0.9f)
        var l = left.coerceIn(0f, 1f - safeMin)
        var t = top.coerceIn(0f, 1f - safeMin)
        var r = right.coerceIn(l + safeMin, 1f)
        var b = bottom.coerceIn(t + safeMin, 1f)
        if (r - l < safeMin) {
            l = (r - safeMin).coerceAtLeast(0f)
            r = (l + safeMin).coerceAtMost(1f)
        }
        if (b - t < safeMin) {
            t = (b - safeMin).coerceAtLeast(0f)
            b = (t + safeMin).coerceAtMost(1f)
        }
        return NormalizedCropRect(l, t, r, b)
    }

    /**
     * Moves a crop rectangle by ([dx], [dy]) in normalized coordinates without altering its size.
     */
    fun moveCropRect(rect: NormalizedCropRect, dx: Float, dy: Float): NormalizedCropRect {
        val w = rect.width
        val h = rect.height
        val newLeft = (rect.left + dx).coerceIn(0f, 1f - w)
        val newTop = (rect.top + dy).coerceIn(0f, 1f - h)
        return NormalizedCropRect(
            left = newLeft,
            top = newTop,
            right = (newLeft + w).coerceAtMost(1f),
            bottom = (newTop + h).coerceAtMost(1f),
        )
    }

    /**
     * Resizes a crop rectangle by dragging one corner (0=TL, 1=TR, 2=BL, 3=BR),
     * optionally maintaining [lockedRatio] (width / height in pixels) for an image of aspect [imageAspect].
     */
    fun resizeCropRectByCorner(
        rect: NormalizedCropRect,
        cornerIndex: Int,
        dx: Float,
        dy: Float,
        lockedRatio: Float?,
        imageAspect: Float,
    ): NormalizedCropRect {
        var l = rect.left
        var t = rect.top
        var r = rect.right
        var b = rect.bottom

        when (cornerIndex) {
            0 -> {
                l += dx
                t += dy
            }
            1 -> {
                r += dx
                t += dy
            }
            2 -> {
                l += dx
                b += dy
            }
            else -> {
                r += dx
                b += dy
            }
        }

        if (lockedRatio == null || imageAspect <= 0f) {
            return when (cornerIndex) {
                0 -> clampCropRect(
                    left = l.coerceIn(0f, rect.right - MIN_CROP_FRACTION),
                    top = t.coerceIn(0f, rect.bottom - MIN_CROP_FRACTION),
                    right = rect.right,
                    bottom = rect.bottom,
                )
                1 -> clampCropRect(
                    left = rect.left,
                    top = t.coerceIn(0f, rect.bottom - MIN_CROP_FRACTION),
                    right = r.coerceIn(rect.left + MIN_CROP_FRACTION, 1f),
                    bottom = rect.bottom,
                )
                2 -> clampCropRect(
                    left = l.coerceIn(0f, rect.right - MIN_CROP_FRACTION),
                    top = rect.top,
                    right = rect.right,
                    bottom = b.coerceIn(rect.top + MIN_CROP_FRACTION, 1f),
                )
                else -> clampCropRect(
                    left = rect.left,
                    top = rect.top,
                    right = r.coerceIn(rect.left + MIN_CROP_FRACTION, 1f),
                    bottom = b.coerceIn(rect.top + MIN_CROP_FRACTION, 1f),
                )
            }
        }

        // Aspect-locked resize anchored at the opposite corner
        val anchorX = if (cornerIndex == 0 || cornerIndex == 2) rect.right else rect.left
        val anchorY = if (cornerIndex == 0 || cornerIndex == 1) rect.bottom else rect.top
        val normRatio = lockedRatio / imageAspect // normW / normH

        val maxW = if (cornerIndex == 0 || cornerIndex == 2) anchorX else 1f - anchorX
        val maxH = if (cornerIndex == 0 || cornerIndex == 1) anchorY else 1f - anchorY

        val proposedW = if (cornerIndex == 0 || cornerIndex == 2) (anchorX - l) else (r - anchorX)
        val proposedH = if (cornerIndex == 0 || cornerIndex == 1) (anchorY - t) else (b - anchorY)

        // Pick dominant drag axis to drive locked aspect smoothly
        var newW: Float
        var newH: Float
        if (abs(dx) >= abs(dy)) {
            newW = proposedW.coerceIn(MIN_CROP_FRACTION, maxW)
            newH = newW / normRatio
            if (newH > maxH) {
                newH = maxH
                newW = newH * normRatio
            }
            if (newH < MIN_CROP_FRACTION) {
                newH = min(MIN_CROP_FRACTION, maxH)
                newW = min(newH * normRatio, maxW)
            }
        } else {
            newH = proposedH.coerceIn(MIN_CROP_FRACTION, maxH)
            newW = newH * normRatio
            if (newW > maxW) {
                newW = maxW
                newH = newW / normRatio
            }
            if (newW < MIN_CROP_FRACTION) {
                newW = min(MIN_CROP_FRACTION, maxW)
                newH = min(newW / normRatio, maxH)
            }
        }

        val finalL = if (cornerIndex == 0 || cornerIndex == 2) anchorX - newW else anchorX
        val finalR = if (cornerIndex == 0 || cornerIndex == 2) anchorX else anchorX + newW
        val finalT = if (cornerIndex == 0 || cornerIndex == 1) anchorY - newH else anchorY
        val finalB = if (cornerIndex == 0 || cornerIndex == 1) anchorY else anchorY + newH

        return NormalizedCropRect(
            left = finalL.coerceIn(0f, 1f),
            top = finalT.coerceIn(0f, 1f),
            right = finalR.coerceIn(0f, 1f),
            bottom = finalB.coerceIn(0f, 1f),
        )
    }

    /**
     * Converts [cropRect] into safe pixel coordinates [x, y, width, height] for a rotated image.
     */
    fun computePixelCropRect(
        rotWidth: Int,
        rotHeight: Int,
        cropRect: NormalizedCropRect,
    ): IntArray {
        val safeW = max(1, rotWidth)
        val safeH = max(1, rotHeight)
        val x = (cropRect.left * safeW).roundToInt().coerceIn(0, safeW - 1)
        val y = (cropRect.top * safeH).roundToInt().coerceIn(0, safeH - 1)
        val rightPx = (cropRect.right * safeW).roundToInt().coerceIn(x + 1, safeW)
        val bottomPx = (cropRect.bottom * safeH).roundToInt().coerceIn(y + 1, safeH)
        return intArrayOf(x, y, max(1, rightPx - x), max(1, bottomPx - y))
    }

    fun computeOutputDimensions(
        srcWidth: Int,
        srcHeight: Int,
        rotationDegrees: Int,
        cropRect: NormalizedCropRect,
    ): Pair<Int, Int> {
        if (srcWidth <= 0 || srcHeight <= 0) return 0 to 0
        val (rotW, rotH) = rotatedDimensions(srcWidth, srcHeight, rotationDegrees)
        if (cropRect.isFullFrame) return rotW to rotH
        val px = computePixelCropRect(rotW, rotH, cropRect)
        return px[2] to px[3]
    }

    /**
     * Applies rotation and horizontal flip to [source]. Returns [source] directly if no orientation change is needed.
     */
    fun applyOrientation(
        source: Bitmap,
        rotationDegrees: Int,
        flipHorizontal: Boolean,
    ): Bitmap {
        val normRot = normalizeRotation(rotationDegrees)
        if (normRot == 0 && !flipHorizontal) return source
        val matrix = Matrix().apply {
            if (normRot != 0) postRotate(normRot.toFloat())
            if (flipHorizontal) postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Applies orientation (rotation + horizontal flip) followed by normalized cropping.
     * Returns [source] unchanged if no transform is active; otherwise returns a newly allocated [Bitmap].
     */
    fun applyTransform(
        source: Bitmap,
        rotationDegrees: Int,
        flipHorizontal: Boolean,
        cropRect: NormalizedCropRect,
    ): Bitmap {
        if (!hasTransform(rotationDegrees, flipHorizontal, cropRect)) return source
        val oriented = applyOrientation(source, rotationDegrees, flipHorizontal)
        if (cropRect.isFullFrame) return oriented
        val px = computePixelCropRect(oriented.width, oriented.height, cropRect)
        val cropped = Bitmap.createBitmap(oriented, px[0], px[1], px[2], px[3])
        if (oriented !== source && cropped !== oriented) {
            oriented.recycle()
        }
        return cropped
    }

    /**
     * Scales a bitmap down so its longest edge is at most [maxEdge] for fast preview rendering.
     */
    fun downscaleForPreview(source: Bitmap, maxEdge: Int = 1080): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= maxEdge) return source
        val scale = maxEdge.toFloat() / maxSide.toFloat()
        val w = max(1, (source.width * scale).roundToInt())
        val h = max(1, (source.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }
}
