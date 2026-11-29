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
    val Space8: Dp = 8.dp
    val Space12: Dp = 12.dp
    val Space16: Dp = 16.dp
    val Space24: Dp = 24.dp
    val Space32: Dp = 32.dp

    // Screen & Section Rhythm
    val ScreenHorizontal: Dp = 16.dp
    val ScreenVertical: Dp = 16.dp
    val SectionGap: Dp = 24.dp
    val CardPadding: Dp = 16.dp
    val CardGap: Dp = 12.dp

    // Strict Corner Radii (4dp multiples)
    val RadiusXs: Dp = 8.dp
    val RadiusSm: Dp = 12.dp
    val RadiusMd: Dp = 16.dp
    val RadiusLg: Dp = 20.dp
    val RadiusXl: Dp = 24.dp

    // Uniform Component Dimensions & Comfortable 44–48dp Tap Targets
    val IconBoxSm: Dp = 32.dp
    val IconBoxMd: Dp = 40.dp
    val IconBoxLg: Dp = 48.dp
    val MinTapTarget: Dp = 44.dp
    val TouchTarget: Dp = 48.dp
    val PrimaryButtonHeight: Dp = 52.dp
    val HairlineBorder: Dp = 1.dp
    val HighlightBorder: Dp = 1.5.dp

    val ShapeXs = RoundedCornerShape(RadiusXs)
    val ShapeSm = RoundedCornerShape(RadiusSm)
    val ShapeMd = RoundedCornerShape(RadiusMd)
    val ShapeLg = RoundedCornerShape(RadiusLg)
    val ShapeXl = RoundedCornerShape(RadiusXl)
}

/**
 * Unified Luminous Glassmorphism design tokens matching the reference translucent glass & glow
 * language: deep dark-teal to indigo-blue ambient surfaces, crisp glossy top/edge highlights,
 * luminous cyan-teal (#14B8A6 / #22F3E4) to electric-blue (#3B82F6) glow accents, and
 * high-contrast frosted backing behind text/lists so readability stays razor-sharp.
 */
object StudioGlass {

    @Composable
    fun isDarkThemeSurface(): Boolean = FasynqTheme.glass.isDark

    /**
     * Full-screen ambient luminous backdrop cached per canvas size via [drawWithCache]
     * so scrolling and animations incur zero per-frame gradient allocations.
     */
    @Composable
    fun ambientBackdropModifier(modifier: Modifier = Modifier): Modifier {
        val glass = FasynqTheme.glass
        val bg = MaterialTheme.colorScheme.background
        return modifier.drawWithCache {
            if (glass.isDark) {
                val baseWash = Brush.linearGradient(
                    colors = listOf(
                        glass.ambientTeal.copy(alpha = 0.72f),
                        glass.surfaceBase,
                        glass.ambientIndigo.copy(alpha = 0.78f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val topLeftCenter = Offset(size.width * 0.12f, size.height * 0.08f)
                val topLeftRadius = (size.maxDimension * 0.55f).coerceAtLeast(1f)
                val topLeftBloom = Brush.radialGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = topLeftCenter,
                    radius = topLeftRadius,
                )
                val bottomRightCenter = Offset(size.width * 0.92f, size.height * 0.88f)
                val bottomRightRadius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                val bottomRightBloom = Brush.radialGradient(
                    colors = listOf(
                        glass.glowIndigo.copy(alpha = 0.18f),
                        glass.accentSecondary.copy(alpha = 0.07f),
                        Color.Transparent,
                    ),
                    center = bottomRightCenter,
                    radius = bottomRightRadius,
                )
                onDrawBehind {
                    drawRect(color = bg)
                    drawRect(brush = baseWash)
                    drawCircle(brush = topLeftBloom, radius = topLeftRadius, center = topLeftCenter)
                    drawCircle(brush = bottomRightBloom, radius = bottomRightRadius, center = bottomRightCenter)
                }
            } else {
                val lightWash = Brush.linearGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.06f),
                        glass.surfaceBase,
                        glass.accentSecondary.copy(alpha = 0.08f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                onDrawBehind {
                    drawRect(color = bg)
                    drawRect(brush = lightWash)
                }
            }
        }
    }

    /**
     * Frosted translucent card surface brush with glossy diagonal glass sheen and high-contrast backing.
     */
    @Composable
    fun cardBrush(
        accentHighlight: Boolean = false,
        useSecondaryAccent: Boolean = false,
    ): Brush {
        val glass = FasynqTheme.glass
        val surface = MaterialTheme.colorScheme.surface
        val primary = MaterialTheme.colorScheme.primary
        val secondary = MaterialTheme.colorScheme.secondary

        return remember(glass, surface, primary, secondary, accentHighlight, useSecondaryAccent) {
            if (glass.isDark) {
                if (accentHighlight) {
                    val leadAccent = if (useSecondaryAccent) secondary else glass.glowCyan
                    val trailAccent = if (useSecondaryAccent) glass.glowIndigo else secondary
                    Brush.linearGradient(
                        colors = listOf(
                            leadAccent.copy(alpha = 0.16f),
                            glass.surfaceCardFillTop,
                            glass.surfaceCardFillBottom,
                            trailAccent.copy(alpha = 0.14f),
                        ),
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            glass.frostedIconTop.copy(alpha = 0.07f),
                            glass.surfaceCardFillTop,
                            glass.surfaceCardFillBottom,
                            glass.accentSecondary.copy(alpha = 0.06f),
                        ),
                    )
                }
            } else {
                if (accentHighlight) {
                    val accent = if (useSecondaryAccent) secondary else primary
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.11f),
                            surface.copy(alpha = 0.96f),
                            surface.copy(alpha = 0.98f),
                        ),
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            glass.surfaceCardFillTop,
                            glass.surfaceCardFillBottom,
                        ),
                    )
                }
            }
        }
    }

    /**
     * Featured dual-accent cyan-teal -> electric-blue frosted glass hero brush.
     */
    @Composable
    fun heroDualAccentBrush(): Brush {
        val glass = FasynqTheme.glass
        return remember(glass) {
            if (glass.isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        glass.glowCyan.copy(alpha = 0.18f),
                        glass.surfaceCardFillTop,
                        glass.accentSecondary.copy(alpha = 0.16f),
                        glass.glowIndigo.copy(alpha = 0.18f),
                    ),
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.96f),
                        glass.accentSecondary.copy(alpha = 0.10f),
                    ),
                )
            }
        }
    }

    /**
     * Signature luminous glass rim border matching the reference capsule:
     * cyan-aqua left/top specular highlight flowing into frosty silver-ice and electric blue-indigo.
     */
    @Composable
    fun cardBorder(
        highlighted: Boolean = false,
        useSecondaryAccent: Boolean = false,
    ): BorderStroke {
        val glass = FasynqTheme.glass
        return remember(glass, highlighted, useSecondaryAccent) {
            if (glass.isDark) {
                if (highlighted) {
                    val lead = if (useSecondaryAccent) glass.accentSecondary else glass.glowCyan
                    val trail = if (useSecondaryAccent) glass.glowCyan else glass.glowIndigo
                    BorderStroke(
                        width = StudioGrid.HairlineBorder,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lead.copy(alpha = 0.85f),
                                glass.frostedIconTop.copy(alpha = 0.55f),
                                glass.accentSecondary.copy(alpha = 0.55f),
                                trail.copy(alpha = 0.65f),
                            ),
                        ),
                    )
                } else {
                    BorderStroke(
                        width = StudioGrid.HairlineBorder,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                glass.frostedIconTop.copy(alpha = 0.30f),
                                glass.frostedIconMid.copy(alpha = 0.14f),
                                glass.accentSecondary.copy(alpha = 0.24f),
                            ),
                        ),
                    )
                }
            } else {
                val accent = if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary
                BorderStroke(
                    width = StudioGrid.HairlineBorder,
                    brush = Brush.linearGradient(
                        colors = if (highlighted) {
                            listOf(accent.copy(alpha = 0.55f), glass.accentSecondary.copy(alpha = 0.35f))
                        } else {
                            listOf(Color.White, glass.borderSubtle)
                        },
                    ),
                )
            }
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
                    width = 1.25.dp,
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
                    width = 1.25.dp,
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
