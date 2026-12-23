package com.example

import com.example.engine.PhotoFilterEngine
import com.example.engine.PhotoFilterPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoFilterEngineTest {

    @Test
    fun originalWithNeutralSettingsLeavesPixelsUnchanged() {
        val matrix = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.ORIGINAL,
            brightness = 0f,
            contrast = 1f,
            saturation = 1f,
        )
        val (r, g, b) = PhotoFilterEngine.transformRgb(180, 95, 42, matrix)
        assertEquals(180, r)
        assertEquals(95, g)
        assertEquals(42, b)
        assertFalse(PhotoFilterEngine.hasAdjustments(PhotoFilterPreset.ORIGINAL, 0f))
    }

    @Test
    fun grayscaleMapsAnyColorToEqualChannels() {
        val matrix = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.GRAYSCALE,
            brightness = 0f,
        )
        val (r, g, b) = PhotoFilterEngine.transformRgb(220, 80, 30, matrix)
        assertEquals(r, g)
        assertEquals(g, b)
        assertTrue("Expected luminance around 116, got $r", r in 112..120)
        assertTrue(PhotoFilterEngine.hasAdjustments(PhotoFilterPreset.GRAYSCALE, 0f))
    }

    @Test
    fun sepiaProducesWarmAmberTone() {
        val matrix = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.SEPIA,
            brightness = 0f,
        )
        val (r, g, b) = PhotoFilterEngine.transformRgb(120, 120, 120, matrix)
        assertTrue("Sepia should have R > G > B, got ($r, $g, $b)", r > g && g > b)
    }

    @Test
    fun brightnessShiftsLuminanceUpAndDownAndClamps() {
        val brighter = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.ORIGINAL,
            brightness = 0.25f,
        )
        val darker = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.ORIGINAL,
            brightness = -0.25f,
        )
        val (br, bg, bb) = PhotoFilterEngine.transformRgb(100, 100, 100, brighter)
        val (dr, dg, db) = PhotoFilterEngine.transformRgb(100, 100, 100, darker)

        assertTrue("Brighter should increase RGB, got ($br, $bg, $bb)", br > 130 && bg > 130 && bb > 130)
        assertTrue("Darker should decrease RGB, got ($dr, $dg, $db)", dr < 70 && dg < 70 && db < 70)

        val (clampedR, _, _) = PhotoFilterEngine.transformRgb(250, 250, 250, brighter)
        val (clampedDarkR, _, _) = PhotoFilterEngine.transformRgb(5, 5, 5, darker)
        assertEquals(255, clampedR)
        assertEquals(0, clampedDarkR)
        assertTrue(PhotoFilterEngine.hasAdjustments(PhotoFilterPreset.ORIGINAL, 0.25f))
    }

    @Test
    fun grayscaleCombinedWithBrightnessStaysNeutralAndBrighter() {
        val baseGray = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.GRAYSCALE,
            brightness = 0f,
        )
        val brightGray = PhotoFilterEngine.buildColorMatrixValues(
            preset = PhotoFilterPreset.GRAYSCALE,
            brightness = 0.30f,
        )
        val (baseR, _, _) = PhotoFilterEngine.transformRgb(150, 60, 200, baseGray)
        val (r, g, b) = PhotoFilterEngine.transformRgb(150, 60, 200, brightGray)

        assertEquals(r, g)
        assertEquals(g, b)
        assertTrue("Combined grayscale + brightness should brighten output ($r > $baseR)", r > baseR + 30)
    }
}
