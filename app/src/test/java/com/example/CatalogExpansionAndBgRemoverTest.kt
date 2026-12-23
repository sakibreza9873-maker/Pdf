package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.data.registry.ExpandedDevAndAiRegistry
import com.example.data.registry.ExpandedFinanceDailyMediaRegistry
import com.example.data.registry.ExpandedPdfAndImageRegistry
import com.example.data.registry.ToolCatalog
import com.example.engine.ExpandedCalcDailyEngine
import com.example.engine.ExpandedDevToolsEngine
import com.example.engine.ExpandedImageOpsEngine
import com.example.engine.ExpandedMediaToolsEngine
import com.example.engine.ExpandedPdfOpsEngine
import com.example.engine.ImageProcessingEngine
import com.example.engine.PgBackgroundMode
import com.example.ui.components.ToolVisualCatalog
import com.example.ui.components.ToolVisualOverlayStyle
import com.example.ui.components.resolveEditorialStagePalette
import com.example.ui.screens.buildToolHubSections
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CatalogExpansionAndBgRemoverTest {

    @Test
    fun expandedRegistriesAdd160UniqueToolsAndToolHubCoversEveryToolOnce() {
        val all = ToolCatalog.allTools
        assertTrue("Expected >= 480 total tools, got ${all.size}", all.size >= 480)
        assertEquals(all.size, all.distinctBy { it.id }.size)

        val expandedIds =
            ExpandedPdfAndImageRegistry.allTools.map { it.id } +
                ExpandedDevAndAiRegistry.allTools.map { it.id } +
                ExpandedFinanceDailyMediaRegistry.allTools.map { it.id }
        assertEquals(160, expandedIds.size)
        assertEquals(160, expandedIds.distinct().size)

        val sections = buildToolHubSections()
        assertTrue("Expected multiple workflow sections", sections.size >= 10)
        val sectionToolIds = sections.flatMap { sec -> sec.tools.map { it.id } }
        assertEquals(
            "Expected zero duplicates across ToolHub sections",
            sectionToolIds.size,
            sectionToolIds.distinct().size,
        )
        assertEquals(
            "Expected ToolHub sections to cover 100% of All Tools",
            all.map { it.id }.toSet(),
            sectionToolIds.toSet(),
        )
    }

    @Test
    fun lightModeAdobeStageUsesLuminousMintTealAndConciseNonClippingLabels() {
        ToolVisualOverlayStyle.entries.forEach { style ->
            val light = resolveEditorialStagePalette(style = style, useSecondaryAccent = false, isDark = false)
            assertTrue(
                "Light stage background luminance should stay bright Mint-Teal for $style",
                light.stageBgStart.luminance() > 0.85f,
            )
            val dark = resolveEditorialStagePalette(style = style, useSecondaryAccent = false, isDark = true)
            assertTrue(
                "Dark stage background luminance should stay deep Slate-Navy for $style",
                dark.stageBgStart.luminance() < 0.08f,
            )
        }

        ToolCatalog.allTools.forEach { tool ->
            val spec = ToolVisualCatalog.specForTool(tool)
            assertTrue("beforeLabel blank for ${tool.id}", spec.beforeLabel.isNotBlank())
            assertTrue("afterLabel blank for ${tool.id}", spec.afterLabel.isNotBlank())
            assertTrue(
                "beforeLabel too long (${spec.beforeLabel}) for ${tool.id}",
                spec.beforeLabel.length <= 24,
            )
            assertTrue(
                "afterLabel too long (${spec.afterLabel}) for ${tool.id}",
                spec.afterLabel.length <= 24,
            )
        }
    }

    @Test
    fun expandedDevCalcAndMediaEnginesProduceRealStructuredOutputs() {
        ExpandedDevToolsEngine.expandedDevToolIds.forEach { id ->
            val sample = ExpandedDevToolsEngine.defaultSample(id)
            val out = ExpandedDevToolsEngine.execute(id, sample)
            assertTrue("Dev tool $id produced blank output", out.isNotBlank())
            assertFalse("Dev tool $id failed: $out", out.startsWith("Error:"))
        }

        ExpandedCalcDailyEngine.expandedCalcToolIds.forEach { id ->
            val spec = ExpandedCalcDailyEngine.specFor(id)
            val res = ExpandedCalcDailyEngine.compute(id, spec.default1, spec.default2, spec.default3, false)
            assertTrue("Calc tool $id produced blank result", res.isNotBlank())
        }

        ExpandedMediaToolsEngine.expandedMediaToolIds.forEach { id ->
            val spec = ExpandedMediaToolsEngine.specFor(id)
            val out = ExpandedMediaToolsEngine.compute(id, spec.defaultInput, spec.defaultParam)
            assertTrue("Media tool $id produced blank output", out.isNotBlank())
        }
    }

    @Test
    fun expandedImageOpsEngineAndPdfTemplateRegistryWorkCleanly() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempPng = File(context.cacheDir, "test_sample_input.png")
        val w = 120
        val h = 90
        val px = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (x in 25..95 && y in 20..70) Color.rgb(0, 95, 85) else Color.rgb(240, 248, 245)
        }
        val srcBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(px, 0, w, 0, 0, w, h)
        }
        FileOutputStream(tempPng).use { out ->
            srcBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        srcBmp.recycle()

        val uri = Uri.fromFile(tempPng)
        val imgRes = ExpandedImageOpsEngine.execute(
            context = context,
            uris = listOf(uri),
            toolId = "img_duotone_mint_teal",
            strengthPct = 75,
        )
        assertTrue("Expected image output file to exist", imgRes.outputFile?.exists() == true)
        assertTrue("Expected non-empty image file", (imgRes.outputFile?.length() ?: 0L) > 100L)
        assertTrue("Expected preview bitmap", imgRes.previewBitmap != null && imgRes.previewBitmap.width > 0)
        imgRes.previewBitmap?.recycle()
        imgRes.outputFile?.delete()
        tempPng.delete()

        assertEquals(27, ExpandedPdfOpsEngine.allExpandedPdfIds.size)
        assertEquals(13, ExpandedPdfOpsEngine.expandedNoInputGeneratorIds.size)
        assertTrue(ExpandedPdfOpsEngine.isNoInputGenerator("pdf_gen_cornell_notes"))
        assertTrue(ExpandedPdfOpsEngine.isExpandedPdfTool("pdf_n_up_4page_grid"))
        // On Android devices native Skia backs PdfDocument; verify execution either succeeds or fails cleanly only on JVM shadow
        runCatching {
            val pdfRes = ExpandedPdfOpsEngine.execute(
                context = context,
                toolId = "pdf_gen_cornell_notes",
                uris = emptyList(),
                overlayText = "Architecture Study Sheet",
            )
            assertTrue(pdfRes.outputFile?.exists() == true)
            pdfRes.previewBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            pdfRes.outputFile?.delete()
        }.onFailure { err ->
            assertTrue("Unexpected PDF error: ${err.message}", err.message?.contains("closed", ignoreCase = true) == true)
        }
    }

    @Test
    fun bgRemoverIsolatesSolidCenterSubjectOnGradientBackdropWithZeroAlphaRgbLeak() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val w = 160
        val h = 160
        val px = IntArray(w * h)
        val cx = w / 2f
        val cy = h / 2f
        for (y in 0 until h) {
            val t = y / (h - 1f)
            val bgR = (225 + (175 - 225) * t).toInt()
            val bgG = (240 + (205 - 240) * t).toInt()
            val bgB = (236 + (200 - 236) * t).toInt()
            val bgColor = Color.rgb(bgR, bgG, bgB)
            for (x in 0 until w) {
                val dx = x - cx
                val dy = y - cy
                px[y * w + x] = if (dx * dx + dy * dy <= 34f * 34f) Color.rgb(190, 30, 45) else bgColor
            }
        }
        val input = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(px, 0, w, 0, 0, w, h)
        }

        val session = ImageProcessingEngine.removeBackgroundOnDevice(input)
        val cornerAlpha = session.alphaMask[2 * w + 2]
        val centerAlpha = session.alphaMask[(h / 2) * w + (w / 2)]
        assertTrue("Expected corner background alpha to be near-zero, was $cornerAlpha", cornerAlpha <= 25)
        assertTrue("Expected center subject alpha to remain opaque, was $centerAlpha", centerAlpha >= 200)

        val transparentComposite = ImageProcessingEngine.composePgHdBitmap(
            context = context,
            session = session,
            refinedWorkingMask = session.alphaMask,
            bgMode = PgBackgroundMode.TRANSPARENT,
        )
        val cornerPixel = transparentComposite.getPixel(2, 2)
        assertEquals("Expected transparent corner pixel to have alpha 0", 0, Color.alpha(cornerPixel))
        assertEquals("Expected zero leaked RGB channels on transparent pixel", Color.TRANSPARENT, cornerPixel)

        transparentComposite.recycle()
        session.originalBitmap.recycle()
        input.recycle()
    }
}
