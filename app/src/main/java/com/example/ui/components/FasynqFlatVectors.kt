package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.sin

private object FlatVectorTokens {
    val NavyDeep = Color(0xFF0B1220)
    val NavyCard = Color(0xFF121D30)
    val NavyLayer = Color(0xFF19273E)
    val Teal = Color(0xFF14B8A6)
    val Cyan = Color(0xFF22D3EE)
    val IceMint = Color(0xFFB2DBD4)
    val Blue = Color(0xFF3B82F6)
    val SoftBlueInk = Color(0xFF8ABCD1)
}

@Composable
private fun rememberFlatVectorFloatPhase(enabled: Boolean = true, durationMillis: Int = 2600): Float {
    val reducedMotion = rememberReducedMotion()
    if (!enabled || reducedMotion) return 0f
    val transition = rememberInfiniteTransition(label = "flat_vector_motion")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flat_vector_phase",
    ).value
}

private fun DrawScope.drawVectorBackdropGrid(
    accent: Color = FlatVectorTokens.Teal,
    secondary: Color = FlatVectorTokens.Blue,
) {
    val w = size.width
    val h = size.height
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.22f), secondary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(w * 0.56f, h * 0.45f),
            radius = maxOf(w, h) * 0.72f,
        ),
        radius = maxOf(w, h) * 0.72f,
        center = Offset(w * 0.56f, h * 0.45f),
    )
    val step = 14.dp.toPx()
    val dotR = 0.9.dp.toPx()
    var x = step * 0.7f
    while (x < w - 4f) {
        var y = step * 0.7f
        while (y < h - 4f) {
            drawCircle(FlatVectorTokens.IceMint.copy(alpha = 0.07f), dotR, Offset(x, y))
            y += step
        }
        x += step
    }
}

@Composable
private fun FlatVectorStageShell(
    accent: Color = FlatVectorTokens.Teal,
    modifier: Modifier = Modifier,
    content: DrawScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = StudioGrid.ShapeMd,
        color = FlatVectorTokens.NavyDeep,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(FlatVectorTokens.NavyDeep, FlatVectorTokens.NavyCard),
                    ),
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize(), onDraw = content)
        }
    }
}

/**
 * Hero flat vector illustration for Pro Pass / Subscription screens:
 * Crisp layered shield pass, dual slot bars, and diamond crown vectors.
 */
@Composable
fun FasynqProPassVectorIllustration(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val phase = rememberFlatVectorFloatPhase(enabled = animated, durationMillis = 2800)
    FlatVectorStageShell(accent = FlatVectorTokens.Teal, modifier = modifier) {
        drawVectorBackdropGrid(FlatVectorTokens.Teal, FlatVectorTokens.Blue)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val lift = sin(phase * PI.toFloat()) * 2.dp.toPx()

        // Back card (Slot 2 / Backup layer)
        val cardW = w * 0.62f
        val cardH = h * 0.56f
        val cLeft = cx - cardW / 2f
        val cTop = cy - cardH / 2f - lift * 0.4f
        drawRoundRect(
            color = FlatVectorTokens.NavyLayer,
            topLeft = Offset(cLeft + 8.dp.toPx(), cTop - 5.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.Blue.copy(alpha = 0.55f),
            topLeft = Offset(cLeft + 8.dp.toPx(), cTop - 5.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx()),
        )

        // Front Pro Pass card
        drawRoundRect(
            color = FlatVectorTokens.NavyCard,
            topLeft = Offset(cLeft, cTop + 3.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.Teal,
            topLeft = Offset(cLeft, cTop + 3.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()),
        )

        // Crown / Diamond emblem
        val crownCx = cLeft + cardW * 0.25f
        val crownCy = cTop + 3.dp.toPx() + cardH * 0.36f
        val cr = minOf(cardW, cardH) * 0.22f
        val diamond = Path().apply {
            moveTo(crownCx, crownCy - cr)
            lineTo(crownCx + cr, crownCy)
            lineTo(crownCx, crownCy + cr)
            lineTo(crownCx - cr, crownCy)
            close()
        }
        drawPath(diamond, FlatVectorTokens.Cyan)

        // Verified Pro bars
        val lineX = cLeft + cardW * 0.44f
        val lineEnd = cLeft + cardW * 0.86f
        drawLine(
            color = FlatVectorTokens.IceMint,
            start = Offset(lineX, crownCy - 4.dp.toPx()),
            end = Offset(lineEnd, crownCy - 4.dp.toPx()),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = FlatVectorTokens.Teal,
            start = Offset(lineX, crownCy + 5.dp.toPx()),
            end = Offset(lineEnd - cardW * 0.14f, crownCy + 5.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Bottom progress bar inside card
        val barTop = cTop + 3.dp.toPx() + cardH * 0.72f
        val barW = cardW * 0.74f
        drawRoundRect(
            color = FlatVectorTokens.NavyLayer,
            topLeft = Offset(cLeft + cardW * 0.13f, barTop),
            size = Size(barW, 4.5.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.Teal,
            topLeft = Offset(cLeft + cardW * 0.13f, barTop),
            size = Size(barW * 0.76f, 4.5.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
    }
}

/**
 * Store hero & digital library flat vector illustration:
 * Stylized e-book/course cards + play node + crisp teal bookmark ribbon.
 */
@Composable
fun FasynqStoreHeroVectorIllustration(
    modifier: Modifier = Modifier,
    animated: Boolean = false,
) {
    val phase = rememberFlatVectorFloatPhase(enabled = animated, durationMillis = 3000)
    FlatVectorStageShell(accent = FlatVectorTokens.Blue, modifier = modifier) {
        drawVectorBackdropGrid(FlatVectorTokens.Blue, FlatVectorTokens.Teal)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val floatY = sin(phase * PI.toFloat()) * 2.dp.toPx()

        val bookW = w * 0.36f
        val bookH = h * 0.62f
        // Left e-book tile
        drawRoundRect(
            color = FlatVectorTokens.NavyLayer,
            topLeft = Offset(cx - bookW - 4.dp.toPx(), cy - bookH / 2f + floatY),
            size = Size(bookW, bookH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.Teal,
            topLeft = Offset(cx - bookW - 4.dp.toPx(), cy - bookH / 2f + floatY),
            size = Size(bookW, bookH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        for (i in 0..2) {
            val ly = cy - bookH / 2f + floatY + bookH * (0.30f + i * 0.18f)
            drawLine(
                color = if (i == 0) FlatVectorTokens.IceMint else FlatVectorTokens.SoftBlueInk.copy(alpha = 0.65f),
                start = Offset(cx - bookW + 4.dp.toPx(), ly),
                end = Offset(cx - 10.dp.toPx(), ly),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Right course media tile
        val rLeft = cx + 4.dp.toPx()
        val rTop = cy - bookH / 2f - floatY * 0.5f
        drawRoundRect(
            color = FlatVectorTokens.NavyLayer,
            topLeft = Offset(rLeft, rTop),
            size = Size(bookW, bookH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.Blue,
            topLeft = Offset(rLeft, rTop),
            size = Size(bookW, bookH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        val pCx = rLeft + bookW * 0.5f
        val pCy = rTop + bookH * 0.48f
        val pR = minOf(bookW, bookH) * 0.22f
        val play = Path().apply {
            moveTo(pCx - pR * 0.45f, pCy - pR * 0.7f)
            lineTo(pCx + pR * 0.8f, pCy)
            lineTo(pCx - pR * 0.45f, pCy + pR * 0.7f)
            close()
        }
        drawCircle(FlatVectorTokens.Cyan.copy(alpha = 0.20f), radius = pR * 1.35f, center = Offset(pCx, pCy))
        drawPath(play, FlatVectorTokens.Cyan)
    }
}

/**
 * Unified empty-state flat vector illustration (search, bookmarks, filtered lists, or history).
 */
@Composable
fun FasynqEmptyStateVectorIllustration(
    modifier: Modifier = Modifier,
) {
    FlatVectorStageShell(accent = FlatVectorTokens.Cyan, modifier = modifier) {
        drawVectorBackdropGrid(FlatVectorTokens.Cyan, FlatVectorTokens.Blue)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        val sheetW = w * 0.40f
        val sheetH = h * 0.56f
        val sLeft = cx - sheetW * 0.62f
        val sTop = cy - sheetH / 2f
        drawRoundRect(
            color = FlatVectorTokens.NavyLayer,
            topLeft = Offset(sLeft, sTop),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.IceMint.copy(alpha = 0.42f),
            topLeft = Offset(sLeft, sTop),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))),
        )
        for (i in 0..1) {
            val ly = sTop + sheetH * (0.36f + i * 0.22f)
            drawLine(
                color = FlatVectorTokens.SoftBlueInk.copy(alpha = 0.55f),
                start = Offset(sLeft + sheetW * 0.20f, ly),
                end = Offset(sLeft + sheetW * 0.78f, ly),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Crisp search lens over bottom right
        val lensR = minOf(w, h) * 0.16f
        val lensC = Offset(cx + sheetW * 0.34f, cy + sheetH * 0.14f)
        drawCircle(FlatVectorTokens.NavyDeep, radius = lensR, center = lensC)
        drawCircle(FlatVectorTokens.Teal, radius = lensR, center = lensC, style = Stroke(width = 2.2.dp.toPx()))
        drawLine(
            color = FlatVectorTokens.Cyan,
            start = Offset(lensC.x + lensR * 0.72f, lensC.y + lensR * 0.72f),
            end = Offset(lensC.x + lensR * 1.45f, lensC.y + lensR * 1.45f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Dropzone / file upload stage flat vector illustration for tool workspaces.
 */
@Composable
fun FasynqUploadDropzoneVectorIllustration(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val phase = rememberFlatVectorFloatPhase(enabled = animated, durationMillis = 1900)
    FlatVectorStageShell(accent = FlatVectorTokens.Teal, modifier = modifier) {
        drawVectorBackdropGrid(FlatVectorTokens.Teal, FlatVectorTokens.Cyan)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val bounce = sin(phase * PI.toFloat()) * 3.dp.toPx()

        val boxW = w * 0.56f
        val boxH = h * 0.62f
        val bLeft = cx - boxW / 2f
        val bTop = cy - boxH / 2f
        drawRoundRect(
            color = FlatVectorTokens.NavyLayer,
            topLeft = Offset(bLeft, bTop),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
        )
        drawRoundRect(
            color = FlatVectorTokens.Teal.copy(alpha = 0.72f),
            topLeft = Offset(bLeft, bTop),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))),
        )

        // Upload arrow inside dropzone
        val arrowYTop = cy - boxH * 0.20f - bounce
        val arrowYBottom = cy + boxH * 0.14f - bounce
        val head = 6.dp.toPx()
        drawLine(FlatVectorTokens.Cyan, Offset(cx, arrowYBottom), Offset(cx, arrowYTop), 2.4.dp.toPx(), StrokeCap.Round)
        drawLine(FlatVectorTokens.Cyan, Offset(cx - head, arrowYTop + head), Offset(cx, arrowYTop), 2.4.dp.toPx(), StrokeCap.Round)
        drawLine(FlatVectorTokens.Cyan, Offset(cx + head, arrowYTop + head), Offset(cx, arrowYTop), 2.4.dp.toPx(), StrokeCap.Round)

        // Tray line below arrow
        val trayY = cy + boxH * 0.26f
        drawLine(
            color = FlatVectorTokens.IceMint,
            start = Offset(cx - boxW * 0.24f, trayY),
            end = Offset(cx + boxW * 0.24f, trayY),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Active processing / generation header flat vector illustration with dual rotating geometric rings.
 */
@Composable
fun FasynqProcessingVectorIllustration(
    modifier: Modifier = Modifier,
) {
    val phase = rememberFlatVectorFloatPhase(enabled = true, durationMillis = 1600)
    FlatVectorStageShell(accent = FlatVectorTokens.Cyan, modifier = modifier) {
        drawVectorBackdropGrid(FlatVectorTokens.Teal, FlatVectorTokens.Blue)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.28f

        drawCircle(FlatVectorTokens.NavyLayer, radius = r * 1.15f, center = Offset(cx, cy))
        drawArc(
            color = FlatVectorTokens.Teal,
            startAngle = phase * 180f,
            sweepAngle = 210f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = FlatVectorTokens.Blue,
            startAngle = -phase * 140f + 90f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.65f, cy - r * 0.65f),
            size = Size(r * 1.3f, r * 1.3f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(FlatVectorTokens.Cyan, radius = r * 0.20f, center = Offset(cx, cy))
    }
}

/**
 * Security, privacy, permission, or server-payment verification flat vector shield.
 */
@Composable
fun FasynqSecurityShieldVectorIllustration(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val phase = rememberFlatVectorFloatPhase(enabled = animated, durationMillis = 2200)
    FlatVectorStageShell(accent = FlatVectorTokens.Blue, modifier = modifier) {
        drawVectorBackdropGrid(FlatVectorTokens.Blue, FlatVectorTokens.Teal)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = minOf(w, h) * 0.44f
        val sh = minOf(w, h) * 0.52f
        val pulse = 1f + 0.04f * sin(phase * PI.toFloat())

        val shield = Path().apply {
            moveTo(cx, cy - sh * 0.5f)
            lineTo(cx + sw * 0.5f, cy - sh * 0.30f)
            lineTo(cx + sw * 0.42f, cy + sh * 0.16f)
            lineTo(cx, cy + sh * 0.52f)
            lineTo(cx - sw * 0.42f, cy + sh * 0.16f)
            lineTo(cx - sw * 0.5f, cy - sh * 0.30f)
            close()
        }
        drawCircle(
            color = FlatVectorTokens.Teal.copy(alpha = 0.18f),
            radius = sw * 0.72f * pulse,
            center = Offset(cx, cy),
        )
        drawPath(shield, FlatVectorTokens.NavyLayer)
        drawPath(shield, FlatVectorTokens.Teal, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))

        // Crisp checkmark inside shield
        val check = Path().apply {
            moveTo(cx - sw * 0.18f, cy + sh * 0.02f)
            lineTo(cx - sw * 0.02f, cy + sh * 0.17f)
            lineTo(cx + sw * 0.22f, cy - sh * 0.12f)
        }
        drawPath(check, FlatVectorTokens.Cyan, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
