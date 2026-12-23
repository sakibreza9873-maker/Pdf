package com.example.engine

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.UUID
import kotlin.math.log2

data class DevTransformResult(
    val output: String,
    val isSuccess: Boolean = true,
    val statusSummary: String = "",
)

data class JwtDecodedResult(
    val isValid: Boolean,
    val headerJson: String,
    val payloadJson: String,
    val signaturePart: String,
    val expirySummary: String,
    val error: String? = null,
)

data class PasswordStrengthReport(
    val length: Int,
    val poolSize: Int,
    val entropyBits: Double,
    val verdict: String,
    val crackEstimate: String,
    val suggestions: List<String>,
)

data class HashSetResult(
    val md5: String,
    val sha1: String,
    val sha256: String,
    val sha512: String,
)

object DevWebSecurityEngine {
    private val secureRandom = SecureRandom()

    fun formatJson(input: String, indentSpaces: Int = 2, minify: Boolean = false): DevTransformResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Input JSON is empty.")
        return try {
            val parsed = PureJsonCodec.parse(trimmed)
            if (parsed !is Map<*, *> && parsed !is List<*>) {
                return DevTransformResult(
                    output = trimmed,
                    isSuccess = false,
                    statusSummary = "Valid JSON primitive, expected object {...} or array [...].",
                )
            }
            val out = PureJsonCodec.stringify(parsed, indentSpaces = indentSpaces, minify = minify)
            val stats = when (parsed) {
                is Map<*, *> -> "${parsed.size} root keys"
                is List<*> -> "${parsed.size} array items"
                else -> "Valid"
            }
            DevTransformResult(out, true, if (minify) "Minified · $stats" else "Valid JSON · $stats")
        } catch (t: Throwable) {
            DevTransformResult(
                output = t.message ?: "Invalid JSON syntax.",
                isSuccess = false,
                statusSummary = "JSON syntax error: ${t.message ?: "Parse failed"}",
            )
        }
    }

    fun formatHtml(input: String, minify: Boolean = false): DevTransformResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter HTML markup first.")
        if (minify) {
            val min = trimmed
                .replace(Regex("<!--[\\s\\S]*?-->"), "")
                .replace(Regex(">\\s+<"), "><")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
            return DevTransformResult(min, true, "Minified HTML (${trimmed.length} -> ${min.length} chars)")
        }
        val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")
        val tokens = Regex("(<[^>]+>|[^<]+)").findAll(trimmed).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
        val sb = StringBuilder()
        var indent = 0
        for (tok in tokens) {
            if (tok.startsWith("</")) {
                indent = (indent - 1).coerceAtLeast(0)
                sb.append("  ".repeat(indent)).append(tok).append('\n')
            } else if (tok.startsWith("<")) {
                val tagName = Regex("^<([a-zA-Z0-9-]+)").find(tok)?.groupValues?.getOrNull(1)?.lowercase() ?: ""
                val selfClosing = tok.endsWith("/>") || tok.startsWith("<!") || tok.startsWith("<?") || tagName in voidTags
                sb.append("  ".repeat(indent)).append(tok).append('\n')
                if (!selfClosing) indent++
            } else {
                sb.append("  ".repeat(indent)).append(tok).append('\n')
            }
        }
        val formatted = sb.toString().trimEnd()
        return DevTransformResult(formatted, true, "Beautified ${tokens.size} HTML tokens")
    }

    fun formatCss(input: String, minify: Boolean = false): DevTransformResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter CSS stylesheet first.")
        if (minify) {
            val min = trimmed
                .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .replace(Regex("\\s+"), " ")
                .replace(Regex("\\s*([{}:;,])\\s*"), "$1")
                .replace(";}", "}")
                .trim()
            return DevTransformResult(min, true, "Minified CSS (${trimmed.length} -> ${min.length} chars)")
        }
        val cleaned = trimmed.replace(Regex("\\s+"), " ")
        val sb = StringBuilder()
        var indent = 0
        for (ch in cleaned) {
            when (ch) {
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    sb.append("  ".repeat(indent))
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n').append("  ".repeat(indent)).append("}\n")
                    if (indent > 0) sb.append("  ".repeat(indent))
                }
                ';' -> {
                    sb.append(";\n").append("  ".repeat(indent))
                }
                else -> sb.append(ch)
            }
        }
        val out = sb.lines().map { it.trimEnd() }.filter { it.isNotEmpty() }.joinToString("\n")
        return DevTransformResult(out, true, "Formatted CSS rules (${out.lines().size} lines)")
    }

    fun formatJs(input: String, minify: Boolean = false): DevTransformResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter JavaScript code first.")
        if (minify) {
            val min = trimmed
                .replace(Regex("//[^\\n]*"), "")
                .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .replace(Regex("\\s+"), " ")
                .replace(Regex("\\s*([{}();,=:+\\-*/<>])\\s*"), "$1")
                .trim()
            return DevTransformResult(min, true, "Minified JS (${trimmed.length} -> ${min.length} chars)")
        }
        val sb = StringBuilder()
        var indent = 0
        var inSingle = false
        var inDouble = false
        var escaped = false
        val normalized = trimmed.replace(Regex("\\s+"), " ")
        for (ch in normalized) {
            if (escaped) {
                sb.append(ch)
                escaped = false
                continue
            }
            if (ch == '\\' && (inSingle || inDouble)) {
                sb.append(ch)
                escaped = true
                continue
            }
            if (ch == '\'' && !inDouble) {
                inSingle = !inSingle
                sb.append(ch)
                continue
            }
            if (ch == '"' && !inSingle) {
                inDouble = !inDouble
                sb.append(ch)
                continue
            }
            if (inSingle || inDouble) {
                sb.append(ch)
                continue
            }
            when (ch) {
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    sb.append("  ".repeat(indent))
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n').append("  ".repeat(indent)).append("}\n")
                    if (indent > 0) sb.append("  ".repeat(indent))
                }
                ';' -> sb.append(";\n").append("  ".repeat(indent))
                else -> sb.append(ch)
            }
        }
        val out = sb.lines().map { it.trimEnd() }.filter { it.isNotEmpty() }.joinToString("\n")
        return DevTransformResult(out, true, "Formatted JS (${out.lines().size} lines)")
    }

    fun urlEncode(input: String, plusForSpace: Boolean = false): String {
        val encoded = URLEncoder.encode(input, StandardCharsets.UTF_8.name())
        return if (plusForSpace) encoded else encoded.replace("+", "%20")
    }

    fun urlDecode(input: String): DevTransformResult = try {
        DevTransformResult(URLDecoder.decode(input, StandardCharsets.UTF_8.name()), true, "Decoded UTF-8 URL string")
    } catch (t: Throwable) {
        DevTransformResult(t.message ?: "Invalid percent encoding", false, "Decode error: ${t.message}")
    }

    fun encodeHtmlEntities(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> if (ch.code > 127) append("&#${ch.code};") else append(ch)
            }
        }
    }

    fun decodeHtmlEntities(input: String): String {
        var out = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        out = Regex("&#(\\d+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        return Regex("&#x([0-9a-fA-F]+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
    }

    fun decodeJwt(token: String): JwtDecodedResult {
        val cleaned = token.trim().removePrefix("Bearer ").trim()
        val parts = cleaned.split(".")
        if (parts.size < 2 || parts.size > 3) {
            return JwtDecodedResult(false, "", "", "", "", "Expected 3 dot-separated JWT segments (header.payload.signature).")
        }
        return try {
            val headerBytes = Base64.getUrlDecoder().decode(padBase64(parts[0]))
            val payloadBytes = Base64.getUrlDecoder().decode(padBase64(parts[1]))
            val headerStr = String(headerBytes, StandardCharsets.UTF_8)
            val payloadStr = String(payloadBytes, StandardCharsets.UTF_8)
            val headerFmt = formatJson(headerStr).output
            val payloadMap = PureJsonCodec.parse(payloadStr) as? Map<*, *>
                ?: throw IllegalArgumentException("Payload is not a JSON object")
            val payloadFmt = PureJsonCodec.stringify(payloadMap, indentSpaces = 2, minify = false)
            val expSec = (payloadMap["exp"] as? Number)?.toLong() ?: -1L
            val expirySummary = if (expSec > 0L) {
                val expMs = expSec * 1000L
                val fmtTime = DateTimeFormatter.ISO_OFFSET_DATE_TIME
                    .format(Instant.ofEpochMilli(expMs).atZone(ZoneId.systemDefault()))
                if (expMs < System.currentTimeMillis()) "EXPIRED ($fmtTime)" else "ACTIVE until $fmtTime"
            } else {
                "No 'exp' claim in token"
            }
            JwtDecodedResult(
                isValid = true,
                headerJson = headerFmt,
                payloadJson = payloadFmt,
                signaturePart = parts.getOrElse(2) { "" },
                expirySummary = expirySummary,
            )
        } catch (t: Throwable) {
            JwtDecodedResult(false, "", "", "", "", "Could not decode Base64URL/JSON: ${t.message}")
        }
    }

    private fun padBase64(raw: String): String {
        val rem = raw.length % 4
        return if (rem == 0) raw else raw + "=".repeat(4 - rem)
    }

    fun generatePassword(
        length: Int = 16,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true,
        excludeAmbiguous: Boolean = false,
        pinOnly: Boolean = false,
    ): String {
        val safeLen = length.coerceIn(4, 64)
        if (pinOnly) {
            return buildString(safeLen) {
                repeat(safeLen) { append(('0'..'9').elementAt(secureRandom.nextInt(10))) }
            }
        }
        val upper = if (excludeAmbiguous) "ABCDEFGHJKLMNPQRSTUVWXYZ" else "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lower = if (excludeAmbiguous) "abcdefghijkmnopqrstuvwxyz" else "abcdefghijklmnopqrstuvwxyz"
        val digits = if (excludeAmbiguous) "23456789" else "0123456789"
        val symbols = "!@#$%^&*()-_=+[]{}?"
        val activeSets = buildList {
            if (includeUpper) add(upper)
            if (includeLower) add(lower)
            if (includeDigits) add(digits)
            if (includeSymbols) add(symbols)
        }.ifEmpty { listOf(lower, digits) }

        val fullPool = activeSets.joinToString("")
        val chars = CharArray(safeLen)
        var idx = 0
        for (set in activeSets) {
            if (idx < safeLen) {
                chars[idx++] = set[secureRandom.nextInt(set.length)]
            }
        }
        while (idx < safeLen) {
            chars[idx++] = fullPool[secureRandom.nextInt(fullPool.length)]
        }
        for (i in chars.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun analyzePasswordStrength(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(0, 0, 0.0, "Empty", "0 sec", listOf("Enter a password to evaluate entropy."))
        }
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        var pool = 0
        if (hasLower) pool += 26
        if (hasUpper) pool += 26
        if (hasDigit) pool += 10
        if (hasSymbol) pool += 32
        pool = pool.coerceAtLeast(1)

        val entropy = password.length * log2(pool.toDouble())
        val tips = mutableListOf<String>()
        if (password.length < 12) tips += "Increase length to at least 12 characters."
        if (!hasUpper) tips += "Add uppercase letters (A-Z)."
        if (!hasDigit) tips += "Mix numbers (0-9)."
        if (!hasSymbol) tips += "Add symbols (!@#\$%) to boost pool size."
        if (Regex("(.)\\1\\1").containsMatchIn(password)) tips += "Avoid repeating characters (e.g., aaa, 111)."
        if (tips.isEmpty()) tips += "Strong random character distribution."

        val verdict = when {
            entropy < 36 -> "Very Weak"
            entropy < 55 -> "Moderate"
            entropy < 75 -> "Strong"
            else -> "Very Strong"
        }
        val crack = when {
            entropy < 30 -> "Instantly (< 1 sec)"
            entropy < 45 -> "Minutes to hours"
            entropy < 60 -> "Months to a few years"
            entropy < 80 -> "Centuries (offline GPU)"
            else -> "Millions of years"
        }
        return PasswordStrengthReport(password.length, pool, entropy, verdict, crack, tips)
    }

    fun computeHashes(input: String): HashSetResult {
        val bytes = input.toByteArray(StandardCharsets.UTF_8)
        return HashSetResult(
            md5 = digestHex("MD5", bytes),
            sha1 = digestHex("SHA-1", bytes),
            sha256 = digestHex("SHA-256", bytes),
            sha512 = digestHex("SHA-512", bytes),
        )
    }

    private fun digestHex(alg: String, bytes: ByteArray): String =
        MessageDigest.getInstance(alg).digest(bytes).joinToString("") { "%02x".format(it) }

    fun generateUuids(count: Int = 5, uppercase: Boolean = false, noHyphens: Boolean = false): List<String> =
        List(count.coerceIn(1, 50)) {
            var id = UUID.randomUUID().toString()
            if (noHyphens) id = id.replace("-", "")
            if (uppercase) id = id.uppercase(Locale.US)
            id
        }

    fun hexToRgbHslSummary(hex: String): DevTransformResult {
        val clean = hex.trim().removePrefix("#")
        val normalized = when (clean.length) {
            3 -> clean.map { "$it$it" }.joinToString("")
            6 -> clean
            else -> return DevTransformResult("Invalid hex color (use #RRGGBB)", false, "Invalid hex")
        }
        val rgb = normalized.toIntOrNull(16) ?: return DevTransformResult("Invalid hex digits", false, "Invalid hex")
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        val rf = r / 255.0
        val gf = g / 255.0
        val bf = b / 255.0
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val l = (max + min) / 2.0
        val s: Double
        val h: Double
        if (max == min) {
            h = 0.0
            s = 0.0
        } else {
            val d = max - min
            s = if (l > 0.5) d / (2.0 - max - min) else d / (max + min)
            h = when (max) {
                rf -> ((gf - bf) / d + (if (gf < bf) 6 else 0)) * 60.0
                gf -> ((bf - rf) / d + 2.0) * 60.0
                else -> ((rf - gf) / d + 4.0) * 60.0
            }
        }
        val compHex = "#%02X%02X%02X".format(255 - r, 255 - g, 255 - b)
        val summary = buildString {
            appendLine("HEX: #${normalized.uppercase(Locale.US)}")
            appendLine("RGB: rgb($r, $g, $b)")
            appendLine("HSL: hsl(${h.toInt()}°, ${(s * 100).toInt()}%, ${(l * 100).toInt()}%)")
            append("Complementary: $compHex")
        }
        return DevTransformResult(summary, true, "Parsed #${normalized.uppercase(Locale.US)}")
    }

    fun buildCssGradient(hexA: String, hexB: String, angleDeg: Int = 135): String =
        "background: linear-gradient(${angleDeg.coerceIn(0, 360)}deg, $hexA 0%, $hexB 100%);"

    fun buildCssBoxShadow(
        offsetX: Int,
        offsetY: Int,
        blur: Int,
        spread: Int,
        shadowHex: String,
        alphaPercent: Int,
        radiusPx: Int,
    ): String {
        val clean = shadowHex.trim().removePrefix("#").padEnd(6, '0').take(6)
        val rgb = clean.toIntOrNull(16) ?: 0
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        val alpha = (alphaPercent.coerceIn(0, 100) / 100f)
        val alphaStr = String.format(Locale.US, "%.2f", alpha)
        return buildString {
            appendLine("box-shadow: ${offsetX}px ${offsetY}px ${blur}px ${spread}px rgba($r, $g, $b, $alphaStr);")
            append("border-radius: ${radiusPx}px;")
        }
    }

    fun generateMetaAndOgTags(
        title: String,
        description: String,
        url: String,
        imageUrl: String,
        keywords: String,
    ): String = buildString {
        appendLine("<title>${escapeHtmlAttr(title)}</title>")
        appendLine("""<meta name="description" content="${escapeHtmlAttr(description)}" />""")
        if (keywords.isNotBlank()) {
            appendLine("""<meta name="keywords" content="${escapeHtmlAttr(keywords)}" />""")
        }
        appendLine("""<meta property="og:type" content="website" />""")
        appendLine("""<meta property="og:title" content="${escapeHtmlAttr(title)}" />""")
        appendLine("""<meta property="og:description" content="${escapeHtmlAttr(description)}" />""")
        if (url.isNotBlank()) appendLine("""<meta property="og:url" content="${escapeHtmlAttr(url)}" />""")
        if (imageUrl.isNotBlank()) appendLine("""<meta property="og:image" content="${escapeHtmlAttr(imageUrl)}" />""")
        appendLine("""<meta name="twitter:card" content="summary_large_image" />""")
        appendLine("""<meta name="twitter:title" content="${escapeHtmlAttr(title)}" />""")
        append("""<meta name="twitter:description" content="${escapeHtmlAttr(description)}" />""")
    }

    private fun escapeHtmlAttr(v: String): String =
        v.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;")

    fun generateRobotsAndSitemap(
        domain: String,
        disallowedPaths: List<String>,
        urls: List<String>,
    ): Pair<String, String> {
        val cleanDomain = domain.trim().removeSuffix("/").ifBlank { "https://example.com" }
        val robots = buildString {
            appendLine("User-agent: *")
            val paths = disallowedPaths.filter { it.isNotBlank() }
            if (paths.isEmpty()) {
                appendLine("Allow: /")
            } else {
                paths.forEach { p -> appendLine("Disallow: ${if (p.startsWith("/")) p else "/$p"}") }
            }
            append("Sitemap: $cleanDomain/sitemap.xml")
        }
        val today = DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.now().atZone(ZoneId.systemDefault()))
        val sitemap = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">""")
            val entries = urls.map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("/") }
            entries.forEach { path ->
                val full = if (path.startsWith("http")) path else "$cleanDomain${if (path.startsWith("/")) path else "/$path"}"
                appendLine("  <url>")
                appendLine("    <loc>${escapeHtmlAttr(full)}</loc>")
                appendLine("    <lastmod>$today</lastmod>")
                appendLine("    <changefreq>weekly</changefreq>")
                appendLine("  </url>")
            }
            append("</urlset>")
        }
        return robots to sitemap
    }
}
