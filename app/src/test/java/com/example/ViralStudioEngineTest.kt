package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ToolExecutionKind
import com.example.data.registry.DevAndUtilityToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.engine.AmbientNoisePreset
import com.example.engine.TripParticipantExpense
import com.example.engine.ViralStudioEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViralStudioEngineTest {

    @Test
    fun all12ViralToolsResolveAndSearchCleanly() {
        assertEquals(12, ViralStudioEngine.allViralToolIds.size)
        assertEquals(12, DevAndUtilityToolRegistry.viralStudioTools.size)
        ViralStudioEngine.allViralToolIds.forEach { id ->
            val tool = ToolCatalog.getById(id)
            assertNotNull("Expected viral tool in ToolCatalog: $id", tool)
            assertEquals(ToolExecutionKind.VIRAL_STUDIO_TOOL, tool?.executionKind)
        }
        assertTrue(ToolCatalog.search("upi qr").any { it.id == "viral_upi_collect_poster" })
        assertTrue(ToolCatalog.search("brown noise").any { it.id == "viral_focus_sound_mixer" })
        assertTrue(ToolCatalog.search("carousel").any { it.id == "viral_carousel_slicer" })
    }

    @Test
    fun tripBillSplitterComputesMinimumSettlementTransfers() {
        val summary = ViralStudioEngine.settleTripExpenses(
            listOf(
                TripParticipantExpense("Aarav", 1800.0),
                TripParticipantExpense("Priya", 600.0),
                TripParticipantExpense("Rohan", 0.0),
            ),
        )
        assertEquals(2400.0, summary.totalSpend, 0.01)
        assertEquals(800.0, summary.perPersonShare, 0.01)
        assertEquals(2, summary.transfers.size)
        assertEquals(1000.0, summary.transfers.sumOf { it.amount }, 0.01)
        assertTrue(summary.shareableReport.contains("Rohan pays Aarav"))
        assertTrue(summary.shareableReport.contains("Priya pays Aarav"))
    }

    @Test
    fun colorPaletteExtractorFindsDominantHexCodes() {
        val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(0, 95, 85))
        val hexes = ViralStudioEngine.extractDominantHexPalette(bmp, count = 4)
        assertTrue(hexes.isNotEmpty())
        assertTrue(hexes.first().startsWith("#"))
        assertEquals(7, hexes.first().length)
        bmp.recycle()
    }

    @Test
    fun ambientNoiseSynthGeneratesValidNonZeroBuffers() {
        AmbientNoisePreset.entries.forEach { preset ->
            val pcm = ViralStudioEngine.generateAmbientNoiseBuffer(
                preset = preset,
                sampleRateHz = 8000,
                durationSeconds = 1,
                includeFocusPulse = true,
            )
            assertEquals(8000, pcm.size)
            assertTrue("Expected audible energy for ${preset.id}", pcm.any { it != 0.toShort() })
        }
    }

    @Test
    fun viralCardAndQrPosterGeneratorsCreateValidPngOutputs() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val quoteOut = ViralStudioEngine.renderQuoteCard(
            context = context,
            quote = "Design tools that feel effortless offline.",
            author = "Fasynq",
            handle = "@minesaf.in",
            themeId = "MIDNIGHT",
        )
        assertEquals(1080, quoteOut.primaryBitmap.width)
        assertEquals(1350, quoteOut.primaryBitmap.height)
        assertTrue(quoteOut.primaryFile.exists() && quoteOut.primaryFile.length() > 1000L)

        val upiOut = ViralStudioEngine.renderUpiCollectPoster(
            context = context,
            upiId = "minesaf@upi",
            merchantName = "Fasynq Store",
            amount = "199",
            note = "Pro Pass",
        )
        assertEquals(1080, upiOut.primaryBitmap.width)
        assertTrue(upiOut.primaryFile.exists() && upiOut.primaryFile.length() > 1000L)

        val wifiOut = ViralStudioEngine.renderWifiQrCard(
            context = context,
            ssid = "StudioGuest",
            password = "secret123",
            security = "WPA",
        )
        assertTrue(wifiOut.primaryFile.exists() && wifiOut.primaryFile.length() > 1000L)

        val vcardOut = ViralStudioEngine.renderBusinessContactCard(
            context = context,
            fullName = "Aarav",
            roleCompany = "Minesaf",
            phone = "+919876543210",
            emailOrWeb = "minesaf.in",
        )
        assertTrue(vcardOut.primaryFile.exists() && vcardOut.primaryFile.length() > 1000L)
    }
}
