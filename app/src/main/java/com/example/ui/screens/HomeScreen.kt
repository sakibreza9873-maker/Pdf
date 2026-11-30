package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.registry.ImageToolRegistry
import com.example.data.registry.PdfToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.ui.components.EveryToolBrandLogo
import com.example.ui.components.FasynqAdaptiveBannerSlot
import com.example.ui.components.FasynqInlineNativeSlot
import com.example.ui.components.FasynqSearchBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPullToRefreshIndicator
import com.example.ui.components.GlassTopBarActionIconButton
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.SearchMatchIndicatorChip
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.ToolCompactTile
import com.example.ui.components.ToolListRowCard
import com.example.ui.components.ToolPrivacyChip
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    displayName: String,
    isSignedIn: Boolean,
    prefs: AppLocalPreferences,
    searchQuery: String,
    searchResults: List<ToolDefinition>,
    isRefreshing: Boolean = false,
    refreshTick: Int = 0,
    onRefresh: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearRecentHistory: () -> Unit = {},
    onOpenPdfWorkspace: () -> Unit,
    onOpenImageWorkspace: () -> Unit,
    onOpenAccountTab: () -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onQuickAction: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHindi = prefs.language == "HI"
    val pullToRefreshState = rememberPullToRefreshState()
    val greeting = remember(isHindi, refreshTick) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (isHindi) {
            when (hour) {
                in 5..11 -> "शुभ प्रभात"
                in 12..16 -> "नमस्ते"
                else -> "शुभ संध्या"
            }
        } else {
            when (hour) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                else -> "Good evening"
            }
        }
    }

    val popularTools = remember(prefs.toolUsageCounts, refreshTick) {
        ToolCatalog.popularToolsRanked(prefs.toolUsageCounts)
    }
    val favoriteTools = remember(prefs.favoriteToolIds, refreshTick) {
        prefs.favoriteToolIds.mapNotNull { ToolCatalog.getById(it) }
    }
    val recentTools = remember(prefs.recentToolIds, refreshTick) {
        prefs.recentToolIds.mapNotNull { ToolCatalog.getById(it) }.take(8)
    }
    val smartSuggestions = remember(prefs.recentToolIds, prefs.favoriteToolIds, refreshTick) {
        ToolCatalog.smartSuggestions(prefs.recentToolIds, prefs.favoriteToolIds)
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullToRefreshState,
        modifier = modifier
            .fillMaxSize()
            .testTag("home_pull_to_refresh"),
        indicator = {
            GlassPullToRefreshIndicator(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                isHindi = isHindi,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(
                horizontal = StudioGrid.ScreenHorizontal,
                vertical = StudioGrid.ScreenVertical,
            ),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.SectionGap),
        ) {
        // 3.1 Welcome Header with Unified GlassmorphicTopBar
        item(key = "welcome_header") {
            GlassmorphicTopBar(
                title = "$greeting, ${displayName.substringBefore(" ")}",
                subtitle = "Fasynq • A Minesaf.in Product",
                leadingContent = {
                    EveryToolBrandLogo(
                        size = StudioGrid.IconBoxMd,
                        cornerRadius = StudioGrid.RadiusSm,
                        modifier = Modifier
                            .clickable(onClick = onOpenAccountTab)
                            .testTag("profile_shortcut_avatar"),
                    )
                },
                actions = {
                    GlassTopBarActionIconButton(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Updates & Notifications",
                        onClick = onOpenWhatsNew,
                        showIndicatorDot = prefs.notificationsEnabled,
                        testTag = "notification_indicator_btn",
                    )
                    GlassTopBarActionIconButton(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenAccountTab,
                        testTag = "settings_shortcut_btn",
                    )
                },
            )
        }

        // 3.2 Universal Single-Line Search Bar (Instant Keyboard Focus + Recent & Trending)
        item(key = "universal_search") {
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                FasynqSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = if (isHindi) {
                        "PDF और Image टूल्स खोजें (जैसे image, compress, merge)…"
                    } else {
                        "Search tools (e.g. image, compress, merge, scan)…"
                    },
                    testTag = "universal_search_input",
                    matchCount = if (searchQuery.isNotBlank()) searchResults.size else null,
                    onSearchSubmit = {
                        if (searchQuery.isNotBlank()) onCommitSearch(searchQuery)
                    },
                )

                if (searchQuery.isBlank()) {
                    if (prefs.recentSearches.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isHindi) "हाल की खोजें" else "Recent Searches",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = onClearSearchHistory,
                                    modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                                ) {
                                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                items(prefs.recentSearches.take(5), key = { "recent_search_$it" }) { recentTerm ->
                                    AssistChip(
                                        onClick = { onSearchQueryChange(recentTerm) },
                                        modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                                        label = { Text(recentTerm, style = MaterialTheme.typography.labelMedium) },
                                        leadingIcon = {
                                            LuminousVectorIcon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                size = 16.dp,
                                                active = false,
                                            )
                                        },
                                        shape = StudioGrid.ShapeSm,
                                        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = StudioGlass.glassContainerColor(),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
                        Text(
                            text = if (isHindi) "लोकप्रिय और ट्रेंडिंग" else "Popular & Trending",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(ToolCatalog.searchSuggestions.take(7), key = { "trending_$it" }) { suggestion ->
                                AssistChip(
                                    onClick = {
                                        onSearchQueryChange(suggestion)
                                        onCommitSearch(suggestion)
                                    },
                                    modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                                    label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
                                    leadingIcon = {
                                        LuminousVectorIcon(
                                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                            contentDescription = null,
                                            size = 16.dp,
                                            active = true,
                                        )
                                    },
                                    shape = StudioGrid.ShapeSm,
                                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = StudioGlass.glassContainerColor(),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Instant Search Results State with Live Yellow Highlight & Match Tick
        if (searchQuery.isNotBlank()) {
            if (searchResults.isEmpty()) {
                item(key = "no_search_results") {
                    StudioEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = if (isHindi) "कोई टूल नहीं मिला" else "No matching tools found",
                        subtitle = "Try typing \"image\", \"compress\", \"merge\", \"PG Remover\", or \"OCR\".",
                    )
                }
            } else {
                item(key = "search_count") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${searchResults.size} matching tool${if (searchResults.size == 1) "" else "s"} for \"${searchQuery.trim()}\"",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        SearchMatchIndicatorChip(
                            label = "Live Match",
                            modifier = Modifier.testTag("home_live_match_badge"),
                        )
                    }
                }
                items(searchResults.take(24), key = { "search_${it.id}" }) { tool ->
                    ToolListRowCard(
                        tool = tool,
                        isFavorite = tool.id in prefs.favoriteToolIds,
                        isHindi = isHindi,
                        searchQuery = searchQuery,
                        onToggleFavorite = { onToggleFavorite(tool.id) },
                        onClick = {
                            onCommitSearch(searchQuery)
                            onOpenTool(tool)
                        },
                    )
                }
            }
        } else {
            // 3.3 Main Categories (Two Symmetrical Hero Cards: PDF Tools & Image Tools)
            item(key = "main_categories") {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    SectionHeaderRow(
                        title = if (isHindi) "मुख्य वर्कस्पेस" else "Workspaces",
                        subtitle = if (isHindi) "सब कुछ एक शक्तिशाली टूलकिट में" else "Everything You Need. One Powerful ToolKit.",
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        WorkspaceHeroCard(
                            title = if (isHindi) "PDF टूल्स" else "PDF Tools",
                            badge = "${PdfToolRegistry.allPdfTools.size}+ TOOLS",
                            highlights = "Convert, edit, compress & AI PDF",
                            privacy = ProcessingPrivacy.ON_DEVICE,
                            isHindi = isHindi,
                            icon = Icons.Rounded.PictureAsPdf,
                            isPrimaryHighlight = true,
                            onClick = onOpenPdfWorkspace,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("home_pdf_category_card"),
                        )
                        WorkspaceHeroCard(
                            title = if (isHindi) "Image टूल्स" else "Image Tools",
                            badge = "${ImageToolRegistry.allImageTools.size} TOOLS",
                            highlights = "PG Remover, crop, resize & compress",
                            privacy = ProcessingPrivacy.ON_DEVICE,
                            isHindi = isHindi,
                            icon = Icons.Rounded.AutoFixHigh,
                            isPrimaryHighlight = false,
                            onClick = onOpenImageWorkspace,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("home_image_category_card"),
                        )
                    }
                }
            }

            // 3.5 Quick Actions (Symmetrical 2x2 Grid including Easy Share)
            item(key = "quick_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    SectionHeaderRow(
                        title = if (isHindi) "त्वरित कार्य" else "Quick Actions",
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        QuickActionButton(
                            label = if (isHindi) "Open PDF" else "Open PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            useSecondaryAccent = false,
                            onClick = { onQuickAction("OPEN_PDF") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("quick_action_open_pdf"),
                        )
                        QuickActionButton(
                            label = if (isHindi) "Select Image" else "Select Image",
                            icon = Icons.Rounded.Image,
                            useSecondaryAccent = true,
                            onClick = { onQuickAction("SELECT_IMAGE") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("quick_action_select_image"),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        QuickActionButton(
                            label = if (isHindi) "Scan Doc" else "Scan Document",
                            icon = Icons.Rounded.DocumentScanner,
                            useSecondaryAccent = false,
                            onClick = { onQuickAction("SCAN_DOC") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("quick_action_scan_doc"),
                        )
                        QuickActionButton(
                            label = if (isHindi) "Easy Share" else "Easy Share",
                            icon = Icons.Rounded.IosShare,
                            useSecondaryAccent = true,
                            onClick = { onQuickAction("EASY_SHARE") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("quick_action_easy_share"),
                        )
                    }
                }
            }

            // 3.55 High-Demand Smart Utilities (In-Image Text, Exam Resizer, QR/Barcode, OCR Copy, Notes PDF, Calculator)
            item(key = "smart_utilities") {
                val smartUtilities = remember { ToolCatalog.highDemandUtilities() }
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    SectionHeaderRow(
                        title = if (isHindi) "स्मार्ट यूटिलिटीज" else "Smart Utilities",
                        subtitle = "Text edit, Exam KB resizer, QR/Barcode, OCR & Notes",
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                        items(smartUtilities, key = { "util_${it.id}" }) { tool ->
                            ToolCompactTile(
                                tool = tool,
                                isFavorite = tool.id in prefs.favoriteToolIds,
                                onClick = { onOpenTool(tool) },
                            )
                        }
                    }
                }
            }

            item(key = "home_ad_banner_mid") {
                FasynqAdaptiveBannerSlot(placementTag = "home_mid")
            }

            // 3.4 Popular & Trending Tools
            item(key = "popular_tools") {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    SectionHeaderRow(
                        title = if (isHindi) "लोकप्रिय और ट्रेंडिंग टूल्स" else "Popular & Trending Tools",
                        subtitle = if (isHindi) "सबसे अधिक उपयोग किए जाने वाले" else "Most used across PDF & Image",
                        actionLabel = if (isHindi) "सभी PDF" else "All PDF",
                        onAction = onOpenPdfWorkspace,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                        items(popularTools, key = { "pop_${it.id}" }) { tool ->
                            ToolCompactTile(
                                tool = tool,
                                isFavorite = tool.id in prefs.favoriteToolIds,
                                onClick = { onOpenTool(tool) },
                            )
                        }
                    }
                }
            }

            // 3.6 Saved Tools (Pinned favorites with manage link in Account)
            if (favoriteTools.isNotEmpty()) {
                item(key = "favorites_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                        SectionHeaderRow(
                            title = if (isHindi) "सेव किए गए टूल्स" else "Saved Tools",
                            subtitle = "${favoriteTools.size} pinned tool(s)",
                            actionLabel = if (isHindi) "मैनेज करें" else "Manage",
                            onAction = onOpenAccountTab,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                            items(favoriteTools, key = { "fav_${it.id}" }) { tool ->
                                ToolCompactTile(
                                    tool = tool,
                                    isFavorite = true,
                                    onClick = { onOpenTool(tool) },
                                )
                            }
                        }
                    }
                }
            }

            // 3.7 Recent Section (Searched terms & Recently Used Tools with Open & Clear History)
            if (recentTools.isNotEmpty() || prefs.recentSearches.isNotEmpty()) {
                item(key = "recent_tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                        SectionHeaderRow(
                            title = if (isHindi) "हालिया (Recent)" else "Recent",
                            subtitle = "Recently opened tools & searches · Local only",
                            actionLabel = if (isHindi) "साफ़ करें" else "Clear",
                            onAction = onClearRecentHistory,
                        )
                        if (recentTools.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                                items(recentTools, key = { "rec_${it.id}" }) { tool ->
                                    ToolCompactTile(
                                        tool = tool,
                                        isFavorite = tool.id in prefs.favoriteToolIds,
                                        onClick = { onOpenTool(tool) },
                                    )
                                }
                            }
                        }
                        if (prefs.recentSearches.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                items(prefs.recentSearches.take(6), key = { "rec_q_$it" }) { term ->
                                    AssistChip(
                                        onClick = { onSearchQueryChange(term) },
                                        modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                                        label = { Text(term, style = MaterialTheme.typography.labelMedium) },
                                        leadingIcon = {
                                            LuminousVectorIcon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                size = 16.dp,
                                                active = false,
                                            )
                                        },
                                        shape = StudioGrid.ShapeSm,
                                        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = StudioGlass.glassContainerColor(),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3.8 Smart Suggestions
            item(key = "smart_suggestions") {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    SectionHeaderRow(
                        title = if (isHindi) "स्मार्ट सुझाव" else "Smart Suggestions",
                        subtitle = "Tailored locally from your workflow",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        smartSuggestions.take(3).forEach { tool ->
                            ToolListRowCard(
                                tool = tool,
                                isFavorite = tool.id in prefs.favoriteToolIds,
                                isHindi = isHindi,
                                onToggleFavorite = { onToggleFavorite(tool.id) },
                                onClick = { onOpenTool(tool) },
                            )
                        }
                    }
                }
            }

            item(key = "home_ad_inline_native") {
                FasynqInlineNativeSlot(placementTag = "home_feed", highDensityOnly = false)
            }

            // 3.9 Privacy Center & 3.10 What's New (Exact Height Symmetry)
            item(key = "privacy_and_whats_new") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                ) {
                    InfoBannerCard(
                        icon = Icons.Rounded.Shield,
                        title = if (isHindi) "प्राइवेसी सेंटर" else "Privacy Center",
                        subtitle = "100% On-Device PDF & Image processing",
                        useSecondaryAccent = false,
                        onClick = onOpenPrivacyCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("home_privacy_center_card"),
                    )
                    InfoBannerCard(
                        icon = Icons.Rounded.NewReleases,
                        title = if (isHindi) "क्या नया है" else "What's New",
                        subtitle = "v${BuildConfig.VERSION_NAME} • PG Remover & AI PDF Studio",
                        useSecondaryAccent = true,
                        onClick = onOpenWhatsNew,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("home_whats_new_card"),
                    )
                }
            }

            item(key = "home_bottom_spacer") { Spacer(modifier = Modifier.height(StudioGrid.Space16)) }
        }
        }
    }
}

@Composable
private fun WorkspaceHeroCard(
    title: String,
    badge: String,
    highlights: String,
    privacy: ProcessingPrivacy,
    isHindi: Boolean,
    icon: ImageVector,
    isPrimaryHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val useSecondary = !isPrimaryHighlight
    val accent = if (useSecondary) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    GlassCard(
        modifier = modifier,
        shape = StudioGrid.ShapeLg,
        highlighted = true,
        useSecondaryAccent = useSecondary,
        shadowElevation = 4.dp,
        contentPadding = PaddingValues(StudioGrid.CardPadding),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LuminousGlassIconBadge(
                imageVector = icon,
                contentDescription = title,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                shape = StudioGrid.ShapeSm,
                active = true,
                useSecondaryAccent = useSecondary,
            )
            Surface(
                shape = CircleShape,
                color = StudioGlass.glassContainerColor(),
                border = StudioGlass.cardBorder(highlighted = true, useSecondaryAccent = useSecondary),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = highlights,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ToolPrivacyChip(
            privacy = privacy,
            isHindi = isHindi,
        )
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    useSecondaryAccent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.heightIn(min = 84.dp),
        shape = StudioGrid.ShapeMd,
        useSecondaryAccent = useSecondaryAccent,
        contentPadding = PaddingValues(vertical = StudioGrid.Space12, horizontal = StudioGrid.Space8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8, Alignment.CenterVertically),
        onClick = onClick,
    ) {
        LuminousGlassIconBadge(
            imageVector = icon,
            contentDescription = label,
            boxSize = StudioGrid.IconBoxSm,
            iconSize = 18.dp,
            shape = StudioGrid.ShapeXs,
            active = true,
            useSecondaryAccent = useSecondaryAccent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InfoBannerCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    useSecondaryAccent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        shape = StudioGrid.ShapeMd,
        useSecondaryAccent = useSecondaryAccent,
        contentPadding = PaddingValues(StudioGrid.CardPadding),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        onClick = onClick,
    ) {
        LuminousGlassIconBadge(
            imageVector = icon,
            contentDescription = title,
            boxSize = StudioGrid.IconBoxSm,
            iconSize = 18.dp,
            shape = StudioGrid.ShapeXs,
            active = true,
            useSecondaryAccent = useSecondaryAccent,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
