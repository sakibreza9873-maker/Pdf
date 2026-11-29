package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.StudioGrid

/**
 * Defaults and luminous glassmorphic brushes for [GlassCard].
 * Anchored to Fasynq's dark-teal to studio-graphite glass palette (#0B0F17, #131A26, #14B8A6, #3B82F6)
 * with adaptive high-contrast light-mode glass support.
 */
object GlassCardDefaults {

    val DefaultShape: Shape = StudioGrid.ShapeMd
    val DefaultContentPadding: PaddingValues = PaddingValues(StudioGrid.CardPadding)

    /**
     * Semi-transparent dark-teal gradient brush for frosted glass card surfaces.
     */
    @Composable
    fun backgroundBrush(
        highlighted: Boolean = false,
        useSecondaryAccent: Boolean = false,
    ): Brush {
        val glass = FasynqTheme.glass
        return remember(glass, highlighted, useSecondaryAccent) {
            if (glass.isDark) {
                if (highlighted) {
                    val leadGlow = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
                    val trailGlow = if (useSecondaryAccent) glass.glowIndigo else glass.accentSecondary
                    Brush.linearGradient(
                        colors = listOf(
                            leadGlow.copy(alpha = 0.24f),
                            glass.ambientTeal.copy(alpha = 0.76f),
                            glass.surfaceGlass.copy(alpha = 0.88f),
                            trailGlow.copy(alpha = 0.18f),
                        ),
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            glass.ambientTeal.copy(alpha = 0.66f),
                            glass.surfaceGlass.copy(alpha = 0.84f),
                            glass.surfaceBase.copy(alpha = 0.88f),
                        ),
                    )
                }
            } else {
                val accent = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
                if (highlighted) {
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.13f),
                            Color.White.copy(alpha = 0.95f),
                            glass.accentSecondary.copy(alpha = 0.08f),
                        ),
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            glass.accentPrimary.copy(alpha = 0.06f),
                            glass.surfaceCardFillTop,
                            glass.surfaceCardFillBottom,
                        ),
                    )
                }
            }
        }
    }

    /**
     * Subtle luminous border glow stroke matching Fasynq's translucent glass rim aesthetic.
     */
    @Composable
    fun borderGlow(
        highlighted: Boolean = false,
        useSecondaryAccent: Boolean = false,
        borderWidth: Dp = if (highlighted) StudioGrid.HairlineBorder else StudioGrid.HairlineBorder,
    ): BorderStroke {
        val glass = FasynqTheme.glass
        return remember(glass, highlighted, useSecondaryAccent, borderWidth) {
            if (glass.isDark) {
                if (highlighted) {
                    val lead = if (useSecondaryAccent) glass.accentSecondary else glass.glowCyan
                    val trail = if (useSecondaryAccent) glass.glowCyan else glass.glowIndigo
                    BorderStroke(
                        width = borderWidth,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lead.copy(alpha = 0.88f),
                                glass.frostedIconTop.copy(alpha = 0.56f),
                                glass.accentSecondary.copy(alpha = 0.52f),
                                trail.copy(alpha = 0.68f),
                            ),
                        ),
                    )
                } else {
                    BorderStroke(
                        width = borderWidth,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                glass.accentPrimary.copy(alpha = 0.42f),
                                glass.frostedIconTop.copy(alpha = 0.24f),
                                glass.frostedIconMid.copy(alpha = 0.14f),
                                glass.accentSecondary.copy(alpha = 0.28f),
                            ),
                        ),
                    )
                }
            } else {
                val accent = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
                BorderStroke(
                    width = borderWidth,
                    brush = Brush.linearGradient(
                        colors = if (highlighted) {
                            listOf(
                                accent.copy(alpha = 0.58f),
                                glass.accentSecondary.copy(alpha = 0.36f),
                            )
                        } else {
                            listOf(
                                accent.copy(alpha = 0.26f),
                                Color.White,
                                glass.borderSubtle,
                            )
                        },
                    ),
                )
            }
        }
    }
}

/**
 * Reusable foundational glassmorphic card built on Material 3 [Surface].
 * Renders a semi-transparent dark-teal gradient backdrop, rounded corners,
 * a subtle luminous border glow, and a soft top-edge specular highlight
 * cached via [drawWithCache] for smooth 60/120fps scrolling.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = GlassCardDefaults.DefaultShape,
    highlighted: Boolean = false,
    useSecondaryAccent: Boolean = false,
    border: BorderStroke? = null,
    backgroundBrush: Brush? = null,
    contentPadding: PaddingValues = GlassCardDefaults.DefaultContentPadding,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = FasynqTheme.glass
    val resolvedBrush = backgroundBrush ?: GlassCardDefaults.backgroundBrush(
        highlighted = highlighted,
        useSecondaryAccent = useSecondaryAccent,
    )
    val resolvedBorder = border ?: GlassCardDefaults.borderGlow(
        highlighted = highlighted,
        useSecondaryAccent = useSecondaryAccent,
    )
    val cornerGlowColor = when {
        useSecondaryAccent -> glass.accentSecondary
        highlighted -> glass.glowCyan
        else -> glass.accentPrimary
    }
    val cornerGlowAlpha = when {
        !glass.isDark -> if (highlighted) 0.08f else 0.04f
        highlighted -> 0.18f
        else -> 0.11f
    }
    val topSpecularColor = if (glass.isDark) {
        glass.frostedIconTop.copy(alpha = if (highlighted) 0.36f else 0.20f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }

    val cardBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(resolvedBrush)
                .drawWithCache {
                    val bloomRadius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                    val bloomCenter = Offset(size.width * 0.12f, 0f)
                    val bloomBrush = Brush.radialGradient(
                        colors = listOf(
                            cornerGlowColor.copy(alpha = cornerGlowAlpha),
                            Color.Transparent,
                        ),
                        center = bloomCenter,
                        radius = bloomRadius,
                    )
                    val sheenHeight = 1.dp.toPx()
                    val sheenBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            topSpecularColor,
                            Color.Transparent,
                        ),
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = bloomBrush,
                            radius = bloomRadius,
                            center = bloomCenter,
                        )
                        drawRect(
                            brush = sheenBrush,
                            topLeft = Offset.Zero,
                            size = size.copy(height = sheenHeight),
                        )
                    }
                }
                .padding(contentPadding),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = resolvedBorder,
            shadowElevation = shadowElevation,
            content = cardBody,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = resolvedBorder,
            shadowElevation = shadowElevation,
            content = cardBody,
        )
    }
}
