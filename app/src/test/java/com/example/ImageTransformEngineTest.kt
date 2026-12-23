package com.example

import com.example.engine.CropAspectPreset
import com.example.engine.ImageTransformEngine
import com.example.engine.NormalizedCropRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageTransformEngineTest {

    @Test
    fun normalizeRotationMapsPositiveAndNegativeAnglesCleanly() {
        assertEquals(0, ImageTransformEngine.normalizeRotation(0))
        assertEquals(90, ImageTransformEngine.normalizeRotation(90))
        assertEquals(180, ImageTransformEngine.normalizeRotation(180))
        assertEquals(270, ImageTransformEngine.normalizeRotation(270))
        assertEquals(270, ImageTransformEngine.normalizeRotation(-90))
        assertEquals(0, ImageTransformEngine.normalizeRotation(360))
        assertEquals(90, ImageTransformEngine.normalizeRotation(450))
    }

    @Test
    fun rotatedDimensionsSwapOnQuarterTurns() {
        assertEquals(1600 to 900, ImageTransformEngine.rotatedDimensions(1600, 900, 0))
        assertEquals(900 to 1600, ImageTransformEngine.rotatedDimensions(1600, 900, 90))
        assertEquals(1600 to 900, ImageTransformEngine.rotatedDimensions(1600, 900, 180))
        assertEquals(900 to 1600, ImageTransformEngine.rotatedDimensions(1600, 900, 270))
    }

    @Test
    fun squareAspectCropOnLandscapeCentersToSquarePixels() {
        val rect = ImageTransformEngine.computeAspectCropRect(1600, 800, CropAspectPreset.SQUARE.ratio!!)
        assertEquals(0.25f, rect.left, 0.001f)
        assertEquals(0.75f, rect.right, 0.001f)
        assertEquals(0f, rect.top, 0.001f)
        assertEquals(1f, rect.bottom, 0.001f)

        val (outW, outH) = ImageTransformEngine.computeOutputDimensions(1600, 800, 0, rect)
        assertEquals(800, outW)
        assertEquals(800, outH)
    }

    @Test
    fun rotationPlusCropComputesAccurateOutputDimensions() {
        // 1600x800 rotated 90deg -> 800x1600, then cropped to 4:3 (800x600)
        val (rotW, rotH) = ImageTransformEngine.rotatedDimensions(1600, 800, 90)
        val crop = ImageTransformEngine.computeAspectCropRect(rotW, rotH, CropAspectPreset.RATIO_4_3.ratio!!)
        val (outW, outH) = ImageTransformEngine.computeOutputDimensions(1600, 800, 90, crop)
        assertEquals(800, outW)
        assertEquals(600, outH)
    }

    @Test
    fun moveCropRectClampsWithinBoundsWithoutChangingSize() {
        val initial = NormalizedCropRect(0.2f, 0.2f, 0.7f, 0.6f)
        val movedPastRight = ImageTransformEngine.moveCropRect(initial, dx = 0.8f, dy = -0.5f)
        assertEquals(0.5f, movedPastRight.left, 0.001f)
        assertEquals(1.0f, movedPastRight.right, 0.001f)
        assertEquals(0.0f, movedPastRight.top, 0.001f)
        assertEquals(0.4f, movedPastRight.bottom, 0.001f)
    }

    @Test
    fun cornerResizeMaintainsLockedAspectAndMinimumSize() {
        val imageAspect = 2f // e.g. 1600x800
        val squareRect = ImageTransformEngine.computeAspectCropRect(1600, 800, 1f)
        val shrunk = ImageTransformEngine.resizeCropRectByCorner(
            rect = squareRect,
            cornerIndex = 3, // bottom-right
            dx = -0.2f,
            dy = -0.05f,
            lockedRatio = 1f,
            imageAspect = imageAspect,
        )
        val px = ImageTransformEngine.computePixelCropRect(1600, 800, shrunk)
        assertTrue("Locked 1:1 resize should keep width ≈ height (${px[2]} vs ${px[3]})", kotlin.math.abs(px[2] - px[3]) <= 2)
        assertTrue("Width must respect minimum fraction", shrunk.width >= ImageTransformEngine.MIN_CROP_FRACTION - 0.01f)
    }

    @Test
    fun hasTransformDetectsOrientationAndCropChanges() {
        assertFalse(ImageTransformEngine.hasTransform(0, false, NormalizedCropRect()))
        assertTrue(ImageTransformEngine.hasTransform(90, false, NormalizedCropRect()))
        assertTrue(ImageTransformEngine.hasTransform(0, true, NormalizedCropRect()))
        assertTrue(ImageTransformEngine.hasTransform(0, false, NormalizedCropRect(0.1f, 0.1f, 0.9f, 0.9f)))
    }
}
