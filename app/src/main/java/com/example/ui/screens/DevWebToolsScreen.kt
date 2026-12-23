package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.DevDataNetworkEngine
import com.example.engine.DevWebSecurityEngine
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import java.io.File

@Composable
fun DevWebToolsScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    if (com.example.engine.ExpandedDevToolsEngine.isExpandedDevTool(tool.id)) {
        ExpandedDevToolsUi(
            tool = tool,
            hapticEnabled = hapticEnabled,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack,
        )
        return
    }
    // Delegate visual / specialized developer tools to DevWebVisualToolsScreen
    if (tool.id in setOf(
            "color_palette_gradient",
            "css_shadow_radius",
            "regex_tester",
            "device_viewport_inspector",
            "http_status_lookup",
            "ipv4_subnet_calculator",
            "svg_previewer",
        )
    ) {
        DevWebVisualToolsScreen(
            tool = tool,
            hapticEnabled = hapticEnabled,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack,
        )
        return
    }

    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    var showFullPreview by rememberSaveable { mutableStateOf(false) }

    val defaultInput = remember(tool.id) { defaultSampleForDevTool(tool.id) }
    var inputText by rememberSaveable(tool.id) { mutableStateOf(defaultInput) }
    var secondaryMode by rememberSaveable(tool.id) { mutableIntStateOf(0) } // 0 = Beautify/Encode/A->B, 1 = Minify/Decode/B->A

    // Password / UUID / SEO / Marketing / Policy fields
    var passLength by rememberSaveable(tool.id) { mutableFloatStateOf(16f) }
    var includeUpper by rememberSaveable(tool.id) { mutableStateOf(true) }
    var includeLower by rememberSaveable(tool.id) { mutableStateOf(true) }
    var includeDigits by rememberSaveable(tool.id) { mutableStateOf(true) }
    var includeSymbols by rememberSaveable(tool.id) { mutableStateOf(true) }
    var isPinMode by rememberSaveable(tool.id) { mutableStateOf(false) }
    var generatedPassword by rememberSaveable(tool.id) {
        mutableStateOf(DevWebSecurityEngine.generatePassword(16))
    }

    var uuidCount by rememberSaveable(tool.id) { mutableIntStateOf(5) }
    var uuidUppercase by rememberSaveable(tool.id) { mutableStateOf(false) }
    var uuidNoHyphen by rememberSaveable(tool.id) { mutableStateOf(false) }
    var generatedUuids by rememberSaveable(tool.id) {
        mutableStateOf(DevWebSecurityEngine.generateUuids(5).joinToString("\n"))
    }

    // Extra builder fields for SEO, Robots, Cron, Mock JSON, UTM, Share Link, Privacy Policy
    var fieldA by rememberSaveable(tool.id) { mutableStateOf(defaultFieldA(tool.id)) }
    var fieldB by rememberSaveable(tool.id) { mutableStateOf(defaultFieldB(tool.id)) }
    var fieldC by rememberSaveable(tool.id) { mutableStateOf(defaultFieldC(tool.id)) }
    var fieldD by rememberSaveable(tool.id) { mutableStateOf(defaultFieldD(tool.id)) }
    var flagA by rememberSaveable(tool.id) { mutableStateOf(true) }
    var flagB by rememberSaveable(tool.id) { mutableStateOf(true) }
    var secondInputText by rememberSaveable(tool.id) { mutableStateOf(defaultSecondaryInputForDevTool(tool.id)) }

    val outputResult: Pair<String, Boolean> = remember(
        tool.id, inputText, secondInputText, secondaryMode, generatedPassword, generatedUuids,
        fieldA, fieldB, fieldC, fieldD, flagA, flagB, uuidCount,
    ) {
        when (tool.id) {
            "json_formatter" -> DevWebSecurityEngine.formatJson(inputText, 2, secondaryMode == 1).let {
                (if (it.isSuccess) it.output else "${it.statusSummary}\n\n${it.output}") to it.isSuccess
            }
            "html_formatter" -> DevWebSecurityEngine.formatHtml(inputText, secondaryMode == 1).let { it.output to it.isSuccess }
            "css_formatter" -> DevWebSecurityEngine.formatCss(inputText, secondaryMode == 1).let { it.output to it.isSuccess }
            "js_formatter" -> DevWebSecurityEngine.formatJs(inputText, secondaryMode == 1).let { it.output to it.isSuccess }
            "url_encoder" -> if (secondaryMode == 0) {
                DevWebSecurityEngine.urlEncode(inputText) to true
            } else {
                DevWebSecurityEngine.urlDecode(inputText).let { it.output to it.isSuccess }
            }
            "html_entity_encoder" -> if (secondaryMode == 0) {
                DevWebSecurityEngine.encodeHtmlEntities(inputText) to true
            } else {
                DevWebSecurityEngine.decodeHtmlEntities(inputText) to true
            }
            "jwt_decoder" -> {
                val res = DevWebSecurityEngine.decodeJwt(inputText)
                if (res.isValid) {
                    "STATUS: ${res.expirySummary}\n\nHEADER:\n${res.headerJson}\n\nPAYLOAD:\n${res.payloadJson}\n\nSIGNATURE:\n${res.signaturePart}" to true
                } else {
                    (res.error ?: "Invalid JWT") to false
                }
            }
            "password_generator" -> generatedPassword to true
            "password_strength_analyzer" -> {
                val r = DevWebSecurityEngine.analyzePasswordStrength(inputText)
                buildString {
                    appendLine("Verdict: ${r.verdict} (${String.format("%.1f", r.entropyBits)} bits)")
                    appendLine("Length: ${r.length} · Character Pool: ${r.poolSize}")
                    appendLine("Crack Estimate: ${r.crackEstimate}")
                    appendLine("Recommendations:")
                    r.suggestions.forEach { appendLine("• $it") }
                }.trimEnd() to true
            }
            "hash_generator" -> {
                val h = DevWebSecurityEngine.computeHashes(inputText)
                "MD5:\n${h.md5}\n\nSHA-1:\n${h.sha1}\n\nSHA-256:\n${h.sha256}\n\nSHA-512:\n${h.sha512}" to true
            }
            "uuid_generator" -> generatedUuids to true
            "meta_tag_og_generator" -> DevWebSecurityEngine.generateMetaAndOgTags(
                title = fieldA,
                description = fieldB,
                url = fieldC,
                imageUrl = fieldD,
                keywords = inputText,
            ) to true
            "robots_sitemap_helper" -> {
                val (robots, sitemap) = DevWebSecurityEngine.generateRobotsAndSitemap(
                    domain = fieldA,
                    disallowedPaths = fieldB.split(",").map { it.trim() },
                    urls = inputText.lines(),
                )
                "=== robots.txt ===\n$robots\n\n=== sitemap.xml ===\n$sitemap" to true
            }
            "csv_json_converter" -> if (secondaryMode == 0) {
                DevDataNetworkEngine.csvToJson(inputText).let { it.output to it.isSuccess }
            } else {
                DevDataNetworkEngine.jsonToCsv(inputText).let { it.output to it.isSuccess }
            }
            "xml_formatter_json" -> DevDataNetworkEngine.formatXmlAndConvert(inputText, secondaryMode == 1).let { it.output to it.isSuccess }
            "yaml_json_converter" -> if (secondaryMode == 0) {
                DevDataNetworkEngine.yamlToJson(inputText).let { it.output to it.isSuccess }
            } else {
                DevDataNetworkEngine.jsonToYaml(inputText).let { it.output to it.isSuccess }
            }
            "sql_formatter" -> DevDataNetworkEngine.formatSql(inputText, uppercaseKeywords = secondaryMode == 0).let { it.output to it.isSuccess }
            "unix_timestamp_converter" -> DevDataNetworkEngine.convertUnixTimestamp(inputText).let { it.output to it.isSuccess }
            "cron_generator" -> {
                val cronExpr = "${fieldA.trim()} ${fieldB.trim()} ${fieldC.trim()} ${fieldD.trim()} ${inputText.trim()}"
                "Cron Expression:\n$cronExpr\n\nHuman Schedule:\n${DevDataNetworkEngine.explainCron(cronExpr)}" to true
            }
            "json_mock_generator" -> DevDataNetworkEngine.generateMockJsonArray(
                count = uuidCount,
                includeEmail = flagA,
                includeCity = flagB,
                includePrice = true,
            ) to true
            "utm_link_builder" -> DevDataNetworkEngine.buildUtmUrl(fieldA, fieldB, fieldC, fieldD, inputText, "") to true
            "social_share_link_builder" -> {
                val wa = DevDataNetworkEngine.buildWhatsAppLink(fieldA, inputText)
                val tg = DevDataNetworkEngine.buildTelegramShareLink(fieldB, inputText)
                "WhatsApp Link:\n$wa\n\nTelegram Share Link:\n$tg" to true
            }
            "privacy_terms_generator" -> DevDataNetworkEngine.generatePrivacyAndTerms(
                appName = fieldA,
                companyName = fieldB,
                contactEmail = fieldC,
                websiteUrl = fieldD,
                collectsAnalytics = flagA,
                hasPaidPlans = flagB,
                isTermsOfService = secondaryMode == 1,
            ) to true
            "base64_codec" -> com.example.engine.DevExtendedToolsEngine.base64Transform(
                input = inputText,
                decode = secondaryMode == 1,
                urlSafe = !flagA,
            ).let { it.output to it.isSuccess }
            "hex_binary_ascii_converter" -> com.example.engine.DevExtendedToolsEngine.convertEncodingFormats(
                input = inputText,
                fromMode = secondaryMode,
            ).let { it.output to it.isSuccess }
            "markdown_html_converter" -> if (secondaryMode == 0) {
                com.example.engine.DevExtendedToolsEngine.markdownToHtml(inputText).let { it.output to it.isSuccess }
            } else {
                com.example.engine.DevExtendedToolsEngine.htmlToMarkdown(inputText).let { it.output to it.isSuccess }
            }
            "json_diff_checker" -> com.example.engine.DevExtendedToolsEngine.diffJson(
                leftJson = inputText,
                rightJson = secondInputText,
            ).let { "${it.statusSummary}\n\n${it.output}" to it.isSuccess }
            "text_diff_checker" -> com.example.engine.DevExtendedToolsEngine.diffTextLines(
                leftText = inputText,
                rightText = secondInputText,
            ).let { "${it.statusSummary}\n\n${it.output}" to it.isSuccess }
            "hmac_sha256_generator" -> com.example.engine.DevExtendedToolsEngine.computeHmacSignatures(
                message = inputText,
                secretKey = secondInputText,
            ).let { it.output to it.isSuccess }
            "toml_json_converter" -> if (secondaryMode == 0) {
                com.example.engine.DevExtendedToolsEngine.tomlToJson(inputText).let { it.output to it.isSuccess }
            } else {
                com.example.engine.DevExtendedToolsEngine.jsonToToml(inputText).let { it.output to it.isSuccess }
            }
            "query_string_parser" -> com.example.engine.DevExtendedToolsEngine.parseUrlQueryString(inputText)
                .let { it.output to it.isSuccess }
            "crontab_next_runs" -> com.example.engine.DevExtendedToolsEngine.computeCronNextRuns(
                cronExpr = inputText,
                count = uuidCount.coerceIn(3, 10),
            ).let { it.output to it.isSuccess }
            "lorem_ipsum_generator" -> com.example.engine.DevExtendedToolsEngine.generateLoremIpsum(
                paragraphs = uuidCount,
                bullets = secondaryMode == 1,
            ) to true
            "slug_case_normalizer" -> com.example.engine.DevExtendedToolsEngine.normalizeSlugAndCases(inputText)
                .let { it.output to it.isSuccess }
            "semver_comparator" -> com.example.engine.DevExtendedToolsEngine.compareSemver(
                versionA = inputText,
                versionB = secondInputText,
            ).let { it.output to it.isSuccess }
            else -> inputText to true
        }
    }

    val previewText = outputResult.first
    val isValidOutput = outputResult.second

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        GlassmorphicTopBar(
            title = tool.name,
            subtitle = tool.description,
            onBack = {
                haptics.performLightTick()
                onBack()
            },
            isFavorite = isFavorite,
            onToggleFavorite = {
                haptics.performLightTick()
                onToggleFavorite()
            },
            favoriteButtonTestTag = "dev_tool_favorite_btn",
            bottomContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE, isHindi = false)
                    FullPreviewActionPill(
                        onClick = { showFullPreview = true },
                        testTag = "dev_tool_full_preview_btn",
                    )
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
                "json_formatter", "html_formatter", "css_formatter", "js_formatter" -> {
                    ModePairRow(
                        firstLabel = "Beautify / Format",
                        secondLabel = "Minify / Compact",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "url_encoder", "html_entity_encoder" -> {
                    ModePairRow(
                        firstLabel = "Encode",
                        secondLabel = "Decode",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "csv_json_converter" -> {
                    ModePairRow(
                        firstLabel = "CSV → JSON",
                        secondLabel = "JSON → CSV",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "xml_formatter_json" -> {
                    ModePairRow(
                        firstLabel = "Format XML",
                        secondLabel = "XML → JSON",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "yaml_json_converter" -> {
                    ModePairRow(
                        firstLabel = "YAML → JSON",
                        secondLabel = "JSON → YAML",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "sql_formatter" -> {
                    ModePairRow(
                        firstLabel = "UPPERCASE SQL",
                        secondLabel = "Preserve Case",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "privacy_terms_generator" -> {
                    ModePairRow(
                        firstLabel = "Privacy Policy",
                        secondLabel = "Terms of Service",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "base64_codec" -> {
                    ModePairRow(
                        firstLabel = "Encode → Base64",
                        secondLabel = "Decode Base64",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                    FilterChip(
                        selected = !flagA,
                        onClick = { flagA = !flagA },
                        label = { Text(if (!flagA) "URL-Safe (- / _) ON" else "Standard Base64 (+ / =)") },
                    )
                }
                "hex_binary_ascii_converter" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("From Text", "From Hex", "From Binary").forEachIndexed { idx, label ->
                            FilterChip(selected = secondaryMode == idx, onClick = { secondaryMode = idx }, label = { Text(label) })
                        }
                    }
                }
                "markdown_html_converter" -> {
                    ModePairRow(
                        firstLabel = "Markdown → HTML",
                        secondLabel = "HTML → Markdown",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "toml_json_converter" -> {
                    ModePairRow(
                        firstLabel = "TOML → JSON",
                        secondLabel = "JSON → TOML",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                }
                "lorem_ipsum_generator" -> {
                    ModePairRow(
                        firstLabel = "Paragraphs",
                        secondLabel = "Bullet Points",
                        selectedIndex = secondaryMode,
                        onSelect = { secondaryMode = it },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 5, 8).forEach { cnt ->
                            FilterChip(selected = uuidCount == cnt, onClick = { uuidCount = cnt }, label = { Text("$cnt×") })
                        }
                    }
                }
            }

            // Tool-specific parameter controls
            when (tool.id) {
                "password_generator" -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Length: ${passLength.toInt()} chars",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Slider(
                                value = passLength,
                                onValueChange = {
                                    passLength = it
                                    generatedPassword = DevWebSecurityEngine.generatePassword(
                                        it.toInt(), includeUpper, includeLower, includeDigits, includeSymbols, false, isPinMode,
                                    )
                                },
                                valueRange = 4f..48f,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(selected = !isPinMode, onClick = { isPinMode = false }, label = { Text("Password") })
                                FilterChip(selected = isPinMode, onClick = { isPinMode = true }, label = { Text("Numeric PIN") })
                                if (!isPinMode) {
                                    FilterChip(selected = includeUpper, onClick = { includeUpper = !includeUpper }, label = { Text("A-Z") })
                                    FilterChip(selected = includeDigits, onClick = { includeDigits = !includeDigits }, label = { Text("0-9") })
                                    FilterChip(selected = includeSymbols, onClick = { includeSymbols = !includeSymbols }, label = { Text("!@#") })
                                }
                            }
                            Button(
                                onClick = {
                                    haptics.performButtonPress()
                                    generatedPassword = DevWebSecurityEngine.generatePassword(
                                        passLength.toInt(), includeUpper, includeLower, includeDigits, includeSymbols, false, isPinMode,
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("regenerate_password_btn"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Generate New ${if (isPinMode) "PIN" else "Password"}")
                            }
                        }
                    }
                }
                "password_strength_analyzer" -> {
                    val report = remember(inputText) { DevWebSecurityEngine.analyzePasswordStrength(inputText) }
                    val fraction = (report.entropyBits / 90.0).toFloat().coerceIn(0.05f, 1f)
                    val meterColor = when {
                        report.entropyBits < 36 -> Color(0xFFDC2626)
                        report.entropyBits < 60 -> Color(0xFFD97706)
                        else -> Color(0xFF16A34A)
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = meterColor,
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                }
                "uuid_generator", "json_mock_generator" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(1, 5, 10, 25).forEach { count ->
                            FilterChip(
                                selected = uuidCount == count,
                                onClick = {
                                    uuidCount = count
                                    if (tool.id == "uuid_generator") {
                                        generatedUuids = DevWebSecurityEngine.generateUuids(count, uuidUppercase, uuidNoHyphen).joinToString("\n")
                                    }
                                },
                                label = { Text("$count×") },
                            )
                        }
                        if (tool.id == "uuid_generator") {
                            FilterChip(
                                selected = uuidUppercase,
                                onClick = {
                                    uuidUppercase = !uuidUppercase
                                    generatedUuids = DevWebSecurityEngine.generateUuids(uuidCount, uuidUppercase, uuidNoHyphen).joinToString("\n")
                                },
                                label = { Text("UPPER") },
                            )
                            FilterChip(
                                selected = uuidNoHyphen,
                                onClick = {
                                    uuidNoHyphen = !uuidNoHyphen
                                    generatedUuids = DevWebSecurityEngine.generateUuids(uuidCount, uuidUppercase, uuidNoHyphen).joinToString("\n")
                                },
                                label = { Text("No -") },
                            )
                        } else {
                            FilterChip(selected = flagA, onClick = { flagA = !flagA }, label = { Text("Email") })
                            FilterChip(selected = flagB, onClick = { flagB = !flagB }, label = { Text("City") })
                        }
                    }
                }
                "meta_tag_og_generator", "robots_sitemap_helper", "cron_generator",
                "utm_link_builder", "social_share_link_builder", "privacy_terms_generator",
                -> {
                    val labels = multiFieldLabels(tool.id)
                    OutlinedTextField(value = fieldA, onValueChange = { fieldA = it }, label = { Text(labels.first) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = fieldB, onValueChange = { fieldB = it }, label = { Text(labels.second) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    if (labels.third.isNotEmpty()) {
                        OutlinedTextField(value = fieldC, onValueChange = { fieldC = it }, label = { Text(labels.third) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    if (labels.fourth.isNotEmpty()) {
                        OutlinedTextField(value = fieldD, onValueChange = { fieldD = it }, label = { Text(labels.fourth) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    if (tool.id == "privacy_terms_generator") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = flagA, onCheckedChange = { flagA = it })
                            Text("Analytics/Crash logs", modifier = Modifier.weight(1f))
                            Checkbox(checked = flagB, onCheckedChange = { flagB = it })
                            Text("Paid Plans / Store")
                        }
                    }
                    if (tool.id == "cron_generator") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(selected = false, onClick = { fieldA = "*/5"; fieldB = "*"; fieldC = "*"; fieldD = "*"; inputText = "*" }, label = { Text("Every 5m") })
                            FilterChip(selected = false, onClick = { fieldA = "0"; fieldB = "9"; fieldC = "*"; fieldD = "*"; inputText = "1-5" }, label = { Text("Weekdays 9 AM") })
                            FilterChip(selected = false, onClick = { fieldA = "0"; fieldB = "0"; fieldC = "1"; fieldD = "*"; inputText = "*" }, label = { Text("Monthly 1st") })
                        }
                    }
                }
            }

            if (tool.id !in setOf("password_generator", "uuid_generator", "json_mock_generator", "lorem_ipsum_generator")) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text(inputFieldLabel(tool.id)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp).testTag("dev_tool_input_field"),
                    maxLines = 8,
                )
            }

            if (tool.id in setOf("json_diff_checker", "text_diff_checker", "hmac_sha256_generator", "semver_comparator")) {
                OutlinedTextField(
                    value = secondInputText,
                    onValueChange = { secondInputText = it },
                    label = {
                        Text(
                            when (tool.id) {
                                "json_diff_checker" -> "Target JSON (B)"
                                "text_diff_checker" -> "Updated Text (B)"
                                "hmac_sha256_generator" -> "Secret Key (HMAC)"
                                else -> "Compare Version B (e.g. 2.4.0)"
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (tool.id in setOf("json_diff_checker", "text_diff_checker")) 110.dp else 56.dp).testTag("dev_tool_second_input_field"),
                    maxLines = if (tool.id in setOf("json_diff_checker", "text_diff_checker")) 8 else 1,
                )
            }

            if (tool.id == "unix_timestamp_converter") {
                OutlinedButton(
                    onClick = { inputText = (System.currentTimeMillis() / 1000L).toString() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Use Current Unix Timestamp (Now)")
                }
            }

            // Live Preview Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isValidOutput) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (isValidOutput) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("dev_tool_preview_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isValidOutput) "LIVE PREVIEW" else "VALIDATION NOTICE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isValidOutput) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                        FullPreviewActionPill(onClick = { showFullPreview = true }, label = "Full Preview")
                    }
                    SelectionContainer {
                        Text(
                            text = previewText.ifBlank { "Output appears here..." },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Copy, Share & Export Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        copyTextToClipboard(context, tool.name, previewText)
                        haptics.performButtonPress()
                    },
                    modifier = Modifier.weight(1f).testTag("dev_tool_copy_btn"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        val file = saveDevTextTempFile(context, tool.id, previewText)
                        FileExportHelper.saveFileToDevice(context, file, "text/plain", file.name)
                            .onSuccess { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                            .onFailure { err -> Toast.makeText(context, err.message ?: "Save failed", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.weight(1f).testTag("dev_tool_save_btn"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save")
                }
                OutlinedButton(
                    onClick = {
                        val file = saveDevTextTempFile(context, tool.id, previewText)
                        FileExportHelper.shareFile(context, file, "text/plain", subject = tool.name)
                    },
                    modifier = Modifier.weight(1f).testTag("dev_tool_share_btn"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showFullPreview) {
        FullScreenDevTextPreviewDialog(
            title = tool.name,
            content = previewText,
            onCopy = { copyTextToClipboard(context, tool.name, previewText) },
            onDismiss = { showFullPreview = false },
        )
    }
}

@Composable
internal fun FullScreenDevTextPreviewDialog(
    title: String,
    content: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().testTag("dev_full_preview_dialog"),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$title · Full Preview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onCopy) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Full Preview")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = StudioGlass.cardBorder(),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    SelectionContainer {
                        Text(
                            text = content.ifBlank { "No content generated yet." },
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePairRow(
    firstLabel: String,
    secondLabel: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = selectedIndex == 0, onClick = { onSelect(0) }, label = { Text(firstLabel) })
        FilterChip(selected = selectedIndex == 1, onClick = { onSelect(1) }, label = { Text(secondLabel) })
    }
}

internal fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun saveDevTextTempFile(context: Context, toolId: String, text: String): File {
    val ext = when {
        toolId.contains("json") || toolId == "csv_json_converter" -> "json"
        toolId.contains("html") || toolId == "meta_tag_og_generator" -> "html"
        toolId.contains("css") -> "css"
        toolId.contains("js") -> "js"
        toolId.contains("sql") -> "sql"
        toolId.contains("xml") -> "xml"
        else -> "txt"
    }
    val f = FileExportHelper.createTempFile(context, "fasynq_${toolId}", ext)
    f.writeText(text)
    return f
}

private fun inputFieldLabel(toolId: String): String = when (toolId) {
    "cron_generator" -> "Day of Week (e.g., * or 1-5)"
    "meta_tag_og_generator" -> "SEO Keywords (comma separated)"
    "robots_sitemap_helper" -> "Page Paths (one per line, e.g. /, /store)"
    "utm_link_builder" -> "Campaign Term (utm_term, optional)"
    "social_share_link_builder" -> "Pre-filled Message"
    "privacy_terms_generator" -> "Extra Custom Clause (optional)"
    "jwt_decoder" -> "Paste JWT Token (header.payload.signature)"
    "unix_timestamp_converter" -> "Unix Epoch (sec/ms) or ISO Date"
    "json_diff_checker" -> "Original JSON (A)"
    "text_diff_checker" -> "Original Text (A)"
    "hmac_sha256_generator" -> "Payload / Message to Sign"
    "crontab_next_runs" -> "5-Field Cron Expression (MIN HOUR DOM MON DOW)"
    "semver_comparator" -> "Version A (e.g. 2.3.1)"
    "query_string_parser" -> "Full URL or Query String"
    "slug_case_normalizer" -> "Phrase or Identifier to Normalize"
    else -> "Source Input"
}

private data class QuadLabels(val first: String, val second: String, val third: String = "", val fourth: String = "")

private fun multiFieldLabels(toolId: String): QuadLabels = when (toolId) {
    "meta_tag_og_generator" -> QuadLabels("Page Title", "Meta Description", "Canonical URL", "OG Image URL")
    "robots_sitemap_helper" -> QuadLabels("Website Domain", "Disallowed Paths (comma separated)")
    "cron_generator" -> QuadLabels("Minute (0-59 or */5)", "Hour (0-23 or *)", "Day of Month (*)", "Month (*)")
    "utm_link_builder" -> QuadLabels("Target Base URL", "Source (utm_source)", "Medium (utm_medium)", "Campaign (utm_campaign)")
    "social_share_link_builder" -> QuadLabels("WhatsApp Phone (with country code)", "Telegram Share URL")
    else -> QuadLabels("App / Product Name", "Company / Brand Name", "Support Email", "Website URL")
}

private fun defaultFieldA(toolId: String): String = when (toolId) {
    "meta_tag_og_generator" -> "Fasynq — On-Device Document & Developer Toolkit"
    "robots_sitemap_helper" -> "https://minesaf.in"
    "cron_generator" -> "0"
    "utm_link_builder" -> "https://minesaf.in/fasynq"
    "social_share_link_builder" -> "919876543210"
    "privacy_terms_generator" -> "Fasynq"
    else -> ""
}

private fun defaultFieldB(toolId: String): String = when (toolId) {
    "meta_tag_og_generator" -> "Convert PDFs, edit photos, and run developer tools 100% locally."
    "robots_sitemap_helper" -> "/admin, /private"
    "cron_generator" -> "9"
    "utm_link_builder" -> "whatsapp"
    "social_share_link_builder" -> "https://minesaf.in"
    "privacy_terms_generator" -> "Minesaf.in"
    else -> ""
}

private fun defaultFieldC(toolId: String): String = when (toolId) {
    "meta_tag_og_generator" -> "https://minesaf.in"
    "cron_generator" -> "*"
    "utm_link_builder" -> "social"
    "privacy_terms_generator" -> "support@minesaf.in"
    else -> ""
}

private fun defaultFieldD(toolId: String): String = when (toolId) {
    "meta_tag_og_generator" -> "https://minesaf.in/og-banner.png"
    "cron_generator" -> "*"
    "utm_link_builder" -> "launch_offer"
    "privacy_terms_generator" -> "https://minesaf.in"
    else -> ""
}

private fun defaultSampleForDevTool(toolId: String): String = when (toolId) {
    "json_formatter" -> """{"app":"Fasynq","brand":"Minesaf.in","catalog":"All Tools","features":["PDF","Image","Dev","Audio"]}"""
    "html_formatter" -> """<section class="hero"><h1>Fasynq</h1><p>Private toolkit</p></section>"""
    "css_formatter" -> """.card{padding:16px;border-radius:12px;background:#ffffff;color:#111827;}"""
    "js_formatter" -> """function greet(name){const msg="Hello "+name;return msg;}"""
    "url_encoder" -> "https://minesaf.in/search?q=pdf & image tools&lang=en"
    "html_entity_encoder" -> """<a href="https://minesaf.in">Fasynq & Tools</a>"""
    "jwt_decoder" -> "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1c2VyXzEyMyIsIm5hbWUiOiJGYXN5bnEgUHJvIiwiZXhwIjoxODkzNDU2MDAwfQ.signature_placeholder"
    "password_strength_analyzer" -> "Fasynq#2027!Pro"
    "hash_generator" -> "Minesaf.in Fasynq"
    "csv_json_converter" -> "id,name,plan\n1,Aarav,Pro\n2,Priya,Free"
    "xml_formatter_json" -> """<catalog><item id="1"><name>Fasynq</name><category>Utility</category></item></catalog>"""
    "yaml_json_converter" -> "app: Fasynq\nbrand: Minesaf.in\ntools:\n  - PDF\n  - Image\n  - Dev"
    "sql_formatter" -> "select id, name, email from users where active = 1 and country = 'IN' order by created_at desc limit 20;"
    "unix_timestamp_converter" -> "1797100000"
    "cron_generator" -> "1-5"
    "robots_sitemap_helper" -> "/\n/store\n/tools"
    "social_share_link_builder" -> "Check out Fasynq All Tools by Minesaf.in!"
    "base64_codec" -> "Fasynq Pro Toolkit — All Offline Tools!"
    "hex_binary_ascii_converter" -> "Fasynq"
    "markdown_html_converter" -> "# Fasynq Release Notes\n\n- **Fast** on-device PDF & Image studio\n- `Zero uploads` guaranteed\n- [Minesaf.in](https://minesaf.in)"
    "json_diff_checker" -> """{"plan":"Starter","price":99,"catalog":"Core Tools","ads":true}"""
    "text_diff_checker" -> "Fasynq Studio\nOffline OCR enabled\nAll tools ready"
    "hmac_sha256_generator" -> "order_12345|49900"
    "toml_json_converter" -> "[app]\nname = \"Fasynq\"\ncatalog = \"All Tools\"\noffline = true"
    "query_string_parser" -> "https://minesaf.in/store?category=ebooks&utm_source=app&coupon=DIWALI20#details"
    "crontab_next_runs" -> "30 9 * * 1-5"
    "slug_case_normalizer" -> "Fasynq PDF & Image Studio"
    "semver_comparator" -> "5.1.0"
    else -> ""
}

private fun defaultSecondaryInputForDevTool(toolId: String): String = when (toolId) {
    "json_diff_checker" -> """{"plan":"Pro Studio","price":199,"catalog":"All Tools","ads":false}"""
    "text_diff_checker" -> "Fasynq Studio\nOffline OCR enabled\nAll Tools ready\nZero crashes"
    "hmac_sha256_generator" -> "minesaf_webhook_secret"
    "semver_comparator" -> "5.2.0-beta.1"
    else -> ""
}
