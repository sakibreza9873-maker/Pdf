package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Unified GlassmorphicTopBar component adhering to Fasynq's deep dark-teal glassmorphic theme
 * (#0B0F17, #131A26, #14B8A6, #3B82F6), custom glossy vector icons, and strict 4/8/12/16dp
 * StudioGrid padding and alignment standards across all top-level and tool screens.
 */
@Composable
fun GlassmorphicTopBar(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    useSecondaryAccent: Boolean = false,
    applyStatusBarsPadding: Boolean = false,
    shape: Shape = StudioGrid.ShapeLg,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = "Back",
    backButtonTestTag: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIconContentDescription: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    favoriteContentDescription: String? = null,
    favoriteButtonTestTag: String? = null,
    subtitleAccentColor: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val glass = FasynqTheme.glass
    val barBrush = GlassCardDefaults.backgroundBrush(
        highlighted = highlighted,
        useSecondaryAccent = useSecondaryAccent,
    )
    val barBorder = GlassCardDefaults.borderGlow(
        highlighted = highlighted,
        useSecondaryAccent = useSecondaryAccent,
    )
    val bloomColor = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
    val bloomAlpha = if (glass.isDark) (if (highlighted) 0.22f else 0.14f) else 0.06f
    val topSheenColor = if (glass.isDark) {
        glass.frostedIconTop.copy(alpha = if (highlighted) 0.36f else 0.22f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }

    val resolvedSubtitleColor = when {
        subtitleAccentColor && useSecondaryAccent -> MaterialTheme.colorScheme.secondary
        subtitleAccentColor -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
            .testTag("glassmorphic_top_bar")
            .then(modifier),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = barBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(barBrush)
                .drawWithCache {
                    val radius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                    val center = Offset(size.width * 0.10f, 0f)
                    val bloomBrush = Brush.radialGradient(
                        colors = listOf(bloomColor.copy(alpha = bloomAlpha), Color.Transparent),
                        center = center,
                        radius = radius,
                    )
                    val sheenHeight = 1.dp.toPx()
                    val sheenBrush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, topSheenColor, Color.Transparent),
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = bloomBrush,
                            radius = radius,
                            center = center,
                        )
                        drawRect(
                            brush = sheenBrush,
                            topLeft = Offset.Zero,
                            size = Size(size.width, sheenHeight),
                        )
                    }
                }
                .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = StudioGrid.TouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                when {
                    onBack != null -> {
                        GlassTopBarActionIconButton(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = backContentDescription,
                            onClick = onBack,
                            active = false,
                            useSecondaryAccent = useSecondaryAccent,
                            testTag = backButtonTestTag,
                        )
                    }
                    leadingContent != null -> {
                        leadingContent()
                    }
                    leadingIcon != null -> {
                        LuminousGlassIconBadge(
                            imageVector = leadingIcon,
                            contentDescription = leadingIconContentDescription,
                            boxSize = StudioGrid.IconBoxMd,
                            iconSize = 22.dp,
                            shape = StudioGrid.ShapeSm,
                            active = true,
                            useSecondaryAccent = useSecondaryAccent,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = resolvedSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                ) {
                    actions()
                    if (onToggleFavorite != null) {
                        GlassTopBarActionIconButton(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = favoriteContentDescription
                                ?: if (isFavorite) "Remove from favorites" else "Add to favorites",
                            onClick = onToggleFavorite,
                            active = isFavorite,
                            useSecondaryAccent = useSecondaryAccent,
                            testTag = favoriteButtonTestTag,
                        )
                    }
                }
            }

            if (bottomContent != null) {
                bottomContent()
            }
        }
    }
}

/**
 * Standard 48dp touch-target glossy circular vector icon button for [GlassmorphicTopBar] slots.
 */
@Composable
fun GlassTopBarActionIconButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    useSecondaryAccent: Boolean = false,
    showIndicatorDot: Boolean = false,
    testTag: String? = null,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(StudioGrid.TouchTarget)
            .let { base -> if (testTag != null) base.testTag(testTag) else base },
    ) {
        Box(contentAlignment = Alignment.Center) {
            LuminousGlassIconBadge(
                imageVector = imageVector,
                contentDescription = contentDescription,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 20.dp,
                shape = CircleShape,
                active = active,
                useSecondaryAccent = useSecondaryAccent,
            )
            if (showIndicatorDot) {
                Box(
                    modifier = Modifier
                        .size(StudioGrid.Space8)
                        .clip(CircleShape)
                        .background(
                            if (StudioGlass.isDarkThemeSurface()) LuminousCyan else MaterialTheme.colorScheme.primary,
                        )
                        .align(Alignment.TopEnd),
                )
            }
        }
    }
}
