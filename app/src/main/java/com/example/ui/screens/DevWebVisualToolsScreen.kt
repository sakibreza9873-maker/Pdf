package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.DevDataNetworkEngine
import com.example.engine.DevWebSecurityEngine
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlin.math.roundToInt

@Composable
fun DevWebVisualToolsScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    var showFullPreview by rememberSaveable { mutableStateOf(false) }

    // Interactive state across visual dev tools
    var hexA by rememberSaveable(tool.id) { mutableStateOf("#2563EB") }
    var hexB by rememberSaveable(tool.id) { mutableStateOf("#9333EA") }
    var gradientAngle by rememberSaveable(tool.id) { mutableFloatStateOf(135f) }

    var shadowX by rememberSaveable(tool.id) { mutableFloatStateOf(0f) }
    var shadowY by rememberSaveable(tool.id) { mutableFloatStateOf(10f) }
    var shadowBlur by rememberSaveable(tool.id) { mutableFloatStateOf(24f) }
    var cornerRadius by rememberSaveable(tool.id) { mutableFloatStateOf(18f) }

    var regexPattern by rememberSaveable(tool.id) { mutableStateOf("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b") }
    var regexSample by rememberSaveable(tool.id) {
        mutableStateOf("Contact support@minesaf.in or team@fasynq.app for enterprise setup. Ignore invalid@email.")
    }
    var regexIgnoreCase by rememberSaveable(tool.id) { mutableStateOf(true) }

    var httpFilter by rememberSaveable(tool.id) { mutableStateOf("ALL") }
    var httpSearch by rememberSaveable(tool.id) { mutableStateOf("") }

    var cidrInput by rememberSaveable(tool.id) { mutableStateOf("192.168.1.42/24") }
    var svgPathData by rememberSaveable(tool.id) {
        mutableStateOf("M12 2L15.09 8.26L22 9.27L17 14.14L18.18 21.02L12 17.77L5.82 21.02L7 14.14L2 9.27L8.91 8.26L12 2Z")
    }
    var svgScale by rememberSaveable(tool.id) { mutableFloatStateOf(4f) }

    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val viewportReport = remember(config.screenWidthDp, config.screenHeightDp, density.density, density.fontScale) {
        val wPx = (config.screenWidthDp * density.density).roundToInt()
        val hPx = (config.screenHeightDp * density.density).roundToInt()
        val tier = when {
            config.screenWidthDp >= 840 -> "Expanded (Tablet / Desktop)"
            config.screenWidthDp >= 600 -> "Medium (Foldable)"
            else -> "Compact (Phone)"
        }
        buildString {
            appendLine("Window Class:  $tier")
            appendLine("DP Viewport:   ${config.screenWidthDp}dp × ${config.screenHeightDp}dp")
            appendLine("Pixel Size:    ${wPx}px × ${hPx}px")
            appendLine("Density:       ${density.density}x (${config.densityDpi} dpi)")
            appendLine("Font Scale:    ${density.fontScale}x")
            appendLine("Device Model:  ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android OS:    Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            append("User-Agent:    ${System.getProperty("http.agent").orEmpty().ifBlank { "Dalvik Android Runtime" }}")
        }
    }

    val copyPayload: String = when (tool.id) {
        "color_palette_gradient" -> {
            val summary = DevWebSecurityEngine.hexToRgbHslSummary(hexA).output
            val css = DevWebSecurityEngine.buildCssGradient(hexA, hexB, gradientAngle.toInt())
            "$summary\n\n$css"
        }
        "css_shadow_radius" -> DevWebSecurityEngine.buildCssBoxShadow(
            shadowX.toInt(), shadowY.toInt(), shadowBlur.toInt(), 0, "#0F172A", 20, cornerRadius.toInt(),
        )
        "regex_tester" -> {
            val (matches, err) = DevDataNetworkEngine.evaluateRegex(regexPattern, regexSample, regexIgnoreCase)
            if (err != null) "Regex error: $err"
            else "Matches (${matches.size}):\n" + matches.joinToString("\n") { "[${it.start}..${it.endExclusive}] ${it.fullMatch}" }
        }
        "device_viewport_inspector" -> viewportReport
        "http_status_lookup" -> DevDataNetworkEngine.httpStatuses.joinToString("\n") { "${it.code} ${it.name} — ${it.summary}" }
        "ipv4_subnet_calculator" -> {
            val s = DevDataNetworkEngine.calculateIpv4Subnet(cidrInput)
            if (!s.isValid) s.error ?: "Invalid CIDR"
            else "CIDR: ${s.cidr}\nNetwork: ${s.networkAddress}\nBroadcast: ${s.broadcastAddress}\nMask: ${s.subnetMask}\nWildcard: ${s.wildcardMask}\nFirst Host: ${s.firstUsableHost}\nLast Host: ${s.lastUsableHost}\nUsable Hosts: ${s.usableHosts} (Total ${s.totalAddresses})"
        }
        "svg_previewer" -> """<svg viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg"><path d="$svgPathData" fill="#2563EB"/></svg>"""
        else -> ""
    }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        GlassmorphicTopBar(
            title = tool.name,
            subtitle = tool.description,
            onBack = {
                haptics.performLightTick()
                onBack()
            },
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            bottomContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE, isHindi = false)
                    FullPreviewActionPill(onClick = { showFullPreview = true }, testTag = "dev_visual_full_preview_btn")
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tool.id) {
                "color_palette_gradient" -> {
                    val colorA = parseHexSafe(hexA, Color(0xFF2563EB))
                    val colorB = parseHexSafe(hexB, Color(0xFF9333EA))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(colorA, colorB)))
                            .testTag("gradient_live_preview"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hexA, onValueChange = { hexA = it }, label = { Text("Start Hex") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = hexB, onValueChange = { hexB = it }, label = { Text("End Hex") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#2563EB" to "#06B6D4", "#F97316" to "#E11D48", "#10B981" to "#0F766E").forEach { (a, b) ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(parseHexSafe(a, Color.Blue), parseHexSafe(b, Color.Cyan))))
                                    .clickable { hexA = a; hexB = b },
                            )
                        }
                    }
                    Text("Gradient Angle: ${gradientAngle.toInt()}°", style = MaterialTheme.typography.labelMedium)
                    Slider(value = gradientAngle, onValueChange = { gradientAngle = it }, valueRange = 0f..360f)
                }

                "css_shadow_radius" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(cornerRadius.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(width = 180.dp, height = 84.dp)
                                .shadow((shadowBlur / 2f).coerceIn(0f, 32f).dp, RoundedCornerShape(cornerRadius.dp)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Preview Card", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text("Blur: ${shadowBlur.toInt()}px · Offset Y: ${shadowY.toInt()}px · Radius: ${cornerRadius.toInt()}px")
                    Slider(value = shadowBlur, onValueChange = { shadowBlur = it }, valueRange = 0f..48f)
                    Slider(value = shadowY, onValueChange = { shadowY = it }, valueRange = -24f..32f)
                    Slider(value = cornerRadius, onValueChange = { cornerRadius = it }, valueRange = 0f..40f)
                }

                "regex_tester" -> {
                    OutlinedTextField(value = regexPattern, onValueChange = { regexPattern = it }, label = { Text("Regex Pattern") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = regexIgnoreCase, onClick = { regexIgnoreCase = !regexIgnoreCase }, label = { Text("Ignore Case (i)") })
                        FilterChip(selected = false, onClick = { regexPattern = "\\d+"; regexSample = "Order #4021 total 1499 INR on 2026-12-12" }, label = { Text("Numbers Sample") })
                    }
                    OutlinedTextField(value = regexSample, onValueChange = { regexSample = it }, label = { Text("Sample Text") }, modifier = Modifier.fillMaxWidth(), maxLines = 5)
                    val (matches, err) = remember(regexPattern, regexSample, regexIgnoreCase) {
                        DevDataNetworkEngine.evaluateRegex(regexPattern, regexSample, regexIgnoreCase)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = err ?: "${matches.size} Highlighted Matches",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (err == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                            val annotated = remember(regexSample, matches) {
                                buildAnnotatedString {
                                    append(regexSample)
                                    matches.forEach { m ->
                                        if (m.start < m.endExclusive && m.endExclusive <= regexSample.length) {
                                            addStyle(
                                                SpanStyle(background = Color(0xFFFDE047), color = Color(0xFF111827), fontWeight = FontWeight.Bold),
                                                m.start,
                                                m.endExclusive,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(annotated, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                "http_status_lookup" -> {
                    OutlinedTextField(value = httpSearch, onValueChange = { httpSearch = it }, label = { Text("Filter by code or keyword (e.g. 404, auth)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("ALL", "2xx", "3xx", "4xx", "5xx").forEach { cat ->
                            FilterChip(selected = httpFilter == cat, onClick = { httpFilter = cat }, label = { Text(cat) })
                        }
                    }
                    val filtered = remember(httpFilter, httpSearch) {
                        DevDataNetworkEngine.httpStatuses.filter { entry ->
                            (httpFilter == "ALL" || entry.category.startsWith(httpFilter)) &&
                                (httpSearch.isBlank() || entry.code.toString().contains(httpSearch) || entry.name.contains(httpSearch, true) || entry.summary.contains(httpSearch, true))
                        }
                    }
                    filtered.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = StudioGlass.cardBorder(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${st.code} · ${st.name}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("${st.category} — ${st.summary}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                "ipv4_subnet_calculator" -> {
                    OutlinedTextField(value = cidrInput, onValueChange = { cidrInput = it }, label = { Text("IPv4 CIDR (e.g. 192.168.1.42/24)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("192.168.1.0/24", "10.0.0.1/16", "172.16.0.0/20", "192.168.10.5/30").forEach { preset ->
                            FilterChip(selected = cidrInput == preset, onClick = { cidrInput = preset }, label = { Text(preset.substringAfter("/").let { "/$it" }) })
                        }
                    }
                }

                "svg_previewer" -> {
                    OutlinedTextField(value = svgPathData, onValueChange = { svgPathData = it }, label = { Text("SVG <path d=\"...\"> data") }, modifier = Modifier.fillMaxWidth(), maxLines = 4)
                    val parsedPathResult = remember(svgPathData) {
                        runCatching { PathParser().parsePathString(svgPathData).toPath() }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                    ) {
                        val parsedPath = parsedPathResult.getOrNull()
                        if (parsedPath != null) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                val bounds = parsedPath.getBounds()
                                val baseScale = minOf(
                                    size.width / bounds.width.coerceAtLeast(1f),
                                    size.height / bounds.height.coerceAtLeast(1f),
                                ) * (0.35f + (svgScale / 10f) * 0.55f)
                                val dx = (size.width - bounds.width * baseScale) / 2f - bounds.left * baseScale
                                val dy = (size.height - bounds.height * baseScale) / 2f - bounds.top * baseScale
                                withTransform({
                                    translate(dx, dy)
                                    scale(baseScale, baseScale, pivot = androidx.compose.ui.geometry.Offset.Zero)
                                }) {
                                    drawPath(
                                        path = parsedPath,
                                        color = Color(0xFF2563EB),
                                        style = Stroke(width = 2.2f / baseScale.coerceAtLeast(0.5f)),
                                    )
                                }
                            }
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text("Invalid SVG path syntax", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Text("SVG ViewBox Scale Slider: ${svgScale.toInt()}×")
                    Slider(value = svgScale, onValueChange = { svgScale = it }, valueRange = 1f..10f)
                }
            }

            if (tool.id != "http_status_lookup") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = copyPayload,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Button(
                onClick = { copyTextToClipboard(context, tool.name, copyPayload) },
                modifier = Modifier.fillMaxWidth().testTag("dev_visual_copy_btn"),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Output")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showFullPreview) {
        FullScreenDevTextPreviewDialog(
            title = tool.name,
            content = copyPayload,
            onCopy = { copyTextToClipboard(context, tool.name, copyPayload) },
            onDismiss = { showFullPreview = false },
        )
    }
}

private fun parseHexSafe(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16).toInt())
            8 -> Color(clean.toLong(16).toInt())
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}
