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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch

/**
 * 2027 Bento Editorial Glass card surface.
 * Combines crisp editorial borders, subtle top specular sheen, and responsive 60fps spring press
 * across Light, Dark, and pure-black AMOLED modes.
 */
object GlassCardDefaults {

    val DefaultShape: Shape = StudioGrid.ShapeBentoTile
    val DefaultContentPadding: PaddingValues = PaddingValues(StudioGrid.CardPadding)

    @Composable
    fun backgroundBrush(
        highlighted: Boolean = false,
        useSecondaryAccent: Boolean = false,
    ): Brush = StudioGlass.cardBrush(
        accentHighlight = highlighted,
        useSecondaryAccent = useSecondaryAccent,
    )

    @Composable
    fun borderGlow(
        highlighted: Boolean = false,
        useSecondaryAccent: Boolean = false,
        borderWidth: Dp = StudioGrid.HairlineBorder,
    ): BorderStroke {
        val glass = FasynqTheme.glass
        return remember(glass, highlighted, useSecondaryAccent, borderWidth) {
            val accent = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
            BorderStroke(
                width = borderWidth,
                color = if (highlighted) {
                    accent.copy(alpha = if (glass.isDark) 0.50f else 0.36f)
                } else {
                    glass.borderSubtle.copy(alpha = if (glass.isDark) 0.14f else 0.09f)
                },
            )
        }
    }
}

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
    shadowElevation: Dp = if (FasynqTheme.glass.isDark) 0.dp else if (highlighted) 4.dp else 1.5.dp,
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
    val surfaceColor = if (glass.isDark) glass.surfaceCardContainer else Color.White
    val specularColor = if (glass.isDark) {
        Color.White.copy(alpha = if (glass.isAmoled) 0.07f else 0.12f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }

    val cardBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(resolvedBrush)
                .drawWithCache {
                    val hairline = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            specularColor,
                            Color.Transparent,
                        ),
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(
                            brush = hairline,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, 1.dp.toPx()),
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
            modifier = modifier.fasynqBouncyLaunch(targetScale = 0.975f),
            shape = shape,
            color = surfaceColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = resolvedBorder,
            shadowElevation = shadowElevation,
            content = cardBody,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = surfaceColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = resolvedBorder,
            shadowElevation = shadowElevation,
            content = cardBody,
        )
    }
}
