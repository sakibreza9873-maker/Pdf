package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.sp
import com.example.data.model.MainTab
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.FrostedIceHighlight
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.FrostedIceShadow
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqPressScale
import com.example.ui.theme.rememberReducedMotion

/**
 * Renders vector glyphs in Fasynq 2.0's clean, crisp style without heavy glow clutter.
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
    val glass = com.example.ui.theme.FasynqTheme.glass
    val resolvedTint by animateColorAsState(
        targetValue = when {
            tintOverride != null -> tintOverride
            active && useSecondaryAccent -> glass.accentSecondary
            active -> glass.accentPrimary
            isDark -> glass.iconAccent
            else -> glass.frostedIconBottom
        },
        animationSpec = tween(durationMillis = FasynqMotion.IconTransitionMs),
        label = "fasynq_vector_icon_tint",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.fillMaxSize(),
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
    val glass = com.example.ui.theme.FasynqTheme.glass
    val primaryGlow = if (useSecondaryAccent) glass.accentSecondary else glass.glowCyan
    val secondaryGlow = if (useSecondaryAccent) glass.glowIndigo else glass.accentSecondary

    val bgBrush = if (isDark) {
        if (active) {
            Brush.linearGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = 0.28f),
                    glass.surfaceGlass.copy(alpha = 0.92f),
                    secondaryGlow.copy(alpha = 0.24f),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    glass.frostedIconTop.copy(alpha = 0.14f),
                    glass.surfaceBase.copy(alpha = 0.90f),
                    glass.frostedIconBottom.copy(alpha = 0.12f),
                ),
            )
        }
    } else {
        if (active) {
            Brush.linearGradient(
                colors = listOf(
                    (if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary).copy(alpha = 0.16f),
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
                (if (useSecondaryAccent) glass.accentSecondary else glass.accentPrimary).copy(alpha = if (active) 0.40f else 0.18f),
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
    val palette = SplashAuthColors.current
    val strokeColor = if (selected) palette.primary else palette.iconAccent.copy(alpha = if (isDark) 0.78f else 0.72f)
    val strokeBrush = Brush.linearGradient(listOf(strokeColor, strokeColor))

    Canvas(
        modifier = modifier.size(size),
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

            MainTab.STORE -> {
                // Clean architectural storefront awning + shop doorway for Fasynq Store
                val awning = Path().apply {
                    moveTo(w * 0.14f, h * 0.40f)
                    lineTo(w * 0.22f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.18f)
                    lineTo(w * 0.86f, h * 0.40f)
                    close()
                }
                drawPath(awning, brush = strokeBrush, style = stroke)
                val bodyRect = Rect(w * 0.20f, h * 0.40f, w * 0.80f, h * 0.84f)
                drawRoundRect(
                    brush = strokeBrush,
                    topLeft = bodyRect.topLeft,
                    size = bodyRect.size,
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                val doorRect = Rect(w * 0.40f, h * 0.56f, w * 0.60f, h * 0.84f)
                drawRect(
                    brush = strokeBrush,
                    topLeft = doorRect.topLeft,
                    size = doorRect.size,
                    style = stroke,
                )
            }

            MainTab.SUBSCRIPTION -> {
                // Crown / Star symbol for Subscription & Referrals
                val crownPath = Path().apply {
                    moveTo(w * 0.20f, h * 0.72f)
                    lineTo(w * 0.20f, h * 0.38f)
                    lineTo(w * 0.35f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.26f)
                    lineTo(w * 0.65f, h * 0.52f)
                    lineTo(w * 0.80f, h * 0.38f)
                    lineTo(w * 0.80f, h * 0.72f)
                    close()
                }
                drawPath(crownPath, brush = strokeBrush, style = stroke)
                val baseLine = Path().apply {
                    moveTo(w * 0.18f, h * 0.80f)
                    lineTo(w * 0.82f, h * 0.80f)
                }
                drawPath(baseLine, brush = strokeBrush, style = stroke)
            }

            MainTab.TOOLS -> {
                // Grid symbol for All Tools section
                val box1 = Rect(w * 0.18f, h * 0.18f, w * 0.44f, h * 0.44f)
                val box2 = Rect(w * 0.56f, h * 0.18f, w * 0.82f, h * 0.44f)
                val box3 = Rect(w * 0.18f, h * 0.56f, w * 0.44f, h * 0.82f)
                val box4 = Rect(w * 0.56f, h * 0.56f, w * 0.82f, h * 0.82f)
                drawRect(brush = strokeBrush, topLeft = box1.topLeft, size = box1.size, style = stroke)
                drawRect(brush = strokeBrush, topLeft = box2.topLeft, size = box2.size, style = stroke)
                drawRect(brush = strokeBrush, topLeft = box3.topLeft, size = box3.size, style = stroke)
                drawRect(brush = strokeBrush, topLeft = box4.topLeft, size = box4.size, style = stroke)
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
/**
 * Fasynq v3.5 Neo-Editorial Tactile Command Dock (Bottom Navigation Bar).
 * Replaces the old oval line-art capsule with a rectangular squircle Studio Command Deck:
 * - Active tab renders as a bold solid dual-tone gradient button with crisp white icon + label + top neon bar
 * - Inactive tabs render as tactile squircle keys with clear icon + label
 * - Strictly preserves 48dp+ touch targets, `navigationBarsPadding()`, and `nav_<tab>` testTags.
 */
@Composable
fun FasynqFloatingGlassBottomBar(
    selectedTab: MainTab,
    tabLabels: Map<MainTab, String>,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    visibleTabs: List<MainTab> = listOf(MainTab.HOME, MainTab.STORE, MainTab.TOOLS, MainTab.SUBSCRIPTION, MainTab.ACCOUNT),
) {
    val palette = SplashAuthColors.current
    val glass = FasynqTheme.glass
    val reducedMotion = rememberReducedMotion()
    val tabs = visibleTabs.ifEmpty { listOf(MainTab.HOME, MainTab.TOOLS, MainTab.ACCOUNT) }
    val selectedIndex = tabs.indexOf(selectedTab).takeIf { it >= 0 } ?: 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            shape = RoundedCornerShape(26.dp),
            color = palette.cardSurface.copy(alpha = if (glass.isAmoled) 0.96f else if (glass.isDark) 0.92f else 0.96f),
            border = BorderStroke(
                width = StudioGrid.HairlineBorder,
                color = if (glass.isAmoled) palette.outlineVariant else if (glass.isDark) glass.iconAccent.copy(alpha = 0.16f) else palette.primary.copy(alpha = 0.12f),
            ),
            shadowElevation = if (glass.isAmoled) 0.dp else if (glass.isDark) 6.dp else 10.dp,
            tonalElevation = 0.dp,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                val slotWidth = maxWidth / tabs.size.coerceAtLeast(1)
                val pillWidth = (slotWidth - 10.dp).coerceIn(48.dp, 64.dp)
                val targetPillX = (slotWidth * selectedIndex) + ((slotWidth - pillWidth) / 2f)
                val animatedPillX by animateDpAsState(
                    targetValue = targetPillX,
                    animationSpec = if (reducedMotion) {
                        tween(0)
                    } else {
                        spring(
                            dampingRatio = 0.74f,
                            stiffness = 260f,
                        )
                    },
                    label = "nav_elastic_pill_x",
                )

                // Sleek sliding active pill capsule behind the selected tab icon
                Box(
                    modifier = Modifier
                        .offset(x = animatedPillX, y = 3.dp)
                        .width(pillWidth)
                        .height(31.dp)
                        .clip(CircleShape)
                        .background(
                            if (glass.isDark) palette.primary.copy(alpha = 0.18f) else palette.secondaryContainer,
                        )
                        .border(
                            width = StudioGrid.HairlineBorder,
                            color = palette.primary.copy(alpha = if (glass.isDark) 0.34f else 0.18f),
                            shape = CircleShape,
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val isSelected = selectedTab == tab
                        val label = tabLabels[tab] ?: tab.name
                        val interactionSource = remember { MutableInteractionSource() }
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected && !reducedMotion) 1.12f else 1f,
                            animationSpec = if (reducedMotion) {
                                tween(0)
                            } else {
                                spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                )
                            },
                            label = "nav_icon_scale_${tab.name}",
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) palette.primary else palette.supportingText,
                            animationSpec = tween(durationMillis = if (reducedMotion) 0 else FasynqMotion.IconTransitionMs),
                            label = "nav_label_color_${tab.name}",
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .fasynqBouncyLaunch(targetScale = 0.94f)
                                .clip(RoundedCornerShape(16.dp))
                                .semantics {
                                    this.selected = isSelected
                                    this.contentDescription = label
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(
                                        bounded = true,
                                        color = palette.primary,
                                    ),
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) },
                                )
                                .testTag("nav_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(30.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                FasynqNavTabIcon(
                                    tab = tab,
                                    selected = isSelected,
                                    size = 21.dp,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = AccountType.LabelSm.copy(
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.sp,
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matching 2027 Bento Editorial Glass Navigation Rail for tablets & foldables (Expanded screens >= 680dp).
 */
@Composable
fun FasynqGlassNavRail(
    selectedTab: MainTab,
    tabLabels: Map<MainTab, String>,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    visibleTabs: List<MainTab> = listOf(MainTab.HOME, MainTab.STORE, MainTab.TOOLS, MainTab.SUBSCRIPTION, MainTab.ACCOUNT),
) {
    val palette = SplashAuthColors.current
    val glass = FasynqTheme.glass
    val reducedMotion = rememberReducedMotion()
    val tabs = visibleTabs.ifEmpty { listOf(MainTab.HOME, MainTab.TOOLS, MainTab.ACCOUNT) }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = StudioGrid.Space12, horizontal = StudioGrid.Space8)
            .width(88.dp),
        shape = RoundedCornerShape(26.dp),
        color = palette.cardSurface.copy(alpha = if (glass.isAmoled) 0.96f else if (glass.isDark) 0.92f else 0.96f),
        border = BorderStroke(
            width = StudioGrid.HairlineBorder,
            color = if (glass.isAmoled) palette.outlineVariant else if (glass.isDark) glass.iconAccent.copy(alpha = 0.16f) else palette.primary.copy(alpha = 0.12f),
        ),
        shadowElevation = if (glass.isAmoled) 0.dp else if (glass.isDark) 6.dp else 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = StudioGrid.Space16, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            tabs.forEach { tab ->
                val isSelected = selectedTab == tab
                val label = tabLabels[tab] ?: tab.name
                val interactionSource = remember { MutableInteractionSource() }
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected && !reducedMotion) 1.14f else 1f,
                    animationSpec = if (reducedMotion) {
                        tween(0)
                    } else {
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        )
                    },
                    label = "rail_icon_scale_${tab.name}",
                )
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) palette.secondaryContainer else Color.Transparent,
                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else FasynqMotion.TabTransitionMs),
                    label = "rail_pill_color_${tab.name}",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .fasynqBouncyLaunch(targetScale = 0.93f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = palette.primary),
                            role = Role.Tab,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(vertical = 8.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(pillColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        FasynqNavTabIcon(
                            tab = tab,
                            selected = isSelected,
                            size = 20.dp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        )
                    }
                    Text(
                        text = label,
                        style = AccountType.LabelSm.copy(letterSpacing = 0.15.sp),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) palette.primary else palette.supportingText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

