package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fasynq 2.0 Unified Motion System.
 * Calm, responsive, physics-tuned micro-interactions that respect system Reduced Motion settings.
 */
object FasynqMotion {
    const val ButtonPressMs: Int = 140
    const val IconTransitionMs: Int = 180
    const val SearchFocusMs: Int = 210
    const val CardTapMs: Int = 240
    const val CardEntranceMs: Int = 260
    const val BottomSheetMs: Int = 290
    const val TabTransitionMs: Int = 240
    const val SuccessAnimMs: Int = 440
    const val ThemeTransitionMs: Int = 300
    const val SkeletonShimmerMs: Int = 1200

    val EaseOut = FastOutSlowInEasing
}

@Composable
fun rememberReducedMotion(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale <= 0f
        }.getOrDefault(false)
    }
}

/**
 * Subtle tactile press-scale feedback (0.97f for buttons, 0.98f for cards) without
 * consuming touch events, so existing clickable / Surface(onClick = ...) behavior is untouched.
 */
fun Modifier.fasynqPressScale(
    targetScale: Float = 0.97f,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this
    val reducedMotion = rememberReducedMotion()
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) targetScale else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            tween(durationMillis = FasynqMotion.ButtonPressMs, easing = FasynqMotion.EaseOut)
        },
        label = "fasynq_press_scale",
    )

    this
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Press -> isPressed = true
                        PointerEventType.Release, PointerEventType.Exit -> isPressed = false
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Calm vertical fade-in entrance for cards and sections.
 */
fun Modifier.fasynqCardEntrance(
    delayMillis: Int = 0,
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) kotlinx.coroutines.delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = FasynqMotion.CardEntranceMs,
                easing = FasynqMotion.EaseOut,
            ),
        )
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 14.dp.toPx()
    }
}

/**
 * Smooth non-distracting skeleton shimmer brush (1000-1500ms loop).
 */
@Composable
fun rememberFasynqShimmerBrush(
    baseColor: Color,
    highlightColor: Color,
): Brush {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) {
        return Brush.linearGradient(listOf(baseColor, baseColor))
    }
    val transition = rememberInfiniteTransition(label = "fasynq_skeleton_shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = FasynqMotion.SkeletonShimmerMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fasynq_shimmer_offset",
    )
    return Brush.linearGradient(
        colors = listOf(
            baseColor,
            highlightColor,
            baseColor,
        ),
        start = Offset(translate - 400f, 0f),
        end = Offset(translate, 240f),
    )
}

/**
 * Lightweight 440ms vector success checkmark animation for file exports and tool completion.
 */
@Composable
fun FasynqAnimatedSuccessCheck(
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val reducedMotion = rememberReducedMotion()
    val ringProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val checkProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val animatedTint by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(FasynqMotion.IconTransitionMs),
        label = "success_check_tint",
    )

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            ringProgress.snapTo(1f)
            checkProgress.snapTo(1f)
        } else {
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = FasynqMotion.SuccessAnimMs - 140,
                    easing = FasynqMotion.EaseOut,
                ),
            )
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val strokeWidth = (this.size.minDimension * 0.09f).coerceAtLeast(2.5.dp.toPx())

        drawCircle(
            color = animatedTint.copy(alpha = 0.14f * ringProgress.value),
            radius = radius * ringProgress.value,
            center = center,
        )
        drawCircle(
            color = animatedTint.copy(alpha = 0.65f * ringProgress.value),
            radius = (radius - strokeWidth / 2f) * ringProgress.value,
            center = center,
            style = Stroke(width = strokeWidth * 0.7f),
        )

        val checkPath = Path().apply {
            moveTo(this@Canvas.size.width * 0.29f, this@Canvas.size.height * 0.52f)
            lineTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.67f)
            lineTo(this@Canvas.size.width * 0.72f, this@Canvas.size.height * 0.36f)
        }
        val pathMeasure = PathMeasure()
        pathMeasure.setPath(checkPath, false)
        val partialPath = Path()
        pathMeasure.getSegment(0f, pathMeasure.length * checkProgress.value, partialPath, true)

        drawPath(
            path = partialPath,
            color = animatedTint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

/**
 * Playful 60fps spring press modifier for Bento Editorial tiles, tool cards, and upload triggers.
 */
fun Modifier.fasynqBouncyLaunch(
    targetScale: Float = 0.94f,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this
    val reducedMotion = rememberReducedMotion()
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) targetScale else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "fasynq_bouncy_launch",
    )

    this
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Press -> isPressed = true
                        PointerEventType.Release, PointerEventType.Exit -> isPressed = false
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Cute 60fps playful orbital + pulsing ring animation for active tool processing states.
 */
@Composable
fun FasynqCuteProcessingOrbit(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) {
        Canvas(modifier = modifier.size(size)) {
            drawCircle(
                color = primaryColor.copy(alpha = 0.20f),
                radius = this.size.minDimension * 0.42f,
            )
            drawCircle(
                color = primaryColor,
                radius = this.size.minDimension * 0.16f,
            )
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "fasynq_cute_orbit")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_angle",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FasynqMotion.EaseOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbit_pulse",
    )

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val orbitRadius = this.size.minDimension * 0.34f
        drawCircle(
            color = primaryColor.copy(alpha = 0.14f),
            radius = orbitRadius * pulse,
            center = center,
        )
        drawCircle(
            color = primaryColor.copy(alpha = 0.32f),
            radius = orbitRadius,
            center = center,
            style = Stroke(width = 1.6.dp.toPx()),
        )
        drawCircle(
            color = secondaryColor,
            radius = (this.size.minDimension * 0.11f) * pulse,
            center = center,
        )

        val rad1 = Math.toRadians(angle.toDouble())
        val rad2 = Math.toRadians((angle + 120f).toDouble())
        val rad3 = Math.toRadians((angle + 240f).toDouble())
        val dotRadius = this.size.minDimension * 0.085f

        drawCircle(
            color = primaryColor,
            radius = dotRadius,
            center = Offset(
                x = center.x + (kotlin.math.cos(rad1) * orbitRadius).toFloat(),
                y = center.y + (kotlin.math.sin(rad1) * orbitRadius).toFloat(),
            ),
        )
        drawCircle(
            color = secondaryColor,
            radius = dotRadius * 0.88f,
            center = Offset(
                x = center.x + (kotlin.math.cos(rad2) * orbitRadius).toFloat(),
                y = center.y + (kotlin.math.sin(rad2) * orbitRadius).toFloat(),
            ),
        )
        drawCircle(
            color = Color(0xFFF59E0B),
            radius = dotRadius * 0.78f,
            center = Offset(
                x = center.x + (kotlin.math.cos(rad3) * orbitRadius).toFloat(),
                y = center.y + (kotlin.math.sin(rad3) * orbitRadius).toFloat(),
            ),
        )
    }
}

/**
 * Playful 60fps celebratory confetti-sparkle vector check for completed exports & tool outputs.
 */
@Composable
fun FasynqConfettiBurstCheck(
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val reducedMotion = rememberReducedMotion()
    val burst = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            burst.snapTo(1f)
        } else {
            burst.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
    }

    androidx.compose.foundation.layout.Box(
        modifier = modifier.size(size),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            if (!reducedMotion && burst.value in 0.05f..0.96f) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxR = this.size.minDimension * 0.48f
                val alpha = (1f - burst.value).coerceIn(0f, 1f)
                val colors = listOf(
                    accentColor,
                    secondaryColor,
                    Color(0xFFF59E0B),
                    Color(0xFF10B981),
                    Color(0xFF14B8A6),
                    accentColor,
                )
                for (i in 0 until 6) {
                    val deg = i * 60.0 + 15.0
                    val rad = Math.toRadians(deg)
                    val dist = maxR * (0.45f + 0.55f * burst.value)
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = alpha),
                        radius = (2.1.dp.toPx()) * (1f - burst.value * 0.35f),
                        center = Offset(
                            x = c.x + (kotlin.math.cos(rad) * dist).toFloat(),
                            y = c.y + (kotlin.math.sin(rad) * dist).toFloat(),
                        ),
                    )
                }
            }
        }
        FasynqAnimatedSuccessCheck(
            accentColor = accentColor,
            size = size * 0.84f,
        )
    }
}

/**
 * Cute 60fps floating gentle bob for upload / picker badges before and right after file selection.
 */
@Composable
fun FasynqPlayfulFloatBadge(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val infinite = rememberInfiniteTransition(label = "upload_float_bob")
    val floatY by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion || isSelected) 0f else -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = FasynqMotion.EaseOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "upload_float_y",
    )
    val popScale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "upload_pop_scale",
    )

    androidx.compose.foundation.layout.Box(
        modifier = modifier.graphicsLayer {
            translationY = floatY.dp.toPx()
            scaleX = popScale
            scaleY = popScale
        },
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        content()
    }
}

/**
 * Part 1 — App Opening (0.1s–0.5s):
 * Instant Ghost Bento Frame skeleton matching the Home layout geometry
 * (header, search bar, 3 chips, one 2:1 banner, 2-col Bento frames, and bottom bar ghost)
 * with a GPU-composited single shimmer sweep and zero layout shift.
 */
@Composable
fun GhostBentoFrameSkeleton(
    isDark: Boolean,
    primaryAccent: Color,
    surfaceColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val baseFill = if (isDark) surfaceColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f)
    val shimmerSweep = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            shimmerSweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FasynqMotion.EaseOut),
            )
        }
    }

    val highlight = primaryAccent.copy(alpha = if (isDark) 0.18f else 0.11f)
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(baseFill, highlight, baseFill),
        start = Offset(x = -300f + (shimmerSweep.value * 1100f), y = 0f),
        end = Offset(x = 120f + (shimmerSweep.value * 1100f), y = 260f),
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header row skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(shimmerBrush)
                        .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(shimmerBrush),
                    )
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(11.dp)
                            .clip(CircleShape)
                            .background(shimmerBrush),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
                    .border(1.dp, borderColor, CircleShape),
            )
        }

        // Search input skeleton (14dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmerBrush)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        )

        // 3 quick chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(shimmerBrush)
                        .border(1.dp, borderColor, CircleShape),
                )
            }
        }

        // One 2:1 promo banner frame (18-20dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(shimmerBrush)
                .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        )

        // 2-col Bento frames
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(126.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(shimmerBrush)
                            .border(1.dp, borderColor, RoundedCornerShape(18.dp)),
                    )
                }
            }
        }
    }
}
