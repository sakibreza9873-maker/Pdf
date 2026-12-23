package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ImageCategory
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace
import com.example.data.registry.ImageToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.engine.ImageProcessingEngine
import com.example.ui.components.FasynqAdaptiveBannerSlot
import com.example.ui.components.FasynqInlineNativeSlot
import com.example.ui.components.FasynqSearchBar
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.HomeToolGridCard
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.toHomeImageToolCardItem
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun ImageWorkspaceScreen(
    prefs: AppLocalPreferences,
    onLaunchPgRemover: () -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedbackManager.current
    val isHindi = prefs.language == "HI"
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<ImageCategory?>(null) }

    val recentCutouts = remember { ImageProcessingEngine.loadRecentPgThumbnails(context) }
    val utilityTools = remember(searchQuery, selectedFilter) {
        if (searchQuery.isBlank()) {
            val base = ImageToolRegistry.allImageTools.filterNot { it.id == "pg_remover" }
            if (selectedFilter == null) base else base.filter { it.imageCategory == selectedFilter }
        } else {
            val matches = ToolCatalog.search(searchQuery, workspaceFilter = ToolWorkspace.IMAGE)
            if (selectedFilter == null) matches else matches.filter { it.imageCategory == selectedFilter }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("image_workspace_list"),
        contentPadding = PaddingValues(
            horizontal = StudioGrid.ScreenHorizontal,
            vertical = StudioGrid.ScreenVertical,
        ),
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
    ) {
        item(
            key = "image_header",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            GlassmorphicTopBar(
                title = if (isHindi) "Image वर्कस्पेस" else "Image Workspace",
                subtitle = "BG Remover Studio & Expandable On-Device Image Toolkit",
                subtitleAccentColor = true,
                useSecondaryAccent = true,
                leadingIcon = Icons.Rounded.AutoFixHigh,
                leadingIconContentDescription = "Image Workspace",
                bottomContent = {
                    PrivacyProcessingBadge(
                        privacy = ProcessingPrivacy.ON_DEVICE,
                        isHindi = isHindi,
                        modifier = Modifier.testTag("image_workspace_privacy_badge"),
                    )
                },
            )
        }

        // Featured PG Remover Hero Studio Card
        item(
            key = "pg_remover_hero",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StudioGrid.ShapeXl)
                    .clickable {
                        haptics.performButtonPress()
                        onLaunchPgRemover()
                    }
                    .testTag("pg_remover_hero_card"),
                shape = StudioGrid.ShapeXl,
                color = StudioGlass.glassContainerColor(),
                border = StudioGlass.floatingCapsuleBorder(),
            ) {
                Column(modifier = Modifier.background(StudioGlass.heroDualAccentBrush())) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_pg_onboarding_cutout_1795492265192),
                            contentDescription = "BG Remover studio cutout preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        ),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(StudioGrid.Space16),
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            PrivacyProcessingBadge(
                                privacy = ProcessingPrivacy.ON_DEVICE,
                                isHindi = isHindi,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                        ) {
                            Text(
                                text = "BG Remover",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "One-click background removal · Erase/Restore Brush · Studio Templates · HD Transparent PNG",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "JPG · PNG · WEBP · HEIC",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                haptics.performButtonPress()
                                onLaunchPgRemover()
                            },
                            shape = StudioGrid.ShapeSm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .height(StudioGrid.TouchTarget)
                                .testTag("launch_pg_remover_btn"),
                        ) {
                            LuminousVectorIcon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                size = 20.dp,
                                tintOverride = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(StudioGrid.Space8))
                            Text(if (isHindi) "BG Remover खोलें" else "Open BG Studio")
                        }
                    }
                }
            }
        }

        // Recent Processed Cutouts (Local only)
        if (recentCutouts.isNotEmpty()) {
            item(
                key = "recent_pg_cutouts",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                var fullPreviewCutoutIdx by remember { mutableStateOf<Int?>(null) }
                val decodedCutouts = remember(recentCutouts) {
                    recentCutouts.mapNotNull { file ->
                        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()?.let { file to it }
                    }
                }
                val activePreview = fullPreviewCutoutIdx?.let { decodedCutouts.getOrNull(it) }
                if (activePreview != null) {
                    FullScreenImagePreviewModal(
                        title = activePreview.first.name,
                        primaryBitmap = activePreview.second,
                        subtitleMeta = "${activePreview.second.width} × ${activePreview.second.height} px · Local Cutout",
                        onDismiss = { fullPreviewCutoutIdx = null },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionHeaderRow(
                                title = "Recent Processed Images",
                                subtitle = "Stored locally on device",
                            )
                        }
                        if (decodedCutouts.isNotEmpty()) {
                            FullPreviewActionPill(
                                onClick = { fullPreviewCutoutIdx = 0 },
                                testTag = "image_workspace_recent_full_preview_btn",
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                        items(decodedCutouts.size, key = { idx -> decodedCutouts[idx].first.name }) { idx ->
                            val bmp = decodedCutouts[idx].second
                            Surface(
                                shape = StudioGrid.ShapeMd,
                                border = StudioGlass.cardBorder(),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(StudioGrid.ShapeMd)
                                    .clickable {
                                        haptics.performButtonPress()
                                        fullPreviewCutoutIdx = idx
                                    }
                                    .testTag("image_workspace_recent_thumb_$idx"),
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Recent BG Remover export",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = "Full Preview cutout",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(
            key = "image_workspace_banner_ad",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            FasynqAdaptiveBannerSlot(placementTag = "image_workspace")
        }

        // Search & Expandable Image Tools Header
        item(
            key = "img_search_and_chips",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                SectionHeaderRow(
                    title = if (isHindi) "सभी Image टूल्स" else "Expandable Image Toolkit",
                    subtitle = "${utilityTools.size} ready on-device · Zero server upload",
                )
                FasynqSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search Image Tools (image, bg, compress, crop…)",
                    testTag = "image_workspace_search",
                    matchCount = if (searchQuery.isNotBlank()) utilityTools.size else null,
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = {
                                haptics.performLightTick()
                                selectedFilter = null
                            },
                            modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                            label = { Text("All Image Tools") },
                            shape = StudioGrid.ShapeSm,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = StudioGlass.glassContainerColor(),
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    }
                    items(ImageCategory.entries.filterNot { it == ImageCategory.PG_REMOVER }) { cat ->
                        FilterChip(
                            selected = selectedFilter == cat,
                            onClick = {
                                haptics.performLightTick()
                                selectedFilter = if (selectedFilter == cat) null else cat
                            },
                            modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                            label = { Text(if (isHindi) cat.titleHi else cat.title) },
                            shape = StudioGrid.ShapeSm,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = StudioGlass.glassContainerColor(),
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    }
                }
            }
        }

        if (utilityTools.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioEmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "No matching image tools",
                    subtitle = "Try searching Compressor, Resizer, Watermark, or Collage.",
                )
            }
        } else {
            gridItems(utilityTools, key = { it.id }) { tool ->
                HomeToolGridCard(
                    item = remember(tool.id) { tool.toHomeImageToolCardItem() },
                    isFavorite = tool.id in prefs.favoriteToolIds,
                    isHindi = isHindi,
                    searchQuery = searchQuery,
                    onToggleFavorite = {
                        haptics.performLightTick()
                        onToggleFavorite(tool.id)
                    },
                    onClick = {
                        haptics.performButtonPress()
                        if (tool.id == "pg_remover") onLaunchPgRemover()
                        else onOpenTool(tool)
                    },
                )
            }
        }

        item(
            key = "image_workspace_inline_native",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            FasynqInlineNativeSlot(placementTag = "image_workspace_feed", highDensityOnly = true)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(StudioGrid.Space16))
        }
    }
}
