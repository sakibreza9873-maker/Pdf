package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class BarcodeOutputFormat(val label: String) {
    QR_CODE("QR Code"),
    CODE_128("Code-128 Barcode"),
}

data class ScannedCodeResult(
    val formatLabel: String,
    val contentType: String,
    val rawValue: String,
    val isUrl: Boolean,
)

/**
 * 100% On-Device Pure-Kotlin QR Code (ISO/IEC 18004, Versions 1..6, ECC Level M)
 * and Code-128B Barcode generator + on-device scanner.
 * Zero external bloat, instant compilation, crisp scannable bitmaps.
 */
object QrBarcodeEngine {

    // =========================================================================
    // 1. PURE-KOTLIN QR CODE GENERATOR (Byte Mode, ECC Level M, Versions 1..6)
    // =========================================================================
    private data class QrVersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocks: Int,
        val alignmentCenters: IntArray,
    )

    private val qrSpecs = listOf(
        QrVersionSpec(1, 21, 16, 10, 1, intArrayOf()),
        QrVersionSpec(2, 25, 28, 16, 1, intArrayOf(6, 18)),
        QrVersionSpec(3, 29, 44, 26, 1, intArrayOf(6, 22)),
        QrVersionSpec(4, 33, 64, 18, 2, intArrayOf(6, 26)),
        QrVersionSpec(5, 37, 86, 24, 2, intArrayOf(6, 30)),
        QrVersionSpec(6, 41, 108, 16, 4, intArrayOf(6, 34)),
    )

    // Precomputed format info bits for ECC Level M (00) and Masks 0..7 (with BCH + XOR 0x5412)
    private val formatInfoM = intArrayOf(
        0x5412, 0x5125, 0x5E7C, 0x5B4B, 0x45F9, 0x40CE, 0x4F97, 0x4AA0,
    )

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 720,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
    ): Bitmap {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val trimmedBytes = if (rawBytes.size > 104) rawBytes.copyOf(104) else rawBytes
        val spec = qrSpecs.firstOrNull { trimmedBytes.size + 2 <= it.dataCodewords } ?: qrSpecs.last()

        val codewords = buildFinalCodewords(trimmedBytes, spec)
        val n = spec.size
        val isFunction = Array(n) { BooleanArray(n) }
        val baseModules = Array(n) { BooleanArray(n) }

        placeFinder(baseModules, isFunction, 0, 0)
        placeFinder(baseModules, isFunction, n - 7, 0)
        placeFinder(baseModules, isFunction, 0, n - 7)

        // Timing patterns
        for (i in 8 until n - 8) {
            setFunctionModule(baseModules, isFunction, i, 6, i % 2 == 0)
            setFunctionModule(baseModules, isFunction, 6, i, i % 2 == 0)
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                val overlapsFinder = (cx == 6 && cy == 6) ||
                    (cx == 6 && cy == n - 7) ||
                    (cx == n - 7 && cy == 6)
                if (!overlapsFinder) {
                    placeAlignment(baseModules, isFunction, cx, cy)
                }
            }
        }

        // Dark module & reserve format info areas
        setFunctionModule(baseModules, isFunction, 8, n - 8, true)
        reserveFormatAreas(isFunction, n)

        // Place data bits in zig-zag columns
        placeDataBits(baseModules, isFunction, codewords, n)

        // Choose mask (0..7) with lowest penalty score
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix = baseModules
        for (mask in 0..7) {
            val candidate = applyMask(baseModules, isFunction, mask, n)
            writeFormatInfo(candidate, formatInfoM[mask], n)
            val penalty = computePenalty(candidate, n)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = candidate
            }
        }
        writeFormatInfo(bestMatrix, formatInfoM[bestMask], n)

        val quiet = 4
        val totalModules = n + quiet * 2
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(backgroundColor)
        val paint = Paint().apply {
            color = foregroundColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        val cell = sizePx.toFloat() / totalModules.toFloat()
        for (y in 0 until n) {
            for (x in 0 until n) {
                if (bestMatrix[y][x]) {
                    val left = (x + quiet) * cell
                    val top = (y + quiet) * cell
                    canvas.drawRect(left, top, left + cell + 0.5f, top + cell + 0.5f, paint)
                }
            }
        }
        return bmp
    }

    private fun buildFinalCodewords(data: ByteArray, spec: QrVersionSpec): IntArray {
        val bits = mutableListOf<Int>()
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        // Byte mode indicator (0100) + 8-bit char count
        appendBits(0b0100, 4)
        appendBits(data.size, 8)
        for (b in data) appendBits(b.toInt() and 0xFF, 8)

        val maxBits = spec.dataCodewords * 8
        val terminatorLen = minOf(4, maxBits - bits.size)
        repeat(terminatorLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < maxBits) {
            appendBits(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataCw = IntArray(spec.dataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            v
        }

        val blockSize = spec.dataCodewords / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { b ->
            dataCw.copyOfRange(b * blockSize, (b + 1) * blockSize)
        }
        val ecBlocks = Array(spec.numBlocks) { b ->
            reedSolomonCompute(dataBlocks[b], spec.ecCodewordsPerBlock)
        }

        val result = IntArray(spec.dataCodewords + spec.numBlocks * spec.ecCodewordsPerBlock)
        var out = 0
        for (i in 0 until blockSize) {
            for (b in 0 until spec.numBlocks) result[out++] = dataBlocks[b][i]
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in 0 until spec.numBlocks) result[out++] = ecBlocks[b][i]
        }
        return result
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        var x = a
        var y = b
        var r = 0
        while (y > 0) {
            if ((y and 1) != 0) r = r xor x
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
            y = y ushr 1
        }
        return r
    }

    private fun reedSolomonCompute(data: IntArray, ecLen: Int): IntArray {
        var gen = intArrayOf(1)
        var root = 1
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMultiply(gen[j], root)
            }
            gen = next
            root = gfMultiply(root, 2)
        }
        val rem = IntArray(ecLen)
        for (d in data) {
            val factor = d xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                rem[j] = rem[j] xor gfMultiply(gen[j + 1], factor)
            }
        }
        return rem
    }

    private fun setFunctionModule(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, x: Int, y: Int, dark: Boolean) {
        if (x in modules.indices && y in modules.indices) {
            modules[y][x] = dark
            isFunc[y][x] = true
        }
    }

    private fun placeFinder(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, ox: Int, oy: Int) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val x = ox + dx
                val y = oy + dy
                if (x in modules.indices && y in modules.indices) {
                    val dark = dx in 0..6 && dy in 0..6 && (
                        dx == 0 || dx == 6 || dy == 0 || dy == 6 || (dx in 2..4 && dy in 2..4)
                        )
                    setFunctionModule(modules, isFunc, x, y, dark)
                }
            }
        }
    }

    private fun placeAlignment(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, cx: Int, cy: Int) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dark = kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1
                setFunctionModule(modules, isFunc, cx + dx, cy + dy, dark)
            }
        }
    }

    private fun reserveFormatAreas(isFunc: Array<BooleanArray>, n: Int) {
        for (i in 0..8) {
            if (i != 6) {
                isFunc[8][i] = true
                isFunc[i][8] = true
            }
        }
        for (i in n - 8 until n) {
            isFunc[8][i] = true
            isFunc[i][8] = true
        }
    }

    private fun placeDataBits(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, codewords: IntArray, n: Int) {
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var right = n - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until n) {
                val y = if (upward) n - 1 - step else step
                for (dx in 0..1) {
                    val x = right - dx
                    if (!isFunc[y][x]) {
                        val dark = if (bitIndex < totalBits) {
                            ((codewords[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1) != 0
                        } else false
                        modules[y][x] = dark
                        bitIndex++
                    }
                }
            }
            right -= 2
            upward = !upward
        }
    }

    private fun applyMask(base: Array<BooleanArray>, isFunc: Array<BooleanArray>, mask: Int, n: Int): Array<BooleanArray> {
        return Array(n) { y ->
            BooleanArray(n) { x ->
                if (isFunc[y][x]) {
                    base[y][x]
                } else {
                    val invert = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (y / 2 + x / 3) % 2 == 0
                        5 -> (x * y) % 2 + (x * y) % 3 == 0
                        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                        else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                    }
                    base[y][x] xor invert
                }
            }
        }
    }

    private fun writeFormatInfo(modules: Array<BooleanArray>, bits: Int, n: Int) {
        val coordsA = arrayOf(
            0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8, 7 to 8, 8 to 8,
            8 to 7, 8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
        )
        val coordsB = arrayOf(
            8 to n - 1, 8 to n - 2, 8 to n - 3, 8 to n - 4, 8 to n - 5, 8 to n - 6, 8 to n - 7,
            n - 8 to 8, n - 7 to 8, n - 6 to 8, n - 5 to 8, n - 4 to 8, n - 3 to 8, n - 2 to 8, n - 1 to 8,
        )
        for (i in 0 until 15) {
            val dark = ((bits ushr (14 - i)) and 1) != 0
            val (ax, ay) = coordsA[i]
            val (bx, by) = coordsB[i]
            modules[ay][ax] = dark
            modules[by][bx] = dark
        }
    }

    private fun computePenalty(m: Array<BooleanArray>, n: Int): Int {
        var penalty = 0
        for (y in 0 until n) {
            var run = 1
            for (x in 1 until n) {
                if (m[y][x] == m[y][x - 1]) {
                    run++
                    if (run == 5) penalty += 3 else if (run > 5) penalty += 1
                } else run = 1
            }
        }
        for (x in 0 until n) {
            var run = 1
            for (y in 1 until n) {
                if (m[y][x] == m[y - 1][x]) {
                    run++
                    if (run == 5) penalty += 3 else if (run > 5) penalty += 1
                } else run = 1
            }
        }
        return penalty
    }

    // =========================================================================
    // 2. PURE-KOTLIN CODE-128B BARCODE GENERATOR
    // =========================================================================
    private val code128Patterns = arrayOf(
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312", "132212", "221213",
        "221312", "231212", "112232", "122132", "122231", "113222", "123122", "123221", "223211", "221132",
        "221231", "213212", "223112", "312131", "311222", "321122", "321221", "312212", "322112", "322211",
        "212123", "212321", "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121", "313121", "211331",
        "231131", "213113", "213311", "213131", "311123", "311321", "331121", "312113", "312311", "332111",
        "314111", "221411", "431111", "111224", "111422", "121124", "121421", "141122", "141221", "112214",
        "112412", "122114", "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112", "421211", "212141",
        "214121", "412121", "111143", "111341", "131141", "114113", "114311", "411113", "411311", "113141",
        "114131", "311141", "411131", "211412", "211214", "211232", "2331112",
    )

    fun generateCode128Bitmap(
        content: String,
        widthPx: Int = 920,
        heightPx: Int = 340,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
    ): Bitmap {
        val sanitized = content.filter { it.code in 32..126 }.take(38).ifEmpty { "FASYNQ" }
        val codes = mutableListOf(104) // Start Code B
        var checksum = 104
        sanitized.forEachIndexed { idx, ch ->
            val value = ch.code - 32
            codes.add(value)
            checksum += value * (idx + 1)
        }
        codes.add(checksum % 103)
        codes.add(106) // Stop

        val bars = mutableListOf<Boolean>()
        repeat(10) { bars.add(false) } // Quiet zone left
        for (code in codes) {
            val pat = code128Patterns[code]
            pat.forEachIndexed { idx, digitChar ->
                val isBar = idx % 2 == 0
                val width = digitChar - '0'
                repeat(width) { bars.add(isBar) }
            }
        }
        repeat(10) { bars.add(false) } // Quiet zone right

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(backgroundColor)

        val barPaint = Paint().apply {
            color = foregroundColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        val barTop = heightPx * 0.10f
        val barBottom = heightPx * 0.74f
        val moduleWidth = widthPx.toFloat() / bars.size.toFloat()
        bars.forEachIndexed { idx, dark ->
            if (dark) {
                val left = idx * moduleWidth
                canvas.drawRect(left, barTop, left + moduleWidth + 0.4f, barBottom, barPaint)
            }
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foregroundColor
            textSize = (heightPx * 0.11f).coerceIn(18f, 38f)
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(sanitized, widthPx / 2f, heightPx * 0.90f, textPaint)
        return bmp
    }

    // =========================================================================
    // 3. ON-DEVICE CODE-128 SCANLINE + ML KIT TEXT/CODE SCANNER
    // =========================================================================
    suspend fun scanFromBitmap(bitmap: Bitmap): ScannedCodeResult? = withContext(Dispatchers.Default) {
        // 1. Try direct Code-128 scanline decode first
        decodeCode128FromBitmap(bitmap)?.let { decoded ->
            return@withContext classifyValue("Code-128 Barcode", decoded)
        }

        // 2. Offline ML Kit Text Recognition for printed codes, URLs, serial numbers, UPI, Wi-Fi labels
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val visionText = suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        val text = visionText.text.trim()
        if (text.isBlank()) return@withContext null

        val urlRegex = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)
        val urlMatch = urlRegex.find(text)?.value
        if (urlMatch != null) {
            return@withContext classifyValue("Smart Code / Link", urlMatch)
        }
        val upiMatch = Regex("upi://[^\\s]+", RegexOption.IGNORE_CASE).find(text)?.value
        if (upiMatch != null) {
            return@withContext ScannedCodeResult("Payment / UPI", "UPI Link", upiMatch, isUrl = false)
        }
        val compact = text.lines().firstOrNull { it.isNotBlank() }?.trim() ?: text
        classifyValue("Scanned Code / Label", compact)
    }

    private fun decodeCode128FromBitmap(bitmap: Bitmap): String? {
        val sampleRows = listOf(0.50f, 0.42f, 0.58f, 0.35f, 0.65f)
        val w = bitmap.width
        val h = bitmap.height
        if (w < 60 || h < 20) return null

        val patternLookup = HashMap<String, Int>(107)
        for (i in 0..105) patternLookup[code128Patterns[i]] = i

        for (ratio in sampleRows) {
            val y = (h * ratio).toInt().coerceIn(0, h - 1)
            val luma = IntArray(w) { x ->
                val p = bitmap.getPixel(x, y)
                (Color.red(p) * 3 + Color.green(p) * 6 + Color.blue(p)) / 10
            }
            val minL = luma.minOrNull() ?: continue
            val maxL = luma.maxOrNull() ?: continue
            if (maxL - minL < 45) continue
            val threshold = (minL + maxL) / 2

            val runs = mutableListOf<Pair<Boolean, Int>>()
            var curDark = luma[0] < threshold
            var count = 1
            for (x in 1 until w) {
                val dark = luma[x] < threshold
                if (dark == curDark) {
                    count++
                } else {
                    runs.add(curDark to count)
                    curDark = dark
                    count = 1
                }
            }
            runs.add(curDark to count)

            // Search for Start Code B (211214) on dark-first 6-run windows
            var idx = 0
            while (idx + 6 <= runs.size) {
                if (runs[idx].first) {
                    val startSum = (0 until 6).sumOf { runs[idx + it].second }
                    val unit = startSum / 11.0
                    if (unit >= 0.8) {
                        val startPat = buildString {
                            for (k in 0 until 6) append(kotlin.math.round(runs[idx + k].second / unit).toInt().coerceIn(1, 4))
                        }
                        if (startPat == "211214") {
                            val decodedCodes = mutableListOf<Int>()
                            var pos = idx + 6
                            while (pos + 6 <= runs.size) {
                                val symSum = (0 until 6).sumOf { runs[pos + it].second }
                                val localUnit = symSum / 11.0
                                if (localUnit < 0.7) break
                                val pat = buildString {
                                    for (k in 0 until 6) append(kotlin.math.round(runs[pos + k].second / localUnit).toInt().coerceIn(1, 4))
                                }
                                if (pat.startsWith("233111")) break
                                val codeVal = patternLookup[pat] ?: break
                                decodedCodes.add(codeVal)
                                pos += 6
                            }
                            if (decodedCodes.size >= 2) {
                                val payload = decodedCodes.dropLast(1)
                                val check = decodedCodes.last()
                                var sum = 104
                                payload.forEachIndexed { i, v -> sum += v * (i + 1) }
                                if (sum % 103 == check) {
                                    return payload.map { (it + 32).toChar() }.joinToString("")
                                }
                            }
                        }
                    }
                }
                idx++
            }
        }
        return null
    }

    private fun classifyValue(formatLabel: String, value: String): ScannedCodeResult {
        val trimmed = value.trim()
        val isUrl = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        val contentType = when {
            isUrl -> "Website URL"
            trimmed.startsWith("WIFI:", ignoreCase = true) -> "Wi-Fi Network"
            trimmed.startsWith("upi://", ignoreCase = true) -> "UPI Payment"
            trimmed.startsWith("mailto:", ignoreCase = true) || trimmed.contains("@") -> "Email"
            trimmed.matches(Regex("^[+]?[0-9\\-\\s]{7,18}$")) -> "Phone / Number"
            else -> "Text / Serial"
        }
        return ScannedCodeResult(
            formatLabel = formatLabel,
            contentType = contentType,
            rawValue = trimmed,
            isUrl = isUrl,
        )
    }
}
