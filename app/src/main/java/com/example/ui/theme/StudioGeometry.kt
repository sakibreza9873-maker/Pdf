package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Strict mathematical geometry system for Fasynq (Classic readability + Luminous Glass precision).
 * Every margin, padding, gutter, icon container, and corner radius snaps strictly to
 * the 4dp / 8dp / 12dp / 16dp / 24dp / 32dp modular grid for exact horizontal & vertical alignment.
 */
object StudioGrid {
    // Base Modular Spacing Scale
    val Space4: Dp = 4.dp
    val Space6: Dp = 6.dp
    val Space8: Dp = 8.dp
    val Space10: Dp = 10.dp
    val Space12: Dp = 12.dp
    val Space16: Dp = 16.dp
    val Space24: Dp = 24.dp
    val Space32: Dp = 32.dp

    // Screen & Section Rhythm
    val ScreenHorizontal: Dp = 16.dp
    val ScreenVertical: Dp = 16.dp
    val SectionGap: Dp = 16.dp
    val CardPadding: Dp = 16.dp
    val CardGap: Dp = 12.dp

    // Strict Update 5.0 Bento Corner Radii (18-20dp cards, 14-16dp inner, 14dp inputs)
    val RadiusXs: Dp = 8.dp
    val RadiusSm: Dp = 14.dp
    val RadiusMd: Dp = 16.dp
    val RadiusLg: Dp = 20.dp
    val RadiusXl: Dp = 24.dp
    val RadiusBentoTile: Dp = 18.dp
    val RadiusBentoHero: Dp = 20.dp

    // Uniform Component Dimensions & Comfortable 48dp+ Tap Targets
    val IconBoxSm: Dp = 32.dp
    val IconBoxMd: Dp = 40.dp
    val IconBoxLg: Dp = 48.dp
    val MinTapTarget: Dp = 48.dp
    val TouchTarget: Dp = 48.dp
    val PrimaryButtonHeight: Dp = 50.dp
    val HairlineBorder: Dp = 1.dp
    val HighlightBorder: Dp = 1.dp

    val ShapeXs = RoundedCornerShape(RadiusXs)
    val ShapeSm = RoundedCornerShape(RadiusSm)
    val ShapeMd = RoundedCornerShape(RadiusMd)
    val ShapeLg = RoundedCornerShape(RadiusLg)
    val ShapeXl = RoundedCornerShape(RadiusXl)
    val ShapeBentoTile = RoundedCornerShape(RadiusBentoTile)
    val ShapeBentoHero = RoundedCornerShape(RadiusBentoHero)
}

/**
 * Unified Update 5.0 Bento Editorial Glass design tokens:
 * luminous mint-teal Light canvas (#F6FAF8 + #E4FAF4 glow), deep Dark (#0B0F17),
 * true-black AMOLED (#000000), and single 1dp hairline frosted borders with zero pink tint.
 */
object StudioGlass {

    @Composable
    fun isDarkThemeSurface(): Boolean = FasynqTheme.glass.isDark

    @Composable
    fun ambientBackdropModifier(modifier: Modifier = Modifier): Modifier {
        val glass = FasynqTheme.glass
        val bg = glass.surfaceBase
        val tealGlow = if (glass.isDark) glass.accentPrimary else StudioLightGlow
        val cornerTealGlow = if (glass.isDark) glass.accentSecondary else StudioLightGlow
        return modifier.drawWithCache {
            val topGlow = Brush.radialGradient(
                colors = listOf(
                    tealGlow.copy(alpha = if (glass.isAmoled) 0f else if (glass.isDark) 0.14f else 0.96f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.14f, size.height * 0.04f),
                radius = (size.maxDimension * 0.72f).coerceAtLeast(300f),
            )
            val cornerGlow = Brush.radialGradient(
                colors = listOf(
                    cornerTealGlow.copy(alpha = if (glass.isAmoled) 0f else if (glass.isDark) 0.10f else 0.68f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.92f, size.height * 0.22f),
                radius = (size.maxDimension * 0.60f).coerceAtLeast(260f),
            )
            val bottomAura = Brush.radialGradient(
                colors = listOf(
                    tealGlow.copy(alpha = if (glass.isAmoled) 0f else if (glass.isDark) 0.06f else 0.42f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.50f, size.height * 0.94f),
                radius = (size.maxDimension * 0.52f).coerceAtLeast(240f),
            )
            onDrawBehind {
                drawRect(color = bg)
                if (!glass.isAmoled) {
                    drawRect(brush = topGlow)
                    drawRect(brush = cornerGlow)
                    drawRect(brush = bottomAura)
                }
            }
        }
    }

    /**
     * Clean Editorial Glass card surface brush with subtle frosted depth.
     */
    @Composable
    fun cardBrush(
        accentHighlight: Boolean = false,
        useSecondaryAccent: Boolean = false,
    ): Brush {
        val glass = FasynqTheme.glass
        val surface = MaterialTheme.colorScheme.surface
        val primary = glass.accentPrimary
        val secondary = glass.accentSecondary

        return remember(glass, surface, primary, secondary, accentHighlight, useSecondaryAccent) {
            if (accentHighlight) {
                val accent = if (useSecondaryAccent) secondary else primary
                val baseColor = if (glass.isDark) glass.surfaceCardContainer else surface
                val tintedTop = lerp(baseColor, accent, if (glass.isAmoled) 0.12f else if (glass.isDark) 0.16f else 0.08f)
                val tintedBottom = lerp(baseColor, accent, if (glass.isAmoled) 0.02f else if (glass.isDark) 0.04f else 0.015f)
                Brush.verticalGradient(colors = listOf(tintedTop, tintedBottom))
            } else {
                val topColor = if (glass.isDark) {
                    lerp(glass.surfaceCardContainer, Color.White, if (glass.isAmoled) 0.02f else 0.045f)
                } else {
                    Color.White
                }
                val bottomColor = if (glass.isDark) {
                    glass.surfaceCardContainer
                } else {
                    lerp(Color.White, StudioLightGlow, 0.16f)
                }
                Brush.verticalGradient(colors = listOf(topColor, bottomColor))
            }
        }
    }

    /**
     * Hero dual-accent glass brush with soft diagonal editorial sheen.
     */
    @Composable
    fun heroDualAccentBrush(): Brush {
        val glass = FasynqTheme.glass
        return remember(glass) {
            val base = if (glass.isDark) glass.surfaceCardContainer else Color.White
            val lead = lerp(base, glass.accentPrimary, if (glass.isAmoled) 0.10f else if (glass.isDark) 0.16f else 0.08f)
            val trail = lerp(base, if (glass.isDark) glass.accentSecondary else StudioLightGlow, if (glass.isAmoled) 0.06f else if (glass.isDark) 0.12f else 0.45f)
            Brush.linearGradient(colors = listOf(lead, base, trail))
        }
    }

    /**
     * Crisp unified single 1dp hairline border with balanced contrast across all themes.
     */
    @Composable
    fun cardBorder(
        highlighted: Boolean = false,
        useSecondaryAccent: Boolean = false,
    ): BorderStroke {
        val glass = FasynqTheme.glass
        return remember(glass, highlighted, useSecondaryAccent) {
            val accent = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
            BorderStroke(
                width = StudioGrid.HairlineBorder,
                color = if (highlighted) {
                    accent.copy(alpha = if (glass.isDark) 0.56f else 0.42f)
                } else {
                    glass.borderSubtle.copy(alpha = if (glass.isDark) 0.14f else 0.10f)
                },
            )
        }
    }

    /**
     * Luminous glass capsule rim specifically for the floating navigation bar & hero overlays.
     */
    @Composable
    fun floatingCapsuleBorder(): BorderStroke {
        val glass = FasynqTheme.glass
        return remember(glass) {
            if (glass.isDark) {
                BorderStroke(
                    width = StudioGrid.HairlineBorder,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            glass.glowCyan.copy(alpha = 0.92f),
                            glass.frostedIconTop.copy(alpha = 0.68f),
                            glass.accentSecondary.copy(alpha = 0.62f),
                            glass.glowIndigo.copy(alpha = 0.86f),
                        ),
                    ),
                )
            } else {
                BorderStroke(
                    width = StudioGrid.HairlineBorder,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            glass.accentPrimary.copy(alpha = 0.55f),
                            Color.White,
                            glass.accentSecondary.copy(alpha = 0.55f),
                        ),
                    ),
                )
            }
        }
    }

    @Composable
    fun activeGlowGradientBrush(): Brush {
        val glass = FasynqTheme.glass
        return remember(glass) {
            if (glass.isDark) {
                Brush.linearGradient(
                    colors = listOf(glass.glowCyan, glass.accentPrimary, glass.accentSecondary),
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(glass.accentPrimary, glass.accentSecondary),
                )
            }
        }
    }

    @Composable
    fun frostedIconGradientBrush(): Brush {
        val glass = FasynqTheme.glass
        return remember(glass) {
            if (glass.isDark) {
                Brush.verticalGradient(
                    colors = listOf(glass.frostedIconTop, glass.frostedIconMid, glass.frostedIconBottom),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(glass.frostedIconTop, glass.frostedIconBottom),
                )
            }
        }
    }

    @Composable
    fun glassContainerColor(): Color = FasynqTheme.glass.surfaceCardContainer

    @Composable
    fun modalContainerColor(): Color = FasynqTheme.glass.surfaceModal

    @Composable
    fun navBarContainerColor(): Color = FasynqTheme.glass.surfaceNavCapsule

    @Composable
    fun navBarBorderColor(): Color = FasynqTheme.glass.borderSubtle
}
