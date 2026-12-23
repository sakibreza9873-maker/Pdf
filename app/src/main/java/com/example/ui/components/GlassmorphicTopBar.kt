package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.BuildConfig
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.theme.BitterFamily
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Classic iLovePDF-inspired clean top header bar.
 * Features a crisp white (#FFFFFF) surface in Light Mode and dark slate (#1E222D) in Dark Mode,
 * an iLovePDF-style solid red/primary rounded-square brand badge, bold title, and clean action buttons.
 */
@Composable
fun GlassmorphicTopBar(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    useSecondaryAccent: Boolean = false,
    applyStatusBarsPadding: Boolean = false,
    shape: Shape = StudioGrid.ShapeBentoHero,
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
    val palette = SplashAuthColors.current
    val primaryAccent = if (useSecondaryAccent) palette.tertiary else palette.primary
    val surfaceColor = palette.cardSurface
    val barBorder = BorderStroke(
        width = 1.dp,
        color = if (highlighted) primaryAccent.copy(alpha = 0.34f) else palette.outlineVariant,
    )

    val resolvedSubtitleColor = when {
        subtitleAccentColor && useSecondaryAccent -> palette.tertiary
        subtitleAccentColor -> primaryAccent
        else -> palette.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
            .testTag("glassmorphic_top_bar")
            .then(modifier),
        shape = shape,
        color = surfaceColor,
        contentColor = palette.onSurface,
        border = barBorder,
        shadowElevation = if (highlighted) 2.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val accentRuleColor = primaryAccent
                    onDrawWithContent {
                        drawContent()
                        if (highlighted) {
                            drawRect(
                                color = accentRuleColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width, 2.5.dp.toPx()),
                            )
                        }
                    }
                }
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = StudioGrid.TouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        // iLovePDF-style solid red/primary brand icon square
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = primaryAccent,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                androidx.compose.material3.Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = leadingIconContentDescription,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = AccountType.HeadlineMd,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = AccountType.BodySm,
                            color = resolvedSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
 * Tactile 48dp touch-target squircle command key for [GlassmorphicTopBar] slots.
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
                shape = RoundedCornerShape(12.dp),
                active = active,
                useSecondaryAccent = useSecondaryAccent,
            )
            if (showIndicatorDot) {
                Box(
                    modifier = Modifier
                        .size(StudioGrid.Space8)
                        .clip(CircleShape)
                        .background(
                            if (StudioGlass.isDarkThemeSurface()) LuminousCyan else MaterialTheme.colorScheme.secondary,
                        )
                        .align(Alignment.TopEnd),
                )
            }
        }
    }
}
