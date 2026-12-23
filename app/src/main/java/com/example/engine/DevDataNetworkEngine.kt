package com.example.engine

import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.StringWriter
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.random.Random

data class RegexTestMatch(
    val fullMatch: String,
    val start: Int,
    val endExclusive: Int,
    val groups: List<String>,
)

data class HttpStatusEntry(
    val code: Int,
    val name: String,
    val category: String,
    val summary: String,
)

data class SubnetInfo(
    val isValid: Boolean,
    val cidr: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val subnetMask: String,
    val wildcardMask: String,
    val firstUsableHost: String,
    val lastUsableHost: String,
    val totalAddresses: Long,
    val usableHosts: Long,
    val error: String? = null,
)

object DevDataNetworkEngine {

    fun csvToJson(csvText: String): DevTransformResult {
        val lines = csvText.trim().lines().filter { it.isNotBlank() }
        if (lines.size < 2) {
            return DevTransformResult("", false, "Provide header row and at least one data row.")
        }
        val headers = parseCsvRow(lines.first())
        val array = ArrayList<LinkedHashMap<String, Any?>>()
        for (i in 1 until lines.size) {
            val cols = parseCsvRow(lines[i])
            val obj = LinkedHashMap<String, Any?>()
            headers.forEachIndexed { idx, h ->
                val valStr = cols.getOrElse(idx) { "" }
                val num = valStr.toLongOrNull() ?: valStr.toDoubleOrNull()
                if (valStr.equals("true", true) || valStr.equals("false", true)) {
                    obj[h] = valStr.toBooleanStrict()
                } else if (num != null && !valStr.startsWith("0")) {
                    obj[h] = num
                } else {
                    obj[h] = valStr
                }
            }
            array.add(obj)
        }
        return DevTransformResult(PureJsonCodec.stringify(array, 2), true, "Converted ${array.size} CSV rows to JSON")
    }

    fun jsonToCsv(jsonText: String): DevTransformResult {
        return try {
            val arr = PureJsonCodec.parse(jsonText.trim()) as? List<*>
                ?: return DevTransformResult("", false, "Expected top-level JSON array [...]")
            if (arr.isEmpty()) return DevTransformResult("", true, "Empty JSON array")
            val headers = LinkedHashSet<String>()
            arr.forEach { entry ->
                (entry as? Map<*, *>)?.keys?.forEach { k -> k?.toString()?.let { headers.add(it) } }
            }
            if (headers.isEmpty()) return DevTransformResult("", false, "JSON array must contain objects.")
            val headerList = headers.toList()
            val sb = StringBuilder()
            sb.appendLine(headerList.joinToString(",") { escapeCsvField(it) })
            arr.forEach { entry ->
                val obj = entry as? Map<*, *> ?: emptyMap<Any?, Any?>()
                sb.appendLine(headerList.joinToString(",") { key -> escapeCsvField(obj[key]?.toString() ?: "") })
            }
            DevTransformResult(sb.toString().trimEnd(), true, "Exported ${arr.size} JSON objects to CSV")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Invalid JSON array", false, "JSON -> CSV error: ${t.message}")
        }
    }

    private fun parseCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    cur.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                out.add(cur.toString().trim())
                cur.clear()
            } else {
                cur.append(c)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun escapeCsvField(v: String): String =
        if (v.contains(',') || v.contains('"') || v.contains('\n')) "\"${v.replace("\"", "\"\"")}\"" else v

    fun formatXmlAndConvert(xmlText: String, toJson: Boolean = false): DevTransformResult {
        val trimmed = xmlText.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter XML document first.")
        return try {
            val dbf = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val doc = dbf.newDocumentBuilder().parse(InputSource(StringReader(trimmed)))
            doc.documentElement.normalize()
            if (toJson) {
                val rootObj = LinkedHashMap<String, Any?>()
                rootObj[doc.documentElement.tagName] = elementToJsonValue(doc.documentElement)
                DevTransformResult(PureJsonCodec.stringify(rootObj, 2), true, "Converted XML <${doc.documentElement.tagName}> to JSON")
            } else {
                val tf = TransformerFactory.newInstance().newTransformer().apply {
                    setOutputProperty(OutputKeys.INDENT, "yes")
                    setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
                    setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no")
                }
                val sw = StringWriter()
                tf.transform(DOMSource(doc), StreamResult(sw))
                DevTransformResult(sw.toString().trim(), true, "Formatted valid XML (<${doc.documentElement.tagName}>)")
            }
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Malformed XML", false, "XML parse error: ${t.message}")
        }
    }

    private fun elementToJsonValue(el: Element): Any {
        val obj = LinkedHashMap<String, Any?>()
        val attrs = el.attributes
        for (i in 0 until attrs.length) {
            val attr = attrs.item(i)
            obj["@${attr.nodeName}"] = attr.nodeValue
        }
        val childElements = mutableListOf<Element>()
        val textContent = StringBuilder()
        val children = el.childNodes
        for (i in 0 until children.length) {
            val n = children.item(i)
            when (n.nodeType) {
                Node.ELEMENT_NODE -> childElements.add(n as Element)
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> textContent.append(n.nodeValue?.trim().orEmpty())
            }
        }
        if (childElements.isEmpty()) {
            val txt = textContent.toString()
            return if (obj.isEmpty()) txt else {
                if (txt.isNotEmpty()) obj["#text"] = txt
                obj
            }
        }
        val grouped = childElements.groupBy { it.tagName }
        grouped.forEach { (tag, list) ->
            if (list.size == 1) {
                obj[tag] = elementToJsonValue(list.first())
            } else {
                obj[tag] = list.map { elementToJsonValue(it) }
            }
        }
        return obj
    }

    fun jsonToYaml(jsonText: String): DevTransformResult {
        return try {
            val value = PureJsonCodec.parse(jsonText.trim())
            val out = renderYaml(value, 0).trimEnd()
            DevTransformResult(out, true, "Converted JSON to YAML")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "Invalid JSON", false, "JSON -> YAML error: ${t.message}")
        }
    }

    private fun renderYaml(value: Any?, indent: Int): String {
        val pad = "  ".repeat(indent)
        return when (value) {
            is Map<*, *> -> {
                if (value.isEmpty()) return "{}"
                buildString {
                    value.forEach { (k, child) ->
                        if (child is Map<*, *> || child is List<*>) {
                            appendLine("$pad$k:")
                            append(renderYaml(child, indent + 1))
                        } else {
                            appendLine("$pad$k: ${formatYamlScalar(child)}")
                        }
                    }
                }
            }
            is List<*> -> {
                if (value.isEmpty()) return "[]"
                buildString {
                    value.forEach { child ->
                        if (child is Map<*, *>) {
                            val entries = child.entries.toList()
                            if (entries.isEmpty()) {
                                appendLine("$pad- {}")
                            } else {
                                val first = entries.first()
                                if (first.value is Map<*, *> || first.value is List<*>) {
                                    appendLine("$pad- ${first.key}:")
                                    append(renderYaml(first.value, indent + 2))
                                } else {
                                    appendLine("$pad- ${first.key}: ${formatYamlScalar(first.value)}")
                                }
                                entries.drop(1).forEach { (k2, v2) ->
                                    if (v2 is Map<*, *> || v2 is List<*>) {
                                        appendLine("${"  ".repeat(indent + 1)}$k2:")
                                        append(renderYaml(v2, indent + 2))
                                    } else {
                                        appendLine("${"  ".repeat(indent + 1)}$k2: ${formatYamlScalar(v2)}")
                                    }
                                }
                            }
                        } else if (child is List<*>) {
                            appendLine("$pad-")
                            append(renderYaml(child, indent + 1))
                        } else {
                            appendLine("$pad- ${formatYamlScalar(child)}")
                        }
                    }
                }
            }
            else -> "$pad${formatYamlScalar(value)}\n"
        }
    }

    private fun formatYamlScalar(v: Any?): String = when (v) {
        null -> "null"
        is Boolean, is Number -> v.toString()
        else -> {
            val s = v.toString()
            if (s.isEmpty() || s.contains(':') || s.contains('#') || s.startsWith(" ") || s.endsWith(" ")) {
                "\"${s.replace("\"", "\\\"")}\""
            } else s
        }
    }

    fun yamlToJson(yamlText: String): DevTransformResult {
        val lines = yamlText.lines()
            .map { it.replace(Regex("\\s+#.*$"), "") }
            .filter { it.trim().isNotEmpty() && !it.trimStart().startsWith("#") && it.trim() != "---" }
        if (lines.isEmpty()) return DevTransformResult("", false, "Enter YAML content first.")
        return try {
            val (parsed, _) = parseYamlBlock(lines, 0, lines.first().takeWhile { it == ' ' }.length)
            val json = when (parsed) {
                is Map<*, *>, is List<*> -> PureJsonCodec.stringify(parsed, 2)
                else -> PureJsonCodec.stringify(mapOf("value" to parsed), 2)
            }
            DevTransformResult(json, true, "Converted YAML to JSON")
        } catch (t: Throwable) {
            DevTransformResult(t.message ?: "YAML parse error", false, "YAML -> JSON error: ${t.message}")
        }
    }

    private fun parseYamlBlock(lines: List<String>, startIdx: Int, baseIndent: Int): Pair<Any?, Int> {
        var idx = startIdx
        val firstTrim = lines[idx].trim()
        if (firstTrim.startsWith("- ") || firstTrim == "-") {
            val arr = ArrayList<Any?>()
            while (idx < lines.size) {
                val indent = lines[idx].takeWhile { it == ' ' }.length
                val t = lines[idx].trim()
                if (indent < baseIndent || !(t.startsWith("- ") || t == "-")) break
                val afterDash = t.removePrefix("-").trim()
                if (afterDash.contains(":") && !afterDash.startsWith("\"")) {
                    val colon = afterDash.indexOf(':')
                    val obj = LinkedHashMap<String, Any?>()
                    val k = afterDash.substring(0, colon).trim()
                    val v = afterDash.substring(colon + 1).trim()
                    if (v.isEmpty() && idx + 1 < lines.size && lines[idx + 1].takeWhile { it == ' ' }.length > indent) {
                        val (sub, nextIdx) = parseYamlBlock(lines, idx + 1, lines[idx + 1].takeWhile { it == ' ' }.length)
                        obj[k] = sub
                        idx = nextIdx
                    } else {
                        obj[k] = parseYamlScalar(v)
                        idx++
                    }
                    while (idx < lines.size) {
                        val childIndent = lines[idx].takeWhile { it == ' ' }.length
                        val childTrim = lines[idx].trim()
                        if (childIndent <= indent || childTrim.startsWith("-")) break
                        val cColon = childTrim.indexOf(':')
                        if (cColon > 0) {
                            val ck = childTrim.substring(0, cColon).trim()
                            val cv = childTrim.substring(cColon + 1).trim()
                            if (cv.isEmpty() && idx + 1 < lines.size && lines[idx + 1].takeWhile { it == ' ' }.length > childIndent) {
                                val (sub, nextIdx) = parseYamlBlock(lines, idx + 1, lines[idx + 1].takeWhile { it == ' ' }.length)
                                obj[ck] = sub
                                idx = nextIdx
                            } else {
                                obj[ck] = parseYamlScalar(cv)
                                idx++
                            }
                        } else {
                            idx++
                        }
                    }
                    arr.add(obj)
                } else {
                    arr.add(parseYamlScalar(afterDash))
                    idx++
                }
            }
            return arr to idx
        }
        val obj = LinkedHashMap<String, Any?>()
        while (idx < lines.size) {
            val indent = lines[idx].takeWhile { it == ' ' }.length
            val t = lines[idx].trim()
            if (indent < baseIndent || t.startsWith("-")) break
            val colon = t.indexOf(':')
            if (colon <= 0) {
                idx++
                continue
            }
            val key = t.substring(0, colon).trim()
            val rest = t.substring(colon + 1).trim()
            if (rest.isEmpty() && idx + 1 < lines.size && lines[idx + 1].takeWhile { it == ' ' }.length > indent) {
                val nextIndent = lines[idx + 1].takeWhile { it == ' ' }.length
                val (sub, nextIdx) = parseYamlBlock(lines, idx + 1, nextIndent)
                obj[key] = sub
                idx = nextIdx
            } else {
                obj[key] = parseYamlScalar(rest)
                idx++
            }
        }
        return obj to idx
    }

    private fun parseYamlScalar(raw: String): Any? {
        val unquoted = raw.trim().removeSurrounding("\"").removeSurrounding("'")
        return when {
            raw == "null" || raw == "~" -> null
            raw.equals("true", true) -> true
            raw.equals("false", true) -> false
            !raw.startsWith("\"") && unquoted.toLongOrNull() != null -> unquoted.toLong()
            !raw.startsWith("\"") && unquoted.toDoubleOrNull() != null -> unquoted.toDouble()
            else -> unquoted
        }
    }

    fun formatSql(sql: String, uppercaseKeywords: Boolean = true): DevTransformResult {
        val trimmed = sql.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter a SQL query first.")
        var normalized = trimmed.replace(Regex("\\s+"), " ")
        val clauseKeywords = listOf(
            "SELECT", "FROM", "LEFT OUTER JOIN", "RIGHT OUTER JOIN", "LEFT JOIN", "RIGHT JOIN",
            "INNER JOIN", "JOIN", "WHERE", "GROUP BY", "HAVING", "ORDER BY", "LIMIT", "OFFSET",
            "INSERT INTO", "VALUES", "UPDATE", "SET", "DELETE FROM", "UNION ALL", "UNION",
        )
        val inlineKeywords = listOf("AND", "OR", "ON", "AS", "ASC", "DESC", "IN", "IS NULL", "IS NOT NULL", "DISTINCT", "CASE", "WHEN", "THEN", "ELSE", "END")
        if (uppercaseKeywords) {
            (clauseKeywords + inlineKeywords).forEach { kw ->
                normalized = Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE)
                    .replace(normalized, kw)
            }
        }
        clauseKeywords.sortedByDescending { it.length }.forEach { kw ->
            normalized = Regex("\\s+\\b(${Regex.escape(kw)})\\b", RegexOption.IGNORE_CASE)
                .replace(normalized) { "\n${it.groupValues[1]}" }
        }
        normalized = normalized
            .replace(Regex("\\s+(AND|OR)\\b", RegexOption.IGNORE_CASE)) { "\n  ${it.groupValues[1]}" }
            .replace(Regex(",\\s*"), ",\n  ")
            .trim()
        return DevTransformResult(normalized, true, "Formatted SQL (${normalized.lines().size} lines)")
    }

    fun evaluateRegex(
        pattern: String,
        sampleText: String,
        ignoreCase: Boolean = false,
        multiline: Boolean = true,
    ): Pair<List<RegexTestMatch>, String?> {
        if (pattern.isEmpty()) return emptyList<RegexTestMatch>() to null
        return try {
            val opts = buildSet {
                if (ignoreCase) add(RegexOption.IGNORE_CASE)
                if (multiline) add(RegexOption.MULTILINE)
            }
            val regex = Regex(pattern, opts)
            val matches = regex.findAll(sampleText).map { mr ->
                RegexTestMatch(
                    fullMatch = mr.value,
                    start = mr.range.first,
                    endExclusive = mr.range.last + 1,
                    groups = mr.groupValues.drop(1),
                )
            }.toList()
            matches to null
        } catch (t: Throwable) {
            emptyList<RegexTestMatch>() to (t.message ?: "Invalid regex syntax")
        }
    }

    fun convertUnixTimestamp(input: String): DevTransformResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DevTransformResult("", false, "Enter epoch seconds/ms or ISO date.")
        val numeric = trimmed.toLongOrNull()
        val instant = if (numeric != null) {
            val ms = if (kotlin.math.abs(numeric) < 100_000_000_000L) numeric * 1000L else numeric
            Instant.ofEpochMilli(ms)
        } else {
            try {
                Instant.parse(trimmed)
            } catch (_: Throwable) {
                try {
                    ZonedDateTime.parse(trimmed).toInstant()
                } catch (t: Throwable) {
                    return DevTransformResult("Use epoch seconds (1734000000), millis, or ISO-8601 (2026-12-12T10:15:30Z).", false, "Unrecognized timestamp")
                }
            }
        }
        val localFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").format(instant.atZone(ZoneId.systemDefault()))
        val utcFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").format(instant.atZone(ZoneId.of("UTC")))
        val summary = buildString {
            appendLine("Epoch Seconds: ${instant.epochSecond}")
            appendLine("Epoch Millis:  ${instant.toEpochMilli()}")
            appendLine("UTC Time:      $utcFmt")
            appendLine("Local Time:    $localFmt")
            append("ISO-8601:      $instant")
        }
        return DevTransformResult(summary, true, "Epoch ${instant.epochSecond}")
    }

    val httpStatuses: List<HttpStatusEntry> = listOf(
        HttpStatusEntry(100, "Continue", "1xx Info", "Initial request headers received; client should proceed sending body."),
        HttpStatusEntry(101, "Switching Protocols", "1xx Info", "Server accepted Upgrade header (e.g., WebSocket handshake)."),
        HttpStatusEntry(200, "OK", "2xx Success", "Request succeeded and response body carries expected payload."),
        HttpStatusEntry(201, "Created", "2xx Success", "New resource created (typically returned by POST requests)."),
        HttpStatusEntry(202, "Accepted", "2xx Success", "Request accepted for asynchronous background processing."),
        HttpStatusEntry(204, "No Content", "2xx Success", "Succeeded with empty response body (common for DELETE/PUT)."),
        HttpStatusEntry(301, "Moved Permanently", "3xx Redirect", "Resource permanently moved to URI in Location header."),
        HttpStatusEntry(302, "Found", "3xx Redirect", "Temporary redirect to URI in Location header."),
        HttpStatusEntry(304, "Not Modified", "3xx Redirect", "Cached client resource is still fresh (ETag/Last-Modified matched)."),
        HttpStatusEntry(307, "Temporary Redirect", "3xx Redirect", "Temporary redirect preserving original HTTP method & body."),
        HttpStatusEntry(308, "Permanent Redirect", "3xx Redirect", "Permanent redirect preserving original HTTP method & body."),
        HttpStatusEntry(400, "Bad Request", "4xx Client", "Malformed syntax, invalid JSON, or missing required query/body fields."),
        HttpStatusEntry(401, "Unauthorized", "4xx Client", "Missing or invalid authentication token / credentials."),
        HttpStatusEntry(403, "Forbidden", "4xx Client", "Authenticated identity lacks permission or blocked by security rules."),
        HttpStatusEntry(404, "Not Found", "4xx Client", "Requested endpoint or resource ID does not exist."),
        HttpStatusEntry(405, "Method Not Allowed", "4xx Client", "HTTP verb (e.g., GET vs POST) is unsupported by this route."),
        HttpStatusEntry(408, "Request Timeout", "4xx Client", "Client took too long to finish transmitting the request."),
        HttpStatusEntry(409, "Conflict", "4xx Client", "Duplicate record or version conflict with current state."),
        HttpStatusEntry(413, "Payload Too Large", "4xx Client", "Uploaded body exceeds server upload size limit."),
        HttpStatusEntry(415, "Unsupported Media Type", "4xx Client", "Content-Type header format is not accepted by the endpoint."),
        HttpStatusEntry(422, "Unprocessable Entity", "4xx Client", "Syntax valid, but semantic field validation failed."),
        HttpStatusEntry(429, "Too Many Requests", "4xx Client", "Rate limit exceeded; inspect Retry-After header and back off."),
        HttpStatusEntry(500, "Internal Server Error", "5xx Server", "Unhandled exception or crash on the origin server."),
        HttpStatusEntry(502, "Bad Gateway", "5xx Server", "Reverse proxy received an invalid response from upstream service."),
        HttpStatusEntry(503, "Service Unavailable", "5xx Server", "Server overloaded or down for maintenance."),
        HttpStatusEntry(504, "Gateway Timeout", "5xx Server", "Upstream server failed to respond within proxy timeout."),
    )

    fun explainCron(expr: String): String {
        val fields = expr.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (fields.size != 5) return "Standard Unix cron expects 5 fields: minute hour day-of-month month day-of-week."
        val (min, hour, dom, mon, dow) = fields
        val minDesc = when {
            min == "*" -> "Every minute"
            min.startsWith("*/") -> "Every ${min.removePrefix("*/")} minutes"
            else -> "At minute $min"
        }
        val hourDesc = when {
            hour == "*" -> "every hour"
            hour.startsWith("*/") -> "every ${hour.removePrefix("*/")} hours"
            else -> "hour $hour"
        }
        val domDesc = if (dom == "*") "every day of month" else "day $dom of month"
        val monDesc = if (mon == "*") "every month" else "month $mon"
        val dowDesc = when (dow) {
            "*" -> "any day of week"
            "1-5" -> "Monday through Friday"
            "0,6", "6,0" -> "weekends"
            else -> "weekday $dow"
        }
        return "$minDesc, $hourDesc, on $domDesc, in $monDesc ($dowDesc)."
    }

    fun calculateIpv4Subnet(cidrInput: String): SubnetInfo {
        val parts = cidrInput.trim().split("/")
        if (parts.size != 2) return SubnetInfo(false, cidrInput, "", "", "", "", "", "", 0, 0, "Format must be IP/Prefix (e.g., 192.168.1.42/24)")
        val ipLong = parseIpv4ToLong(parts[0]) ?: return SubnetInfo(false, cidrInput, "", "", "", "", "", "", 0, 0, "Invalid IPv4 octets (0-255).")
        val prefix = parts[1].toIntOrNull()
        if (prefix == null || prefix !in 0..32) return SubnetInfo(false, cidrInput, "", "", "", "", "", "", 0, 0, "CIDR prefix must be 0..32.")

        val maskLong = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val wildcardLong = maskLong xor 0xFFFFFFFFL
        val networkLong = ipLong and maskLong
        val broadcastLong = networkLong or wildcardLong
        val total = 1L shl (32 - prefix)
        val usable = when {
            prefix == 32 -> 1L
            prefix == 31 -> 2L
            else -> (total - 2L).coerceAtLeast(0L)
        }
        val firstHost = if (prefix >= 31) networkLong else networkLong + 1L
        val lastHost = if (prefix >= 31) broadcastLong else broadcastLong - 1L
        return SubnetInfo(
            isValid = true,
            cidr = "${longToIpv4(networkLong)}/$prefix",
            networkAddress = longToIpv4(networkLong),
            broadcastAddress = longToIpv4(broadcastLong),
            subnetMask = longToIpv4(maskLong),
            wildcardMask = longToIpv4(wildcardLong),
            firstUsableHost = longToIpv4(firstHost),
            lastUsableHost = longToIpv4(lastHost),
            totalAddresses = total,
            usableHosts = usable,
        )
    }

    private fun parseIpv4ToLong(ip: String): Long? {
        val octets = ip.trim().split(".")
        if (octets.size != 4) return null
        var acc = 0L
        for (o in octets) {
            val v = o.toIntOrNull() ?: return null
            if (v !in 0..255) return null
            acc = (acc shl 8) or v.toLong()
        }
        return acc
    }

    private fun longToIpv4(value: Long): String =
        "${(value shr 24) and 0xFF}.${(value shr 16) and 0xFF}.${(value shr 8) and 0xFF}.${value and 0xFF}"

    fun generateMockJsonArray(
        count: Int = 5,
        includeEmail: Boolean = true,
        includeCity: Boolean = true,
        includePrice: Boolean = true,
    ): String {
        val firstNames = listOf("Aarav", "Priya", "Rohan", "Ananya", "Vikram", "Neha", "Kabir", "Sneha", "Arjun", "Meera")
        val lastNames = listOf("Sharma", "Patel", "Verma", "Nair", "Mehta", "Gupta", "Reddy", "Iyer", "Singh", "Kulkarni")
        val cities = listOf("Bengaluru", "Mumbai", "Delhi", "Hyderabad", "Pune", "Chennai", "Jaipur", "Ahmedabad")
        val arr = ArrayList<LinkedHashMap<String, Any?>>()
        repeat(count.coerceIn(1, 50)) { idx ->
            val fn = firstNames[Random.nextInt(firstNames.size)]
            val ln = lastNames[Random.nextInt(lastNames.size)]
            val obj = LinkedHashMap<String, Any?>().apply {
                put("id", idx + 1001)
                put("fullName", "$fn $ln")
                if (includeEmail) put("email", "${fn.lowercase(Locale.US)}.${ln.lowercase(Locale.US)}${idx + 1}@example.com")
                if (includeCity) put("city", cities[Random.nextInt(cities.size)])
                if (includePrice) put("orderAmountInr", Random.nextInt(199, 4999))
                put("verified", idx % 2 == 0)
            }
            arr.add(obj)
        }
        return PureJsonCodec.stringify(arr, 2)
    }

    fun buildUtmUrl(baseUrl: String, source: String, medium: String, campaign: String, term: String, content: String): String {
        val cleanBase = baseUrl.trim().ifBlank { "https://minesaf.in" }
        val params = buildList {
            if (source.isNotBlank()) add("utm_source=${enc(source)}")
            if (medium.isNotBlank()) add("utm_medium=${enc(medium)}")
            if (campaign.isNotBlank()) add("utm_campaign=${enc(campaign)}")
            if (term.isNotBlank()) add("utm_term=${enc(term)}")
            if (content.isNotBlank()) add("utm_content=${enc(content)}")
        }
        if (params.isEmpty()) return cleanBase
        val sep = if ('?' in cleanBase) "&" else "?"
        return "$cleanBase$sep${params.joinToString("&")}"
    }

    fun buildWhatsAppLink(phoneDigits: String, message: String): String {
        val digits = phoneDigits.filter { it.isDigit() }
        val msg = enc(message.trim())
        return if (digits.isNotEmpty()) {
            if (msg.isNotEmpty()) "https://wa.me/$digits?text=$msg" else "https://wa.me/$digits"
        } else {
            "https://wa.me/?text=$msg"
        }
    }

    fun buildTelegramShareLink(shareUrl: String, message: String): String {
        val u = enc(shareUrl.trim().ifBlank { "https://minesaf.in" })
        val t = enc(message.trim())
        return if (t.isNotEmpty()) "https://t.me/share/url?url=$u&text=$t" else "https://t.me/share/url?url=$u"
    }

    private fun enc(s: String): String =
        URLEncoder.encode(s, StandardCharsets.UTF_8.name()).replace("+", "%20")

    fun generatePrivacyAndTerms(
        appName: String,
        companyName: String,
        contactEmail: String,
        websiteUrl: String,
        collectsAnalytics: Boolean,
        hasPaidPlans: Boolean,
        isTermsOfService: Boolean,
    ): String {
        val app = appName.trim().ifBlank { "Fasynq" }
        val org = companyName.trim().ifBlank { "Minesaf.in" }
        val email = contactEmail.trim().ifBlank { "support@minesaf.in" }
        val site = websiteUrl.trim().ifBlank { "https://minesaf.in" }
        val today = DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.now().atZone(ZoneId.systemDefault()))

        return if (!isTermsOfService) {
            """
            # Privacy Policy for $app
            Effective Date: $today

            $org ("we", "our") operates the $app application and $site.

            ## 1. Local & On-Device Processing
            All document, image, audio, and developer utilities run locally on your device without uploading your private source files to external storage.

            ## 2. Information Collection
            ${if (collectsAnalytics) "- We collect minimal usage telemetry and crash diagnostics to maintain app reliability." else "- We do not collect personal behavioral analytics or sell user data."}
            ${if (hasPaidPlans) "- Payment transactions are securely handled by authorized payment gateways; we never store raw card credentials." else ""}

            ## 3. Contact Us
            For privacy inquiries or deletion requests, email $email.
            """.trimIndent()
        } else {
            """
            # Terms of Service for $app
            Last Updated: $today

            By using $app, provided by $org ($site), you agree to these Terms of Service.

            ## 1. Acceptable Use
            You retain full ownership of all files, documents, and code processed through $app. You agree not to misuse the service or redistribute protected digital content unlawfully.
            ${if (hasPaidPlans) "\n## 2. Subscriptions & Digital Purchases\nDigital purchases, subscriptions, and store items are licensed to your account and subject to applicable refund rules." else ""}

            ## 3. Contact
            Support & legal notices: $email
            """.trimIndent()
        }
    }
}
