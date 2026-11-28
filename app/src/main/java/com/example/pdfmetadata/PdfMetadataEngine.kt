package com.example.pdfmetadata

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.engine.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.Deflater
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Strictly local, zero-network PDF Metadata Reader & Writer.
 *
 * - Reads `/Title`, `/Author`, `/CreationDate`, `/Subject`, `/Keywords`, `/Creator`, `/Producer`,
 *   and `/ModDate` directly from local PDF bytes (supporting literal strings, escaped characters,
 *   UTF-16BE hex strings, and incremental update precedence).
 * - Writes edited metadata losslessly via ISO 32000-1 §7.5.6 PDF Incremental Updates whenever the
 *   source PDF uses a classic cross-reference table, preserving 100% of original vector text and
 *   layout. Falls back cleanly to a fresh local PDF 1.4 rebuild when scrubbing all historical
 *   metadata or when encountering compressed XRef-stream PDFs.
 */
object PdfMetadataEngine {

    private const val MAX_RENDER_EDGE_PX = 2000

    suspend fun inspectPdf(
        context: Context,
        uri: Uri,
    ): PdfMetadataDocumentInfo = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val displayName = FileExportHelper.getDisplayName(appContext, uri)
        val reportedSize = FileExportHelper.getFileSizeBytes(appContext, uri)
        val tempFile = copyUriToTemp(appContext, uri)
        try {
            val bytes = tempFile.readBytes()
            val version = parsePdfVersion(bytes)
            val parsedMetadata = parseInfoMetadata(bytes)

            var pageCount = 0
            var coverBitmap: Bitmap? = null
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val targetW = 360
                            val scale = targetW.toFloat() / max(1, page.width).toFloat()
                            val targetH = max(120, (page.height * scale).roundToInt())
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            coverBitmap = bmp
                        }
                    }
                }
            }
            if (pageCount <= 0) {
                throw IllegalArgumentException("The selected PDF has no readable pages.")
            }
            PdfMetadataDocumentInfo(
                uri = uri,
                displayName = displayName,
                pageCount = pageCount,
                sizeBytes = max(reportedSize, tempFile.length()),
                pdfVersion = version,
                originalMetadata = parsedMetadata,
                coverPreview = coverBitmap,
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    suspend fun writeUpdatedMetadata(
        context: Context,
        uri: Uri,
        metadata: PdfMetadataFields,
        scrubAll: Boolean,
        outputBaseName: String,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfMetadataWriteResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val tempInput = copyUriToTemp(appContext, uri)
        val safeName = outputBaseName.trim().removeSuffix(".pdf").ifBlank { "EveryTool_Metadata_Updated" }
        val effectiveMeta = if (scrubAll) {
            PdfMetadataFields()
        } else {
            metadata.copy(modDateDisplay = PdfMetadataDateCodec.nowDisplay())
        }

        try {
            onProgress(0.15f, "Reading local PDF structure…")
            val originalBytes = tempInput.readBytes()
            val outFile = createNamedTempPdf(appContext, safeName)

            var usedLossless = false
            if (!scrubAll) {
                onProgress(0.45f, "Applying lossless PDF metadata update…")
                val updatedBytes = tryAppendIncrementalInfoUpdate(originalBytes, effectiveMeta)
                if (updatedBytes != null) {
                    FileOutputStream(outFile).use { it.write(updatedBytes) }
                    // Verify output still renders cleanly via Android PdfRenderer
                    val verifiedPages = countPagesSafe(outFile)
                    if (verifiedPages > 0) {
                        usedLossless = true
                    }
                }
            }

            if (!usedLossless) {
                onProgress(0.35f, if (scrubAll) "Scrubbing metadata into clean PDF…" else "Rebuilding PDF with updated metadata…")
                rebuildCleanPdfWithMetadata(
                    inputFile = tempInput,
                    outFile = outFile,
                    metadata = effectiveMeta,
                    includeInfoDict = !scrubAll && !effectiveMeta.isCompletelyEmpty,
                    onProgress = onProgress,
                )
            }

            onProgress(0.95f, "Verifying updated metadata locally…")
            val finalPages = countPagesSafe(outFile)
            val verifiedMeta = if (scrubAll) PdfMetadataFields() else parseInfoMetadata(outFile.readBytes())
            onProgress(1f, "Done")

            PdfMetadataWriteResult(
                outputFile = outFile,
                sizeBytes = outFile.length(),
                pageCount = finalPages,
                appliedMetadata = verifiedMeta,
                usedLosslessUpdate = usedLossless,
                scrubbedAll = scrubAll,
            )
        } finally {
            runCatching { tempInput.delete() }
        }
    }

    /**
     * Generates a clean 2-page local sample PDF with embedded Title, Author, Creation Date,
     * Subject, Keywords, Creator, and Producer metadata so users can immediately test viewing
     * and editing PDF metadata offline.
     */
    suspend fun createSamplePdfWithMetadata(context: Context): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val baseFile = File(dir, "sample_meta_raw_${System.nanoTime()}.pdf")
        val finalFile = File(dir, "Sample_Annual_Brief.pdf")
        val doc = PdfDocument()
        try {
            val pages = listOf(
                "Annual Strategy Brief 2026" to listOf(
                    "Prepared locally inside EveryTool Metadata Studio.",
                    "Inspect or edit Title, Author, Creation Date, Subject,",
                    "Keywords, Creator, and Producer with zero cloud upload.",
                ),
                "Privacy & Verification Notes" to listOf(
                    "• Metadata updates use lossless PDF incremental updates.",
                    "• Scrub Mode strips all Info dictionary tags completely.",
                    "• Temporary files are cleaned up automatically on exit.",
                ),
            )
            pages.forEachIndexed { idx, (heading, body) ->
                val info = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 118, 110) }
                canvas.drawRect(0f, 0f, 595f, 92f, headerPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 22f
                    isFakeBoldText = true
                }
                canvas.drawText(heading, 38f, 56f, titlePaint)

                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 14f
                }
                var y = 148f
                body.forEach { line ->
                    canvas.drawText(line, 38f, y, bodyPaint)
                    y += 32f
                }
                doc.finishPage(page)
            }
            FileOutputStream(baseFile).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }

        val initialMeta = PdfMetadataFields(
            title = "Annual Strategy Brief 2026",
            author = "Minesaf Studio Team",
            creationDateDisplay = PdfMetadataDateCodec.nowDisplay(),
            subject = "Quarterly Product Roadmap",
            keywords = "strategy, roadmap, 2026, local",
            creator = "EveryTool Document Engine",
            producer = "EveryTool On-Device PDF Writer",
            modDateDisplay = PdfMetadataDateCodec.nowDisplay(),
        )
        val patched = tryAppendIncrementalInfoUpdate(baseFile.readBytes(), initialMeta)
        if (patched != null) {
            FileOutputStream(finalFile).use { it.write(patched) }
        } else {
            baseFile.copyTo(finalFile, overwrite = true)
        }
        runCatching { baseFile.delete() }
        finalFile
    }

    /**
     * Parses the PDF `/Info` dictionary fields directly from raw local PDF bytes.
     * Takes the LAST occurrence of each key so incremental updates win over older values.
     */
    fun parseInfoMetadata(bytes: ByteArray): PdfMetadataFields {
        val text = String(bytes, Charsets.ISO_8859_1)

        fun extractLatestField(key: String): String {
            // Search both literal (...) and hex <...> forms and take whichever appears last in the file
            val literalRegex = Regex("/$key\\s*\\(((?:\\\\.|[^\\\\()])*)\\)")
            val hexRegex = Regex("/$key\\s*<([0-9A-Fa-f\\s]{2,1200})>")

            val lastLiteral = literalRegex.findAll(text).lastOrNull()
            val lastHex = hexRegex.findAll(text).lastOrNull()

            return when {
                lastLiteral == null && lastHex == null -> ""
                lastLiteral != null && (lastHex == null || lastLiteral.range.first > lastHex.range.first) ->
                    unescapePdfLiteral(lastLiteral.groupValues[1]).trim()
                lastHex != null -> decodePdfHexString(lastHex.groupValues[1]).trim()
                else -> ""
            }
        }

        return PdfMetadataFields(
            title = extractLatestField("Title"),
            author = extractLatestField("Author"),
            creationDateDisplay = PdfMetadataDateCodec.toDisplayDate(extractLatestField("CreationDate")),
            subject = extractLatestField("Subject"),
            keywords = extractLatestField("Keywords"),
            creator = extractLatestField("Creator"),
            producer = extractLatestField("Producer"),
            modDateDisplay = PdfMetadataDateCodec.toDisplayDate(extractLatestField("ModDate")),
        )
    }

    /**
     * Appends an ISO 32000-1 §7.5.6 incremental update containing a new `/Info` object and updated
     * `trailer` pointing `/Info` to it, leaving all original document content untouched.
     */
    private fun tryAppendIncrementalInfoUpdate(
        originalBytes: ByteArray,
        metadata: PdfMetadataFields,
    ): ByteArray? {
        val text = String(originalBytes, Charsets.ISO_8859_1)
        val startXrefMatch = Regex("startxref\\s+(\\d+)").findAll(text).lastOrNull() ?: return null
        val prevXrefOffset = startXrefMatch.groupValues[1].toLongOrNull() ?: return null

        // Classic trailer dictionary required for plain-table incremental update
        val trailerMatch = Regex("trailer\\s*<<([\\s\\S]*?)>>").findAll(text).lastOrNull() ?: return null
        val trailerBody = trailerMatch.groupValues[1]

        val rootRef = Regex("/Root\\s+(\\d+\\s+\\d+\\s+R)").find(trailerBody)?.groupValues?.get(1) ?: return null
        val prevSize = Regex("/Size\\s+(\\d+)").find(trailerBody)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val newInfoObjId = prevSize.coerceAtLeast(1)
        val newSize = newInfoObjId + 1

        val infoDict = buildInfoDictionaryString(metadata)

        val out = ByteArrayOutputStream(originalBytes.size + 1024)
        out.write(originalBytes)
        if (originalBytes.isNotEmpty() && originalBytes.last() != '\n'.code.toByte()) {
            out.write('\n'.code)
        }

        val infoObjOffset = out.size().toLong()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))

        writeAscii("$newInfoObjId 0 obj\n$infoDict\nendobj\n")

        val newXrefOffset = out.size().toLong()
        writeAscii("xref\n")
        writeAscii("0 1\n")
        writeAscii("0000000000 65535 f \n")
        writeAscii("$newInfoObjId 1\n")
        writeAscii(String.format(Locale.US, "%010d 00000 n \n", infoObjOffset))

        writeAscii(
            "trailer\n<< /Size $newSize /Root $rootRef /Info $newInfoObjId 0 R /Prev $prevXrefOffset >>\n" +
                "startxref\n$newXrefOffset\n%%EOF\n",
        )
        return out.toByteArray()
    }

    /**
     * Cleanly rebuilds a fresh PDF 1.4 without prior history/metadata (used for Scrub All Metadata
     * or as fallback when a PDF uses compressed XRef streams).
     */
    private suspend fun rebuildCleanPdfWithMetadata(
        inputFile: File,
        outFile: File,
        metadata: PdfMetadataFields,
        includeInfoDict: Boolean,
        onProgress: (Float, String) -> Unit,
    ) {
        data class PageImg(val pageW: Int, val pageH: Int, val imgW: Int, val imgH: Int, val jpeg: ByteArray)
        val pages = mutableListOf<PageImg>()

        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                for (i in 0 until total) {
                    coroutineContext.ensureActive()
                    onProgress(0.35f + 0.55f * ((i + 0.5f) / max(1, total)), "Rebuilding page ${i + 1} of $total…")
                    renderer.openPage(i).use { src ->
                        val pageW = max(72, src.width)
                        val pageH = max(72, src.height)
                        val rawW = (pageW * 2f).roundToInt()
                        val rawH = (pageH * 2f).roundToInt()
                        val clamp = min(1f, MAX_RENDER_EDGE_PX.toFloat() / max(1, max(rawW, rawH)).toFloat())
                        val bmpW = max(240, (rawW * clamp).roundToInt())
                        val bmpH = max(240, (rawH * clamp).roundToInt())

                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        src.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val jpeg = ByteArrayOutputStream().use { bos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 86, bos)
                            bos.toByteArray()
                        }
                        bmp.recycle()
                        pages.add(PageImg(pageW, pageH, bmpW, bmpH, jpeg))
                    }
                }
            }
        }

        val buffer = ByteArrayOutputStream()
        fun writeAscii(s: String) = buffer.write(s.toByteArray(Charsets.US_ASCII))
        writeAscii("%PDF-1.4\n")
        buffer.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        val totalObjects = 2 + pages.size * 3 + if (includeInfoDict) 1 else 0
        val offsets = LongArray(totalObjects + 1)

        fun beginObj(id: Int) {
            offsets[id] = buffer.size().toLong()
            writeAscii("$id 0 obj\n")
        }

        beginObj(1)
        writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        val kids = (0 until pages.size).joinToString(" ") { "${3 + it * 3} 0 R" }
        beginObj(2)
        writeAscii("<< /Type /Pages /Count ${pages.size} /Kids [$kids] >>\nendobj\n")

        pages.forEachIndexed { idx, p ->
            val pId = 3 + idx * 3
            val imgId = pId + 1
            val contentId = pId + 2

            beginObj(pId)
            writeAscii(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${p.pageW} ${p.pageH}] " +
                    "/Resources << /XObject << /Im0 $imgId 0 R >> /ProcSet [/PDF /ImageC] >> " +
                    "/Contents $contentId 0 R >>\nendobj\n",
            )

            beginObj(imgId)
            writeAscii(
                "<< /Type /XObject /Subtype /Image /Width ${p.imgW} /Height ${p.imgH} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${p.jpeg.size} >>\nstream\n",
            )
            buffer.write(p.jpeg)
            writeAscii("\nendstream\nendobj\n")

            val cmd = deflate("q ${p.pageW} 0 0 ${p.pageH} 0 0 cm /Im0 Do Q\n".toByteArray(Charsets.US_ASCII))
            beginObj(contentId)
            writeAscii("<< /Filter /FlateDecode /Length ${cmd.size} >>\nstream\n")
            buffer.write(cmd)
            writeAscii("\nendstream\nendobj\n")
        }

        val infoId = if (includeInfoDict) totalObjects else -1
        if (infoId > 0) {
            beginObj(infoId)
            writeAscii("${buildInfoDictionaryString(metadata)}\nendobj\n")
        }

        val xrefPos = buffer.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n0000000000 65535 f \n")
        for (id in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[id]))
        }
        val infoRef = if (infoId > 0) " /Info $infoId 0 R" else ""
        writeAscii("trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R$infoRef >>\nstartxref\n$xrefPos\n%%EOF\n")

        FileOutputStream(outFile).use { it.write(buffer.toByteArray()) }
    }

    private fun buildInfoDictionaryString(meta: PdfMetadataFields): String {
        val entries = mutableListOf<String>()
        fun addField(key: String, value: String) {
            val trimmed = value.trim()
            if (trimmed.isNotEmpty()) {
                entries.add("/$key ${encodePdfString(trimmed)}")
            }
        }
        addField("Title", meta.title)
        addField("Author", meta.author)
        addField("Subject", meta.subject)
        addField("Keywords", meta.keywords)
        addField("Creator", meta.creator)
        addField("Producer", meta.producer)
        if (meta.creationDateDisplay.isNotBlank()) {
            addField("CreationDate", PdfMetadataDateCodec.toPdfDateString(meta.creationDateDisplay))
        }
        if (meta.modDateDisplay.isNotBlank()) {
            addField("ModDate", PdfMetadataDateCodec.toPdfDateString(meta.modDateDisplay))
        }
        return "<< ${entries.joinToString(" ")} >>"
    }

    private fun encodePdfString(value: String): String {
        val isPureAscii = value.all { it.code in 32..126 }
        return if (isPureAscii) {
            val escaped = value
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
            "($escaped)"
        } else {
            // UTF-16BE with BOM for full international character support
            val bytes = value.toByteArray(Charsets.UTF_16BE)
            val sb = StringBuilder("<FEFF")
            for (b in bytes) {
                sb.append(String.format(Locale.US, "%02X", b.toInt() and 0xFF))
            }
            sb.append(">")
            sb.toString()
        }
    }

    private fun unescapePdfLiteral(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                i++
                when (val next = raw[i]) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '(', ')', '\\' -> sb.append(next)
                    in '0'..'7' -> {
                        val oct = raw.substring(i, min(i + 3, raw.length)).takeWhile { it in '0'..'7' }
                        sb.append(oct.toInt(8).toChar())
                        i += oct.length - 1
                    }
                    else -> sb.append(next)
                }
            } else {
                sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    private fun decodePdfHexString(hexRaw: String): String {
        val clean = hexRaw.filter { !it.isWhitespace() }
        if (clean.length < 2) return ""
        val even = if (clean.length % 2 == 0) clean else "${clean}0"
        val bytes = ByteArray(even.length / 2) { idx ->
            even.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
        return if (bytes.size >= 2 && (bytes[0].toInt() and 0xFF) == 0xFE && (bytes[1].toInt() and 0xFF) == 0xFF) {
            String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        } else {
            String(bytes, Charsets.ISO_8859_1)
        }
    }

    private fun parsePdfVersion(bytes: ByteArray): String {
        val head = String(bytes, 0, min(bytes.size, 32), Charsets.ISO_8859_1)
        return Regex("%PDF-(\\d\\.\\d)").find(head)?.groupValues?.get(1)?.let { "PDF $it" } ?: "PDF"
    }

    private fun deflate(data: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(data)
        deflater.finish()
        val out = ByteArrayOutputStream(data.size)
        val buf = ByteArray(512)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun countPagesSafe(file: File): Int = try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    } catch (_: Exception) {
        0
    }

    private fun copyUriToTemp(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val temp = File(dir, "pdfmeta_in_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Could not open the selected PDF file.")
        return temp
    }

    private fun createNamedTempPdf(context: Context, baseName: String): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val clean = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(56).ifBlank { "EveryTool_Metadata_Updated" }
        return File(dir, "${clean}.pdf")
    }
}
