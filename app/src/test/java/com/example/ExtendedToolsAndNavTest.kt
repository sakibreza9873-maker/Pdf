package com.example

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.MainTab
import com.example.data.model.ToolWorkspace
import com.example.data.registry.ToolCatalog
import com.example.engine.DailyUtilityMathEngine
import com.example.engine.DevExtendedToolsEngine
import com.example.engine.ImageExtendedToolsEngine
import com.example.engine.PdfExtendedToolsEngine
import com.example.ui.components.StudioBenchmarkCatalog
import com.example.ui.components.ToolVisualCatalog
import com.example.ui.components.ToolVisualOverlayStyle
import com.example.viewmodel.AppViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExtendedToolsAndNavTest {

    @Test
    fun all50NewToolsAndBenchmarksResolveCleanlyInCatalog() {
        val allNewIds = PdfExtendedToolsEngine.allExtendedPdfToolIds +
            ImageExtendedToolsEngine.allExtendedImageToolIds +
            DevExtendedToolsEngine.allExtendedDevToolIds +
            DailyUtilityMathEngine.allNewDailyToolIds

        assertEquals(50, allNewIds.size)
        allNewIds.forEach { id ->
            assertNotNull("Expected new tool ID in ToolCatalog: $id", ToolCatalog.getById(id))
        }
        ToolCatalog.highDemandUtilityIds.forEach { id ->
            assertNotNull("Expected highDemandUtilityId in ToolCatalog: $id", ToolCatalog.getById(id))
        }
        StudioBenchmarkCatalog.all32BenchmarkFeatures.forEach { entry ->
            assertNotNull("Expected benchmark targetToolId in ToolCatalog: ${entry.targetToolId}", ToolCatalog.getById(entry.targetToolId))
        }
        StudioBenchmarkCatalog.smartPipelines.forEach { pipeline ->
            assertNotNull("Expected pipeline primaryToolId in ToolCatalog: ${pipeline.primaryToolId}", ToolCatalog.getById(pipeline.primaryToolId))
        }
    }

    @Test
    fun pdfTextStatsAndDevExtendedEnginesComputeAccurateResults() {
        val stats = PdfExtendedToolsEngine.computeTextStats("Hello Fasynq! PDF Studio works offline.\nLine two.")
        assertEquals(8, stats.words)
        assertEquals(2, stats.lines)
        assertTrue(stats.sentences >= 2)

        val encoded = DevExtendedToolsEngine.base64Transform("Fasynq 311", decode = false, urlSafe = false)
        assertTrue(encoded.isSuccess)
        val decoded = DevExtendedToolsEngine.base64Transform(encoded.output, decode = true, urlSafe = false)
        assertEquals("Fasynq 311", decoded.output)

        val hexRes = DevExtendedToolsEngine.convertEncodingFormats("AB", fromMode = 0)
        assertTrue(hexRes.isSuccess && hexRes.output.contains("41 42"))

        val mdHtml = DevExtendedToolsEngine.markdownToHtml("# Title\n\n- **Item**")
        assertTrue(mdHtml.output.contains("<h1>Title</h1>"))
        assertTrue(mdHtml.output.contains("<strong>Item</strong>"))
        assertTrue(DevExtendedToolsEngine.htmlToMarkdown("<h2>Sub</h2>").output.contains("## Sub"))

        val jsonDiff = DevExtendedToolsEngine.diffJson("""{"a":1,"b":2}""", """{"a":1,"b":3,"c":4}""")
        assertTrue(jsonDiff.output.contains("CHANGED $.b") && jsonDiff.output.contains("ADDED   $.c"))

        val textDiff = DevExtendedToolsEngine.diffTextLines("line1\nline2", "line1\nline3")
        assertTrue(textDiff.output.contains("- line2") && textDiff.output.contains("+ line3"))

        val hmac = DevExtendedToolsEngine.computeHmacSignatures("payload", "secret")
        assertTrue(hmac.isSuccess && hmac.output.contains("HMAC-SHA256"))

        val tomlJson = DevExtendedToolsEngine.tomlToJson("[app]\nname = \"Fasynq\"\ncount = 311")
        assertTrue(tomlJson.isSuccess && tomlJson.output.contains("\"Fasynq\""))
        assertTrue(DevExtendedToolsEngine.jsonToToml(tomlJson.output).output.contains("name = \"Fasynq\""))

        val qs = DevExtendedToolsEngine.parseUrlQueryString("https://minesaf.in/s?q=pdf&tag=new#top")
        assertTrue(qs.output.contains("q = pdf") && qs.output.contains("Fragment: #top"))

        val cronRuns = DevExtendedToolsEngine.computeCronNextRuns("0 9 * * *", count = 3)
        assertTrue(cronRuns.isSuccess && cronRuns.output.contains("3."))

        assertTrue(DevExtendedToolsEngine.generateLoremIpsum(3, bullets = true).contains("• "))
        assertTrue(DevExtendedToolsEngine.normalizeSlugAndCases("Fasynq PDF Tool").output.contains("fasynq-pdf-tool"))
        assertTrue(DevExtendedToolsEngine.compareSemver("1.2.3", "1.3.0").output.contains("<"))
    }

    @Test
    fun dailyUtilityMathEngineComputesSipEmiBmiAgeGstAndMorse() {
        val sip = DailyUtilityMathEngine.calculateSip(monthlyAmount = 5000.0, annualRatePct = 12.0, years = 5)
        assertEquals(300_000.0, sip.investedAmount, 0.01)
        assertTrue(sip.finalOrTotalPayable > 400_000.0)

        val emi = DailyUtilityMathEngine.calculateLoanEmi(principal = 100_000.0, annualRatePct = 12.0, years = 1)
        assertEquals(8884.88, emi.monthlyEmi, 0.1)

        val age = DailyUtilityMathEngine.computeAgeAndDateDiff(LocalDate.of(2000, 1, 1), LocalDate.of(2025, 1, 1))
        assertEquals(25, age.years)

        val bmi = DailyUtilityMathEngine.calculateBmiAndHealth(weightKg = 70.0, heightCm = 175.0, ageYears = 25)
        assertEquals("Healthy Normal", bmi.category)

        val bill = DailyUtilityMathEngine.calculateGstAndTip(1000.0, 18.0, 0.0, 2, gstInclusive = false)
        assertTrue(bill.contains("1180.00") && bill.contains("590.00"))

        val cmp = DailyUtilityMathEngine.compareUnitPrices(100.0, 500.0, 180.0, 1000.0)
        assertEquals("Pack B is better value", cmp.betterChoice)

        assertEquals("01:05.09", DailyUtilityMathEngine.formatStopwatchMs(65_090L))

        val morse = DailyUtilityMathEngine.textToMorse("SOS")
        assertEquals("... --- ...", morse)
        assertEquals("SOS", DailyUtilityMathEngine.morseToText(morse))
    }

    @Test
    fun appViewModelSavedStateHandlePreservesActiveToolAcrossProcessRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LocalPreferencesRepository(context)
        val savedState = SavedStateHandle()

        val vm1 = AppViewModel(repo, savedState)
        val targetTool = ToolCatalog.getById("pdf_invoice_receipt_maker")!!
        vm1.selectTab(MainTab.TOOLS)
        vm1.openTool(targetTool)

        assertEquals(MainTab.TOOLS, vm1.navState.value.selectedTab)
        assertEquals("pdf_invoice_receipt_maker", vm1.navState.value.activeTool?.id)

        // Simulate process / Activity recreation using same SavedStateHandle
        val vm2 = AppViewModel(repo, savedState)
        assertEquals(MainTab.TOOLS, vm2.navState.value.selectedTab)
        assertEquals("pdf_invoice_receipt_maker", vm2.navState.value.activeTool?.id)

        vm2.closeActiveTool()
        assertNull(vm2.navState.value.activeTool)
    }

    @Test
    fun allCatalogToolsMapToTailoredVisualSpecs() {
        assertTrue("Expected at least 480 catalog tools", ToolCatalog.allTools.size >= 480)
        ToolCatalog.allTools.forEach { tool ->
            val spec = ToolVisualCatalog.specForTool(tool)
            assertTrue("Expected drawableRes for ${tool.id}", spec.drawableRes != 0)
            assertTrue("Expected beforeLabel for ${tool.id}", spec.beforeLabel.isNotBlank())
            assertTrue("Expected afterLabel for ${tool.id}", spec.afterLabel.isNotBlank())
            if (tool.workspace == ToolWorkspace.DEV_WEB || tool.workspace == ToolWorkspace.AV_UTILITY) {
                assertNotEquals(
                    "Non-PDF tool ${tool.id} should not fall back to generic PDF spec",
                    "Ready PDF",
                    spec.afterLabel,
                )
            }
        }

        // Verify distinct Adobe / iLovePDF vector scene routing across core categories
        assertEquals(
            ToolVisualOverlayStyle.PDF_MERGE_FUNNEL,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("merge_pdf")!!).overlayStyle,
        )
        assertEquals(
            ToolVisualOverlayStyle.PDF_SPLIT_PAGES,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("split_pdf")!!).overlayStyle,
        )
        assertEquals(
            ToolVisualOverlayStyle.COMPRESSION_GAUGE,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("image_compressor")!!).overlayStyle,
        )
        assertEquals(
            ToolVisualOverlayStyle.BG_CUTOUT_SPLIT,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("pg_remover")!!).overlayStyle,
        )
        assertEquals(
            ToolVisualOverlayStyle.DEV_CODE_FORMATTER,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("base64_codec")!!).overlayStyle,
        )
        assertEquals(
            ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("audio_trimmer")!!).overlayStyle,
        )
        assertEquals(
            ToolVisualOverlayStyle.FINANCE_CALC_CHART,
            ToolVisualCatalog.specForTool(ToolCatalog.getById("sip_compound_calculator")!!).overlayStyle,
        )
    }
}
