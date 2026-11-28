package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace
import com.example.data.registry.ToolCatalog
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Crisp, mathematically scaled brand mark for Fasynq (A Minesaf.in Product).
 * Renders the translucent squircle Fasynq emblem with balanced safe padding and zero clipping
 * across splash, header, and settings surfaces.
 */
@Composable
fun EveryToolBrandLogo(
    size: Dp = StudioGrid.IconBoxLg,
    cornerRadius: Dp = if (size >= 72.dp) StudioGrid.RadiusXl else StudioGrid.RadiusSm,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .testTag("everytool_brand_logo"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_fasynq_logo),
            contentDescription = "Fasynq Brand Logo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
fun PrivacyProcessingBadge(
    privacy: ProcessingPrivacy,
    isHindi: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val (icon, containerColor, contentColor, useSecondary) = when (privacy) {
        ProcessingPrivacy.ON_DEVICE -> Quad(
            Icons.Rounded.Shield,
            if (isDark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            false,
        )
        ProcessingPrivacy.INTERNET_REQUIRED -> Quad(
            Icons.Rounded.CloudQueue,
            if (isDark) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.secondary,
            true,
        )
        ProcessingPrivacy.ONLINE_AI -> Quad(
            Icons.Rounded.AutoAwesome,
            if (isDark) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.secondary,
            true,
        )
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = StudioGlass.cardBorder(highlighted = true, useSecondaryAccent = useSecondary),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            LuminousVectorIcon(
                imageVector = icon,
                contentDescription = null,
                size = 15.dp,
                active = true,
                useSecondaryAccent = useSecondary,
            )
            Text(
                text = if (isHindi) privacy.badgeLabelHi else privacy.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Compact status pill for tool cards and category items clearly distinguishing
 * Offline / On-Device tools from Internet / Online AI tools.
 */
@Composable
fun ToolPrivacyChip(
    privacy: ProcessingPrivacy,
    isHindi: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val useSecondary = privacy != ProcessingPrivacy.ON_DEVICE
    val (icon, label, containerColor, contentColor) = when (privacy) {
        ProcessingPrivacy.ON_DEVICE -> Quad(
            Icons.Rounded.Shield,
            if (isHindi) "ऑफ़लाइन" else "Offline",
            if (isDark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
        )
        ProcessingPrivacy.INTERNET_REQUIRED -> Quad(
            Icons.Rounded.CloudQueue,
            if (isHindi) "इंटरनेट" else "Internet",
            if (isDark) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.secondary,
        )
        ProcessingPrivacy.ONLINE_AI -> Quad(
            Icons.Rounded.AutoAwesome,
            if (isHindi) "ऑनलाइन AI" else "Online AI",
            if (isDark) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.secondary,
        )
    }

    Surface(
        modifier = modifier,
        shape = StudioGrid.ShapeXs,
        color = containerColor,
        border = BorderStroke(StudioGrid.HairlineBorder, contentColor.copy(alpha = if (isDark) 0.40f else 0.26f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            LuminousVectorIcon(
                imageVector = icon,
                contentDescription = null,
                size = 12.dp,
                active = true,
                useSecondaryAccent = useSecondary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = StudioGrid.TouchTarget),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun ToolCompactTile(
    tool: ToolDefinition,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isImageTool = tool.workspace == ToolWorkspace.IMAGE
    val isFeatured = tool.isNew || tool.isPopular || isFavorite

    GlassCard(
        modifier = modifier
            .width(184.dp)
            .height(148.dp)
            .testTag("tool_tile_${tool.id}"),
        shape = StudioGrid.ShapeMd,
        highlighted = tool.isNew || isFavorite,
        useSecondaryAccent = isImageTool,
        contentPadding = PaddingValues(StudioGrid.CardPadding),
        verticalArrangement = Arrangement.SpaceBetween,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LuminousGlassIconBadge(
                imageVector = ToolIcons.forTool(tool),
                contentDescription = tool.name,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 20.dp,
                active = isFeatured,
                useSecondaryAccent = isImageTool,
            )
            ToolPrivacyChip(privacy = tool.privacy)
        }
        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                Text(
                    text = tool.shortName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isFavorite) {
                    LuminousVectorIcon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = "Favorited",
                        size = 16.dp,
                        active = true,
                        useSecondaryAccent = isImageTool,
                    )
                }
            }
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ToolListRowCard(
    tool: ToolDefinition,
    isFavorite: Boolean,
    isHindi: Boolean = false,
    searchQuery: String = "",
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isImageTool = tool.workspace == ToolWorkspace.IMAGE
    val isSearchActive = searchQuery.isNotBlank()
    val highlightedName = rememberHighlightedSearchText(text = tool.name, query = searchQuery)
    val highlightedDesc = rememberHighlightedSearchText(text = tool.description, query = searchQuery)
    val matchLabel = remember(tool.id, searchQuery) {
        if (isSearchActive) ToolCatalog.matchedAliasLabel(tool, searchQuery) else ""
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tool_row_${tool.id}"),
        shape = StudioGrid.ShapeMd,
        highlighted = isFavorite || tool.isNew,
        useSecondaryAccent = isImageTool,
        border = if (isSearchActive) {
            BorderStroke(StudioGrid.HairlineBorder, SearchHighlightTokens.MatchYellow.copy(alpha = 0.65f))
        } else {
            null
        },
        contentPadding = PaddingValues(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            LuminousGlassIconBadge(
                imageVector = ToolIcons.forTool(tool),
                contentDescription = tool.name,
                boxSize = StudioGrid.IconBoxLg,
                iconSize = 24.dp,
                active = isFavorite || tool.isNew || tool.isPopular,
                useSecondaryAccent = isImageTool,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Text(
                        text = highlightedName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isSearchActive && matchLabel.isNotBlank()) {
                        SearchMatchIndicatorChip(
                            label = matchLabel,
                            modifier = Modifier.testTag("match_tick_${tool.id}"),
                        )
                    }
                }
                Text(
                    text = highlightedDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolPrivacyChip(privacy = tool.privacy, isHindi = isHindi)
                    tool.supportedFormats.take(2).forEach { fmt ->
                        Surface(
                            shape = StudioGrid.ShapeXs,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            border = StudioGlass.cardBorder(),
                        ) {
                            Text(
                                text = fmt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(StudioGrid.TouchTarget)
                    .testTag("fav_btn_${tool.id}"),
            ) {
                LuminousVectorIcon(
                    imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    size = 22.dp,
                    active = isFavorite,
                    useSecondaryAccent = isImageTool,
                )
            }
        }
    }
}

@Composable
fun StandardErrorCard(
    title: String = "Processing Interrupted",
    message: String,
    onRetry: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onReportIssue: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = StudioGrid.ShapeLg,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Box(
                    modifier = Modifier
                        .size(StudioGrid.IconBoxMd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                if (onRetry != null) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(StudioGrid.TouchTarget)
                            .testTag("error_retry_button"),
                        shape = StudioGrid.ShapeSm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(StudioGrid.Space8))
                        Text("Retry")
                    }
                }
                if (onBack != null) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(StudioGrid.TouchTarget),
                        shape = StudioGrid.ShapeSm,
                    ) {
                        Text("Back")
                    }
                }
            }
            if (onReportIssue != null) {
                TextButton(
                    onClick = onReportIssue,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = StudioGrid.MinTapTarget),
                ) {
                    Text(
                        text = "Report Issue",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}

@Composable
fun StudioEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = StudioGrid.Space24, horizontal = StudioGrid.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
    ) {
        LuminousGlassIconBadge(
            imageVector = icon,
            contentDescription = null,
            boxSize = 56.dp,
            iconSize = 28.dp,
            shape = CircleShape,
            active = false,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Progressive Disclosure container that keeps primary tool actions front and center
 * while placing advanced settings (hardness, offset, quality, page ranges, metadata)
 * inside a clean, expandable luminous glass section with an active summary readout.
 */
@Composable
fun AdvancedOptionsPanel(
    title: String = "Advanced Options",
    summary: String? = null,
    initiallyExpanded: Boolean = false,
    testTag: String = "advanced_options_panel",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable(title, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "advanced_chevron_rotation",
    )

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = StudioGrid.ShapeMd,
        highlighted = expanded,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = StudioGrid.TouchTarget)
                .clickable { expanded = !expanded }
                .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8)
                .testTag("${testTag}_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            LuminousVectorIcon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                size = 20.dp,
                active = expanded,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            LuminousVectorIcon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                size = 20.dp,
                active = expanded,
                modifier = Modifier.rotate(chevronRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = StudioGrid.Space12,
                        end = StudioGrid.Space12,
                        bottom = StudioGrid.Space12,
                    ),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                content()
            }
        }
    }
}

/**
 * Standardized safe draft/discard confirmation dialog so users never accidentally
 * lose unsaved cutouts, PDF edits, metadata changes, or selected files on Back navigation.
 */
@Composable
fun DiscardDraftDialog(
    title: String = "Discard unsaved work?",
    message: String = "Leaving now will discard your current unsaved edits and selections.",
    confirmLabel: String = "Discard",
    dismissLabel: String = "Keep Editing",
    onConfirmDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(StudioGrid.IconBoxSm),
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDiscard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier
                    .heightIn(min = StudioGrid.MinTapTarget)
                    .testTag("discard_draft_confirm_btn"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepEditing,
                modifier = Modifier
                    .heightIn(min = StudioGrid.MinTapTarget)
                    .testTag("discard_draft_cancel_btn"),
            ) {
                Text(dismissLabel)
            }
        },
    )
}
