package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.CRC32
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Real offline computation engine for all 35 expanded Developer, Crypto & Web tools (`dev_*`).
 */
object ExpandedDevToolsEngine {

    val expandedDevToolIds: Set<String> = setOf(
        "dev_sha1_checksum", "dev_sha512_checksum", "dev_md5_checksum", "dev_crc32_checksum",
        "dev_base32_codec", "dev_rot13_caesar_cipher", "dev_unicode_escape_unescape",
        "dev_json_to_typescript", "dev_json_to_kotlin_dataclass", "dev_json_flatten_keys",
        "dev_sql_minify_compact", "dev_curl_to_kotlin_okhttp", "dev_env_to_json_map",
        "dev_jwt_header_expiry", "dev_color_hex_rgb_hsl", "dev_wcag_contrast_checker",
        "dev_aspect_ratio_gcd", "dev_px_rem_em_table", "dev_roman_numeral_conv",
        "dev_cidr_ip_range_list", "dev_mac_oui_normalizer", "dev_http_basic_auth_hdr",
        "dev_csp_header_builder", "dev_robots_txt_builder", "dev_git_commit_msg_helper",
        "dev_nanoid_batch_gen", "dev_sql_insert_from_csv", "dev_markdown_table_gen",
        "dev_html_strip_tags", "dev_line_dedupe_sort", "dev_number_base_2_8_16",
        "dev_epoch_iso_rfc2822", "dev_semver_range_tester", "dev_user_agent_parser",
        "dev_json_schema_inferrer",
    )

    fun isExpandedDevTool(toolId: String): Boolean = toolId in expandedDevToolIds

    fun defaultSample(toolId: String): String = when (toolId) {
        "dev_json_to_typescript", "dev_json_to_kotlin_dataclass", "dev_json_flatten_keys", "dev_json_schema_inferrer" ->
            """{"id":101,"name":"Fasynq Studio","pro":true,"tags":["pdf","image"],"meta":{"version":"5.0"}}"""
        "dev_sql_minify_compact" ->
            "-- Fetch active orders\nSELECT id, total_inr\nFROM orders\nWHERE status = 'PAID'\nORDER BY created_at DESC;"
        "dev_curl_to_kotlin_okhttp" ->
            """curl -X POST https://api.minesaf.in/v1/orders -H "Authorization: Bearer tok_123" -d '{"plan":"pro"}'"""
        "dev_env_to_json_map" -> "APP_NAME=Fasynq\nENV=production\nPORT=8080\nRAZORPAY_TEST=false"
        "dev_jwt_header_expiry" ->
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1c2VyXzQyIiwibmFtZSI6IkZhc3lucSBVc2VyIiwiaWF0IjoxNzAwMDAwMDAwLCJleHAiOjIwMDAwMDAwMDB9.sig"
        "dev_color_hex_rgb_hsl" -> "#005F55"
        "dev_wcag_contrast_checker" -> "#FFFFFF on #005F55"
        "dev_aspect_ratio_gcd" -> "1920x1080"
        "dev_px_rem_em_table" -> "16"
        "dev_roman_numeral_conv" -> "2026"
        "dev_cidr_ip_range_list" -> "192.168.1.42/24"
        "dev_mac_oui_normalizer" -> "a4-5e-60-c1-9b-02"
        "dev_http_basic_auth_hdr" -> "fasynq_admin:secret_key"
        "dev_csp_header_builder" -> "https://minesaf.in"
        "dev_robots_txt_builder" -> "/admin,/checkout,https://minesaf.in/sitemap.xml"
        "dev_git_commit_msg_helper" -> "feat|tools|add 160 expanded offline utilities"
        "dev_nanoid_batch_gen" -> "21"
        "dev_sql_insert_from_csv", "dev_markdown_table_gen" -> "id,name,plan\n1,Aarav,Pro\n2,Meera,Annual"
        "dev_html_strip_tags" -> "<div class='hero'><h1>Fasynq 5.0</h1><p>Offline PDF &amp; Image tools.</p></div>"
        "dev_line_dedupe_sort" -> "Compress PDF\nBG Remover\nCompress PDF\nOCR Scanner\nMerge PDF"
        "dev_number_base_2_8_16" -> "255"
        "dev_epoch_iso_rfc2822" -> "1766400000"
        "dev_semver_range_tester" -> "1.8.4 | ^1.2.0"
        "dev_user_agent_parser" -> "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
        "dev_rot13_caesar_cipher" -> "Fasynq Editorial Glass"
        else -> "Fasynq Studio v5.0"
    }

    fun execute(toolId: String, input: String, toggleDecode: Boolean = false, shiftAmt: Int = 13): String {
        val raw = input.trim()
        return runCatching {
            when (toolId) {
                "dev_sha1_checksum" -> digest("SHA-1", raw)
                "dev_sha512_checksum" -> digest("SHA-512", raw)
                "dev_md5_checksum" -> digest("MD5", raw)
                "dev_crc32_checksum" -> {
                    val crc = CRC32().apply { update(raw.toByteArray()) }.value
                    "CRC-32 Decimal: $crc\nCRC-32 Hex:     0x${crc.toString(16).uppercase(Locale.US).padStart(8, '0')}\nBytes Hashed:   ${raw.toByteArray().size}"
                }
                "dev_base32_codec" -> if (toggleDecode) decodeBase32(raw) else encodeBase32(raw.toByteArray())
                "dev_rot13_caesar_cipher" -> caesar(raw, if (toggleDecode) -shiftAmt else shiftAmt)
                "dev_unicode_escape_unescape" -> if (toggleDecode) unescapeUnicode(raw) else escapeUnicode(raw)
                "dev_json_to_typescript" -> jsonToTs(raw)
                "dev_json_to_kotlin_dataclass" -> jsonToKotlin(raw)
                "dev_json_flatten_keys" -> flattenJson(raw)
                "dev_sql_minify_compact" -> raw.replace(Regex("--[^\\n]*"), " ").replace(Regex("/\\*[\\s\\S]*?\\*/"), " ").replace(Regex("\\s+"), " ").trim()
                "dev_curl_to_kotlin_okhttp" -> curlToOkHttp(raw)
                "dev_env_to_json_map" -> envToJson(raw)
                "dev_jwt_header_expiry" -> inspectJwtExpiry(raw)
                "dev_color_hex_rgb_hsl" -> convertHexColor(raw)
                "dev_wcag_contrast_checker" -> checkWcagContrast(raw)
                "dev_aspect_ratio_gcd" -> simplifyAspect(raw)
                "dev_px_rem_em_table" -> pxRemTable(raw)
                "dev_roman_numeral_conv" -> convertRoman(raw)
                "dev_cidr_ip_range_list" -> cidrRange(raw)
                "dev_mac_oui_normalizer" -> normalizeMac(raw)
                "dev_http_basic_auth_hdr" -> {
                    val encoded = android.util.Base64.encodeToString(raw.toByteArray(), android.util.Base64.NO_WRAP)
                    "Authorization: Basic $encoded"
                }
                "dev_csp_header_builder" -> {
                    val host = raw.ifBlank { "https://minesaf.in" }
                    "Content-Security-Policy: default-src 'self'; script-src 'self' $host; style-src 'self' 'unsafe-inline'; img-src 'self' data: $host; frame-ancestors 'none'; base-uri 'self';"
                }
                "dev_robots_txt_builder" -> buildRobotsTxt(raw)
                "dev_git_commit_msg_helper" -> buildCommitMsg(raw)
                "dev_nanoid_batch_gen" -> generateNanoIds(raw.toIntOrNull()?.coerceIn(8, 48) ?: 21)
                "dev_sql_insert_from_csv" -> csvToSqlInserts(raw)
                "dev_markdown_table_gen" -> csvToMarkdownTable(raw)
                "dev_html_strip_tags" -> raw.replace(Regex("<[^>]+>"), " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace(Regex("\\s+"), " ").trim()
                "dev_line_dedupe_sort" -> {
                    val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
                    "Unique Lines (${lines.size}):\n" + lines.joinToString("\n")
                }
                "dev_number_base_2_8_16" -> convertRadix(raw)
                "dev_epoch_iso_rfc2822" -> convertEpoch(raw)
                "dev_semver_range_tester" -> testSemVerRange(raw)
                "dev_user_agent_parser" -> parseUserAgent(raw)
                "dev_json_schema_inferrer" -> inferJsonSchema(raw)
                else -> raw
            }
        }.getOrElse { e -> "Input error: ${e.message ?: "Check input syntax."}" }
    }

    private fun digest(alg: String, text: String): String {
        val bytes = MessageDigest.getInstance(alg).digest(text.toByteArray())
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "$alg (lowercase):\n$hex\n\n$alg (UPPERCASE):\n${hex.uppercase(Locale.US)}"
    }

    private fun encodeBase32(data: ByteArray): String {
        val alpha = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val sb = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                sb.append(alpha[(buffer shr (bitsLeft - 5)) and 0x1F])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) sb.append(alpha[(buffer shl (5 - bitsLeft)) and 0x1F])
        while (sb.length % 8 != 0) sb.append('=')
        return sb.toString()
    }

    private fun decodeBase32(str: String): String {
        val clean = str.uppercase(Locale.US).replace("=", "").filter { it in 'A'..'Z' || it in '2'..'7' }
        val out = ArrayList<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val v = if (ch in 'A'..'Z') ch - 'A' else (ch - '2') + 26
            buffer = (buffer shl 5) or v
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    private fun caesar(text: String, shift: Int): String = buildString {
        val s = ((shift % 26) + 26) % 26
        for (ch in text) {
            when (ch) {
                in 'a'..'z' -> append(('a'.code + (ch - 'a' + s) % 26).toChar())
                in 'A'..'Z' -> append(('A'.code + (ch - 'A' + s) % 26).toChar())
                else -> append(ch)
            }
        }
    }

    private fun escapeUnicode(text: String): String = buildString {
        for (ch in text) {
            if (ch.code < 128) append(ch) else append("\\u%04X".format(ch.code))
        }
    }

    private fun unescapeUnicode(text: String): String =
        Regex("\\\\u([0-9a-fA-F]{4})").replace(text) { m -> m.groupValues[1].toInt(16).toChar().toString() }

    private fun jsonToTs(jsonStr: String): String {
        val obj = JSONObject(jsonStr)
        val out = StringBuilder("export interface RootModel {\n")
        obj.keys().forEach { k ->
            val v = obj.get(k)
            val tsType = when (v) {
                is Boolean -> "boolean"
                is Number -> "number"
                is JSONArray -> "unknown[]"
                is JSONObject -> "Record<string, unknown>"
                else -> "string"
            }
            out.append("  $k: $tsType;\n")
        }
        return out.append("}").toString()
    }

    private fun jsonToKotlin(jsonStr: String): String {
        val obj = JSONObject(jsonStr)
        val out = StringBuilder("@Serializable\ndata class RootModel(\n")
        obj.keys().forEach { k ->
            val v = obj.get(k)
            val ktType = when (v) {
                is Boolean -> "Boolean"
                is Int, is Long -> "Long"
                is Double, is Float -> "Double"
                is JSONArray -> "List<String>"
                is JSONObject -> "Map<String, String>"
                else -> "String"
            }
            out.append("    val $k: $ktType,\n")
        }
        return out.append(")").toString()
    }

    private fun flattenJson(jsonStr: String): String {
        val res = LinkedHashMap<String, String>()
        fun walk(prefix: String, node: Any?) {
            when (node) {
                is JSONObject -> node.keys().forEach { k -> walk(if (prefix.isEmpty()) k else "$prefix.$k", node.get(k)) }
                is JSONArray -> for (i in 0 until node.length()) walk("$prefix[$i]", node.get(i))
                else -> res[prefix] = node?.toString() ?: "null"
            }
        }
        walk("", JSONObject(jsonStr))
        return res.entries.joinToString("\n") { "${it.key} = ${it.value}" }
    }

    private fun curlToOkHttp(curl: String): String {
        val url = Regex("https?://[^\\s'\"]+").find(curl)?.value ?: "https://api.example.com"
        val method = Regex("-X\\s+([A-Z]+)").find(curl)?.groupValues?.get(1) ?: "GET"
        val headers = Regex("-H\\s+['\"]([^'\"]+)['\"]").findAll(curl).map { it.groupValues[1] }.toList()
        return buildString {
            appendLine("val client = OkHttpClient()")
            appendLine("val request = Request.Builder()")
            appendLine("    .url(\"$url\")")
            headers.forEach { h ->
                val parts = h.split(":", limit = 2)
                if (parts.size == 2) appendLine("    .addHeader(\"${parts[0].trim()}\", \"${parts[1].trim()}\")")
            }
            appendLine("    .method(\"$method\", null)")
            appendLine("    .build()")
            appendLine("val response = client.newCall(request).execute()")
        }.trim()
    }

    private fun envToJson(env: String): String {
        val obj = JSONObject()
        env.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") && '=' in it }.forEach { line ->
            val idx = line.indexOf('=')
            obj.put(line.substring(0, idx).trim(), line.substring(idx + 1).trim().trim('"', '\''))
        }
        return obj.toString(2)
    }

    private fun inspectJwtExpiry(jwt: String): String {
        val parts = jwt.split(".")
        require(parts.size >= 2) { "JWT must contain at least header.payload segments" }
        val payloadStr = String(android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING))
        val obj = JSONObject(payloadStr)
        val exp = obj.optLong("exp", -1L)
        val nowSec = System.currentTimeMillis() / 1000L
        val expStatus = if (exp > 0) {
            val diff = exp - nowSec
            if (diff >= 0) "VALID (expires in ${diff / 3600}h ${(diff % 3600) / 60}m)" else "EXPIRED (${-diff / 86400}d ago)"
        } else {
            "No exp claim"
        }
        return "Status: $expStatus\nSubject: ${obj.optString("sub", "n/a")}\n\nDecoded Claims:\n${obj.toString(2)}"
    }

    private fun convertHexColor(input: String): String {
        val clean = input.removePrefix("#").trim()
        require(clean.length == 6 || clean.length == 8) { "Enter 6-digit HEX e.g. #005F55" }
        val rgbHex = if (clean.length == 8) clean.substring(2) else clean
        val r = rgbHex.substring(0, 2).toInt(16)
        val g = rgbHex.substring(2, 4).toInt(16)
        val b = rgbHex.substring(4, 6).toInt(16)
        val rf = r / 255.0; val gf = g / 255.0; val bf = b / 255.0
        val mx = maxOf(rf, gf, bf); val mn = minOf(rf, gf, bf)
        val l = (mx + mn) / 2.0
        val d = mx - mn
        val s = if (d == 0.0) 0.0 else d / (1.0 - kotlin.math.abs(2.0 * l - 1.0))
        val h = when {
            d == 0.0 -> 0.0
            mx == rf -> ((gf - bf) / d + (if (gf < bf) 6 else 0)) * 60.0
            mx == gf -> ((bf - rf) / d + 2) * 60.0
            else -> ((rf - gf) / d + 4) * 60.0
        }
        return "HEX: #${rgbHex.uppercase(Locale.US)}\nRGB: rgb($r, $g, $b)\nHSL: hsl(${h.toInt()}°, ${(s * 100).toInt()}%, ${(l * 100).toInt()}%)\nCompose: Color(0xFF${rgbHex.uppercase(Locale.US)})"
    }

    private fun checkWcagContrast(input: String): String {
        val matches = Regex("#?([0-9a-fA-F]{6})").findAll(input).map { it.groupValues[1] }.toList()
        require(matches.size >= 2) { "Provide two HEX colors e.g. #FFFFFF on #005F55" }
        fun lum(hex: String): Double {
            fun ch(c: Int): Double {
                val v = c / 255.0
                return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
            }
            val r = ch(hex.substring(0, 2).toInt(16))
            val g = ch(hex.substring(2, 4).toInt(16))
            val b = ch(hex.substring(4, 6).toInt(16))
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        val l1 = lum(matches[0]); val l2 = lum(matches[1])
        val ratio = (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        return String.format(
            Locale.US,
            "Contrast Ratio: %.2f : 1\nNormal Text AA (>=4.5): %s\nNormal Text AAA (>=7.0): %s\nLarge Text AA (>=3.0): %s",
            ratio,
            if (ratio >= 4.5) "PASS" else "FAIL",
            if (ratio >= 7.0) "PASS" else "FAIL",
            if (ratio >= 3.0) "PASS" else "FAIL",
        )
    }

    private fun simplifyAspect(input: String): String {
        val nums = Regex("\\d+").findAll(input).map { it.value.toInt() }.toList()
        require(nums.size >= 2 && nums[1] > 0) { "Enter width x height e.g. 1920x1080" }
        val w = nums[0]; val h = nums[1]
        val g = gcd(w, h)
        return "Dimensions: $w × $h px\nReduced Ratio: ${w / g}:${h / g}\nDecimal Ratio: ${String.format(Locale.US, "%.3f", w.toDouble() / h)}\nTotal Pixels: ${(w.toLong() * h)} (${String.format(Locale.US, "%.2f", (w.toLong() * h) / 1e6)} MP)"
    }

    private fun pxRemTable(input: String): String {
        val base = input.toDoubleOrNull()?.takeIf { it > 0 } ?: 16.0
        return buildString {
            appendLine("Base root font-size = ${base}px:")
            listOf(12, 14, 16, 18, 20, 24, 32, 48).forEach { px ->
                appendLine(String.format(Locale.US, "%2dpx  =  %.3f rem", px, px / base))
            }
        }.trim()
    }

    private fun convertRoman(input: String): String {
        val clean = input.uppercase(Locale.US)
        val num = clean.toIntOrNull()
        return if (num != null) {
            require(num in 1..3999) { "Enter integer 1..3999 or Roman string" }
            val vals = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
            val syms = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
            var rem = num
            val sb = StringBuilder()
            for (i in vals.indices) {
                while (rem >= vals[i]) { rem -= vals[i]; sb.append(syms[i]) }
            }
            "$num → $sb"
        } else {
            val map = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
            var total = 0; var prev = 0
            for (ch in clean.reversed()) {
                val v = map[ch] ?: error("Invalid Roman symbol '$ch'")
                total += if (v < prev) -v else v
                prev = v
            }
            "$clean → $total"
        }
    }

    private fun cidrRange(input: String): String {
        val parts = input.split("/")
        require(parts.size == 2) { "Enter CIDR e.g. 192.168.1.42/24" }
        val octets = parts[0].split(".").map { it.toInt() }
        val prefix = parts[1].toInt().coerceIn(0, 32)
        require(octets.size == 4 && octets.all { it in 0..255 }) { "Invalid IPv4 octets" }
        val ip = (octets[0] shl 24) or (octets[1] shl 16) or (octets[2] shl 8) or octets[3]
        val mask = if (prefix == 0) 0 else -1 shl (32 - prefix)
        val net = ip and mask
        val bcast = net or mask.inv()
        fun fmt(v: Int) = "${(v ushr 24) and 255}.${(v ushr 16) and 255}.${(v ushr 8) and 255}.${v and 255}"
        val hosts = if (prefix >= 31) 0L else (1L shl (32 - prefix)) - 2L
        return "Network:   ${fmt(net)}/$prefix\nNetmask:   ${fmt(mask)}\nFirst IP:  ${fmt(if (prefix >= 31) net else net + 1)}\nLast IP:   ${fmt(if (prefix >= 31) bcast else bcast - 1)}\nBroadcast: ${fmt(bcast)}\nUsable Hosts: $hosts"
    }

    private fun normalizeMac(input: String): String {
        val hex = input.uppercase(Locale.US).filter { it in '0'..'9' || it in 'A'..'F' }
        require(hex.length == 12) { "MAC address requires 12 hex digits" }
        val pairs = hex.chunked(2)
        return "Colon: ${pairs.joinToString(":")}\nDash:  ${pairs.joinToString("-")}\nCisco: ${hex.chunked(4).joinToString(".")}\nBare:  $hex"
    }

    private fun buildRobotsTxt(input: String): String {
        val tokens = input.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
        val sitemap = tokens.firstOrNull { it.startsWith("http") }
        val disallows = tokens.filterNot { it.startsWith("http") }
        return buildString {
            appendLine("User-agent: *")
            disallows.forEach { appendLine("Disallow: $it") }
            appendLine("Allow: /")
            if (sitemap != null) appendLine("\nSitemap: $sitemap")
        }.trim()
    }

    private fun buildCommitMsg(input: String): String {
        val p = input.split("|").map { it.trim() }
        val type = p.getOrElse(0) { "feat" }.ifBlank { "feat" }
        val scope = p.getOrElse(1) { "" }
        val summary = p.getOrElse(2) { input }.ifBlank { "update module" }
        return if (scope.isNotBlank()) "$type($scope): $summary" else "$type: $summary"
    }

    private fun generateNanoIds(len: Int): String {
        val chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_-"
        val rng = SecureRandom()
        return (1..5).joinToString("\n") {
            buildString { repeat(len) { append(chars[rng.nextInt(chars.length)]) } }
        }
    }

    private fun csvToSqlInserts(csv: String): String {
        val rows = csv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        require(rows.size >= 2) { "Provide CSV header + at least 1 data row" }
        val cols = rows.first().split(",").joinToString(", ") { it.trim() }
        return rows.drop(1).joinToString("\n") { row ->
            val vals = row.split(",").joinToString(", ") { cell ->
                val t = cell.trim()
                if (t.toDoubleOrNull() != null) t else "'${t.replace("'", "''")}'"
            }
            "INSERT INTO records ($cols) VALUES ($vals);"
        }
    }

    private fun csvToMarkdownTable(csv: String): String {
        val rows = csv.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { r -> r.split(",", "\t").map { it.trim() } }
        require(rows.isNotEmpty()) { "Paste CSV/TSV rows" }
        val header = "| " + rows.first().joinToString(" | ") + " |"
        val sep = "| " + rows.first().joinToString(" | ") { "---" } + " |"
        val body = rows.drop(1).joinToString("\n") { "| " + it.joinToString(" | ") + " |" }
        return "$header\n$sep\n$body"
    }

    private fun convertRadix(input: String): String {
        val n = when {
            input.startsWith("0x", true) -> input.substring(2).toLong(16)
            input.startsWith("0b", true) -> input.substring(2).toLong(2)
            input.startsWith("0o", true) -> input.substring(2).toLong(8)
            else -> input.toLong()
        }
        return "Decimal (10): $n\nBinary  (2):  0b${n.toString(2)}\nOctal   (8):  0o${n.toString(8)}\nHex    (16):  0x${n.toString(16).uppercase(Locale.US)}"
    }

    private fun convertEpoch(input: String): String {
        val num = input.toLongOrNull() ?: (System.currentTimeMillis() / 1000L)
        val ms = if (num < 10_000_000_000L) num * 1000L else num
        val d = Date(ms)
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(d)
        val ist = SimpleDateFormat("dd MMM yyyy, hh:mm:ss a z", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }.format(d)
        return "Unix Seconds: ${ms / 1000L}\nUnix Millis:  $ms\nISO-8601 UTC: $iso\nIST Local:    $ist"
    }

    private fun testSemVerRange(input: String): String {
        val parts = input.split("|").map { it.trim() }
        require(parts.size == 2) { "Format: 1.8.4 | ^1.2.0" }
        fun parseVer(s: String): Triple<Int, Int, Int> {
            val n = s.removePrefix("^").removePrefix("~").removePrefix(">=").split(".").map { it.toIntOrNull() ?: 0 }
            return Triple(n.getOrElse(0) { 0 }, n.getOrElse(1) { 0 }, n.getOrElse(2) { 0 })
        }
        val v = parseVer(parts[0])
        val r = parts[1]
        val b = parseVer(r)
        val ok = when {
            r.startsWith("^") -> v.first == b.first && (v.second > b.second || (v.second == b.second && v.third >= b.third))
            r.startsWith("~") -> v.first == b.first && v.second == b.second && v.third >= b.third
            else -> v == b
        }
        return "Version: ${parts[0]}\nConstraint: $r\nSatisfies: ${if (ok) "YES (MATCH)" else "NO (OUT OF RANGE)"}"
    }

    private fun parseUserAgent(ua: String): String {
        val os = when {
            "Android" in ua -> Regex("Android\\s+[0-9.]+").find(ua)?.value ?: "Android"
            "iPhone" in ua || "iPad" in ua -> "iOS"
            "Windows" in ua -> "Windows"
            "Mac OS" in ua -> "macOS"
            else -> "Linux / Other"
        }
        val browser = Regex("(Chrome|Firefox|Safari|Edg)/[0-9.]+").find(ua)?.value ?: "Generic WebView"
        val mobile = if ("Mobile" in ua) "Mobile Handheld" else "Desktop / Tablet"
        return "Device Class: $mobile\nOS: $os\nBrowser: $browser"
    }

    private fun inferJsonSchema(jsonStr: String): String {
        val obj = JSONObject(jsonStr)
        val props = JSONObject()
        val req = JSONArray()
        obj.keys().forEach { k ->
            req.put(k)
            val t = when (obj.get(k)) {
                is Boolean -> "boolean"
                is Int, is Long -> "integer"
                is Number -> "number"
                is JSONArray -> "array"
                is JSONObject -> "object"
                else -> "string"
            }
            props.put(k, JSONObject().put("type", t))
        }
        return JSONObject()
            .put("\$schema", "http://json-schema.org/draft-07/schema#")
            .put("type", "object")
            .put("required", req)
            .put("properties", props)
            .toString(2)
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}
