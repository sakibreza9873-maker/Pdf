package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    GRAYSCALE("Grayscale"),
    SEPIA("Sepia"),
    WARM("Warm"),
    COOL("Cool"),
    VIVID("Vivid"),
}

/**
 * Pure-Kotlin 4x5 RGBA ColorMatrix builder and Android Bitmap filter engine
 * for instant Compose preview rendering and full-resolution export baking.
 */
object PhotoFilterEngine {

    /**
     * Builds a 20-element row-major 4x5 RGBA color matrix combining [preset],
     * [brightness] (-0.5f..0.5f), [contrast] (0.4f..2.0f), and [saturation] (0f..2.0f).
     */
    fun buildColorMatrixValues(
        preset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
    ): FloatArray {
        var result = identityMatrix()

        // 1. Saturation adjustment (standard Rec.709 / Android ColorMatrix luminance weights)
        val sat = saturation.coerceIn(0f, 2f)
        if (sat != 1f) {
            result = multiplyMatrices(saturationMatrix(sat), result)
        }

        // 2. Preset color grade
        val presetMatrix = presetMatrixFor(preset)
        if (presetMatrix != null) {
            result = multiplyMatrices(presetMatrix, result)
        }

        // 3. Contrast & Brightness adjustment
        val c = contrast.coerceIn(0.4f, 2.0f)
        val b = brightness.coerceIn(-0.5f, 0.5f) * 160f
        if (c != 1f || b != 0f) {
            val t = (-0.5f * c + 0.5f) * 255f + b
            val cbMatrix = floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
            result = multiplyMatrices(cbMatrix, result)
        }

        return result
    }

    fun hasAdjustments(
        preset: PhotoFilterPreset,
        brightness: Float,
        contrast: Float = 1f,
        saturation: Float = 1f,
    ): Boolean = preset != PhotoFilterPreset.ORIGINAL ||
        kotlin.math.abs(brightness) >= 0.005f ||
        kotlin.math.abs(contrast - 1f) >= 0.005f ||
        kotlin.math.abs(saturation - 1f) >= 0.005f

    /**
     * Applies the color filter & tonal adjustments to [source] and returns a new ARGB_8888 Bitmap.
     * Caller owns recycling the returned bitmap when appropriate.
     */
    fun applyToBitmap(
        source: Bitmap,
        preset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
    ): Bitmap {
        val values = buildColorMatrixValues(
            preset = preset,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
        )
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(values))
        }
        Canvas(out).drawBitmap(source, 0f, 0f, paint)
        return out
    }

    /**
     * Applies a 4x5 color matrix to an individual (r, g, b) pixel (0..255) for pure-JVM testing.
     */
    internal fun transformRgb(r: Int, g: Int, b: Int, m: FloatArray): Triple<Int, Int, Int> {
        val nr = (m[0] * r + m[1] * g + m[2] * b + m[4]).toInt().coerceIn(0, 255)
        val ng = (m[5] * r + m[6] * g + m[7] * b + m[9]).toInt().coerceIn(0, 255)
        val nb = (m[10] * r + m[11] * g + m[12] * b + m[14]).toInt().coerceIn(0, 255)
        return Triple(nr, ng, nb)
    }

    private fun presetMatrixFor(preset: PhotoFilterPreset): FloatArray? = when (preset) {
        PhotoFilterPreset.ORIGINAL -> null
        PhotoFilterPreset.GRAYSCALE -> floatArrayOf(
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        PhotoFilterPreset.SEPIA -> floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        PhotoFilterPreset.WARM -> floatArrayOf(
            1.10f, 0.04f, 0f, 0f, 8f,
            0f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 0.88f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        )
        PhotoFilterPreset.COOL -> floatArrayOf(
            0.90f, 0f, 0f, 0f, -6f,
            0f, 1.01f, 0.03f, 0f, 2f,
            0f, 0.04f, 1.14f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
        )
        PhotoFilterPreset.VIVID -> multiplyMatrices(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, -12f,
                0f, 1.12f, 0f, 0f, -12f,
                0f, 0f, 1.12f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f,
            ),
            saturationMatrix(1.32f),
        )
    }

    private fun saturationMatrix(sat: Float): FloatArray {
        val invSat = 1f - sat
        val r = 0.213f * invSat
        val g = 0.715f * invSat
        val b = 0.072f * invSat
        return floatArrayOf(
            r + sat, g, b, 0f, 0f,
            r, g + sat, b, 0f, 0f,
            r, g, b + sat, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun identityMatrix(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    /**
     * Composes [post] * [pre] in 4x5 RGBA affine color matrix space (matching Android ColorMatrix.postConcat).
     */
    internal fun multiplyMatrices(post: FloatArray, pre: FloatArray): FloatArray {
        val out = FloatArray(20)
        for (row in 0 until 4) {
            val r = row * 5
            for (col in 0 until 4) {
                out[r + col] =
                    post[r + 0] * pre[0 + col] +
                    post[r + 1] * pre[5 + col] +
                    post[r + 2] * pre[10 + col] +
                    post[r + 3] * pre[15 + col]
            }
            out[r + 4] =
                post[r + 0] * pre[4] +
                post[r + 1] * pre[9] +
                post[r + 2] * pre[14] +
                post[r + 3] * pre[19] +
                post[r + 4]
        }
        return out
    }
}
