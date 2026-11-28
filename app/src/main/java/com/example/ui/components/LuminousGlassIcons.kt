package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.MainTab
import com.example.ui.theme.FrostedIceHighlight
import com.example.ui.theme.FrostedIceMid
import com.example.ui.theme.FrostedIceShadow
import com.example.ui.theme.GlassNavCapsuleMid
import com.example.ui.theme.GlassNavCapsuleRight
import com.example.ui.theme.GlassNavCapsuleTop
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioBlueLight
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.StudioTealLight
import com.example.ui.theme.VibrantTeal

/**
 * Renders any vector glyph in Fasynq's unified Glass & Glow vector style:
 * - Active / featured: luminous cyan-teal (#22F3E4 / #14B8A6) to electric-blue (#3B82F6)
 *   gradient fill with subtle ambient glow.
 * - Inactive / standard: crisp frosted light-ice to silver-blue glass gradient with specular top sheen.
 */
@Composable
fun LuminousVectorIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    active: Boolean = false,
    useSecondaryAccent: Boolean = false,
    tintOverride: Color? = null,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val brush = when {
        tintOverride != null -> Brush.verticalGradient(listOf(tintOverride, tintOverride.copy(alpha = 0.85f)))
        active && isDark -> if (useSecondaryAccent) {
            Brush.linearGradient(listOf(StudioBlue, LuminousCyan, LuminousIndigo))
        } else {
            Brush.linearGradient(listOf(LuminousCyan, VibrantTeal, StudioBlue))
        }
        active -> if (useSecondaryAccent) {
            Brush.linearGradient(listOf(StudioBlueLight, StudioTealLight))
        } else {
            Brush.linearGradient(listOf(StudioTealLight, StudioBlueLight))
        }
        else -> StudioGlass.frostedIconGradientBrush()
    }
    val glowColor = when {
        tintOverride != null -> tintOverride
        useSecondaryAccent -> StudioBlue
        else -> LuminousCyan
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (active && isDark) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor.copy(alpha = 0.28f), Color.Transparent),
                                radius = this.size.maxDimension * 0.92f,
                            ),
                            radius = this.size.maxDimension * 0.92f,
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
                    }
                },
        )
    }
}

/**
 * Cohesive translucent glass icon container (strictly snapped to 32dp / 40dp / 48dp StudioGrid)
 * pairing frosted specular glass framing with [LuminousVectorIcon].
 */
@Composable
fun LuminousGlassIconBadge(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    boxSize: Dp = StudioGrid.IconBoxMd,
    iconSize: Dp = if (boxSize >= StudioGrid.IconBoxLg) 24.dp else if (boxSize >= StudioGrid.IconBoxMd) 20.dp else 18.dp,
    shape: RoundedCornerShape = if (boxSize >= StudioGrid.IconBoxMd) StudioGrid.ShapeSm else StudioGrid.ShapeXs,
    active: Boolean = true,
    useSecondaryAccent: Boolean = false,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val primaryGlow = if (useSecondaryAccent) StudioBlue else LuminousCyan
    val secondaryGlow = if (useSecondaryAccent) LuminousIndigo else StudioBlue

    val bgBrush = if (isDark) {
        if (active) {
            Brush.linearGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = 0.24f),
                    Color(0xD9101E34),
                    secondaryGlow.copy(alpha = 0.22f),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    FrostedIceHighlight.copy(alpha = 0.14f),
                    Color(0xCC111C2F),
                    FrostedIceShadow.copy(alpha = 0.10f),
                ),
            )
        }
    } else {
        if (active) {
            Brush.linearGradient(
                colors = listOf(
                    (if (useSecondaryAccent) StudioBlueLight else StudioTealLight).copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.94f),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    MaterialTheme.colorScheme.surfaceVariant,
                ),
            )
        }
    }

    val borderBrush = if (isDark) {
        if (active) {
            Brush.linearGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = 0.78f),
                    FrostedIceHighlight.copy(alpha = 0.48f),
                    secondaryGlow.copy(alpha = 0.65f),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    FrostedIceHighlight.copy(alpha = 0.36f),
                    FrostedIceShadow.copy(alpha = 0.18f),
                ),
            )
        }
    } else {
        Brush.linearGradient(
            colors = listOf(
                (if (useSecondaryAccent) StudioBlueLight else StudioTealLight).copy(alpha = if (active) 0.40f else 0.18f),
                MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(bgBrush)
            .border(StudioGrid.HairlineBorder, borderBrush, shape)
            .drawBehind {
                // Crisp subtle glossy top-edge specular reflection
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            FrostedIceHighlight.copy(alpha = if (isDark) 0.42f else 0.70f),
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(size.width * 0.15f, 1.5f),
                    end = Offset(size.width * 0.85f, 1.5f),
                    strokeWidth = 1.5f,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        LuminousVectorIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            size = iconSize,
            active = active,
            useSecondaryAccent = useSecondaryAccent,
        )
    }
}

/**
 * Custom Canvas Vector Navigation Icons directly matching the reference design:
 * - Home: Layered document + stylized mountain/sun frame + 3 left speed streaks
 * - PDF: Frosted rounded folded-corner document with crisp centered "PDF" lettering
 * - Image: Frosted double-bevel photo frame with twin mountain peaks & sun circle
 * - Account: Frosted circular avatar frame with head, shoulders & subtle emblem
 */
@Composable
fun FasynqNavTabIcon(
    tab: MainTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val strokeBrush = when {
        selected && isDark -> Brush.linearGradient(listOf(LuminousCyan, VibrantTeal, StudioBlue))
        selected -> Brush.linearGradient(listOf(StudioTealLight, StudioBlueLight))
        else -> StudioGlass.frostedIconGradientBrush()
    }
    val textArgb = when {
        selected && isDark -> LuminousCyan.toArgb()
        selected -> StudioTealLight.toArgb()
        isDark -> FrostedIceHighlight.toArgb()
        else -> Color(0xFF334155).toArgb()
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (selected && isDark) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LuminousCyan.copy(alpha = 0.28f),
                                    StudioBlue.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                radius = this.size.maxDimension * 0.95f,
                            ),
                            radius = this.size.maxDimension * 0.95f,
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.082f).coerceAtLeast(2.2f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            MainTab.HOME -> {
                // 3 sleek speed/motion lines on the left
                drawLine(
                    brush = strokeBrush,
                    start = Offset(w * 0.09f, h * 0.37f),
                    end = Offset(w * 0.28f, h * 0.37f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    brush = strokeBrush,
                    start = Offset(w * 0.05f, h * 0.50f),
                    end = Offset(w * 0.23f, h * 0.50f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    brush = strokeBrush,
                    start = Offset(w * 0.13f, h * 0.63f),
                    end = Offset(w * 0.24f, h * 0.63f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
                // Top folded document contour behind the photo card
                val docTopPath = Path().apply {
                    moveTo(w * 0.30f, h * 0.27f)
                    lineTo(w * 0.30f, h * 0.16f)
                    quadraticTo(w * 0.30f, h * 0.09f, w * 0.38f, h * 0.09f)
                    lineTo(w * 0.66f, h * 0.09f)
                    lineTo(w * 0.86f, h * 0.28f)
                    lineTo(w * 0.86f, h * 0.40f)
                }
                drawPath(docTopPath, brush = strokeBrush, style = stroke)
                // Document fold crease
                val foldPath = Path().apply {
                    moveTo(w * 0.65f, h * 0.10f)
                    lineTo(w * 0.65f, h * 0.27f)
                    lineTo(w * 0.85f, h * 0.27f)
                }
                drawPath(foldPath, brush = strokeBrush, style = stroke)

                // Foreground rounded photo card with mountain + sun
                val frameRect = Rect(w * 0.28f, h * 0.42f, w * 0.90f, h * 0.90f)
                drawRoundRect(
                    brush = strokeBrush,
                    topLeft = frameRect.topLeft,
                    size = frameRect.size,
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke,
                )
                val peaks = Path().apply {
                    moveTo(w * 0.34f, h * 0.82f)
                    lineTo(w * 0.51f, h * 0.60f)
                    lineTo(w * 0.64f, h * 0.74f)
                    lineTo(w * 0.73f, h * 0.65f)
                    lineTo(w * 0.84f, h * 0.82f)
                }
                drawPath(peaks, brush = strokeBrush, style = stroke)
                drawCircle(
                    brush = strokeBrush,
                    radius = w * 0.055f,
                    center = Offset(w * 0.75f, h * 0.55f),
                )
            }

            MainTab.PDF -> {
                // Rounded glass document with folded corner + crisp centered "PDF" text
                val docPath = Path().apply {
                    moveTo(w * 0.24f, h * 0.10f)
                    lineTo(w * 0.62f, h * 0.10f)
                    lineTo(w * 0.84f, h * 0.31f)
                    lineTo(w * 0.84f, h * 0.82f)
                    quadraticTo(w * 0.84f, h * 0.90f, w * 0.75f, h * 0.90f)
                    lineTo(w * 0.24f, h * 0.90f)
                    quadraticTo(w * 0.16f, h * 0.90f, w * 0.16f, h * 0.82f)
                    lineTo(w * 0.16f, h * 0.18f)
                    quadraticTo(w * 0.16f, h * 0.10f, w * 0.24f, h * 0.10f)
                    close()
                }
                // Subtle frosted interior sheen
                drawPath(
                    path = docPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FrostedIceHighlight.copy(alpha = if (isDark) 0.12f else 0.20f),
                            Color.Transparent,
                        ),
                    ),
                )
                drawPath(docPath, brush = strokeBrush, style = stroke)
                val fold = Path().apply {
                    moveTo(w * 0.61f, h * 0.11f)
                    lineTo(w * 0.61f, h * 0.31f)
                    lineTo(w * 0.83f, h * 0.31f)
                }
                drawPath(fold, brush = strokeBrush, style = stroke)

                val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = textArgb
                    textSize = w * 0.27f
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                }
                drawContext.canvas.nativeCanvas.drawText("PDF", w * 0.50f, h * 0.67f, textPaint)
            }

            MainTab.IMAGE -> {
                // Sleek glass photo frame with twin peaks & sun dot
                val inset = w * 0.12f
                val corner = w * 0.14f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FrostedIceHighlight.copy(alpha = if (isDark) 0.11f else 0.18f),
                            Color.Transparent,
                        ),
                    ),
                    topLeft = Offset(inset, inset * 1.15f),
                    size = Size(w - inset * 2f, h - inset * 2.3f),
                    cornerRadius = CornerRadius(corner, corner),
                )
                drawRoundRect(
                    brush = strokeBrush,
                    topLeft = Offset(inset, inset * 1.15f),
                    size = Size(w - inset * 2f, h - inset * 2.3f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = stroke,
                )
                val mountainPath = Path().apply {
                    moveTo(w * 0.21f, h * 0.77f)
                    lineTo(w * 0.42f, h * 0.48f)
                    lineTo(w * 0.58f, h * 0.66f)
                    lineTo(w * 0.68f, h * 0.56f)
                    lineTo(w * 0.80f, h * 0.77f)
                    close()
                }
                drawPath(mountainPath, brush = strokeBrush)
                drawCircle(
                    brush = strokeBrush,
                    radius = w * 0.082f,
                    center = Offset(w * 0.69f, h * 0.34f),
                )
            }

            MainTab.ACCOUNT -> {
                // Circular frosted avatar ring + sculpted head & shoulders + subtle center emblem
                val radius = w * 0.40f
                val center = Offset(w * 0.50f, h * 0.50f)
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FrostedIceHighlight.copy(alpha = if (isDark) 0.11f else 0.18f),
                            Color.Transparent,
                        ),
                    ),
                    radius = radius,
                    center = center,
                )
                drawCircle(
                    brush = strokeBrush,
                    radius = radius,
                    center = center,
                    style = stroke,
                )
                // Head
                drawCircle(
                    brush = strokeBrush,
                    radius = w * 0.135f,
                    center = Offset(w * 0.50f, h * 0.38f),
                )
                // Shoulders arc filled softly
                val shoulders = Path().apply {
                    moveTo(w * 0.24f, h * 0.79f)
                    cubicTo(w * 0.28f, h * 0.58f, w * 0.72f, h * 0.58f, w * 0.76f, h * 0.79f)
                    quadraticTo(w * 0.50f, h * 0.92f, w * 0.24f, h * 0.79f)
                    close()
                }
                drawPath(shoulders, brush = strokeBrush)
            }
        }
    }
}

/**
 * Floating translucent luminous glass 4-tab Bottom Navigation Bar directly matching the
 * reference design (`1000075717.png`):
 * - Translucent frosted pill capsule with cyan-ice-indigo perimeter glow & diagonal sheen
 * - Active glowing aqua-to-electric-blue pill around selected tab icon + cyan active label
 *   + luminous cyan horizontal underline indicator
 * - Strict 48dp+ touch targets & mandatory `navigationBarsPadding()`
 */
@Composable
fun FasynqFloatingGlassBottomBar(
    selectedTab: MainTab,
    tabLabels: Map<MainTab, String>,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val tabs = listOf(MainTab.HOME, MainTab.PDF, MainTab.IMAGE, MainTab.ACCOUNT)
    val capsuleShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space8),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .height(74.dp)
                .drawBehind {
                    if (isDark) {
                        // Subtle bottom-left cyan + bottom-right indigo outer ambient glow under the capsule
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(LuminousCyan.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.14f, size.height * 0.55f),
                                radius = size.height * 1.15f,
                            ),
                            radius = size.height * 1.15f,
                            center = Offset(size.width * 0.14f, size.height * 0.55f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(LuminousIndigo.copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.55f),
                                radius = size.height * 1.15f,
                            ),
                            radius = size.height * 1.15f,
                            center = Offset(size.width * 0.88f, size.height * 0.55f),
                        )
                    }
                },
            shape = capsuleShape,
            color = StudioGlass.navBarContainerColor(),
            border = StudioGlass.floatingCapsuleBorder(),
            shadowElevation = if (isDark) 12.dp else 6.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = if (isDark) {
                            Brush.horizontalGradient(
                                colors = listOf(
                                    GlassNavCapsuleTop,
                                    GlassNavCapsuleMid,
                                    GlassNavCapsuleRight,
                                ),
                            )
                        } else {
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF5FFFFFF),
                                    Color(0xF5F4F8FD),
                                    Color(0xF5EEF5FF),
                                ),
                            )
                        },
                    )
                    .drawBehind {
                        // Diagonal glossy glass reflection across the capsule surface
                        val sheen = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width * 0.76f, 0f)
                            lineTo(size.width * 0.42f, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(
                            path = sheen,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    FrostedIceHighlight.copy(alpha = if (isDark) 0.08f else 0.45f),
                                    Color.Transparent,
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width * 0.55f, size.height),
                            ),
                        )
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val isSelected = selectedTab == tab
                        val label = tabLabels[tab] ?: tab.name
                        val labelColor by animateColorAsState(
                            targetValue = when {
                                isSelected && isDark -> LuminousCyan
                                isSelected -> StudioTealLight
                                isDark -> FrostedIceMid.copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "nav_label_color_${tab.name}",
                        )
                        val indicatorAlpha by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav_indicator_alpha_${tab.name}",
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .semantics {
                                    this.selected = isSelected
                                    this.contentDescription = label
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(
                                        bounded = true,
                                        color = if (isDark) LuminousCyan else StudioTealLight,
                                    ),
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) },
                                )
                                .testTag("nav_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            // Active glowing translucent pill around the icon (matches 1000075717.png)
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .background(
                                                    brush = if (isDark) {
                                                        Brush.horizontalGradient(
                                                            colors = listOf(
                                                                VibrantTeal.copy(alpha = 0.34f),
                                                                StudioBlue.copy(alpha = 0.34f),
                                                            ),
                                                        )
                                                    } else {
                                                        Brush.horizontalGradient(
                                                            colors = listOf(
                                                                StudioTealLight.copy(alpha = 0.16f),
                                                                StudioBlueLight.copy(alpha = 0.16f),
                                                            ),
                                                        )
                                                    },
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    brush = Brush.horizontalGradient(
                                                        colors = if (isDark) {
                                                            listOf(
                                                                LuminousCyan.copy(alpha = 0.72f),
                                                                StudioBlue.copy(alpha = 0.65f),
                                                            )
                                                        } else {
                                                            listOf(
                                                                StudioTealLight.copy(alpha = 0.45f),
                                                                StudioBlueLight.copy(alpha = 0.40f),
                                                            )
                                                        },
                                                    ),
                                                    shape = RoundedCornerShape(18.dp),
                                                )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                FasynqNavTabIcon(
                                    tab = tab,
                                    selected = isSelected,
                                    size = 24.dp,
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            // Crisp luminous cyan active underline pill indicator
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) {
                                            (if (isDark) LuminousCyan else StudioTealLight).copy(alpha = indicatorAlpha)
                                        } else {
                                            Color.Transparent
                                        },
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matching luminous glass side Navigation Rail for tablets & foldables (Expanded screens >= 680dp).
 */
@Composable
fun FasynqGlassNavRail(
    selectedTab: MainTab,
    tabLabels: Map<MainTab, String>,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val tabs = listOf(MainTab.HOME, MainTab.PDF, MainTab.IMAGE, MainTab.ACCOUNT)

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = StudioGrid.Space12, horizontal = StudioGrid.Space8)
            .width(84.dp),
        shape = RoundedCornerShape(28.dp),
        color = StudioGlass.navBarContainerColor(),
        border = StudioGlass.floatingCapsuleBorder(),
        shadowElevation = if (isDark) 10.dp else 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (isDark) {
                        Brush.verticalGradient(
                            colors = listOf(GlassNavCapsuleTop, GlassNavCapsuleMid, GlassNavCapsuleRight),
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F6FD)))
                    },
                )
                .padding(vertical = StudioGrid.Space16, horizontal = StudioGrid.Space4),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            tabs.forEach { tab ->
                val isSelected = selectedTab == tab
                val label = tabLabels[tab] ?: tab.name
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Tab,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(vertical = StudioGrid.Space8)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    VibrantTeal.copy(alpha = if (isDark) 0.34f else 0.16f),
                                                    StudioBlue.copy(alpha = if (isDark) 0.34f else 0.16f),
                                                ),
                                            ),
                                        )
                                        .border(
                                            1.dp,
                                            Brush.horizontalGradient(
                                                listOf(
                                                    (if (isDark) LuminousCyan else StudioTealLight).copy(alpha = 0.65f),
                                                    StudioBlue.copy(alpha = 0.55f),
                                                ),
                                            ),
                                            RoundedCornerShape(18.dp),
                                        )
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        FasynqNavTabIcon(tab = tab, selected = isSelected, size = 24.dp)
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected && isDark -> LuminousCyan
                            isSelected -> StudioTealLight
                            isDark -> FrostedIceMid
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
