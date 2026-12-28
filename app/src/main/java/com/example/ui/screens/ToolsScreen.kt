package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppLocalPreferences
import com.example.data.model.PdfCategory
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace
import com.example.data.registry.DevAndUtilityToolRegistry
import com.example.data.registry.ImageToolRegistry
import com.example.data.registry.PdfToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.components.Benchmark32FeaturesExplorerSection
import com.example.ui.components.FasynqSearchBar
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.SearchHighlightTokens
import com.example.ui.components.SearchMatchIndicatorChip
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioSmartPipelinesDeck
import com.example.ui.components.ToolEditorialArtworkBadge
import com.example.ui.components.ToolIcons
import com.example.ui.components.ToolListRowCard
import com.example.ui.components.ToolTilePalette
import com.example.ui.components.ToolVisualCatalog
import com.example.ui.components.ToolVisualPreviewStage
import com.example.ui.components.rememberHighlightedSearchText
import com.example.ui.components.resolveEditorialStagePalette
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.fasynqPressScale
import com.example.ui.theme.rememberReducedMotion

/**
 * High-level filter tabs in the Neo-Mint Editorial Tools Hub.
 */
enum class ToolHubFilter(
    val id: String,
    val labelEn: String,
    val labelHi: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    ALL("all", "All Tools", "सभी टूल्स", Icons.Rounded.GridView, Color(0xFF005F55)),
    PRO_VIDEO_STUDIO("video_studio", "Video Studio", "वीडियो स्टूडियो", Icons.Rounded.GraphicEq, Color(0xFF7C3AED)),
    PRO_50_SUITE("pro_50", "Pro 50 New", "नए 50 टूल्स", Icons.Rounded.AutoAwesome, Color(0xFFEC4899)),
    VIRAL_TRENDING("viral", "Viral Tools", "वायरल टूल्स", Icons.Rounded.Whatshot, Color(0xFFDB2777)),
    PDF_ALL("pdf_all", "PDF", "PDF टूल्स", Icons.Rounded.PictureAsPdf, Color(0xFFE53935)),
    IMAGE_STUDIO("image", "Image", "इमेज टूल्स", Icons.Rounded.Image, Color(0xFF0891B2)),
    DEV_WEB("dev_web", "Dev & Web", "डेव और वेब", Icons.Rounded.Code, Color(0xFF0284C7)),
    AV_UTILITY("av_daily", "Audio & Daily", "ऑडियो और डेली", Icons.Rounded.GraphicEq, Color(0xFF9333EA)),
    AI_OCR("ai_ocr", "AI & OCR", "AI और OCR", Icons.Rounded.AutoAwesome, Color(0xFF6366F1)),
    POPULAR("popular", "Popular", "लोकप्रिय", Icons.Rounded.Star, Color(0xFFD97706)),
    SAVED("saved", "Saved", "सेव किए गए", Icons.Rounded.Bookmark, Color(0xFF059669)),
    ORGANIZE_PDF("organize", "Merge & Split", "मर्ज और स्प्लिट", Icons.Rounded.Layers, Color(0xFFE53935)),
    COMPRESS_PDF("compress", "Compress PDF", "कम्प्रेस PDF", Icons.Rounded.Compress, Color(0xFF059669)),
    CONVERT_PDF("convert", "Convert PDF", "कन्वर्ट PDF", Icons.Rounded.SwapHoriz, Color(0xFFEA580C)),
    EDIT_PDF("edit", "Edit & Sign", "एडिट और साइन", Icons.Rounded.Edit, Color(0xFF2563EB)),
    SCAN_OCR("scan_ocr", "Scan & OCR", "स्कैन और OCR", Icons.Rounded.DocumentScanner, Color(0xFF0D9488)),
    SECURITY_PDF("security", "Protect & Lock", "सुरक्षा और लॉक", Icons.Rounded.Security, Color(0xFF4F46E5)),
    AI_PDF("ai_pdf", "AI PDF Tools", "AI PDF टूल्स", Icons.Rounded.AutoAwesome, Color(0xFF7C3AED)),
    FORMS_READER("forms_reader", "Forms, Reader & Fix", "फ़ॉर्म और रीडर", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFEA580C)),
    FEATURED_SUITE("featured_suite", "Featured Suite", "फ़ीचर्ड सूट", Icons.Rounded.AutoAwesome, Color(0xFF005F55)),
}

@Immutable
data class ToolHubCategorySection(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val icon: ImageVector,
    val accentColor: Color,
    val tools: List<ToolDefinition>,
)

@Composable
fun ToolsScreen(
    prefs: AppLocalPreferences,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    externalFilterId: String? = null,
    externalFilterNonce: Int = 0,
    gridState: LazyGridState = rememberLazyGridState(),
    modifier: Modifier = Modifier,
) {
    val isHindi = prefs.language == "HI"
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current
    val soundManager = LocalSoundEffectManager.current
    val haptics = LocalHapticFeedbackManager.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterId by rememberSaveable { mutableStateOf(ToolHubFilter.ALL.id) }
    var isCompactListMode by rememberSaveable { mutableStateOf(false) }
    var quickPreviewToolId by rememberSaveable { mutableStateOf<String?>(null) }
    var fullScreenPreviewToolId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(externalFilterNonce, externalFilterId) {
        if (externalFilterNonce > 0 && !externalFilterId.isNullOrBlank()) {
            selectedFilterId = externalFilterId
            searchQuery = ""
        }
    }

    val selectedFilter = remember(selectedFilterId) {
        ToolHubFilter.entries.firstOrNull { it.id == selectedFilterId } ?: ToolHubFilter.ALL
    }

    val allSections = remember(prefs.favoriteToolIds) {
        buildToolHubSections()
    }
    val recentTools = remember(prefs.recentToolIds) {
        prefs.recentToolIds.mapNotNull { ToolCatalog.getById(it) }.take(8)
    }

    val searchMatches = remember(searchQuery, selectedFilter, prefs.favoriteToolIds) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val raw = ToolCatalog.search(searchQuery)
            filterToolsByHubTab(raw, selectedFilter, prefs.favoriteToolIds)
        }
    }

    var collapsedSectionIds by rememberSaveable { mutableStateOf(emptySet<String>()) }

    val visibleSections = remember(allSections, selectedFilter, prefs.favoriteToolIds) {
        when (selectedFilter) {
            ToolHubFilter.ALL, ToolHubFilter.FEATURED_SUITE -> allSections
            ToolHubFilter.PRO_VIDEO_STUDIO -> allSections.filter { it.id == "sec_pro_video_studio" || it.id == "sec_pro_audio_studio" }
            ToolHubFilter.PRO_50_SUITE -> allSections.filter { it.id.startsWith("sec_pro_") }
            ToolHubFilter.VIRAL_TRENDING -> allSections.filter { it.id == "sec_viral_studio" }
            ToolHubFilter.PDF_ALL -> allSections.filter {
                it.id.startsWith("sec_") && it.id !in setOf(
                    "sec_bg_cutout", "sec_viral_studio", "sec_image_studio", "sec_dev_web", "sec_av_daily",
                    "sec_pro_video_studio", "sec_pro_audio_studio", "sec_pro_design_lab", "sec_pro_creator_seo",
                )
            }
            ToolHubFilter.DEV_WEB -> allSections.filter { it.id == "sec_dev_web" || it.id == "sec_pro_creator_seo" }
            ToolHubFilter.AV_UTILITY -> allSections.filter { it.id == "sec_av_daily" || it.id == "sec_pro_video_studio" || it.id == "sec_pro_audio_studio" }
            ToolHubFilter.AI_OCR -> allSections.filter { it.id == "sec_scan_ocr" || it.id == "sec_ai_pdf" }
            ToolHubFilter.POPULAR -> listOf(
                ToolHubCategorySection(
                    id = "sec_popular",
                    titleEn = "Most Popular Tools",
                    titleHi = "सबसे लोकप्रिय टूल्स",
                    subtitleEn = "Fastest 1-tap PDF, Image, Dev & Daily utilities used daily",
                    subtitleHi = "रोज़ाना सबसे ज़्यादा इस्तेमाल होने वाले टूल्स",
                    icon = Icons.Rounded.Star,
                    accentColor = ToolHubFilter.POPULAR.accentColor,
                    tools = ToolCatalog.defaultPopularTools(),
                ),
            )
            ToolHubFilter.SAVED -> listOf(
                ToolHubCategorySection(
                    id = "sec_saved",
                    titleEn = "Saved & Pinned Tools",
                    titleHi = "सेव किए गए टूल्स",
                    subtitleEn = "Your bookmarked tools for instant access",
                    subtitleHi = "आपके बुकमार्क किए गए पसंदीदा टूल्स",
                    icon = Icons.Rounded.Bookmark,
                    accentColor = ToolHubFilter.SAVED.accentColor,
                    tools = ToolCatalog.allTools.filter { it.id in prefs.favoriteToolIds },
                ),
            )
            ToolHubFilter.IMAGE_STUDIO -> allSections.filter { it.id == "sec_bg_cutout" || it.id == "sec_image_studio" }
            ToolHubFilter.ORGANIZE_PDF -> allSections.filter { it.id == "sec_organize_pdf" }
            ToolHubFilter.COMPRESS_PDF -> allSections.filter { it.id == "sec_compress_pdf" }
            ToolHubFilter.CONVERT_PDF -> allSections.filter {
                it.id == "sec_convert_to_pdf" || it.id == "sec_convert_from_pdf"
            }
            ToolHubFilter.EDIT_PDF -> allSections.filter { it.id == "sec_edit_pdf" }
            ToolHubFilter.SCAN_OCR -> allSections.filter { it.id == "sec_scan_ocr" }
            ToolHubFilter.SECURITY_PDF -> allSections.filter { it.id == "sec_security_pdf" }
            ToolHubFilter.AI_PDF -> allSections.filter { it.id == "sec_ai_pdf" }
            ToolHubFilter.FORMS_READER -> allSections.filter {
                it.id == "sec_forms_pdf" || it.id == "sec_reader_pdf" || it.id == "sec_repair_pdf"
            }
        }
    }

    val toolCountBadgeText = remember(searchQuery, selectedFilter, isHindi) {
        when {
            searchQuery.isNotBlank() -> if (isHindi) "खोज परिणाम" else "Search Results"
            selectedFilter == ToolHubFilter.ALL -> if (isHindi) "सभी टूल्स" else "All Tools"
            else -> if (isHindi) selectedFilter.labelHi else selectedFilter.labelEn
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.surface,
    ) {
        Box(
            modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize()),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = if (isCompactListMode) GridCells.Fixed(1) else GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tools_screen_grid"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 108.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
            // 1. Editorial Glass Tools Hub Header with Personal Logo, Dynamic Tool Count, Privacy Badge & Grid/List Switcher
            item(
                key = "tools_top_bar",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                GlassmorphicTopBar(
                    title = if (isHindi) "टूल्स हब" else "Tools Hub",
                    subtitle = if (isHindi) {
                        "सभी PDF, इमेज, डेव, ऑडियो और AI टूल्स · फुल प्रीव्यू"
                    } else {
                        "PDF, Image, Dev, Web, Audio & Daily Directory · Full Preview"
                    },
                    highlighted = true,
                    subtitleAccentColor = false,
                    leadingContent = {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = if (isDark) 0.30f else 0.16f)),
                            shadowElevation = if (isDark) 0.dp else 2.dp,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fasynq_logo),
                                contentDescription = "Fasynq logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .testTag("everytool_brand_logo"),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = palette.secondaryContainer,
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    isCompactListMode = !isCompactListMode
                                }
                                .testTag("tools_hub_view_mode_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCompactListMode) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                    contentDescription = "Switch View Mode",
                                    tint = palette.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (isCompactListMode) {
                                        if (isHindi) "ग्रिड" else "Grid"
                                    } else {
                                        if (isHindi) "लिस्ट" else "List"
                                    },
                                    style = AccountType.LabelMd,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    },
                    bottomContent = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PrivacyProcessingBadge(
                                privacy = ProcessingPrivacy.ON_DEVICE,
                                isHindi = isHindi,
                            )
                            Surface(
                                shape = CircleShape,
                                color = palette.surfaceContainerLow,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                modifier = Modifier.testTag("tools_hub_count_badge"),
                            ) {
                                Text(
                                    text = toolCountBadgeText,
                                    style = AccountType.LabelMd,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.tertiaryContainer,
                                border = BorderStroke(1.dp, palette.tertiary.copy(alpha = 0.30f)),
                            ) {
                                Text(
                                    text = if (isHindi) "फुल प्रीव्यू चालू" else "Full Preview Ready",
                                    style = AccountType.LabelSm,
                                    color = palette.onTertiaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    },
                )
            }

            // 2. Instant Search Bar + Neo-Mint Category Filter Pills
            item(
                key = "tools_search_and_filters",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    FasynqSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isHindi) {
                            "सभी टूल्स खोजें (जैसे Merge, Compress, JPG to PDF, BG Remover)…"
                        } else {
                            "Search All Tools (e.g. Merge, Compress, BG Remover, JSON)…"
                        },
                        testTag = "tools_hub_search_input",
                        matchCount = if (searchQuery.isNotBlank()) searchMatches.size else null,
                    )

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tools_hub_category_filters"),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        items(
                            items = ToolHubFilter.entries,
                            key = { it.id },
                        ) { filter ->
                            val isSelected = filter == selectedFilter
                            ToolHubFilterPill(
                                filter = filter,
                                selected = isSelected,
                                isHindi = isHindi,
                                palette = palette,
                                savedCount = if (filter == ToolHubFilter.SAVED) prefs.favoriteToolIds.size else null,
                                onClick = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    selectedFilterId = filter.id
                                },
                            )
                        }
                    }
                }
            }

            // 2B. Recently Used Strip (quick access to active local tools)
            if (searchQuery.isBlank() && selectedFilter == ToolHubFilter.ALL && recentTools.isNotEmpty()) {
                item(
                    key = "tools_recently_used_strip",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tools_recent_strip"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isHindi) "हाल में उपयोग किए गए टूल्स" else "RECENTLY USED",
                            style = AccountType.LabelSm,
                            color = palette.primary,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentTools, key = { "hub_recent_${it.id}" }) { recentTool ->
                                val runCount = prefs.toolUsageCounts[recentTool.id] ?: 0
                                Surface(
                                    modifier = Modifier
                                        .fasynqBouncyLaunch(targetScale = 0.93f)
                                        .clip(StudioGrid.ShapeSm)
                                        .clickable {
                                            soundManager.playClick()
                                            haptics.performButtonPress()
                                            onOpenTool(recentTool)
                                        }
                                        .testTag("tools_recent_chip_${recentTool.id}"),
                                    shape = StudioGrid.ShapeSm,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = ToolIcons.forTool(recentTool),
                                            contentDescription = recentTool.name,
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = recentTool.shortName,
                                            style = AccountType.LabelMd,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        if (runCount > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = palette.secondaryContainer,
                                            ) {
                                                Text(
                                                    text = "${runCount}x",
                                                    style = AccountType.LabelSm,
                                                    color = palette.onSecondaryContainer,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Active Search Results Grid OR 32 Flagship Suite OR Categorized Neo-Mint Tool Hub Grid
            if (searchQuery.isNotBlank()) {
                if (searchMatches.isEmpty()) {
                    item(
                        key = "tools_search_empty",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        StudioEmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = if (isHindi) "कोई टूल नहीं मिला" else "No matching tools found",
                            subtitle = if (isHindi) {
                                "दूसरा शब्द लिखें या ऊपर 'All Tools' फ़िल्टर चुनें।"
                            } else {
                                "Try keywords like Merge, Split, Compress, JPG, OCR, or switch filter to 'All Tools'."
                            },
                        )
                    }
                } else {
                    items(
                        items = searchMatches,
                        key = { "search_${it.id}" },
                    ) { tool ->
                        val toolRuns = prefs.toolUsageCounts[tool.id] ?: 0
                        if (isCompactListMode) {
                            ToolListRowCard(
                                tool = tool,
                                isFavorite = tool.id in prefs.favoriteToolIds,
                                isHindi = isHindi,
                                searchQuery = searchQuery,
                                usageCount = toolRuns,
                                onToggleFavorite = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    onToggleFavorite(tool.id)
                                },
                                onFullPreview = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    fullScreenPreviewToolId = tool.id
                                },
                                onQuickPreview = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    quickPreviewToolId = tool.id
                                },
                                onClick = {
                                    soundManager.playClick()
                                    haptics.performButtonPress()
                                    onOpenTool(tool)
                                },
                            )
                        } else {
                            ToolHubGridCard(
                                tool = tool,
                                isFavorite = tool.id in prefs.favoriteToolIds,
                                isHindi = isHindi,
                                searchQuery = searchQuery,
                                usageCount = toolRuns,
                                onToggleFavorite = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    onToggleFavorite(tool.id)
                                },
                                onQuickPreview = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    quickPreviewToolId = tool.id
                                },
                                onFullPreview = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    fullScreenPreviewToolId = tool.id
                                },
                                onClick = {
                                    soundManager.playClick()
                                    haptics.performButtonPress()
                                    onOpenTool(tool)
                                },
                            )
                        }
                    }
                }
            } else if (selectedFilter == ToolHubFilter.FEATURED_SUITE) {
                item(
                    key = "tools_hub_smart_pipelines",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    StudioSmartPipelinesDeck(
                        isHindi = isHindi,
                        onLaunchPipeline = { tool ->
                            soundManager.playClick()
                            haptics.performButtonPress()
                            onOpenTool(tool)
                        },
                    )
                }
                item(
                    key = "tools_hub_32_benchmark_matrix",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Benchmark32FeaturesExplorerSection(
                        isHindi = isHindi,
                        showAllByDefault = true,
                        onLaunchFeature = { tool ->
                            soundManager.playClick()
                            haptics.performButtonPress()
                            onOpenTool(tool)
                        },
                    )
                }
            } else {
                visibleSections.forEach { section ->
                    if (section.tools.isEmpty() && selectedFilter == ToolHubFilter.SAVED) {
                        item(
                            key = "saved_empty_state",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            StudioEmptyState(
                                icon = Icons.Rounded.BookmarkBorder,
                                title = if (isHindi) "कोई सेव किया गया टूल नहीं है" else "No saved tools yet",
                                subtitle = if (isHindi) {
                                    "किसी भी टूल कार्ड के बुकमार्क आइकन पर टैप करके उसे यहाँ पिन करें।"
                                } else {
                                    "Tap the bookmark icon on any tool card to pin your favorite tools here."
                                },
                            )
                        }
                    } else if (section.tools.isNotEmpty()) {
                        val isCollapsed = section.id in collapsedSectionIds
                        item(
                            key = "header_${section.id}",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            ToolHubCategoryHeader(
                                section = section,
                                isHindi = isHindi,
                                palette = palette,
                                isDark = isDark,
                                isCollapsed = isCollapsed,
                                onToggleCollapse = {
                                    soundManager.playSoftTick()
                                    haptics.performLightTick()
                                    collapsedSectionIds = if (isCollapsed) {
                                        collapsedSectionIds - section.id
                                    } else {
                                        collapsedSectionIds + section.id
                                    }
                                },
                                modifier = Modifier.padding(top = StudioGrid.Space8, bottom = StudioGrid.Space4),
                            )
                        }

                        if (!isCollapsed) {
                            items(
                                items = section.tools,
                                key = { "${section.id}_${it.id}" },
                            ) { tool ->
                                val toolRuns = prefs.toolUsageCounts[tool.id] ?: 0
                                if (isCompactListMode) {
                                    ToolListRowCard(
                                        tool = tool,
                                        isFavorite = tool.id in prefs.favoriteToolIds,
                                        isHindi = isHindi,
                                        searchQuery = "",
                                        usageCount = toolRuns,
                                        onToggleFavorite = {
                                            soundManager.playSoftTick()
                                            haptics.performLightTick()
                                            onToggleFavorite(tool.id)
                                        },
                                        onFullPreview = {
                                            soundManager.playSoftTick()
                                            haptics.performLightTick()
                                            fullScreenPreviewToolId = tool.id
                                        },
                                        onQuickPreview = {
                                            soundManager.playSoftTick()
                                            haptics.performLightTick()
                                            quickPreviewToolId = tool.id
                                        },
                                        onClick = {
                                            soundManager.playClick()
                                            haptics.performButtonPress()
                                            onOpenTool(tool)
                                        },
                                    )
                                } else {
                                    ToolHubGridCard(
                                        tool = tool,
                                        isFavorite = tool.id in prefs.favoriteToolIds,
                                        isHindi = isHindi,
                                        searchQuery = "",
                                        usageCount = toolRuns,
                                        onToggleFavorite = {
                                            soundManager.playSoftTick()
                                            haptics.performLightTick()
                                            onToggleFavorite(tool.id)
                                        },
                                        onQuickPreview = {
                                            soundManager.playSoftTick()
                                            haptics.performLightTick()
                                            quickPreviewToolId = tool.id
                                        },
                                        onFullPreview = {
                                            soundManager.playSoftTick()
                                            haptics.performLightTick()
                                            fullScreenPreviewToolId = tool.id
                                        },
                                        onClick = {
                                            soundManager.playClick()
                                            haptics.performButtonPress()
                                            onOpenTool(tool)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    val quickPreviewTool = remember(quickPreviewToolId) {
        quickPreviewToolId?.let { ToolCatalog.getById(it) }
    }
    if (quickPreviewTool != null) {
        ToolQuickBlueprintDialog(
            tool = quickPreviewTool,
            isFavorite = quickPreviewTool.id in prefs.favoriteToolIds,
            isHindi = isHindi,
            onExpandFullPreview = {
                quickPreviewToolId = null
                fullScreenPreviewToolId = quickPreviewTool.id
            },
            onLaunchTool = {
                quickPreviewToolId = null
                onOpenTool(quickPreviewTool)
            },
            onDismiss = { quickPreviewToolId = null },
        )
    }

    val previewTool = remember(fullScreenPreviewToolId) {
        fullScreenPreviewToolId?.let { ToolCatalog.getById(it) }
    }
    if (previewTool != null) {
        ToolFullScreenBlueprintPreviewDialog(
            tool = previewTool,
            isFavorite = previewTool.id in prefs.favoriteToolIds,
            isHindi = isHindi,
            onToggleFavorite = { onToggleFavorite(previewTool.id) },
            onLaunchTool = {
                fullScreenPreviewToolId = null
                onOpenTool(previewTool)
            },
            onDismiss = { fullScreenPreviewToolId = null },
        )
    }
}

@Composable
private fun ToolHubFilterPill(
    filter: ToolHubFilter,
    selected: Boolean,
    isHindi: Boolean,
    palette: SplashAuthPalette,
    savedCount: Int? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (selected) palette.primary else palette.cardSurface
    val borderColor = if (selected) palette.primary else palette.outlineVariant
    val textColor = if (selected) palette.onPrimary else palette.onSurface

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
            .fasynqBouncyLaunch(targetScale = 0.94f)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("tools_filter_chip_${filter.id}"),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        shadowElevation = if (selected) 2.dp else 0.5.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = filter.icon,
                contentDescription = null,
                tint = if (selected) palette.onPrimary else filter.accentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (isHindi) filter.labelHi else filter.labelEn,
                style = AccountType.LabelMd,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                softWrap = false,
            )
            if (savedCount != null && savedCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) palette.onPrimary.copy(alpha = 0.22f) else palette.secondaryContainer,
                ) {
                    Text(
                        text = "$savedCount",
                        style = AccountType.LabelSm,
                        color = if (selected) palette.onPrimary else palette.onSecondaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolHubCategoryHeader(
    section: ToolHubCategorySection,
    isHindi: Boolean,
    palette: SplashAuthPalette,
    isDark: Boolean,
    isCollapsed: Boolean = false,
    onToggleCollapse: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .fasynqCardEntrance(delayMillis = 20)
            .fasynqBouncyLaunch(targetScale = 0.985f)
            .clip(StudioGrid.ShapeBentoTile)
            .clickable(onClick = onToggleCollapse)
            .testTag("tools_section_header_${section.id}"),
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = section.accentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                border = BorderStroke(1.dp, section.accentColor.copy(alpha = 0.42f)),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = section.accentColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Text(
                        text = if (isHindi) section.titleHi else section.titleEn,
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = CircleShape,
                        color = section.accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(StudioGrid.HairlineBorder, section.accentColor.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = if (isHindi) "${section.tools.size} टूल्स" else "${section.tools.size} tools",
                            style = AccountType.LabelSm,
                            color = section.accentColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = if (isHindi) section.subtitleHi else section.subtitleEn,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                contentDescription = if (isCollapsed) "Expand category" else "Collapse category",
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun ToolHubGridCard(
    tool: ToolDefinition,
    isFavorite: Boolean,
    isHindi: Boolean = false,
    searchQuery: String = "",
    usageCount: Int = 0,
    onToggleFavorite: () -> Unit,
    onFullPreview: (() -> Unit)? = null,
    onQuickPreview: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val neoPalette = SplashAuthColors.current
    val toolPalette: ToolTilePalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
    val visualSpec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val stagePalette = remember(visualSpec.overlayStyle, visualSpec.useSecondaryAccent, isDark) {
        resolveEditorialStagePalette(
            style = visualSpec.overlayStyle,
            useSecondaryAccent = visualSpec.useSecondaryAccent,
            isDark = isDark,
        )
    }
    val toolIcon = remember(tool.id) { ToolIcons.forTool(tool) }
    val isSearchActive = searchQuery.isNotBlank()

    val highlightedTitle = rememberHighlightedSearchText(text = tool.name, query = searchQuery)
    val conciseSummary = remember(tool.id, isHindi, tool.description) {
        if (isHindi) visualSpec.quickHintHi else tool.description
    }
    val highlightedSummary = rememberHighlightedSearchText(text = conciseSummary, query = searchQuery)

    val cardBorder = when {
        isSearchActive -> BorderStroke(StudioGrid.HairlineBorder, neoPalette.primary)
        isFavorite -> BorderStroke(StudioGrid.HairlineBorder, toolPalette.primaryColor.copy(alpha = 0.72f))
        else -> BorderStroke(width = StudioGrid.HairlineBorder, color = neoPalette.outlineVariant)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(StudioGrid.ShapeBentoTile)
            .clickable(onClick = onClick)
            .testTag("tool_hub_card_${tool.id}"),
        shape = StudioGrid.ShapeBentoTile,
        color = neoPalette.cardSurface,
        border = cardBorder,
        shadowElevation = if (isDark) 0.dp else 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Reference Preview Stage: crisp Adobe/iLovePDF vector diagram + corner icon + Before -> After pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                ToolVisualPreviewStage(
                    spec = visualSpec,
                    icon = toolIcon,
                    contentDescription = tool.name,
                    isHindi = isHindi,
                    showTransformPill = true,
                    showCornerIcon = !isSearchActive,
                    modifier = Modifier.fillMaxSize(),
                )

                if (isSearchActive) {
                    SearchMatchIndicatorChip(
                        label = "Match",
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (tool.isNew && !isSearchActive) {
                        Surface(
                            shape = CircleShape,
                            color = stagePalette.chromeSurface,
                            border = BorderStroke(1.dp, stagePalette.accent.copy(alpha = 0.68f)),
                        ) {
                            Text(
                                text = "NEW",
                                style = AccountType.LabelSm,
                                color = stagePalette.accent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("tool_hub_fav_${tool.id}"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = stagePalette.chromeSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isFavorite) {
                                    stagePalette.accent.copy(alpha = 0.85f)
                                } else {
                                    stagePalette.chromeBorder
                                },
                            ),
                            shadowElevation = if (isDark) 0.dp else 1.5.dp,
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isFavorite) "Saved tool" else "Save tool",
                                    tint = if (isFavorite) stagePalette.accent else stagePalette.onChromeTint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Card Body: Crisp Title, Concise Summary & Clean Action Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = highlightedTitle,
                    style = AccountType.TitleMd,
                    color = neoPalette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = highlightedSummary,
                    style = AccountType.BodySm,
                    color = neoPalette.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                HorizontalDivider(
                    color = neoPalette.outlineVariant.copy(alpha = 0.65f),
                    thickness = 1.dp,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = toolPalette.primaryColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Text(
                                text = toolPalette.badgeTag,
                                style = AccountType.LabelSm,
                                color = if (isDark) toolPalette.secondaryColor else toolPalette.primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        if (usageCount > 0) {
                            Spacer(modifier = Modifier.size(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = neoPalette.secondaryContainer,
                            ) {
                                Text(
                                    text = "${usageCount}x",
                                    style = AccountType.LabelSm,
                                    color = neoPalette.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    if (onQuickPreview != null || onFullPreview != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (onQuickPreview != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = neoPalette.surfaceContainerLow,
                                    border = BorderStroke(1.dp, neoPalette.outlineVariant),
                                    modifier = Modifier
                                        .weight(0.92f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onQuickPreview)
                                        .testTag("tool_hub_quick_preview_${tool.id}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = if (isHindi) "प्रीव्यू" else "Preview",
                                            style = AccountType.LabelSm.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = neoPalette.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            if (onFullPreview != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = neoPalette.secondaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, neoPalette.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1.28f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onFullPreview)
                                        .testTag("tool_hub_preview_${tool.id}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = if (isHindi) "फुल प्रीव्यू" else "Full Preview",
                                            style = AccountType.LabelSm.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = neoPalette.primary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolQuickBlueprintDialog(
    tool: ToolDefinition,
    isFavorite: Boolean,
    isHindi: Boolean,
    onExpandFullPreview: () -> Unit,
    onLaunchTool: () -> Unit,
    onDismiss: () -> Unit,
) {
    val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
    val spec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val toolIcon = remember(tool.id) { ToolIcons.forTool(tool) }
    val isDark = StudioGlass.isDarkThemeSurface()
    val neoPalette = SplashAuthColors.current
    val reducedMotion = rememberReducedMotion()
    val scale = remember { Animatable(if (reducedMotion) 1f else 0.92f) }
    val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            alpha.animateTo(1f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .testTag("tool_quick_preview_modal"),
            shape = StudioGrid.ShapeBentoHero,
            color = neoPalette.surface,
            border = BorderStroke(1.dp, neoPalette.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ToolEditorialArtworkBadge(
                            tool = tool,
                            palette = toolPalette,
                            isDark = isDark,
                            boxSize = 42.dp,
                            iconSize = 21.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.name,
                                style = AccountType.TitleMd,
                                color = neoPalette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${toolPalette.badgeTag} · ${tool.supportedFormats.take(4).joinToString(", ")}",
                                style = AccountType.BodySm,
                                color = neoPalette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quick preview",
                            tint = neoPalette.onSurface,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    ToolVisualPreviewStage(
                        spec = spec,
                        icon = toolIcon,
                        contentDescription = "${tool.name} preview stage",
                        isHindi = isHindi,
                        showTransformPill = true,
                        showCornerIcon = true,
                        enableAmbientMotion = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Text(
                    text = tool.description,
                    style = AccountType.BodySm,
                    color = neoPalette.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = neoPalette.surfaceContainerLow,
                        border = BorderStroke(1.dp, neoPalette.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .fasynqBouncyLaunch(targetScale = 0.96f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onExpandFullPreview),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = null,
                                tint = neoPalette.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isHindi) "फुल प्रीव्यू" else "Full Preview",
                                style = AccountType.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = neoPalette.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = neoPalette.primary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .fasynqBouncyLaunch(targetScale = 0.96f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onLaunchTool),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        ) {
                            Text(
                                text = if (isHindi) "टूल खोलें" else "Open Tool",
                                style = AccountType.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = neoPalette.onPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = neoPalette.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolFullScreenBlueprintPreviewDialog(
    tool: ToolDefinition,
    isFavorite: Boolean,
    isHindi: Boolean,
    onToggleFavorite: () -> Unit,
    onLaunchTool: () -> Unit,
    onDismiss: () -> Unit,
) {
    val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
    val spec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val toolIcon = remember(tool.id) { ToolIcons.forTool(tool) }
    val isDark = StudioGlass.isDarkThemeSurface()
    val neoPalette = SplashAuthColors.current
    val reducedMotion = rememberReducedMotion()
    val modalScale = remember { Animatable(if (reducedMotion) 1f else 0.92f) }
    val modalAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            modalAlpha.animateTo(1f)
            modalScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .graphicsLayer {
                    scaleX = modalScale.value
                    scaleY = modalScale.value
                    alpha = modalAlpha.value
                }
                .testTag("tool_full_screen_preview_modal"),
            shape = StudioGrid.ShapeBentoHero,
            color = neoPalette.surface,
            border = BorderStroke(1.dp, neoPalette.outlineVariant),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Neo-Mint Editorial Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ToolEditorialArtworkBadge(
                            tool = tool,
                            palette = toolPalette,
                            isDark = isDark,
                            boxSize = 48.dp,
                            iconSize = 24.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.name,
                                style = AccountType.HeadlineMd,
                                color = neoPalette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${toolPalette.badgeTag} · ${tool.supportedFormats.joinToString(", ")}",
                                style = AccountType.BodySm,
                                color = neoPalette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = neoPalette.cardSurface,
                        border = BorderStroke(1.dp, neoPalette.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("close_tool_full_preview_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = neoPalette.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isHindi) "बंद करें" else "Close",
                                style = AccountType.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = neoPalette.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Full-Screen Visual Blueprint Stage
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, neoPalette.primary.copy(alpha = 0.35f)),
                ) {
                    ToolVisualPreviewStage(
                        spec = spec,
                        icon = toolIcon,
                        contentDescription = "${tool.name} full-screen blueprint preview",
                        isHindi = isHindi,
                        showTransformPill = true,
                        showCornerIcon = true,
                        enableAmbientMotion = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Editorial Specification & Launch Footer
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = neoPalette.cardSurface,
                    border = BorderStroke(1.dp, neoPalette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = tool.description,
                            style = AccountType.BodyMd,
                            color = neoPalette.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PrivacyProcessingBadge(
                                privacy = tool.privacy,
                                isHindi = isHindi,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = neoPalette.surfaceContainerLow,
                                border = BorderStroke(1.dp, neoPalette.outlineVariant),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.95f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onToggleFavorite),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isFavorite) "★ Saved" else "☆ Save",
                                        style = AccountType.LabelMd,
                                        fontWeight = FontWeight.Bold,
                                        color = neoPalette.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = neoPalette.primary,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.95f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onLaunchTool)
                                    .testTag("launch_from_full_preview_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (isHindi) "टूल खोलें" else "Open Tool",
                                        style = AccountType.LabelMd,
                                        fontWeight = FontWeight.Bold,
                                        color = neoPalette.onPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = neoPalette.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun filterToolsByHubTab(
    tools: List<ToolDefinition>,
    filter: ToolHubFilter,
    favoriteIds: Set<String>,
): List<ToolDefinition> = when (filter) {
    ToolHubFilter.ALL, ToolHubFilter.FEATURED_SUITE -> tools
    ToolHubFilter.PRO_VIDEO_STUDIO -> tools.filter {
        it.id.startsWith("pro_video_") ||
            it.id.startsWith("pro_audio_") ||
            it.id.startsWith("pro_srt_") ||
            it.id.startsWith("pro_subtitle_") ||
            it.id.startsWith("pro_youtube_") ||
            it.id.startsWith("pro_bpm_") ||
            it.id.startsWith("pro_podcast_") ||
            it.id.startsWith("pro_loudness_") ||
            it.id.startsWith("pro_pitch_") ||
            it.id.startsWith("pro_voiceover_") ||
            it.id.startsWith("pro_sample_")
    }
    ToolHubFilter.PRO_50_SUITE -> tools.filter { it.id.startsWith("pro_") }
    ToolHubFilter.VIRAL_TRENDING -> tools.filter { it.id.startsWith("viral_") }
    ToolHubFilter.PDF_ALL -> tools.filter { it.workspace == ToolWorkspace.PDF }
    ToolHubFilter.AI_OCR -> tools.filter {
        it.pdfCategory == PdfCategory.SCANNER_OCR ||
            it.pdfCategory == PdfCategory.AI_PDF ||
            it.id == "instant_copy_ocr" ||
            it.id == "text_case_word_counter" ||
            it.id == "in_image_text_editor"
    }
    ToolHubFilter.POPULAR -> tools.filter { it.isPopular }
    ToolHubFilter.SAVED -> tools.filter { it.id in favoriteIds }
    ToolHubFilter.IMAGE_STUDIO -> tools.filter { it.workspace == ToolWorkspace.IMAGE }
    ToolHubFilter.DEV_WEB -> tools.filter { it.workspace == ToolWorkspace.DEV_WEB }
    ToolHubFilter.AV_UTILITY -> tools.filter { it.workspace == ToolWorkspace.AV_UTILITY }
    ToolHubFilter.ORGANIZE_PDF -> tools.filter { it.pdfCategory == PdfCategory.PAGE_MANAGEMENT }
    ToolHubFilter.COMPRESS_PDF -> tools.filter { it.pdfCategory == PdfCategory.COMPRESSION }
    ToolHubFilter.CONVERT_PDF -> tools.filter { it.pdfCategory == PdfCategory.CONVERTERS }
    ToolHubFilter.EDIT_PDF -> tools.filter { it.pdfCategory == PdfCategory.EDITORS }
    ToolHubFilter.SCAN_OCR -> tools.filter { it.pdfCategory == PdfCategory.SCANNER_OCR }
    ToolHubFilter.SECURITY_PDF -> tools.filter { it.pdfCategory == PdfCategory.SECURITY }
    ToolHubFilter.AI_PDF -> tools.filter { it.pdfCategory == PdfCategory.AI_PDF }
    ToolHubFilter.FORMS_READER -> tools.filter {
        it.pdfCategory == PdfCategory.FORMS ||
            it.pdfCategory == PdfCategory.READER_VIEWER ||
            it.pdfCategory == PdfCategory.REPAIR_VALIDATION
    }
}

/**
 * Organizes all tools into clean Adobe / iLovePDF / iLoveVideo color-coded Bento Editorial Glass
 * workflow sections covering 100% of All Tools with zero duplicate tools across sections.
 */
fun buildToolHubSections(): List<ToolHubCategorySection> {
    val all = ToolCatalog.allTools.distinctBy { it.id }
    val seenIds = HashSet<String>(all.size)

    fun claim(predicate: (ToolDefinition) -> Boolean): List<ToolDefinition> {
        val picked = ArrayList<ToolDefinition>()
        for (tool in all) {
            if (tool.id !in seenIds && predicate(tool)) {
                seenIds.add(tool.id)
                picked.add(tool)
            }
        }
        return picked
    }

    val proVideoStudioTools = claim { it.subGroup == "Video Studio" && it.id.startsWith("pro_") }
    val proAudioStudioTools = claim { it.subGroup == "Audio Studio" && it.id.startsWith("pro_") }
    val proPdfOfficeTools = claim { it.subGroup == "PDF Pro Suite" && it.id.startsWith("pro_") }
    val proDesignLabTools = claim { it.subGroup == "Design & Color Lab" && it.id.startsWith("pro_") }
    val proCreatorSeoTools = claim { it.subGroup == "Creator & SEO" && it.id.startsWith("pro_") }
    val viralTools = claim { it.executionKind == com.example.data.model.ToolExecutionKind.VIRAL_STUDIO_TOOL }
    val bgCutoutTools = claim {
        it.imageCategory == com.example.data.model.ImageCategory.PG_REMOVER ||
            it.executionKind == com.example.data.model.ToolExecutionKind.PG_REMOVER_STUDIO
    }
    val organizePdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.PAGE_MANAGEMENT }
    val compressPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.COMPRESSION }
    val convertToPdfTools = claim {
        it.workspace == ToolWorkspace.PDF &&
            it.pdfCategory == PdfCategory.CONVERTERS &&
            it.subGroup != "PDF to Other Formats"
    }
    val convertFromPdfTools = claim {
        it.workspace == ToolWorkspace.PDF &&
            it.pdfCategory == PdfCategory.CONVERTERS &&
            it.subGroup == "PDF to Other Formats"
    }
    val editPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.EDITORS }
    val scanOcrTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.SCANNER_OCR }
    val securityPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.SECURITY }
    val aiPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.AI_PDF }
    val formsPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.FORMS }
    val readerPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.READER_VIEWER }
    val repairPdfTools = claim { it.workspace == ToolWorkspace.PDF && it.pdfCategory == PdfCategory.REPAIR_VALIDATION }
    val imageStudioTools = claim { it.workspace == ToolWorkspace.IMAGE }
    val devWebTools = claim { it.workspace == ToolWorkspace.DEV_WEB }
    val avDailyTools = claim { it.workspace == ToolWorkspace.AV_UTILITY || it.id !in seenIds }

    return listOf(
        ToolHubCategorySection(
            id = "sec_pro_video_studio",
            titleEn = "Video & Reels Studio Pro (NEW · 10)",
            titleHi = "वीडियो और रील्स स्टूडियो प्रो (नया · 10)",
            subtitleEn = "Bitrate calc, Aspect Crop, FPS/Timecode, SRT↔VTT, YT Chapters & FFmpeg Builder",
            subtitleHi = "बिटरेट, आस्पेक्ट क्रॉप, टाइमकोड, सबटाइटल सिंक, यूट्यूब चैप्टर व FFmpeg",
            icon = Icons.Rounded.Whatshot,
            accentColor = Color(0xFF7C3AED),
            tools = proVideoStudioTools,
        ),
        ToolHubCategorySection(
            id = "sec_pro_audio_studio",
            titleEn = "Audio & Podcast Studio Pro (NEW · 10)",
            titleHi = "ऑडियो और पॉडकास्ट स्टूडियो प्रो (नया · 10)",
            subtitleEn = "LUFS target, BPM delay, EQ voice presets, show notes, pitch, fade & CUE sheets",
            subtitleHi = "LUFS, BPM डिले, EQ वॉइस प्रीसेट, शो नोट्स, पिच, फ़ेड व CUE शीट",
            icon = Icons.Rounded.GraphicEq,
            accentColor = Color(0xFFDB2777),
            tools = proAudioStudioTools,
        ),
        ToolHubCategorySection(
            id = "sec_pro_pdf_office",
            titleEn = "PDF & Office Suite Pro (NEW · 10)",
            titleHi = "PDF और ऑफ़िस सूट प्रो (नया · 10)",
            subtitleEn = "Booklet print, DPI audit, page range, ATS resume score, GST invoice & citations",
            subtitleHi = "बुकलेट प्रिंट, DPI जांच, ATS रिज़्यूमे, GST बिल, ईमेल व साइटेशन",
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = Color(0xFFE53935),
            tools = proPdfOfficeTools,
        ),
        ToolHubCategorySection(
            id = "sec_pro_design_lab",
            titleEn = "Design & Color Lab Pro (NEW · 10)",
            titleHi = "डिज़ाइन और कलर लैब प्रो (नया · 10)",
            subtitleEn = "WCAG contrast, HEX/CMYK, palettes, CSS/Compose gradients, bleed & SVG badges",
            subtitleHi = "WCAG कॉन्ट्रास्ट, HEX/CMYK, पैलेट, ग्रेडिएंट, ब्लीड व SVG बैज",
            icon = Icons.Rounded.AutoFixHigh,
            accentColor = Color(0xFF0891B2),
            tools = proDesignLabTools,
        ),
        ToolHubCategorySection(
            id = "sec_pro_creator_seo",
            titleEn = "Creator, SEO & Smart Lab (NEW · 10)",
            titleHi = "क्रिएटर, SEO और स्मार्ट लैब (नया · 10)",
            subtitleEn = "UTM builder, SEO meta tags, JSON→CSV, Cron explainer, Regex & Focus planner",
            subtitleHi = "UTM लिंक, SEO मेटा, JSON→CSV, क्रॉन, रेगेक्स व फ़ोकस प्लानर",
            icon = Icons.Rounded.AutoAwesome,
            accentColor = Color(0xFF0284C7),
            tools = proCreatorSeoTools,
        ),
        ToolHubCategorySection(
            id = "sec_bg_cutout",
            titleEn = "Background & Cutout Studio",
            titleHi = "बैकग्राउंड रिमूवर और कटआउट",
            subtitleEn = "1-tap background removal, passport studio & product cutouts",
            subtitleHi = "1-टैप बैकग्राउंड रिमूवर, पासपोर्ट और प्रोडक्ट कटआउट",
            icon = Icons.Rounded.AutoFixHigh,
            accentColor = Color(0xFF0891B2),
            tools = bgCutoutTools,
        ),
        ToolHubCategorySection(
            id = "sec_viral_studio",
            titleEn = "Viral & Creator Studio",
            titleHi = "वायरल और क्रिएटर टूल्स",
            subtitleEn = "No-Crop DP, Carousel Slicer, Sign PNG, ID Masker, Quote & QR Posters",
            subtitleHi = "नो-क्रॉप DP, कैरोसेल स्लाइसर, साइन PNG, ID मास्क व पोस्टर",
            icon = Icons.Rounded.Whatshot,
            accentColor = Color(0xFFDB2777),
            tools = viralTools,
        ),
        ToolHubCategorySection(
            id = "sec_organize_pdf",
            titleEn = "PDF Management & Pages",
            titleHi = "PDF पेज मैनेजमेंट (मर्ज और स्प्लिट)",
            subtitleEn = "Merge, split, rotate, reorder, extract & delete PDF pages",
            subtitleHi = "PDF जोड़ें, अलग करें, घुमाएं और पेज व्यवस्थित करें",
            icon = Icons.Rounded.Layers,
            accentColor = Color(0xFFE53935),
            tools = organizePdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_compress_pdf",
            titleEn = "PDF Compression & Optimize",
            titleHi = "PDF कम्प्रेस और ऑप्टिमाइज़",
            subtitleEn = "Shrink PDF file size while keeping crisp text & image clarity",
            subtitleHi = "क्वालिटी बचाकर PDF का साइज़ घटाएं",
            icon = Icons.Rounded.Compress,
            accentColor = Color(0xFF059669),
            tools = compressPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_image_studio",
            titleEn = "Image & Photo Studio",
            titleHi = "इमेज और फ़ोटो स्टूडियो",
            subtitleEn = "Exam Photo Resizer, Compress, Crop, Filters, Frames & QR OCR",
            subtitleHi = "एग्ज़ाम रिसाइज़र, कम्प्रेस, क्रॉप, फ़िल्टर, फ़्रेम और QR OCR",
            icon = Icons.Rounded.Image,
            accentColor = Color(0xFF0891B2),
            tools = imageStudioTools,
        ),
        ToolHubCategorySection(
            id = "sec_convert_to_pdf",
            titleEn = "Convert to PDF",
            titleHi = "PDF में बदलें (Convert to PDF)",
            subtitleEn = "Turn JPG, PNG, Word, Excel, PowerPoint, HTML & Notes into PDF",
            subtitleHi = "JPG, PNG, Word, Excel, PPT और टेक्स्ट को PDF में बदलें",
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = Color(0xFFEA580C),
            tools = convertToPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_convert_from_pdf",
            titleEn = "Convert from PDF",
            titleHi = "PDF से अन्य फ़ॉर्मेट में बदलें",
            subtitleEn = "Export PDF pages into JPG, PNG, Word, Excel, PPT, TXT & HTML",
            subtitleHi = "PDF को JPG, PNG, Word, Excel और TXT में एक्सपोर्ट करें",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = Color(0xFFEA580C),
            tools = convertFromPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_edit_pdf",
            titleEn = "Edit & Annotate PDF",
            titleHi = "PDF एडिट और वॉटरमार्क",
            subtitleEn = "Edit text, add watermark, page numbers, crop, stamps & templates",
            subtitleHi = "टेक्स्ट बदलें, वॉटरमार्क, पेज नंबर और स्टाम्प जोड़ें",
            icon = Icons.Rounded.Edit,
            accentColor = Color(0xFF2563EB),
            tools = editPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_scan_ocr",
            titleEn = "Scanner & Offline OCR",
            titleHi = "डॉक्यूमेंट स्कैनर और OCR",
            subtitleEn = "Camera scan to PDF, extract text from images & searchable PDFs",
            subtitleHi = "कैमरा स्कैन, फ़ोटो से टेक्स्ट निकालें और सर्चेबल PDF बनाएं",
            icon = Icons.Rounded.DocumentScanner,
            accentColor = Color(0xFF0D9488),
            tools = scanOcrTools,
        ),
        ToolHubCategorySection(
            id = "sec_security_pdf",
            titleEn = "PDF Security & Signatures",
            titleHi = "PDF सुरक्षा और सिग्नेचर",
            subtitleEn = "Lock with password, unlock PDF, sign documents & redact private info",
            subtitleHi = "पासवर्ड लगाएं, अनलॉक करें और डिजिटल हस्ताक्षर करें",
            icon = Icons.Rounded.Security,
            accentColor = Color(0xFF4F46E5),
            tools = securityPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_ai_pdf",
            titleEn = "AI Document & Writing Studio",
            titleHi = "AI डॉक्यूमेंट और राइटिंग स्टूडियो",
            subtitleEn = "Summarize, translate, study notes, quizzes & smart rewriting",
            subtitleHi = "सारांश, अनुवाद, नोट्स, क्विज़ और स्मार्ट राइटिंग",
            icon = Icons.Rounded.AutoAwesome,
            accentColor = Color(0xFF9333EA),
            tools = aiPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_forms_pdf",
            titleEn = "PDF Forms",
            titleHi = "PDF फ़ॉर्म भरें और बनाएं",
            subtitleEn = "Fill forms, add checkboxes, text fields, dates & flatten forms",
            subtitleHi = "PDF फ़ॉर्म भरें, चेकबॉक्स और टेक्स्ट फ़ील्ड जोड़ें",
            icon = Icons.Rounded.DynamicForm,
            accentColor = Color(0xFF2563EB),
            tools = formsPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_reader_pdf",
            titleEn = "PDF Reader, Viewer & Print",
            titleHi = "PDF रीडर, व्यूअर और प्रिंट",
            subtitleEn = "Dark mode PDF reader, read aloud TTS, search text & print",
            subtitleHi = "डार्क मोड रीडर, बोलकर सुनाने वाला रीडर और प्रिंट",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            accentColor = Color(0xFFE53935),
            tools = readerPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_repair_pdf",
            titleEn = "Repair & Validate PDF",
            titleHi = "PDF रिपेयर और जांच",
            subtitleEn = "Repair corrupted PDFs, compare two PDFs & inspect compliance",
            subtitleHi = "खराब PDF ठीक करें और दो PDF की तुलना करें",
            icon = Icons.Rounded.Build,
            accentColor = Color(0xFFD97706),
            tools = repairPdfTools,
        ),
        ToolHubCategorySection(
            id = "sec_dev_web",
            titleEn = "Dev, Crypto & Web Utilities",
            titleHi = "डेवलपर, क्रिप्टो और वेब टूल्स",
            subtitleEn = "JSON, HTML, CSS, SQL, JWT, Hash, Regex, Cron, CIDR & Converters",
            subtitleHi = "JSON, HTML, CSS, SQL, JWT, हैश, रेगेक्स, क्रॉन और सबनेट टूल्स",
            icon = Icons.Rounded.Code,
            accentColor = Color(0xFF0284C7),
            tools = devWebTools,
        ),
        ToolHubCategorySection(
            id = "sec_av_daily",
            titleEn = "Finance, Math, Audio & Daily",
            titleHi = "फ़ाइनेंस, गणित, ऑडियो और दैनिक",
            subtitleEn = "Finance, Tax, Units, Health, Audio/Video & Productivity Slots",
            subtitleHi = "फ़ाइनेंस, टैक्स, यूनिट, ऑडियो/वीडियो और दैनिक स्लॉट्स",
            icon = Icons.Rounded.GraphicEq,
            accentColor = Color(0xFF7C3AED),
            tools = avDailyTools,
        ),
    ).filter { it.tools.isNotEmpty() }
}
