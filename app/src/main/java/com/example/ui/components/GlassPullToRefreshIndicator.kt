package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.theme.FasynqTheme
import com.example.ui.theme.StudioGrid

/**
 * Custom glassmorphic Pull-to-Refresh indicator styled to match Fasynq's translucent
 * dark-teal & luminous cyan/electric-blue glass aesthetic (#0B0F17, #131A26, #14B8A6, #3B82F6).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassPullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    isHindi: Boolean = false,
    threshold: Dp = PullToRefreshDefaults.PositionalThreshold,
    modifier: Modifier = Modifier,
) {
    val glass = FasynqTheme.glass
    val haptics = LocalHapticFeedbackManager.current
    val density = LocalDensity.current

    val rawFraction = state.distanceFraction.coerceAtLeast(0f)
    val clampedProgress = rawFraction.coerceIn(0f, 1f)
    val thresholdReached = rawFraction >= 1f

    // Subtle tactile confirmation when crossing the release-to-refresh threshold
    var wasThresholdReached by remember { mutableStateOf(false) }
    LaunchedEffect(thresholdReached, isRefreshing) {
        if (thresholdReached && !wasThresholdReached && !isRefreshing) {
            haptics.performLightTick()
        }
        wasThresholdReached = thresholdReached
    }

    val isVisible = isRefreshing || rawFraction > 0.02f
    val visibilityAlpha by animateFloatAsState(
        targetValue = if (isVisible) {
            if (isRefreshing) 1f else (rawFraction * 1.45f).coerceIn(0f, 1f)
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 120),
        label = "glass_ptr_alpha",
    )
    val scaleFactor by animateFloatAsState(
        targetValue = when {
            isRefreshing -> 1f
            thresholdReached -> 1.04f
            isVisible -> 0.84f + (0.16f * clampedProgress)
            else -> 0.78f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "glass_ptr_scale",
    )

    val maxTranslationPx = with(density) { (threshold * 0.92f).toPx() }
    val restingRefreshingPx = with(density) { 18.dp.toPx() }
    val hiddenOffsetPx = with(density) { (-56).dp.toPx() }

    val targetTranslationY = when {
        isRefreshing -> restingRefreshingPx
        isVisible -> hiddenOffsetPx + (maxTranslationPx - hiddenOffsetPx) * (rawFraction.coerceAtMost(1.25f) / 1.15f)
        else -> hiddenOffsetPx
    }

    val infiniteTransition = rememberInfiniteTransition(label = "glass_ptr_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glass_ptr_orbit_angle",
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glass_ptr_pulse_glow",
    )

    val highlighted = isRefreshing || thresholdReached
    val statusText = when {
        isRefreshing -> if (isHindi) "रिफ्रेश हो रहा है" else "Refreshing"
        thresholdReached -> if (isHindi) "छोड़ें" else "Release"
        else -> if (isHindi) "नीचे खींचें" else "Pull to refresh"
    }

    if (visibilityAlpha > 0.01f) {
        Box(
            modifier = modifier
                .graphicsLayer {
                    translationY = targetTranslationY
                    alpha = visibilityAlpha
                    scaleX = scaleFactor
                    scaleY = scaleFactor
                }
                .semantics {
                    contentDescription = statusText
                }
                .testTag("home_glass_refresh_indicator"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = GlassCardDefaults.borderGlow(
                    highlighted = highlighted,
                    borderWidth = if (highlighted) 1.25.dp else StudioGrid.HairlineBorder,
                ),
                shadowElevation = if (glass.isDark) 8.dp else 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            brush = GlassCardDefaults.backgroundBrush(highlighted = highlighted),
                            shape = CircleShape,
                        )
                        .drawBehind {
                            // Ambient luminous cyan-teal glow behind the orb during pull & refresh
                            val glowAlpha = if (isRefreshing) {
                                if (glass.isDark) pulseGlow else 0.14f
                            } else {
                                (if (glass.isDark) 0.20f else 0.09f) * clampedProgress
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glass.glowCyan.copy(alpha = glowAlpha),
                                        glass.accentSecondary.copy(alpha = glowAlpha * 0.45f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.height * 0.55f, size.height * 0.5f),
                                    radius = size.width * 0.65f,
                                ),
                                radius = size.width * 0.65f,
                                center = Offset(size.height * 0.55f, size.height * 0.5f),
                            )
                            // Crisp top glass specular sheen
                            val sheenColor = if (glass.isDark) {
                                glass.frostedIconTop.copy(alpha = if (highlighted) 0.42f else 0.24f)
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            }
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, sheenColor, Color.Transparent),
                                ),
                                topLeft = Offset(size.width * 0.12f, 0f),
                                size = Size(size.width * 0.76f, 1.dp.toPx()),
                            )
                        }
                        .padding(
                            start = StudioGrid.Space12,
                            end = StudioGrid.Space16,
                            top = StudioGrid.Space8,
                            bottom = StudioGrid.Space8,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    // Luminous orbital arc + centered refresh emblem
                    Box(
                        modifier = Modifier.size(26.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val trackColor = if (glass.isDark) {
                            glass.frostedIconTop.copy(alpha = 0.18f)
                        } else {
                            glass.borderSubtle.copy(alpha = 0.5f)
                        }
                        val arcColors = listOf(
                            glass.glowCyan,
                            glass.accentPrimary,
                            glass.accentSecondary,
                            glass.glowCyan.copy(alpha = 0.15f),
                        )

                        Canvas(modifier = Modifier.size(26.dp)) {
                            val strokePx = 2.4.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            val arcTopLeft = Offset(inset, inset)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx),
                            )

                            val rotationDegrees = if (isRefreshing) spinAngle else clampedProgress * 220f
                            val sweep = if (isRefreshing) 265f else (clampedProgress * 300f).coerceAtLeast(24f)

                            rotate(degrees = rotationDegrees) {
                                drawArc(
                                    brush = Brush.sweepGradient(colors = arcColors),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }
                        }

                        LuminousVectorIcon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            size = 14.dp,
                            active = highlighted,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = if (isRefreshing) spinAngle else clampedProgress * 180f
                            },
                        )
                    }

                    AnimatedContent(
                        targetState = statusText,
                        transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
                        label = "glass_ptr_label",
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (highlighted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
