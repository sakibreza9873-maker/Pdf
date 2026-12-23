package com.example.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.util.zip.Inflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.min

data class PdfMetadataInfo(
    val title: String = "",
    val author: String = "",
    val subject: String = "",
    val creator: String = "",
    val producer: String = "",
    val creationDate: String = "",
)

/**
 * Pure on-device PDF stream text decoder (including FlateDecode/zlib decompression)
 * and local document format writers (.docx, .epub, .csv, .html, .json) with zero
 * network or third-party cloud dependencies.
 */
object PdfTextAndFormatCodec {

    private const val MAX_SINGLE_STREAM_OUTPUT_BYTES = 1_500_000
    private const val MAX_TOTAL_DECODED_CHARS = 80_000

    private data class PdfToUnicodeCMap(
        val bfChars1Byte: Map<Int, String>,
        val bfChars2Byte: Map<Int, String>,
    ) {
        val has1Byte: Boolean get() = bfChars1Byte.isNotEmpty()
        val has2Byte: Boolean get() = bfChars2Byte.isNotEmpty()
    }

    /**
     * Extracts readable text from both uncompressed and FlateDecode-compressed PDF streams
     * completely on-device using Android's standard zlib Inflater and /ToUnicode CMap tables.
     */
    fun extractTextFromPdfBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        // 1. Collect all `stream ... endstream` byte ranges and inflate non-image streams
        val streamMarker = "stream".toByteArray(Charsets.US_ASCII)
        val endStreamMarker = "endstream".toByteArray(Charsets.US_ASCII)
        val streamRanges = ArrayList<IntRange>()
        val textCandidateStreams = ArrayList<String>()
        val cmaps = ArrayList<PdfToUnicodeCMap>()

        var pos = 0
        var streamsScanned = 0
        var totalInflatedBytes = 0

        while (pos < bytes.size && streamsScanned < 240 && totalInflatedBytes < 12_000_000) {
            val sIdx = indexOfBytes(bytes, streamMarker, pos)
            if (sIdx < 0) break

            // Ensure "stream" isn't actually "endstream"
            if (sIdx >= 3 &&
                bytes[sIdx - 3] == 'e'.code.toByte() &&
                bytes[sIdx - 2] == 'n'.code.toByte() &&
                bytes[sIdx - 1] == 'd'.code.toByte()
            ) {
                pos = sIdx + streamMarker.size
                continue
            }

            var dataStart = sIdx + streamMarker.size
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) dataStart++

            val eIdx = indexOfBytes(bytes, endStreamMarker, dataStart)
            if (eIdx < 0) break

            var dataEnd = eIdx
            while (dataEnd > dataStart && (bytes[dataEnd - 1] == '\n'.code.toByte() || bytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }

            streamRanges.add(dataStart..dataEnd)

            val chunkLen = dataEnd - dataStart
            if (chunkLen in 4..2_500_000) {
                streamsScanned++
                val lookbackStart = (sIdx - 360).coerceAtLeast(0)
                val headerLookback = String(
                    bytes,
                    lookbackStart,
                    (sIdx - lookbackStart).coerceAtLeast(0),
                    Charsets.ISO_8859_1,
                )
                val isImageStream = headerLookback.contains("/Subtype /Image") ||
                    headerLookback.contains("/Subtype/Image") ||
                    headerLookback.contains("/DCTDecode") ||
                    headerLookback.contains("/JPXDecode")

                if (!isImageStream) {
                    val decodedStr: String? = if (headerLookback.contains("/FlateDecode") || !isLikelyPlainAsciiStream(bytes, dataStart, chunkLen)) {
                        tryInflate(bytes, dataStart, chunkLen)?.let { inflated ->
                            totalInflatedBytes += inflated.size
                            String(inflated, Charsets.ISO_8859_1)
                        }
                    } else {
                        String(bytes, dataStart, min(chunkLen, 131_072), Charsets.ISO_8859_1)
                    }

                    if (!decodedStr.isNullOrEmpty()) {
                        if (decodedStr.contains("beginbfchar") || decodedStr.contains("beginbfrange") || decodedStr.contains("begincmap")) {
                            parseToUnicodeCMap(decodedStr)?.let { cmaps.add(it) }
                        }
                        if (decodedStr.contains("Tj") || decodedStr.contains("TJ") || decodedStr.contains("BT")) {
                            textCandidateStreams.add(decodedStr)
                        }
                    }
                }
            }
            pos = eIdx + endStreamMarker.size
        }

        // 2. Collect text & CMaps ONLY from outside `stream ... endstream` blocks (avoid binary stream false matches)
        val outsideStreamsText = extractTextOutsideStreams(bytes, streamRanges, maxTotalBytes = 400_000)
        if (outsideStreamsText.contains("beginbfchar") || outsideStreamsText.contains("beginbfrange")) {
            parseToUnicodeCMap(outsideStreamsText)?.let { cmaps.add(it) }
        }

        val extracted = StringBuilder()
        if (outsideStreamsText.isNotEmpty()) {
            appendPdfOperatorsText(outsideStreamsText, extracted, cmaps)
        }
        for (streamBody in textCandidateStreams) {
            if (extracted.length >= MAX_TOTAL_DECODED_CHARS) break
            appendPdfOperatorsText(streamBody, extracted, cmaps)
        }

        val normalized = normalizeExtractedText(extracted.toString())
        return if (isReadableExtractedText(normalized)) normalized else ""
    }

    /**
     * Parses embedded PDF Info dictionary metadata fields locally.
     */
    fun extractMetadata(bytes: ByteArray): PdfMetadataInfo {
        val sample = buildString {
            val headLen = min(bytes.size, 65_536)
            append(String(bytes, 0, headLen, Charsets.ISO_8859_1))
            if (bytes.size > headLen) {
                val tailStart = (bytes.size - 32_768).coerceAtLeast(headLen)
                append(String(bytes, tailStart, bytes.size - tailStart, Charsets.ISO_8859_1))
            }
        }
        fun findField(key: String): String {
            val parenMatch = Regex("/$key\\s*\\(([^)]{1,200})\\)").find(sample)
            if (parenMatch != null) return unescapePdfString(parenMatch.groupValues[1]).trim()
            val hexMatch = Regex("/$key\\s*<([0-9A-Fa-f]{4,400})>").find(sample)
            if (hexMatch != null) return decodePdfHexString(hexMatch.groupValues[1]).trim()
            return ""
        }
        return PdfMetadataInfo(
            title = findField("Title"),
            author = findField("Author"),
            subject = findField("Subject"),
            creator = findField("Creator"),
            producer = findField("Producer"),
            creationDate = findField("CreationDate"),
        )
    }

    /**
     * Scans PDF byte stream for embedded attachment file names.
     */
    fun detectAttachmentNames(bytes: ByteArray): List<String> {
        val sample = String(bytes, 0, min(bytes.size, 260_000), Charsets.ISO_8859_1)
        val hasEmbedded = sample.contains("/EmbeddedFile") || sample.contains("/Filespec")
        if (!hasEmbedded) return emptyList()
        return Regex("/(?:UF|F)\\s*\\(([^()]{1,120})\\)")
            .findAll(sample)
            .map { unescapePdfString(it.groupValues[1]).trim() }
            .filter { it.isNotBlank() && it.contains('.') }
            .distinct()
            .take(20)
            .toList()
    }

    /**
     * Writes a standards-compliant minimal OpenXML .docx archive locally so PDF-to-Word
     * opens directly in Microsoft Word, Google Docs, and LibreOffice.
     */
    fun writeMinimalDocx(outFile: File, title: String, text: String) {
        val safeTitle = escapeXml(title.ifBlank { "EveryTool Exported Document" })
        val paragraphs = text.lines().ifEmpty { listOf("No extractable text found.") }
        val bodyXml = buildString {
            append("""<w:p><w:r><w:rPr><w:b/><w:sz w:val="32"/></w:rPr><w:t>$safeTitle</w:t></w:r></w:p>""")
            for (line in paragraphs) {
                val safeLine = escapeXml(line)
                append("""<w:p><w:r><w:t xml:space="preserve">$safeLine</w:t></w:r></w:p>""")
            }
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>$bodyXml<w:sectPr/></w:body>
</w:document>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rels)
            putZipText(zos, "word/document.xml", documentXml)
        }
    }

    /**
     * Writes a valid EPUB 3 package locally so PDF-to-EPUB opens in e-book readers.
     */
    fun writeMinimalEpub(outFile: File, title: String, text: String) {
        val safeTitle = escapeXml(title.ifBlank { "EveryTool eBook" })
        val htmlBody = text.lines().joinToString("\n") { line ->
            if (line.isBlank()) "<p>&#160;</p>" else "<p>${escapeXml(line)}</p>"
        }
        val containerXml = """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>"""
        val opf = """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="uid">urn:everytool:${System.currentTimeMillis()}</dc:identifier>
    <dc:title>$safeTitle</dc:title>
    <dc:language>en</dc:language>
  </metadata>
  <manifest>
    <item id="chap1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
  </manifest>
  <spine>
    <itemref idref="chap1"/>
  </spine>
</package>"""
        val chapter = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
  <head><title>$safeTitle</title></head>
  <body><h1>$safeTitle</h1>$htmlBody</body>
</html>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipText(zos, "mimetype", "application/epub+zip")
            putZipText(zos, "META-INF/container.xml", containerXml)
            putZipText(zos, "OEBPS/content.opf", opf)
            putZipText(zos, "OEBPS/chapter1.xhtml", chapter)
        }
    }

    /**
     * Writes UTF-8 BOM structured CSV splitting multi-space/tab/pipe columns cleanly
     * for Excel and Google Sheets.
     */
    fun writeStructuredCsv(outFile: File, text: String) {
        val csv = buildString {
            append('\uFEFF') // UTF-8 BOM for Microsoft Excel
            text.lines().filter { it.isNotBlank() }.forEach { line ->
                val cols = splitRowIntoColumns(line)
                appendLine(cols.joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" })
            }
        }
        outFile.writeText(csv, Charsets.UTF_8)
    }

    /**
     * Writes a crisp standalone HTML slide deck for PDF-to-PowerPoint / Presentation export.
     */
    fun writeSlidesHtml(outFile: File, title: String, text: String) {
        val chunks = text.lines().filter { it.isNotBlank() }.chunked(8).ifEmpty { listOf(listOf("No text extracted.")) }
        val slidesHtml = chunks.mapIndexed { idx, lines ->
            val items = lines.joinToString("\n") { "<li>${escapeXml(it)}</li>" }
            """<section class="slide"><h2>Slide ${idx + 1}</h2><ul>$items</ul></section>"""
        }.joinToString("\n")
        val doc = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<title>${escapeXml(title)}</title>
<style>
body{font-family:system-ui,sans-serif;background:#0f172a;color:#f8fafc;margin:0;padding:24px;}
.slide{background:#1e293b;border:1px solid #334155;border-radius:16px;padding:28px;margin:0 auto 20px;max-width:780px;}
h1,h2{color:#14f1d9;margin-top:0;} li{margin:8px 0;line-height:1.5;}
</style>
</head>
<body>
<h1>${escapeXml(title)}</h1>
$slidesHtml
</body>
</html>"""
        outFile.writeText(doc, Charsets.UTF_8)
    }

    /**
     * Exports detected `Key: Value` form entries into formatted JSON locally.
     */
    fun writeFormDataJson(outFile: File, text: String, sourceFileName: String): Int {
        val pairs = linkedMapOf<String, String>()
        text.lines().forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            val colonIdx = line.indexOf(':')
            if (colonIdx in 1..48 && colonIdx < line.lastIndex) {
                val k = line.substring(0, colonIdx).trim()
                val v = line.substring(colonIdx + 1).trim().trim('_').trim()
                if (k.length >= 2 && v.isNotBlank()) {
                    pairs[k] = v
                }
            } else if (line.isNotBlank() && pairs.size < 25 && idx < 40) {
                pairs["field_${idx + 1}"] = line.take(180)
            }
        }
        val json = buildString {
            appendLine("{")
            appendLine("""  "source": "${escapeJson(sourceFileName)}",""")
            appendLine("""  "fieldCount": ${pairs.size},""")
            appendLine("""  "fields": {""")
            val entries = pairs.entries.toList()
            entries.forEachIndexed { i, (k, v) ->
                val comma = if (i < entries.lastIndex) "," else ""
                appendLine("""    "${escapeJson(k)}": "${escapeJson(v)}"$comma""")
            }
            appendLine("  }")
            appendLine("}")
        }
        outFile.writeText(json, Charsets.UTF_8)
        return pairs.size
    }

    /**
     * Extracts structured tabular lines into clean Markdown + CSV sections locally.
     */
    fun extractMarkdownAndCsvTables(text: String): String {
        val rows = text.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { splitRowIntoColumns(it) }
            .filter { it.size >= 2 }
            .take(60)

        if (rows.isEmpty()) {
            return "No multi-column tables were detected in the embedded text stream.\n\nExtracted Text Preview:\n${text.take(1200)}"
        }

        val maxCols = rows.maxOf { it.size }.coerceAtMost(8)
        val normalized = rows.map { row ->
            List(maxCols) { idx -> row.getOrElse(idx) { "" }.replace("|", "/") }
        }
        val header = normalized.first()
        val data = normalized.drop(1)

        return buildString {
            appendLine("## Markdown Table (${normalized.size} rows × $maxCols cols)")
            appendLine()
            appendLine("| " + header.joinToString(" | ") + " |")
            appendLine("| " + List(maxCols) { "---" }.joinToString(" | ") + " |")
            data.forEach { r ->
                appendLine("| " + r.joinToString(" | ") + " |")
            }
            appendLine()
            appendLine("## CSV Output")
            normalized.forEach { r ->
                appendLine(r.joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" })
            }
        }.trim()
    }

    // ---- Internal Helpers ----

    private fun splitRowIntoColumns(line: String): List<String> {
        return when {
            line.contains('\t') -> line.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
            line.contains('|') -> line.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            Regex("\\s{2,}").containsMatchIn(line) -> line.split(Regex("\\s{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
            line.contains(',') && line.count { it == ',' } >= 2 -> line.split(',').map { it.trim() }
            else -> listOf(line)
        }
    }

    private fun tryInflate(bytes: ByteArray, offset: Int, length: Int): ByteArray? {
        return inflateWithMode(bytes, offset, length, nowrap = false)
            ?: inflateWithMode(bytes, offset, length, nowrap = true)
    }

    private fun inflateWithMode(bytes: ByteArray, offset: Int, length: Int, nowrap: Boolean): ByteArray? {
        val inflater = Inflater(nowrap)
        return try {
            inflater.setInput(bytes, offset, length)
            val baos = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0
            while (!inflater.finished() && total < MAX_SINGLE_STREAM_OUTPUT_BYTES) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    baos.write(buf, 0, count)
                    total += count
                }
            }
            if (total > 0) baos.toByteArray() else null
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun appendPdfOperatorsText(
        streamText: String,
        out: StringBuilder,
        cmaps: List<PdfToUnicodeCMap> = emptyList(),
    ) {
        if (!streamText.contains("Tj") && !streamText.contains("TJ") && !streamText.contains("BT")) return

        val lineBuf = StringBuilder()
        var i = 0
        val len = streamText.length
        while (i < len && out.length + lineBuf.length < MAX_TOTAL_DECODED_CHARS) {
            val ch = streamText[i]
            if (ch == '(') {
                val (parsed, nextIdx) = readPdfLiteralString(streamText, i)
                val tailStart = nextIdx
                val tailEnd = min(len, nextIdx + 12)
                val after = streamText.substring(tailStart, tailEnd).trimStart()
                if (after.startsWith("Tj") || after.startsWith("'") || after.startsWith("\"")) {
                    if (isMostlyPrintable(parsed, decodedViaUnicode = false)) {
                        lineBuf.append(parsed)
                        if (after.startsWith("'") || after.startsWith("\"")) {
                            lineBuf.append('\n')
                        } else if (!parsed.endsWith(" ")) {
                            lineBuf.append(' ')
                        }
                    }
                }
                i = nextIdx
            } else if (ch == '[') {
                val closeIdx = findClosingBracket(streamText, i)
                if (closeIdx > i) {
                    val after = streamText.substring(closeIdx + 1, min(len, closeIdx + 10)).trimStart()
                    if (after.startsWith("TJ")) {
                        val arrayChunk = streamText.substring(i + 1, closeIdx)
                        val (tjText, usedUnicode) = extractStringsFromTjArray(arrayChunk, cmaps)
                        if (tjText.isNotBlank() && isMostlyPrintable(tjText, decodedViaUnicode = usedUnicode)) {
                            lineBuf.append(tjText).append(' ')
                        }
                        i = closeIdx + 1
                        continue
                    }
                }
                i++
            } else if (ch == '<' && i + 1 < len && streamText[i + 1] != '<') {
                val endHex = streamText.indexOf('>', i + 1)
                if (endHex in (i + 3)..(i + 800)) {
                    val after = streamText.substring(endHex + 1, min(len, endHex + 10)).trimStart()
                    if (after.startsWith("Tj") || after.startsWith("'")) {
                        val (decoded, usedUnicode) = decodePdfHexWithCMap(streamText.substring(i + 1, endHex), cmaps)
                        if (decoded.isNotBlank() && isMostlyPrintable(decoded, decodedViaUnicode = usedUnicode)) {
                            lineBuf.append(decoded)
                            if (after.startsWith("'")) {
                                lineBuf.append('\n')
                            } else if (!decoded.endsWith(" ")) {
                                lineBuf.append(' ')
                            }
                        }
                        i = endHex + 1
                        continue
                    }
                }
                i++
            } else if (ch == 'T' && i + 1 < len && (streamText[i + 1] == 'd' || streamText[i + 1] == 'D' || streamText[i + 1] == '*')) {
                if (lineBuf.isNotEmpty() && !lineBuf.endsWith("\n")) {
                    lineBuf.append('\n')
                }
                i += 2
            } else if (ch == 'E' && i + 1 < len && streamText[i + 1] == 'T') {
                if (lineBuf.isNotEmpty() && !lineBuf.endsWith("\n")) {
                    lineBuf.append('\n')
                }
                i += 2
            } else {
                i++
            }
        }
        if (lineBuf.isNotBlank()) {
            out.append(lineBuf).append('\n')
        }
    }

    private fun extractStringsFromTjArray(
        chunk: String,
        cmaps: List<PdfToUnicodeCMap> = emptyList(),
    ): Pair<String, Boolean> {
        val sb = StringBuilder()
        var usedUnicode = false
        var i = 0
        while (i < chunk.length) {
            when (chunk[i]) {
                '(' -> {
                    val (str, nextIdx) = readPdfLiteralString(chunk, i)
                    if (isMostlyPrintable(str, decodedViaUnicode = false)) {
                        sb.append(str)
                    }
                    i = nextIdx
                }
                '<' -> {
                    val end = chunk.indexOf('>', i + 1)
                    if (end > i) {
                        val (decoded, u) = decodePdfHexWithCMap(chunk.substring(i + 1, end), cmaps)
                        if (decoded.isNotBlank()) {
                            sb.append(decoded)
                            if (u) usedUnicode = true
                        }
                        i = end + 1
                    } else {
                        i++
                    }
                }
                '-' -> {
                    // Large negative kerning offset (e.g. -140) in TJ array indicates a word space
                    var j = i + 1
                    while (j < chunk.length && (chunk[j].isDigit() || chunk[j] == '.')) j++
                    val num = chunk.substring(i + 1, j).toDoubleOrNull() ?: 0.0
                    if (num >= 120.0 && sb.isNotEmpty() && !sb.endsWith(" ")) {
                        sb.append(' ')
                    }
                    i = j
                }
                else -> i++
            }
        }
        return sb.toString() to usedUnicode
    }

    private fun readPdfLiteralString(src: String, startParen: Int): Pair<String, Int> {
        val sb = StringBuilder()
        var depth = 0
        var i = startParen
        while (i < src.length) {
            val c = src[i]
            if (c == '\\' && i + 1 < src.length) {
                val next = src[i + 1]
                when (next) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'b' -> { sb.append('\b'); i += 2 }
                    '(', ')', '\\' -> { sb.append(next); i += 2 }
                    in '0'..'7' -> {
                        var octEnd = i + 2
                        while (octEnd < min(src.length, i + 4) && src[octEnd] in '0'..'7') octEnd++
                        val code = src.substring(i + 1, octEnd).toIntOrNull(8) ?: 32
                        sb.append(code.toChar())
                        i = octEnd
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else if (c == '(') {
                if (depth > 0) sb.append(c)
                depth++
                i++
            } else if (c == ')') {
                depth--
                i++
                if (depth <= 0) break
                sb.append(c)
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString() to i
    }

    private fun findClosingBracket(src: String, start: Int): Int {
        var inParen = 0
        var i = start + 1
        val limit = min(src.length, start + 4096)
        while (i < limit) {
            val c = src[i]
            if (c == '\\') {
                i += 2
                continue
            }
            if (c == '(') inParen++
            else if (c == ')' && inParen > 0) inParen--
            else if (c == ']' && inParen == 0) return i
            i++
        }
        return -1
    }

    private fun unescapePdfString(s: String): String =
        s.replace("\\(", "(").replace("\\)", ")").replace("\\\\", "\\").replace("\\n", " ")

    private fun extractTextOutsideStreams(
        bytes: ByteArray,
        streamRanges: List<IntRange>,
        maxTotalBytes: Int,
    ): String {
        if (streamRanges.isEmpty()) {
            return String(bytes, 0, min(bytes.size, maxTotalBytes), Charsets.ISO_8859_1)
        }
        val sb = StringBuilder()
        var cursor = 0
        for (range in streamRanges) {
            val segStart = cursor
            val segEnd = range.first.coerceIn(segStart, bytes.size)
            val segLen = segEnd - segStart
            if (segLen > 0) {
                val allowed = min(segLen, maxTotalBytes - sb.length)
                if (allowed > 0) {
                    sb.append(String(bytes, segStart, allowed, Charsets.ISO_8859_1)).append('\n')
                }
            }
            cursor = (range.last + 1).coerceAtLeast(cursor)
            if (sb.length >= maxTotalBytes || cursor >= bytes.size) break
        }
        if (cursor < bytes.size && sb.length < maxTotalBytes) {
            val rem = min(bytes.size - cursor, maxTotalBytes - sb.length)
            if (rem > 0) sb.append(String(bytes, cursor, rem, Charsets.ISO_8859_1))
        }
        return sb.toString()
    }

    private fun isLikelyPlainAsciiStream(bytes: ByteArray, offset: Int, length: Int): Boolean {
        val sampleLen = min(length, 64)
        var nonAscii = 0
        for (i in 0 until sampleLen) {
            val b = bytes[offset + i].toInt() and 0xFF
            if (b != 9 && b != 10 && b != 13 && (b < 32 || b > 126)) nonAscii++
        }
        return nonAscii == 0
    }

    private fun parseToUnicodeCMap(cmapText: String): PdfToUnicodeCMap? {
        if (!cmapText.contains("beginbfchar") && !cmapText.contains("beginbfrange")) return null
        val map1 = HashMap<Int, String>()
        val map2 = HashMap<Int, String>()

        val bfCharBlockRegex = Regex("beginbfchar\\s*(.*?)\\s*endbfchar", RegexOption.DOT_MATCHES_ALL)
        val bfCharEntryRegex = Regex("<([0-9A-Fa-f]{2,4})>\\s*<([0-9A-Fa-f]{2,16})>")
        for (block in bfCharBlockRegex.findAll(cmapText)) {
            for (m in bfCharEntryRegex.findAll(block.groupValues[1])) {
                val srcHex = m.groupValues[1]
                val dstHex = m.groupValues[2]
                val code = srcHex.toIntOrNull(16) ?: continue
                val unicode = decodeUtf16BeHex(dstHex)
                if (unicode.isEmpty()) continue
                if (srcHex.length <= 2) map1[code] = unicode else map2[code] = unicode
            }
        }

        val bfRangeBlockRegex = Regex("beginbfrange\\s*(.*?)\\s*endbfrange", RegexOption.DOT_MATCHES_ALL)
        val rangeSimpleRegex = Regex("<([0-9A-Fa-f]{2,4})>\\s*<([0-9A-Fa-f]{2,4})>\\s*<([0-9A-Fa-f]{2,8})>")
        val rangeArrayRegex = Regex("<([0-9A-Fa-f]{2,4})>\\s*<([0-9A-Fa-f]{2,4})>\\s*\\[(.*?)\\]", RegexOption.DOT_MATCHES_ALL)
        val singleHexRegex = Regex("<([0-9A-Fa-f]{2,16})>")

        for (block in bfRangeBlockRegex.findAll(cmapText)) {
            val body = block.groupValues[1]
            for (m in rangeSimpleRegex.findAll(body)) {
                val startHex = m.groupValues[1]
                val endHex = m.groupValues[2]
                val dstHex = m.groupValues[3]
                val startCode = startHex.toIntOrNull(16) ?: continue
                val endCode = endHex.toIntOrNull(16) ?: continue
                val dstStart = dstHex.toIntOrNull(16) ?: continue
                if (endCode < startCode || (endCode - startCode) > 1024) continue
                val targetMap = if (startHex.length <= 2) map1 else map2
                for (offset in 0..(endCode - startCode)) {
                    val cp = dstStart + offset
                    val str = if (cp in 0..0x10FFFF) String(Character.toChars(cp)) else continue
                    targetMap[startCode + offset] = str
                }
            }
            for (m in rangeArrayRegex.findAll(body)) {
                val startHex = m.groupValues[1]
                val endHex = m.groupValues[2]
                val startCode = startHex.toIntOrNull(16) ?: continue
                val endCode = endHex.toIntOrNull(16) ?: continue
                if (endCode < startCode || (endCode - startCode) > 1024) continue
                val targetMap = if (startHex.length <= 2) map1 else map2
                val items = singleHexRegex.findAll(m.groupValues[3]).map { decodeUtf16BeHex(it.groupValues[1]) }.toList()
                for (offset in 0..min(endCode - startCode, items.lastIndex)) {
                    val str = items[offset]
                    if (str.isNotEmpty()) targetMap[startCode + offset] = str
                }
            }
        }

        return if (map1.isEmpty() && map2.isEmpty()) null else PdfToUnicodeCMap(map1, map2)
    }

    private fun decodeUtf16BeHex(hex: String): String {
        val clean = hex.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (clean.length < 2) return ""
        return if (clean.length == 2) {
            val v = clean.toInt(16)
            if (v == 0) "" else v.toChar().toString()
        } else {
            val padded = if (clean.length % 4 == 0) clean else clean.padStart(((clean.length + 3) / 4) * 4, '0')
            val out = ByteArray(padded.length / 2) { idx ->
                padded.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
            String(out, Charset.forName("UTF-16BE")).replace("\u0000", "")
        }
    }

    private fun decodePdfHexWithCMap(
        hex: String,
        cmaps: List<PdfToUnicodeCMap>,
    ): Pair<String, Boolean> {
        val clean = hex.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (clean.length < 2) return "" to false

        // 1. Explicit UTF-16BE BOM (`FEFF`) in hex string
        if (clean.length >= 4 && clean.startsWith("FEFF", ignoreCase = true)) {
            return decodePdfHexString(clean) to true
        }

        // 2. Match against parsed /ToUnicode CMaps (2-byte CID glyphs first, then 1-byte)
        if (cmaps.isNotEmpty()) {
            if (clean.length % 4 == 0 && cmaps.any { it.has2Byte }) {
                val chunkCount = clean.length / 4
                var bestStr = ""
                var bestHits = 0
                for (cmap in cmaps) {
                    if (!cmap.has2Byte) continue
                    val sb = StringBuilder(chunkCount)
                    var hits = 0
                    for (c in 0 until chunkCount) {
                        val code = clean.substring(c * 4, c * 4 + 4).toInt(16)
                        val mapped = cmap.bfChars2Byte[code]
                        if (mapped != null) {
                            sb.append(mapped)
                            hits++
                        }
                    }
                    if (hits > bestHits) {
                        bestHits = hits
                        bestStr = sb.toString()
                    }
                }
                if (bestHits > 0 && bestHits * 2 >= chunkCount) {
                    return bestStr to true
                }
            }
            if (clean.length % 2 == 0 && cmaps.any { it.has1Byte }) {
                val chunkCount = clean.length / 2
                var bestStr = ""
                var bestHits = 0
                for (cmap in cmaps) {
                    if (!cmap.has1Byte) continue
                    val sb = StringBuilder(chunkCount)
                    var hits = 0
                    for (c in 0 until chunkCount) {
                        val code = clean.substring(c * 2, c * 2 + 2).toInt(16)
                        val mapped = cmap.bfChars1Byte[code]
                        if (mapped != null) {
                            sb.append(mapped)
                            hits++
                        }
                    }
                    if (hits > bestHits) {
                        bestHits = hits
                        bestStr = sb.toString()
                    }
                }
                if (bestHits > 0 && bestHits * 2 >= chunkCount) {
                    return bestStr to true
                }
            }
        }

        // 3. Without a CMap or UTF-16BE BOM, ONLY accept pure printable ASCII 1-byte strings
        //    (reject raw CID glyph IDs or high-byte Latin-1 mojibake like 0x00C5 -> 'Å')
        if (clean.length % 2 == 0) {
            val sb = StringBuilder(clean.length / 2)
            for (idx in 0 until clean.length / 2) {
                val code = clean.substring(idx * 2, idx * 2 + 2).toInt(16)
                if (code == 9 || code == 10 || code == 13 || code in 32..126) {
                    sb.append(code.toChar())
                } else {
                    return "" to false
                }
            }
            return sb.toString() to false
        }
        return "" to false
    }

    private fun decodePdfHexString(hex: String): String {
        val clean = hex.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (clean.length < 2) return ""
        val even = if (clean.length % 2 == 0) clean else "${clean}0"
        val out = ByteArray(even.length / 2) { idx ->
            even.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
        return if (out.size >= 2 && out[0] == 0xFE.toByte() && out[1] == 0xFF.toByte()) {
            String(out, 2, out.size - 2, Charset.forName("UTF-16BE"))
        } else {
            val allPrintableAscii = out.all { b ->
                val v = b.toInt() and 0xFF
                v == 9 || v == 10 || v == 13 || v in 32..126
            }
            if (allPrintableAscii) String(out, Charsets.US_ASCII) else ""
        }
    }

    private fun isMostlyPrintable(s: String, decodedViaUnicode: Boolean = false): Boolean {
        if (s.isBlank()) return false
        var printable = 0
        for (c in s) {
            val code = c.code
            if (code == 0 || code in 1..8 || code in 11..12 || code in 14..31 || code == 127) {
                return false
            }
            val isAsciiPrintable = code in 32..126 || c == '\n' || c == '\r' || c == '\t'
            val isAllowedSymbolOrDevanagari = code in 0x0900..0x097F ||
                code in 0x2010..0x2026 ||
                code == 0x20B9 || code == 0x00B0 || code == 0x00A9 || code == 0x00AE
            val isValidUnicodeChar = decodedViaUnicode && (Character.isLetterOrDigit(c) || Character.isWhitespace(c))
            if (isAsciiPrintable || isAllowedSymbolOrDevanagari || isValidUnicodeChar) {
                printable++
            }
        }
        return printable >= (s.length * 0.85f)
    }

    /**
     * Rejects binary mojibake / unmapped CID glyph soup (e.g. `"i Å , T Å..."`)
     * so callers cleanly fall back to on-device ML Kit OCR when a PDF lacks a
     * proper `/ToUnicode` table or contains rasterized page scans.
     */
    fun isReadableExtractedText(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false

        var nonWs = 0
        var alphaNum = 0
        var suspiciousLatin1 = 0

        for (c in trimmed) {
            if (c.isWhitespace()) continue
            nonWs++
            val code = c.code
            if (code == 0 || code == 0xFFFD || code in 0xE000..0xF8FF) return false
            if (code in 0x00A1..0x00FF && code != 0x00B0 && code != 0x00A9 && code != 0x00AE) {
                suspiciousLatin1++
            }
            if (c.isLetterOrDigit()) alphaNum++
        }

        if (nonWs == 0) return false
        if (suspiciousLatin1 * 10 > nonWs) return false
        if (nonWs >= 12 && alphaNum.toFloat() / nonWs.toFloat() < 0.45f) return false

        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.size >= 6) {
            val singleCharTokens = tokens.count { it.length == 1 && !it[0].isDigit() }
            val multiCharWords = tokens.count { t -> t.length >= 2 && t.any { it.isLetterOrDigit() } }
            val avgTokenLen = nonWs.toFloat() / tokens.size.toFloat()
            if (avgTokenLen < 2.0f && singleCharTokens.toFloat() / tokens.size.toFloat() > 0.55f && multiCharWords.toFloat() / tokens.size.toFloat() < 0.35f) {
                return false
            }
        }
        return true
    }

    private fun normalizeExtractedText(raw: String): String {
        return raw.lines()
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .distinctAdjacent()
            .joinToString("\n")
            .take(MAX_TOTAL_DECODED_CHARS)
    }

    private fun List<String>.distinctAdjacent(): List<String> {
        val result = ArrayList<String>(size)
        var prev: String? = null
        for (line in this) {
            if (line != prev) {
                result.add(line)
                prev = line
            }
        }
        return result
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        if (needle.isEmpty() || fromIndex < 0) return -1
        val maxStart = haystack.size - needle.size
        var i = fromIndex
        while (i <= maxStart) {
            var j = 0
            while (j < needle.size && haystack[i + j] == needle[j]) j++
            if (j == needle.size) return i
            i++
        }
        return -1
    }

    private fun putZipText(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun escapeJson(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "")
}
