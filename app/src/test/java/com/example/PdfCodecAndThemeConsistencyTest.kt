package com.example

import androidx.compose.ui.unit.dp
import com.example.data.registry.ToolCatalog
import com.example.engine.PdfTextAndFormatCodec
import com.example.ui.components.ToolVisualCatalog
import com.example.ui.theme.StudioGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfCodecAndThemeConsistencyTest {

    @Test
    fun extractTextFromPdfBytesDecodesToUnicodeCMapStreamsCleanly() {
        val cmap = """
            /CIDInit /ProcSet findresource begin
            12 dict begin
            begincmap
            1 begincodespacerange
            <0000> <FFFF>
            endcodespacerange
            4 beginbfchar
            <0001> <0048>
            <0002> <0065>
            <0003> <006C>
            <0004> <006F>
            endbfchar
            1 beginbfrange
            <0010> <0015> <0046>
            endbfrange
            endcmap
        """.trimIndent()
        val content = "BT /F1 12 Tf 40 700 Td <00010002000300030004> Tj <0010> Tj ET"
        val pdfBytes = buildFakePdfWithDeflatedStreams(listOf(cmap, content))

        val extracted = PdfTextAndFormatCodec.extractTextFromPdfBytes(pdfBytes)
        assertTrue("Expected CMap decoded text 'Hello', got: '$extracted'", extracted.contains("Hello"))
        assertTrue("Expected bfrange decoded 'F', got: '$extracted'", extracted.contains("F"))
    }

    @Test
    fun extractTextFromPdfBytesRejectsUnmappedCidMojibake() {
        // Simulates raw unmapped glyph codes that previously leaked as "i Å , T Å"
        assertFalse(PdfTextAndFormatCodec.isReadableExtractedText("i Å , T Å i , Å"))
        assertFalse(PdfTextAndFormatCodec.isReadableExtractedText("a b c d e f g h i j k"))
        assertTrue(PdfTextAndFormatCodec.isReadableExtractedText("Fasynq Invoice #1024 Total Rs. 499"))

        val unmappedHexContent = "BT /F1 12 Tf 40 700 Td <006900C5002C005400C5> Tj ET"
        val pdfBytes = buildFakePdfWithDeflatedStreams(listOf(unmappedHexContent))
        val extracted = PdfTextAndFormatCodec.extractTextFromPdfBytes(pdfBytes)
        assertEquals("", extracted)
    }

    @Test
    fun writeMinimalDocxProducesValidOpenXmlArchiveWithoutGarbledText() {
        val tempDocx = File.createTempFile("fasynq_test_", ".docx")
        try {
            PdfTextAndFormatCodec.writeMinimalDocx(
                outFile = tempDocx,
                title = "Quarterly Summary",
                text = "Revenue grew 28% in Q4.\nAll tools run locally.",
            )
            assertTrue(tempDocx.exists() && tempDocx.length() > 100L)
            ZipFile(tempDocx).use { zip ->
                val names = zip.entries().toList().map { it.name }.toSet()
                assertTrue(names.contains("[Content_Types].xml"))
                assertTrue(names.contains("_rels/.rels"))
                assertTrue(names.contains("word/document.xml"))
                val xml = zip.getInputStream(zip.getEntry("word/document.xml"))
                    .bufferedReader(Charsets.UTF_8)
                    .readText()
                assertTrue(xml.contains("Quarterly Summary"))
                assertTrue(xml.contains("Revenue grew 28% in Q4."))
            }
        } finally {
            tempDocx.delete()
        }
    }

    @Test
    fun studioBorderAndToolVisualSpecsStayUnifiedAndCompact() {
        assertEquals(1.dp, StudioGrid.HairlineBorder)
        val sampleTools = ToolCatalog.allTools.take(15)
        assertTrue(sampleTools.isNotEmpty())
        for (tool in sampleTools) {
            val spec = ToolVisualCatalog.specForTool(tool)
            assertTrue("Before label empty for ${tool.id}", spec.beforeLabel.isNotBlank())
            assertTrue("After label empty for ${tool.id}", spec.afterLabel.isNotBlank())
            assertTrue("Quick hint empty for ${tool.id}", spec.quickHintEn.isNotBlank())
        }
    }

    @Test
    fun adminConsoleDeclaresThemeVariablesNoWrapButtonsAndBorderBox() {
        val candidates = listOf(
            File("fasynq_release/index.html"),
            File("../fasynq_release/index.html"),
        )
        val htmlFile = candidates.firstOrNull { it.exists() }
        if (htmlFile != null) {
            val cssHead = htmlFile.readLines().take(900).joinToString("\n")
            assertTrue(cssHead.contains("--bg:"))
            assertTrue(cssHead.contains("--surface:"))
            assertTrue(cssHead.contains("--glass-border:"))
            assertTrue(cssHead.contains("--accent:"))
            assertTrue(cssHead.contains("--text:"))
            assertTrue(cssHead.contains("--button-bg:"))
            assertTrue(cssHead.contains("box-sizing: border-box"))
            assertTrue(cssHead.contains("white-space: nowrap"))
        }
    }

    private fun buildFakePdfWithDeflatedStreams(streams: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
        streams.forEachIndexed { idx, body ->
            val raw = body.toByteArray(Charsets.ISO_8859_1)
            val compressed = deflate(raw)
            val header = "${idx + 1} 0 obj\n<< /Filter /FlateDecode /Length ${compressed.size} >>\nstream\n"
            out.write(header.toByteArray(Charsets.US_ASCII))
            out.write(compressed)
            out.write("\nendstream\nendobj\n".toByteArray(Charsets.US_ASCII))
        }
        out.write("%%EOF\n".toByteArray(Charsets.US_ASCII))
        return out.toByteArray()
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n > 0) out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }
}
