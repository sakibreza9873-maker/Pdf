package com.example.engine

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Pure Kotlin engines for the 12 new Developer, Web & Text Utilities:
 * base64_codec, hex_binary_ascii_converter, markdown_html_converter, json_diff_checker,
 * text_diff_checker, hmac_sha256_generator, toml_json_converter, query_string_parser,
 * crontab_next_runs, lorem_ipsum_generator, slug_case_normalizer, semver_comparator
 */
object DevExtendedToolsEngine {

    val allExtendedDevToolIds: Set<String> = setOf(
        "base64_codec",
        "hex_binary_ascii_converter",
        "markdown_html_converter",
        "json_diff_checker",
        "text_diff_checker",
        "hmac_sha256_generator",
        "toml_json_converter",
        "query_string_parser",
        "crontab_next_runs",
        "lorem_ipsum_generator",
        "slug_case_normalizer",
        "semver_comparator",
    )

    fun base64Transform(input: String, decode: Boolean, urlSafe: Boolean = false): DevTransformResult {
        if (input.isEmpty()) return DevTransformResult("", false, "Enter text or Base64 payload.")
        return try {
            if (decode) {
                val clean = input.trim().let { raw ->
                    val rem = raw.length % 4
                    if (rem == 0) raw else raw + "=".repeat(4 - rem)
                }
                val bytes = if (urlSafe || clean.contains('-') || clean.contains('_')) {
                    Base64.getUrlDecoder().decode(clean)
                } else {
                    Base64.getDecoder().decode(clean)
                }
                DevTransformResult(String(bytes, StandardCharsets.UTF_8), true, "Decoded ${bytes.size} bytes")
            } else {
                val rawBytes = input.toByteArray(StandardCharsets.UTF_8)
                val out = if (urlSafe) {
                    Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes)
                } else {
                    Base64.getEncoder().encodeToString(rawBytes)
                }
                DevTransformResult(out, true, "Encoded ${rawBytes.size} bytes (${out.length} chars)")
            }
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Invalid Base64 input", false, "Base64 error")
        }
    }

    /**
     * Converts between UTF-8 Text, Hexadecimal, Binary, and Decimal byte values.
     */
    fun convertEncodingFormats(input: String, fromMode: Int): DevTransformResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter text, hex, or binary first.")
        return try {
            val bytes: ByteArray = when (fromMode) {
                1 -> { // Hex
                    val clean = trimmed.replace(Regex("[^0-9a-fA-F]"), "")
                    require(clean.length % 2 == 0 && clean.isNotEmpty()) { "Hex input must have an even number of hex digits." }
                    ByteArray(clean.length / 2) { idx -> clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte() }
                }
                2 -> { // Binary
                    val groups = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    val bits = if (groups.size > 1) groups else trimmed.chunked(8)
                    ByteArray(bits.size) { idx -> bits[idx].toInt(2).toByte() }
                }
                else -> input.toByteArray(StandardCharsets.UTF_8)
            }
            val utf8 = String(bytes, StandardCharsets.UTF_8)
            val hex = bytes.joinToString(" ") { "%02X".format(it) }
            val bin = bytes.joinToString(" ") { Integer.toBinaryString(it.toInt() and 0xFF).padStart(8, '0') }
            val dec = bytes.joinToString(" ") { (it.toInt() and 0xFF).toString() }
            val out = buildString {
                appendLine("UTF-8 Text:\n$utf8")
                appendLine("\nHexadecimal:\n$hex")
                appendLine("\nBinary (8-bit):\n$bin")
                append("\nDecimal Bytes:\n$dec")
            }
            DevTransformResult(out, true, "Converted ${bytes.size} byte(s)")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Conversion failed", false, "Format error")
        }
    }

    fun markdownToHtml(markdown: String): DevTransformResult {
        if (markdown.isBlank()) return DevTransformResult("", false, "Enter Markdown content.")
        val sb = StringBuilder()
        var inList = false
        for (line in markdown.lines()) {
            val t = line.trim()
            if (t.startsWith("- ") || t.startsWith("* ")) {
                if (!inList) {
                    sb.appendLine("<ul>")
                    inList = true
                }
                sb.appendLine("  <li>${inlineMarkdownToHtml(t.drop(2).trim())}</li>")
            } else {
                if (inList) {
                    sb.appendLine("</ul>")
                    inList = false
                }
                when {
                    t.isEmpty() -> Unit
                    t.startsWith("### ") -> sb.appendLine("<h3>${inlineMarkdownToHtml(t.drop(4))}</h3>")
                    t.startsWith("## ") -> sb.appendLine("<h2>${inlineMarkdownToHtml(t.drop(3))}</h2>")
                    t.startsWith("# ") -> sb.appendLine("<h1>${inlineMarkdownToHtml(t.drop(2))}</h1>")
                    t.startsWith("> ") -> sb.appendLine("<blockquote>${inlineMarkdownToHtml(t.drop(2))}</blockquote>")
                    else -> sb.appendLine("<p>${inlineMarkdownToHtml(t)}</p>")
                }
            }
        }
        if (inList) sb.appendLine("</ul>")
        return DevTransformResult(sb.toString().trim(), true, "Converted Markdown to semantic HTML")
    }

    private fun inlineMarkdownToHtml(text: String): String {
        var out = text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        out = Regex("\\*\\*([^*]+)\\*\\*").replace(out, "<strong>$1</strong>")
        out = Regex("\\*([^*]+)\\*").replace(out, "<em>$1</em>")
        out = Regex("`([^`]+)`").replace(out, "<code>$1</code>")
        out = Regex("\\[([^\\]]+)]\\(([^)]+)\\)").replace(out, """<a href="$2">$1</a>""")
        return out
    }

    fun htmlToMarkdown(html: String): DevTransformResult {
        if (html.isBlank()) return DevTransformResult("", false, "Enter HTML markup.")
        var out = html
            .replace(Regex("<h1[^>]*>(.*?)</h1>", RegexOption.IGNORE_CASE), "# $1\n")
            .replace(Regex("<h2[^>]*>(.*?)</h2>", RegexOption.IGNORE_CASE), "## $1\n")
            .replace(Regex("<h3[^>]*>(.*?)</h3>", RegexOption.IGNORE_CASE), "### $1\n")
            .replace(Regex("<strong[^>]*>(.*?)</strong>", RegexOption.IGNORE_CASE), "**$1**")
            .replace(Regex("<b[^>]*>(.*?)</b>", RegexOption.IGNORE_CASE), "**$1**")
            .replace(Regex("<em[^>]*>(.*?)</em>", RegexOption.IGNORE_CASE), "*$1*")
            .replace(Regex("<code[^>]*>(.*?)</code>", RegexOption.IGNORE_CASE), "`$1`")
            .replace(Regex("<li[^>]*>(.*?)</li>", RegexOption.IGNORE_CASE), "- $1\n")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]+>"), "")
        out = DevWebSecurityEngine.decodeHtmlEntities(out).trim()
        return DevTransformResult(out, true, "Converted HTML to clean Markdown")
    }

    fun diffJson(leftJson: String, rightJson: String): DevTransformResult {
        return try {
            val left = PureJsonCodec.parse(leftJson.trim())
            val right = PureJsonCodec.parse(rightJson.trim())
            val diffs = mutableListOf<String>()
            collectJsonDiffs("$", left, right, diffs)
            val body = if (diffs.isEmpty()) {
                "No structural or value differences detected (JSON A == JSON B)."
            } else {
                diffs.joinToString("\n")
            }
            DevTransformResult(body, true, "${diffs.size} difference(s) found")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Invalid JSON input", false, "JSON parse error")
        }
    }

    private fun collectJsonDiffs(path: String, a: Any?, b: Any?, out: MutableList<String>) {
        if (a is Map<*, *> && b is Map<*, *>) {
            val allKeys = (a.keys + b.keys).mapNotNull { it?.toString() }.distinct().sorted()
            for (k in allKeys) {
                val p = "$path.$k"
                if (!a.containsKey(k)) {
                    out += "+ ADDED   $p = ${b[k]}"
                } else if (!b.containsKey(k)) {
                    out += "- REMOVED $p (was ${a[k]})"
                } else {
                    collectJsonDiffs(p, a[k], b[k], out)
                }
            }
        } else if (a is List<*> && b is List<*>) {
            val maxLen = maxOf(a.size, b.size)
            for (i in 0 until maxLen) {
                val p = "$path[$i]"
                when {
                    i >= a.size -> out += "+ ADDED   $p = ${b[i]}"
                    i >= b.size -> out += "- REMOVED $p (was ${a[i]})"
                    else -> collectJsonDiffs(p, a[i], b[i], out)
                }
            }
        } else if (a != b) {
            out += "~ CHANGED $path: $a  ->  $b"
        }
    }

    fun diffTextLines(leftText: String, rightText: String): DevTransformResult {
        val a = leftText.lines()
        val b = rightText.lines()
        val n = a.size
        val m = b.size
        val lcs = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                lcs[i][j] = if (a[i] == b[j]) 1 + lcs[i + 1][j + 1] else maxOf(lcs[i + 1][j], lcs[i][j + 1])
            }
        }
        val lines = mutableListOf<String>()
        var added = 0
        var removed = 0
        var i = 0
        var j = 0
        while (i < n || j < m) {
            when {
                i < n && j < m && a[i] == b[j] -> {
                    lines += "  ${a[i]}"
                    i++; j++
                }
                j < m && (i == n || lcs[i][j + 1] >= lcs[i + 1][j]) -> {
                    lines += "+ ${b[j]}"
                    added++; j++
                }
                else -> {
                    lines += "- ${a[i]}"
                    removed++; i++
                }
            }
        }
        return DevTransformResult(
            output = lines.joinToString("\n"),
            isSuccess = true,
            statusSummary = "+$added added, -$removed removed",
        )
    }

    fun computeHmacSignatures(message: String, secretKey: String): DevTransformResult {
        if (secretKey.isEmpty()) return DevTransformResult("", false, "Enter a secret key.")
        return try {
            val mac256 = Mac.getInstance("HmacSHA256").apply {
                init(SecretKeySpec(secretKey.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
            }.doFinal(message.toByteArray(StandardCharsets.UTF_8))

            val mac512 = Mac.getInstance("HmacSHA512").apply {
                init(SecretKeySpec(secretKey.toByteArray(StandardCharsets.UTF_8), "HmacSHA512"))
            }.doFinal(message.toByteArray(StandardCharsets.UTF_8))

            val sha256Msg = MessageDigest.getInstance("SHA-256").digest(message.toByteArray(StandardCharsets.UTF_8))

            val out = buildString {
                appendLine("HMAC-SHA256 (Hex):\n${mac256.joinToString("") { "%02x".format(it) }}")
                appendLine("\nHMAC-SHA256 (Base64):\n${Base64.getEncoder().encodeToString(mac256)}")
                appendLine("\nHMAC-SHA512 (Hex):\n${mac512.joinToString("") { "%02x".format(it) }}")
                append("\nMessage SHA-256:\n${sha256Msg.joinToString("") { "%02x".format(it) }}")
            }
            DevTransformResult(out, true, "Computed HMAC-SHA256 & HMAC-SHA512 signatures")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "HMAC computation failed", false, "HMAC error")
        }
    }

    fun tomlToJson(tomlText: String): DevTransformResult {
        if (tomlText.isBlank()) return DevTransformResult("", false, "Enter TOML/INI text first.")
        val root = LinkedHashMap<String, Any?>()
        var currentSection: MutableMap<String, Any?> = root
        for (rawLine in tomlText.lines()) {
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) continue
            if (line.startsWith("[") && line.endsWith("]")) {
                val secName = line.drop(1).dropLast(1).trim()
                val secMap = LinkedHashMap<String, Any?>()
                root[secName] = secMap
                currentSection = secMap
            } else if (line.contains("=")) {
                val key = line.substringBefore("=").trim()
                val valRaw = line.substringAfter("=").trim()
                currentSection[key] = parseTomlValue(valRaw)
            }
        }
        return DevTransformResult(PureJsonCodec.stringify(root, 2), true, "Converted TOML/INI to JSON")
    }

    private fun parseTomlValue(v: String): Any? {
        if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
            return v.drop(1).dropLast(1)
        }
        if (v.equals("true", true)) return true
        if (v.equals("false", true)) return false
        v.toLongOrNull()?.let { return it }
        v.toDoubleOrNull()?.let { return it }
        if (v.startsWith("[") && v.endsWith("]")) {
            return v.drop(1).dropLast(1).split(",").map { parseTomlValue(it.trim()) }
        }
        return v
    }

    fun jsonToToml(jsonText: String): DevTransformResult {
        return try {
            val parsed = PureJsonCodec.parse(jsonText.trim()) as? Map<*, *>
                ?: return DevTransformResult("", false, "Expected top-level JSON object {...}")
            val sb = StringBuilder()
            val sections = mutableListOf<Pair<String, Map<*, *>>>()
            parsed.forEach { (k, v) ->
                if (v is Map<*, *>) {
                    sections.add(k.toString() to v)
                } else {
                    sb.appendLine("$k = ${formatTomlScalar(v)}")
                }
            }
            sections.forEach { (sec, map) ->
                if (sb.isNotEmpty()) sb.appendLine()
                sb.appendLine("[$sec]")
                map.forEach { (k, v) -> sb.appendLine("$k = ${formatTomlScalar(v)}") }
            }
            DevTransformResult(sb.toString().trim(), true, "Converted JSON to TOML")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Invalid JSON", false, "JSON parse error")
        }
    }

    private fun formatTomlScalar(v: Any?): String = when (v) {
        null -> "\"\""
        is Boolean, is Number -> v.toString()
        is List<*> -> "[${v.joinToString(", ") { formatTomlScalar(it) }}]"
        else -> "\"${v.toString().replace("\"", "\\\"")}\""
    }

    fun parseUrlQueryString(rawUrl: String): DevTransformResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter a URL or query string.")
        val hasQuery = trimmed.contains("?")
        val base = if (hasQuery) trimmed.substringBefore("?") else if (!trimmed.contains("=")) trimmed else ""
        val query = if (hasQuery) trimmed.substringAfter("?") else if (trimmed.contains("=")) trimmed else ""
        val fragment = if (query.contains("#")) query.substringAfter("#") else ""
        val cleanQuery = query.substringBefore("#")

        val pairs = cleanQuery.split("&").filter { it.isNotBlank() }.map { part ->
            val k = DevWebSecurityEngine.urlDecode(part.substringBefore("=")).output
            val v = if (part.contains("=")) DevWebSecurityEngine.urlDecode(part.substringAfter("=")).output else ""
            k to v
        }
        val out = buildString {
            if (base.isNotBlank()) appendLine("Base URL: $base")
            if (fragment.isNotBlank()) appendLine("Fragment: #$fragment")
            appendLine("Parameters (${pairs.size}):")
            if (pairs.isEmpty()) {
                append("(none)")
            } else {
                pairs.forEachIndexed { i, (k, v) -> appendLine("${i + 1}. $k = $v") }
            }
        }
        return DevTransformResult(out.trim(), true, "Parsed ${pairs.size} query parameter(s)")
    }

    fun computeCronNextRuns(cronExpr: String, count: Int = 5): DevTransformResult {
        val parts = cronExpr.trim().split(Regex("\\s+"))
        if (parts.size != 5) {
            return DevTransformResult("Provide standard 5-field cron: MIN HOUR DOM MON DOW", false, "Invalid cron format")
        }
        val mins = parseCronField(parts[0], 0, 59)
        val hours = parseCronField(parts[1], 0, 23)
        val doms = parseCronField(parts[2], 1, 31)
        val months = parseCronField(parts[3], 1, 12)
        val dows = parseCronField(parts[4], 0, 7).map { if (it == 7) 0 else it }.toSet()
        if (mins.isEmpty() || hours.isEmpty() || doms.isEmpty() || months.isEmpty() || dows.isEmpty()) {
            return DevTransformResult("Invalid cron range or syntax.", false, "Cron parse error")
        }

        val runs = mutableListOf<String>()
        var cursor = LocalDateTime.now().withSecond(0).withNano(0).plusMinutes(1)
        val fmt = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm", Locale.US)
        var checks = 0
        while (runs.size < count.coerceIn(1, 10) && checks < 525_600) {
            val cronDow = if (cursor.dayOfWeek.value == 7) 0 else cursor.dayOfWeek.value
            if (cursor.monthValue in months && cursor.dayOfMonth in doms && cronDow in dows && cursor.hour in hours && cursor.minute in mins) {
                runs.add("${runs.size + 1}. ${fmt.format(cursor)}")
            }
            cursor = cursor.plusMinutes(1)
            checks++
        }

        val out = buildString {
            appendLine("Schedule: ${DevDataNetworkEngine.explainCron(cronExpr)}")
            appendLine("\nNext ${runs.size} Firing Timestamps:")
            append(runs.joinToString("\n"))
        }
        return DevTransformResult(out.trim(), true, "Computed next ${runs.size} runs")
    }

    private fun parseCronField(field: String, minVal: Int, maxVal: Int): Set<Int> {
        val out = linkedSetOf<Int>()
        field.split(",").forEach { token ->
            val step = token.substringAfter("/", "").toIntOrNull()?.coerceAtLeast(1) ?: 1
            val base = token.substringBefore("/")
            val (start, end) = when {
                base == "*" -> minVal to maxVal
                base.contains("-") -> {
                    val s = base.substringBefore("-").toIntOrNull() ?: return emptySet()
                    val e = base.substringAfter("-").toIntOrNull() ?: return emptySet()
                    s.coerceIn(minVal, maxVal) to e.coerceIn(minVal, maxVal)
                }
                else -> {
                    val v = base.toIntOrNull() ?: return emptySet()
                    v.coerceIn(minVal, maxVal) to v.coerceIn(minVal, maxVal)
                }
            }
            var cur = start
            while (cur <= end) {
                out.add(cur)
                cur += step
            }
        }
        return out
    }

    fun generateLoremIpsum(paragraphs: Int = 3, bullets: Boolean = false): String {
        val pool = listOf(
            "Fasynq delivers offline-first document and creative utilities designed for speed, precision, and privacy on Android.",
            "Every layout scales seamlessly across compact phones, foldables, and tablets while keeping local workflows crisp.",
            "Typography hierarchy, balanced whitespace, and accessible contrast ensure clear readability across light and dark surfaces.",
            "Modular engines execute PDF rendering, image quantization, cryptographic hashing, and data transforms right on device.",
            "Developers and creators rely on repeatable formatting, instant previews, and zero external data leakage.",
            "Clean API contracts, strict input validation, and structured error handling keep production pipelines resilient.",
        )
        val count = paragraphs.coerceIn(1, 12)
        return (0 until count).joinToString(if (bullets) "\n" else "\n\n") { idx ->
            val text = "${pool[idx % pool.size]} ${pool[(idx + 2) % pool.size]}"
            if (bullets) "• $text" else text
        }
    }

    fun normalizeSlugAndCases(input: String): DevTransformResult {
        val words = input.trim()
            .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .split(Regex("[^a-zA-Z0-9]+"))
            .filter { it.isNotBlank() }
        if (words.isEmpty()) return DevTransformResult("", false, "Enter words or an identifier first.")
        val lower = words.map { it.lowercase(Locale.US) }
        val slug = lower.joinToString("-")
        val snake = lower.joinToString("_")
        val pascal = lower.joinToString("") { it.replaceFirstChar { c -> c.uppercaseChar() } }
        val camel = lower.first() + lower.drop(1).joinToString("") { it.replaceFirstChar { c -> c.uppercaseChar() } }
        val constant = words.joinToString("_") { it.uppercase(Locale.US) }
        val title = lower.joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }
        val out = buildString {
            appendLine("url-slug:       $slug")
            appendLine("camelCase:      $camel")
            appendLine("PascalCase:     $pascal")
            appendLine("snake_case:     $snake")
            appendLine("CONSTANT_CASE:  $constant")
            append("Title Case:     $title")
        }
        return DevTransformResult(out, true, "Generated 6 developer case formats (${words.size} words)")
    }

    fun compareSemver(versionA: String, versionB: String): DevTransformResult {
        val a = parseSemver(versionA) ?: return DevTransformResult("Invalid SemVer A: $versionA", false, "Invalid SemVer A")
        val b = parseSemver(versionB) ?: return DevTransformResult("Invalid SemVer B: $versionB", false, "Invalid SemVer B")
        val cmp = compareParsedSemver(a, b)
        val relation = when {
            cmp > 0 -> "$versionA  >  $versionB (A is newer)"
            cmp < 0 -> "$versionA  <  $versionB (B is newer)"
            else -> "$versionA  ==  $versionB (Versions match)"
        }
        val base = if (cmp >= 0) a else b
        val out = buildString {
            appendLine("Comparison: $relation")
            appendLine()
            appendLine("Next Release Bumps from v${base.major}.${base.minor}.${base.patch}:")
            appendLine("• Patch Bump (bugfix):    v${base.major}.${base.minor}.${base.patch + 1}")
            appendLine("• Minor Bump (feature):   v${base.major}.${base.minor + 1}.0")
            append("• Major Bump (breaking):  v${base.major + 1}.0.0")
        }
        return DevTransformResult(out, true, relation)
    }

    private data class ParsedSemver(val major: Int, val minor: Int, val patch: Int, val pre: String)

    private fun parseSemver(raw: String): ParsedSemver? {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("+")
        val core = clean.substringBefore("-")
        val pre = if (clean.contains("-")) clean.substringAfter("-") else ""
        val nums = core.split(".")
        if (nums.size < 2 || nums.size > 3) return null
        val maj = nums[0].toIntOrNull() ?: return null
        val min = nums[1].toIntOrNull() ?: return null
        val pat = nums.getOrNull(2)?.toIntOrNull() ?: 0
        return ParsedSemver(maj, min, pat, pre)
    }

    private fun compareParsedSemver(a: ParsedSemver, b: ParsedSemver): Int {
        if (a.major != b.major) return a.major.compareTo(b.major)
        if (a.minor != b.minor) return a.minor.compareTo(b.minor)
        if (a.patch != b.patch) return a.patch.compareTo(b.patch)
        if (a.pre.isEmpty() && b.pre.isNotEmpty()) return 1
        if (a.pre.isNotEmpty() && b.pre.isEmpty()) return -1
        return a.pre.compareTo(b.pre)
    }
}
