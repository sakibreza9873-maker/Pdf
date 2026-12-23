package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionRecord
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiParticleSpec(
    val angleDeg: Float,
    val speedRatio: Float,
    val sizeRatio: Float,
    val color: Color,
    val isRibbon: Boolean,
    val spinFactor: Float,
)

private val CelebrationPalette = listOf(
    Color(0xFF10B981), // Emerald
    Color(0xFF06B6D4), // Cyan
    Color(0xFFF59E0B), // Amber Gold
    Color(0xFF8B5CF6), // Royal Violet
    Color(0xFF14B8A6), // Fasynq Teal
    Color(0xFF3B82F6), // Electric Blue
)

/**
 * Multi-layer Lottie-style vector motion component that triggers immediately upon
 * a successful subscription payment verification.
 *
 * Combines:
 * 1. Spring-physics emerald badge scale-in
 * 2. Expanding concentric verification shockwaves
 * 3. Progressive vector path-traced checkmark stroke
 * 4. 24 radial confetti & star burst particles with gravity & rotation
 * 5. Continuous celebratory shimmer & orbiting sparkles
 */
@Composable
fun PaymentSuccessLottieAnimation(
    triggerKey: Any? = Unit,
    canvasSize: Dp = 128.dp,
    modifier: Modifier = Modifier,
) {
    val badgeScale = remember { Animatable(0.15f) }
    val checkProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val ringWaveProgress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        badgeScale.snapTo(0.15f)
        checkProgress.snapTo(0f)
        burstProgress.snapTo(0f)
        ringWaveProgress.snapTo(0f)

        coroutineScope {
            launch {
                badgeScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
            launch {
                ringWaveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                )
            }
            launch {
                checkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 520,
                        delayMillis = 160,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 1250,
                        delayMillis = 110,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lottie_payment_celebration")
    val continuousPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_halo",
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sparkle_orbit",
    )

    val particles = remember {
        List(24) { idx ->
            val baseAngle = (idx * 15f) + ((idx % 3) * 4f)
            val tier = idx % 3
            ConfettiParticleSpec(
                angleDeg = baseAngle,
                speedRatio = when (tier) {
                    0 -> 0.96f
                    1 -> 0.78f
                    else -> 0.62f
                },
                sizeRatio = when (tier) {
                    0 -> 0.055f
                    1 -> 0.044f
                    else -> 0.036f
                },
                color = CelebrationPalette[idx % CelebrationPalette.size],
                isRibbon = idx % 2 == 0,
                spinFactor = if (idx % 2 == 0) 240f else -200f,
            )
        }
    }

    Box(
        modifier = modifier
            .size(canvasSize)
            .semantics {
                contentDescription = "Payment Verified Celebration Animation"
            }
            .testTag("payment_success_lottie_animation"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val minDim = minOf(w, h)
            val badgeRadius = minDim * 0.28f * badgeScale.value

            // 1. Expanding verification shockwave rings
            val wave = ringWaveProgress.value
            if (wave > 0f && wave < 1f) {
                val outerWaveRadius = minDim * (0.26f + 0.23f * wave)
                val outerAlpha = (1f - wave).coerceIn(0f, 1f) * 0.55f
                drawCircle(
                    color = Color(0xFF10B981).copy(alpha = outerAlpha),
                    radius = outerWaveRadius,
                    center = center,
                    style = Stroke(width = minDim * 0.025f * (1f - wave * 0.5f)),
                )
                val secondWave = ((wave - 0.15f) / 0.85f).coerceIn(0f, 1f)
                if (secondWave > 0f) {
                    drawCircle(
                        color = Color(0xFF06B6D4).copy(alpha = (1f - secondWave) * 0.45f),
                        radius = minDim * (0.24f + 0.20f * secondWave),
                        center = center,
                        style = Stroke(width = minDim * 0.018f),
                    )
                }
            }

            // 2. Continuous ambient emerald-cyan halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.28f),
                        Color(0xFF06B6D4).copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.46f * continuousPulse,
                ),
                radius = minDim * 0.46f * continuousPulse,
                center = center,
            )

            // 3. Confetti & Ribbon particle burst (Lottie layer)
            val burst = burstProgress.value
            if (burst > 0.01f) {
                val fadeOut = if (burst < 0.7f) 1f else ((1f - burst) / 0.3f).coerceIn(0f, 1f)
                val maxTravel = minDim * 0.46f
                particles.forEach { spec ->
                    val rad = Math.toRadians(spec.angleDeg.toDouble())
                    val dist = maxTravel * spec.speedRatio * (1f - (1f - burst) * (1f - burst))
                    val gravityDrop = (burst * burst) * (minDim * 0.07f)
                    val px = center.x + (cos(rad).toFloat() * dist)
                    val py = center.y + (sin(rad).toFloat() * dist) + gravityDrop
                    val pSize = minDim * spec.sizeRatio * (0.6f + 0.4f * (1f - burst * 0.3f))

                    rotate(
                        degrees = burst * spec.spinFactor + spec.angleDeg,
                        pivot = Offset(px, py),
                    ) {
                        if (spec.isRibbon) {
                            drawRoundRect(
                                color = spec.color.copy(alpha = fadeOut),
                                topLeft = Offset(px - pSize * 0.8f, py - pSize * 0.35f),
                                size = Size(pSize * 1.6f, pSize * 0.7f),
                            )
                        } else {
                            drawCircle(
                                color = spec.color.copy(alpha = fadeOut),
                                radius = pSize * 0.55f,
                                center = Offset(px, py),
                            )
                        }
                    }
                }
            }

            // 4. Orbiting 4-point celebration sparkle stars
            val starOrbitRadius = minDim * 0.37f
            for (i in 0 until 4) {
                val angleRad = Math.toRadians((orbitAngle + i * 90f).toDouble())
                val sx = center.x + cos(angleRad).toFloat() * starOrbitRadius
                val sy = center.y + sin(angleRad).toFloat() * starOrbitRadius
                val starRadius = minDim * if (i % 2 == 0) 0.036f else 0.026f
                val starColor = if (i % 2 == 0) Color(0xFFF59E0B) else Color(0xFF06B6D4)
                val starPath = Path().apply {
                    moveTo(sx, sy - starRadius)
                    quadraticTo(sx, sy, sx + starRadius, sy)
                    quadraticTo(sx, sy, sx, sy + starRadius)
                    quadraticTo(sx, sy, sx - starRadius, sy)
                    quadraticTo(sx, sy, sx, sy - starRadius)
                    close()
                }
                drawPath(
                    path = starPath,
                    color = starColor.copy(alpha = 0.88f * badgeScale.value.coerceIn(0f, 1f)),
                )
            }

            // 5. Outer frosted emerald ring
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF34D399).copy(alpha = 0.32f),
                        Color(0xFF06B6D4).copy(alpha = 0.24f),
                    ),
                ),
                radius = badgeRadius * 1.18f,
                center = center,
            )

            // 6. Core verified gradient badge disc
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF10B981),
                        Color(0xFF059669),
                        Color(0xFF0D9488),
                    ),
                    start = Offset(center.x - badgeRadius, center.y - badgeRadius),
                    end = Offset(center.x + badgeRadius, center.y + badgeRadius),
                ),
                radius = badgeRadius,
                center = center,
            )

            // Glossy top-left highlight arc
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = badgeRadius * 0.88f,
                center = center,
                style = Stroke(width = minDim * 0.014f),
            )

            // 7. Progressive path-traced verification checkmark
            val checkVal = checkProgress.value.coerceIn(0f, 1f)
            if (checkVal > 0.01f) {
                val fullCheckPath = Path().apply {
                    moveTo(center.x - badgeRadius * 0.42f, center.y + badgeRadius * 0.02f)
                    lineTo(center.x - badgeRadius * 0.10f, center.y + badgeRadius * 0.34f)
                    lineTo(center.x + badgeRadius * 0.46f, center.y - badgeRadius * 0.28f)
                }
                val pathMeasure = PathMeasure()
                pathMeasure.setPath(fullCheckPath, false)
                val partialCheckPath = Path()
                pathMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = pathMeasure.length * checkVal,
                    destination = partialCheckPath,
                    startWithMoveTo = true,
                )
                drawPath(
                    path = partialCheckPath,
                    color = Color.White,
                    style = Stroke(
                        width = minDim * 0.055f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

/**
 * Inline celebratory banner on the Subscription Checkout screen that triggers immediately
 * upon a successful payment verification, displaying the Lottie celebration animation,
 * verified Subscription ID, assigned slot, and quick access to the full receipt.
 */
@Composable
fun PaymentVerifiedCelebrationBanner(
    subscription: SubscriptionRecord,
    slotLabel: String,
    onCopyId: (String) -> Unit,
    onViewReceipt: (SubscriptionRecord) -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val resolvedSubId = subscription.subscriptionId.ifBlank { subscription.id }
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("payment_verified_lottie_banner"),
        shape = StudioGrid.ShapeLg,
        highlighted = true,
        contentPadding = PaddingValues(StudioGrid.CardPadding),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            PaymentSuccessLottieAnimation(
                triggerKey = "${resolvedSubId}_${subscription.razorpayPaymentId}",
                canvasSize = 84.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF10B981).copy(alpha = 0.18f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "PAYMENT VERIFIED · $slotLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF10B981),
                        )
                    }
                }

                Text(
                    text = "${subscription.planName} Activated!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(StudioGrid.ShapeXs)
                        .clickable { onCopyId(resolvedSubId) },
                ) {
                    Text(
                        text = "ID: $resolvedSubId",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Subscription ID",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                }

                if (subscription.expiresAtMs > 0L) {
                    Text(
                        text = "Valid until ${SubscriptionBillingEngine.formatEpochDateTime(subscription.expiresAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dismiss_lottie_celebration_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss celebration banner",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            OutlinedButton(
                onClick = { onCopyId(resolvedSubId) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("copy_verified_sub_id_btn"),
                shape = StudioGrid.ShapeSm,
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Sub ID", style = MaterialTheme.typography.labelMedium)
            }
            Button(
                onClick = { onViewReceipt(subscription) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("open_verified_receipt_btn"),
                shape = StudioGrid.ShapeSm,
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Receipt & Details", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
