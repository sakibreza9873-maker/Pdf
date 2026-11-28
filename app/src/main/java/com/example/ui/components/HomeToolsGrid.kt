package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EveryToolTheme
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Immutable
data class HomeImageToolCardItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val formatHint: String,
    val icon: ImageVector,
    val privacy: ProcessingPrivacy = ProcessingPrivacy.ON_DEVICE,
    val statusLabel: String = "ON-DEVICE",
    val isNew: Boolean = false,
)

val DefaultPlannedImageTools: List<HomeImageToolCardItem> = listOf(
    HomeImageToolCardItem(
        id = "image_compressor",
        title = "Image Compressor",
        description = "Reduce photo file size locally with live quality control and savings preview.",
        category = "Compression",
        formatHint = "JPG · PNG · WEBP",
        icon = Icons.Rounded.Compress,
    ),
    HomeImageToolCardItem(
        id = "image_converter",
        title = "Image Converter",
        description = "Convert images cleanly between PNG, JPG, and WEBP without losing clarity.",
        category = "Conversion",
        formatHint = "PNG · JPG · WEBP",
        icon = Icons.Rounded.SwapHoriz,
    ),
    HomeImageToolCardItem(
        id = "image_resizer",
        title = "Image Resizer",
        description = "Resize to exact pixel dimensions or percentage scale with aspect lock.",
        category = "Editing",
        formatHint = "PX · % SCALE",
        icon = Icons.Rounded.PhotoSizeSelectLarge,
    ),
    HomeImageToolCardItem(
        id = "image_cropper",
        title = "Image Cropper",
        description = "Crop cleanly using 1:1, 4:3, 16:9, 3:4, and 9:16 studio aspect presets.",
        category = "Editing",
        formatHint = "1:1 · 4:3 · 16:9",
        icon = Icons.Rounded.Crop,
    ),
    HomeImageToolCardItem(
        id = "image_editor",
        title = "Image Editor",
        description = "Adjust brightness, contrast, saturation, rotate 90°, and apply studio filters.",
        category = "Editing",
        formatHint = "TUNE · FILTER",
        icon = Icons.Rounded.Tune,
        isNew = true,
    ),
    HomeImageToolCardItem(
        id = "image_collage_maker",
        title = "Image Collage Maker",
        description = "Combine 2 to 4 photos into crisp grid layouts with custom spacing.",
        category = "Layout",
        formatHint = "2–4 PHOTOS",
        icon = Icons.Rounded.GridView,
    ),
    HomeImageToolCardItem(
        id = "add_text_to_image",
        title = "Add Text to Image",
        description = "Overlay clean typography captions, labels, or bold titles onto photos.",
        category = "Typography",
        formatHint = "CAPTIONS",
        icon = Icons.Rounded.TextFields,
    ),
    HomeImageToolCardItem(
        id = "image_watermark",
        title = "Image Watermark",
        description = "Protect photography with subtle diagonal or corner brand watermarks.",
        category = "Utilities",
        formatHint = "BRAND STAMP",
        icon = Icons.Rounded.WaterDrop,
    ),
    HomeImageToolCardItem(
        id = "image_metadata_viewer",
        title = "Image Metadata Viewer",
        description = "Inspect resolution, file size, MIME type, color depth, and EXIF properties.",
        category = "Inspector",
        formatHint = "EXIF · INFO",
        icon = Icons.Rounded.Info,
    ),
    HomeImageToolCardItem(
        id = "image_format_converter",
        title = "Format Converter",
        description = "Batch-ready web export preserving alpha transparency and crisp edges.",
        category = "Conversion",
        formatHint = "WEB READY",
        icon = Icons.Rounded.AutoAwesomeMotion,
    ),
)

fun ToolDefinition.toHomeImageToolCardItem(): HomeImageToolCardItem = HomeImageToolCardItem(
    id = id,
    title = name,
    description = description,
    category = subGroup,
    formatHint = supportedFormats.take(3).joinToString(" · "),
    icon = ToolIcons.forTool(this),
    privacy = privacy,
    statusLabel = if (isNew) "NEW" else "ON-DEVICE",
    isNew = isNew,
)

/**
 * Scrollable adaptive grid of cards for EveryTool's planned & expandable Image Tools
 * (Compressor, Converter, Resizer, Cropper, Editor, Collage Maker, Add Text, Watermark, Metadata).
 * Uses dark-theme visual placeholder previews and descriptive icons aligned to Material 3 tokens.
 */
@Composable
fun HomeToolsGrid(
    modifier: Modifier = Modifier,
    tools: List<HomeImageToolCardItem> = DefaultPlannedImageTools,
    favoriteToolIds: Set<String> = emptySet(),
    showHeader: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onToggleFavorite: ((String) -> Unit)? = null,
    onToolClick: (HomeImageToolCardItem) -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_tools_grid"),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        if (showHeader) {
            item(
                key = "home_tools_grid_header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    modifier = Modifier.padding(bottom = StudioGrid.Space4),
                ) {
                    SectionHeaderRow(
                        title = stringResource(R.string.home_tools_grid_title),
                        subtitle = stringResource(R.string.home_tools_grid_subtitle),
                    )
                    PrivacyProcessingBadge(
                        privacy = ProcessingPrivacy.ON_DEVICE,
                        modifier = Modifier.testTag("home_tools_grid_privacy_badge"),
                    )
                }
            }
        }

        items(
            items = tools,
            key = { it.id },
        ) { item ->
            HomeToolGridCard(
                item = item,
                isFavorite = item.id in favoriteToolIds,
                onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(item.id) } },
                onClick = { onToolClick(item) },
            )
        }
    }
}

@Composable
fun HomeToolGridCard(
    item: HomeImageToolCardItem,
    isFavorite: Boolean = false,
    searchQuery: String = "",
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val isSearchActive = searchQuery.isNotBlank()
    val highlightedTitle = rememberHighlightedSearchText(text = item.title, query = searchQuery)
    val highlightedDesc = rememberHighlightedSearchText(text = item.description, query = searchQuery)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(StudioGrid.ShapeLg)
            .clickable(onClick = onClick)
            .testTag("home_tool_card_${item.id}"),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = if (isSearchActive) {
            BorderStroke(StudioGrid.HairlineBorder, SearchHighlightTokens.MatchYellow.copy(alpha = 0.65f))
        } else {
            StudioGlass.cardBorder(highlighted = item.isNew, useSecondaryAccent = true)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush(accentHighlight = item.isNew, useSecondaryAccent = true)),
        ) {
            // Visual Placeholder Banner with exact 16dp mathematical dot grid + teal glow + icon badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(surfaceVariantColor),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryColor.copy(alpha = 0.22f),
                                primaryColor.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.25f, size.height * 0.50f),
                            radius = size.maxDimension * 0.72f,
                        ),
                    )
                    val step = 16.dp.toPx()
                    val dotColor = secondaryColor.copy(alpha = 0.16f)
                    var x = step * 0.5f
                    while (x < size.width) {
                        var y = step * 0.5f
                        while (y < size.height) {
                            drawCircle(
                                color = dotColor,
                                radius = 1.25.dp.toPx(),
                                center = Offset(x, y),
                            )
                            y += step
                        }
                        x += step
                    }
                }

                // Centered-left descriptive tool icon inside luminous 48dp frosted glass badge
                LuminousGlassIconBadge(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    boxSize = StudioGrid.IconBoxLg,
                    iconSize = 24.dp,
                    active = true,
                    useSecondaryAccent = true,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = StudioGrid.Space16),
                )

                // Top-right favorite toggle (when provided) or status pill
                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .testTag("home_tool_fav_${item.id}"),
                    ) {
                        LuminousVectorIcon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.home_tools_grid_favorite_remove
                                else R.string.home_tools_grid_favorite_add,
                            ),
                            size = 20.dp,
                            active = isFavorite,
                            useSecondaryAccent = true,
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = if (item.isNew) {
                            secondaryColor.copy(alpha = 0.20f)
                        } else {
                            surfaceColor.copy(alpha = 0.92f)
                        },
                        border = BorderStroke(
                            width = StudioGrid.HairlineBorder,
                            color = if (item.isNew) secondaryColor.copy(alpha = 0.55f) else outlineColor,
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(StudioGrid.Space12),
                    ) {
                        Text(
                            text = item.statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (item.isNew) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
                        )
                    }
                }

                if (isSearchActive) {
                    SearchMatchIndicatorChip(
                        label = "Match",
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(StudioGrid.Space8)
                            .testTag("grid_match_tick_${item.id}"),
                    )
                }

                // Bottom-right subtle category tag inside placeholder stage
                Surface(
                    shape = StudioGrid.ShapeXs,
                    color = surfaceColor.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(StudioGrid.Space8),
                ) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
                    )
                }
            }

            // Card Body: Title, Description, Format Hint & Launch Cue
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Text(
                    text = highlightedTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = highlightedDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolPrivacyChip(privacy = item.privacy)

                    LuminousVectorIcon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        size = 16.dp,
                        active = true,
                        useSecondaryAccent = true,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "HomeToolsGrid Dark")
@Composable
private fun HomeToolsGridDarkPreview() {
    EveryToolTheme(themeMode = AppThemeMode.DARK) {
        HomeToolsGrid()
    }
}

@Preview(showBackground = true, name = "HomeToolsGrid Light")
@Composable
private fun HomeToolsGridLightPreview() {
    EveryToolTheme(themeMode = AppThemeMode.LIGHT) {
        HomeToolsGrid()
    }
}
