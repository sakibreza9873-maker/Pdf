package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLocalPreferences
import com.example.data.model.PdfCategory
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace
import com.example.data.registry.PdfToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.ui.components.FasynqAdaptiveBannerSlot
import com.example.ui.components.FasynqInlineNativeSlot
import com.example.ui.components.FasynqSearchBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.ToolBeforeAfterPill
import com.example.ui.components.ToolIcons
import com.example.ui.components.ToolListRowCard
import com.example.ui.components.ToolPrivacyChip
import com.example.ui.components.ToolVisualCatalog
import com.example.ui.components.ToolVisualThumbnail
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun PdfWorkspaceScreen(
    selectedCategory: PdfCategory?,
    prefs: AppLocalPreferences,
    onSelectCategory: (PdfCategory?) -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHindi = prefs.language == "HI"
    val haptics = LocalHapticFeedbackManager.current
    var localSearch by remember(selectedCategory) { mutableStateOf("") }

    if (selectedCategory != null) {
        BackHandler {
            haptics.performLightTick()
            onSelectCategory(null)
        }
        PdfCategoryDetailView(
            category = selectedCategory,
            prefs = prefs,
            searchQuery = localSearch,
            onSearchChange = { localSearch = it },
            onBack = {
                haptics.performLightTick()
                onSelectCategory(null)
            },
            onOpenTool = { tool ->
                haptics.performButtonPress()
                onOpenTool(tool)
            },
            onToggleFavorite = { toolId ->
                haptics.performLightTick()
                onToggleFavorite(toolId)
            },
            modifier = modifier,
        )
    } else {
        val searchMatches = remember(localSearch) {
            if (localSearch.isBlank()) emptyList()
            else ToolCatalog.search(localSearch, workspaceFilter = ToolWorkspace.PDF)
        }

        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("pdf_workspace_list"),
            contentPadding = PaddingValues(
                horizontal = StudioGrid.ScreenHorizontal,
                vertical = StudioGrid.ScreenVertical,
            ),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
        ) {
            item(key = "pdf_header") {
                GlassmorphicTopBar(
                    title = if (isHindi) "PDF वर्कस्पेस" else "PDF Workspace",
                    subtitle = "${PdfCategory.entries.size} Categories · ${PdfToolRegistry.allPdfTools.size} Complete Tools",
                    subtitleAccentColor = true,
                    leadingIcon = Icons.Rounded.PictureAsPdf,
                    leadingIconContentDescription = "PDF Workspace",
                )
            }

            item(key = "pdf_search") {
                FasynqSearchBar(
                    query = localSearch,
                    onQueryChange = { localSearch = it },
                    placeholder = if (isHindi) "सभी PDF टूल्स खोजें…" else "Search all ${PdfToolRegistry.allPdfTools.size} PDF tools (e.g. image, merge, compress)…",
                    testTag = "pdf_workspace_search",
                    matchCount = if (localSearch.isNotBlank()) searchMatches.size else null,
                )
            }

            if (localSearch.isNotBlank()) {
                if (searchMatches.isEmpty()) {
                    item {
                        StudioEmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = "No PDF tools found",
                            subtitle = "Try another keyword like image, merge, compress, OCR, or AI.",
                        )
                    }
                } else {
                    items(searchMatches, key = { "pdf_s_${it.id}" }) { tool ->
                        ToolListRowCard(
                            tool = tool,
                            isFavorite = tool.id in prefs.favoriteToolIds,
                            isHindi = isHindi,
                            searchQuery = localSearch,
                            onToggleFavorite = {
                                haptics.performLightTick()
                                onToggleFavorite(tool.id)
                            },
                            onClick = {
                                haptics.performButtonPress()
                                onOpenTool(tool)
                            },
                        )
                    }
                }
            } else {
                item(key = "pdf_batch_merge_banner") {
                    val batchMergeTool = remember { ToolCatalog.getById("batch_merge_pdf") ?: ToolCatalog.getById("merge_pdf") }
                    if (batchMergeTool != null) {
                        val batchSpec = remember(batchMergeTool.id) { ToolVisualCatalog.specForTool(batchMergeTool) }
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_workspace_batch_merge_card"),
                            shape = StudioGrid.ShapeMd,
                            highlighted = true,
                            contentPadding = PaddingValues(StudioGrid.CardPadding),
                            onClick = {
                                haptics.performButtonPress()
                                onOpenTool(batchMergeTool)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                ToolVisualThumbnail(
                                    spec = batchSpec,
                                    icon = Icons.Rounded.MergeType,
                                    contentDescription = stringResource(R.string.pdf_workspace_batch_merge_title),
                                    size = 68.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                                ) {
                                    ToolBeforeAfterPill(
                                        text = if (isHindi) "2+ PDF → 1 PDF" else "2+ PDFs → 1 PDF",
                                    )
                                    Text(
                                        text = if (isHindi) "बैच मर्ज PDF" else stringResource(R.string.pdf_workspace_batch_merge_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.pdf_workspace_batch_merge_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                LuminousVectorIcon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open Batch Merge",
                                    size = 22.dp,
                                    active = true,
                                )
                            }
                        }
                    }
                }
                item(key = "pdf_workspace_banner_ad") {
                    FasynqAdaptiveBannerSlot(placementTag = "pdf_workspace")
                }
                val intentGroups = listOf(
                    Triple(
                        if (isHindi) "बनाएं और कन्वर्ट करें" else "Create & Convert",
                        if (isHindi) "स्कैन करें या फॉर्मेट बदलें" else "Convert files or scan documents offline",
                        listOf(PdfCategory.CONVERTERS, PdfCategory.SCANNER_OCR),
                    ),
                    Triple(
                        if (isHindi) "एडिट और ऑर्गनाइज़ करें" else "Edit & Organize",
                        if (isHindi) "पेज, टेक्स्ट और फॉर्म बदलें" else "Edit pages, watermarks, annotations & forms",
                        listOf(PdfCategory.EDITORS, PdfCategory.PAGE_MANAGEMENT, PdfCategory.FORMS),
                    ),
                    Triple(
                        if (isHindi) "ऑप्टिमाइज़, सुरक्षित करें और पढ़ें" else "Optimize, Protect & Read",
                        if (isHindi) "साइज़ कम करें, लॉक करें और देखें" else "Compress, encrypt, view & validate locally",
                        listOf(
                            PdfCategory.COMPRESSION,
                            PdfCategory.SECURITY,
                            PdfCategory.READER_VIEWER,
                            PdfCategory.REPAIR_VALIDATION,
                        ),
                    ),
                    Triple(
                        if (isHindi) "AI असिस्टेंट" else "AI Document Studio",
                        if (isHindi) "सारांश, चैट और अनुवाद" else "Summarize, chat, translate & study PDFs",
                        listOf(PdfCategory.AI_PDF),
                    ),
                )
                intentGroups.forEach { (groupTitle, groupSubtitle, categories) ->
                    item(key = "intent_hdr_$groupTitle") {
                        SectionHeaderRow(
                            title = groupTitle,
                            subtitle = groupSubtitle,
                            modifier = Modifier.padding(top = StudioGrid.Space8),
                        )
                    }
                    items(categories, key = { it.id }) { category ->
                        val toolsInCategory = remember(category) { ToolCatalog.pdfToolsByCategory(category) }
                        val categoryPrivacy = remember(category, toolsInCategory) {
                            when {
                                category == PdfCategory.AI_PDF -> ProcessingPrivacy.ONLINE_AI
                                toolsInCategory.any { it.privacy == ProcessingPrivacy.ONLINE_AI } -> ProcessingPrivacy.ONLINE_AI
                                else -> ProcessingPrivacy.ON_DEVICE
                            }
                        }
                        PdfCategoryCard(
                            category = category,
                            toolCount = toolsInCategory.size,
                            privacy = categoryPrivacy,
                            isHindi = isHindi,
                            onClick = {
                                haptics.performButtonPress()
                                onSelectCategory(category)
                            },
                        )
                    }
                }
                item(key = "pdf_workspace_inline_native") {
                    FasynqInlineNativeSlot(placementTag = "pdf_workspace_feed", highDensityOnly = true)
                }
                item { Spacer(modifier = Modifier.height(StudioGrid.Space16)) }
            }
        }
    }
}

@Composable
private fun PdfCategoryCard(
    category: PdfCategory,
    toolCount: Int,
    privacy: ProcessingPrivacy,
    isHindi: Boolean,
    onClick: () -> Unit,
) {
    val isAiCategory = privacy == ProcessingPrivacy.ONLINE_AI
    val accentColor = if (isAiCategory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val visualSpec = remember(category) { ToolVisualCatalog.specForPdfCategory(category) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_category_${category.id}"),
        shape = StudioGrid.ShapeMd,
        highlighted = isAiCategory,
        useSecondaryAccent = isAiCategory,
        contentPadding = PaddingValues(StudioGrid.Space12),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            ToolVisualThumbnail(
                spec = visualSpec,
                icon = ToolIcons.forPdfCategory(category),
                contentDescription = category.title,
                size = 68.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Text(
                        text = if (isHindi) category.titleHi else category.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = CircleShape,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = isAiCategory, useSecondaryAccent = isAiCategory),
                    ) {
                        Text(
                            text = "$toolCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = 3.dp),
                        )
                    }
                }
                Text(
                    text = if (isHindi) visualSpec.quickHintHi else visualSpec.quickHintEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolBeforeAfterPill(
                        text = visualSpec.transformBadge(isHindi),
                        useSecondaryAccent = isAiCategory,
                    )
                    ToolPrivacyChip(privacy = privacy, isHindi = isHindi)
                }
            }
            LuminousVectorIcon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open category",
                size = 22.dp,
                active = false,
            )
        }
    }
}

@Composable
private fun PdfCategoryDetailView(
    category: PdfCategory,
    prefs: AppLocalPreferences,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHindi = prefs.language == "HI"
    val allTools = remember(category) { ToolCatalog.pdfToolsByCategory(category) }
    val filtered = remember(allTools, searchQuery) {
        if (searchQuery.isBlank()) allTools
        else {
            val matchedIds = ToolCatalog.search(searchQuery, workspaceFilter = ToolWorkspace.PDF)
                .map { it.id }
                .toSet()
            allTools.filter { it.id in matchedIds }
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.subGroup.ifBlank { category.title } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pdf_category_detail_list"),
        contentPadding = PaddingValues(
            horizontal = StudioGrid.ScreenHorizontal,
            vertical = StudioGrid.ScreenVertical,
        ),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        item(key = "cat_header") {
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                GlassmorphicTopBar(
                    title = if (isHindi) category.titleHi else category.title,
                    subtitle = "${allTools.size} tools in this category",
                    subtitleAccentColor = true,
                    onBack = onBack,
                    backContentDescription = "Back to PDF categories",
                    backButtonTestTag = "pdf_category_back_btn",
                )
                PrivacyProcessingBadge(
                    privacy = ProcessingPrivacy.ON_DEVICE,
                    isHindi = isHindi,
                )
                FasynqSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Filter ${category.title}…",
                    testTag = "pdf_category_search",
                    matchCount = if (searchQuery.isNotBlank()) filtered.size else null,
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                StudioEmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "No tools match \"$searchQuery\"",
                    subtitle = "Clear the filter to browse all ${allTools.size} tools in ${category.title}.",
                )
            }
        } else {
            grouped.forEach { (groupName, groupTools) ->
                item(key = "group_hdr_$groupName") {
                    Text(
                        text = "$groupName (${groupTools.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = StudioGrid.Space8),
                    )
                }
                items(groupTools, key = { it.id }) { tool ->
                    ToolListRowCard(
                        tool = tool,
                        isFavorite = tool.id in prefs.favoriteToolIds,
                        isHindi = isHindi,
                        searchQuery = searchQuery,
                        onToggleFavorite = { onToggleFavorite(tool.id) },
                        onClick = { onOpenTool(tool) },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(StudioGrid.Space16)) }
    }
}
