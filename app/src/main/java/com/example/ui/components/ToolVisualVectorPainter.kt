package com.example.ui.components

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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class EditorialStagePalette(
    val accent: Color,
    val altAccent: Color,
    val stageBgStart: Color,
    val stageBgEnd: Color,
    val paperSurface: Color,
    val paperShadow: Color,
    val paperBorder: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val dotGridColor: Color,
    val chromeSurface: Color,
    val chromeBorder: Color,
    val onChromeTint: Color,
)

internal fun resolveEditorialStagePalette(
    style: ToolVisualOverlayStyle,
    useSecondaryAccent: Boolean,
    isDark: Boolean,
): EditorialStagePalette {
    val pdfCrimson = if (isDark) Color(0xFFFF6B6B) else Color(0xFFE53935)
    val coral = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C)
    val emerald = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val teal = if (isDark) Color(0xFF14B8A6) else Color(0xFF005F55)
    val cyan = if (isDark) Color(0xFF22D3EE) else Color(0xFF0891B2)
    val sunsetOrange = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val amber = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val blue = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val skyBlue = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val indigo = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    val videoViolet = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val cinemaPink = if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777)

    val (accent, altAccent) = when (style) {
        // iLovePDF / Adobe Acrobat iconic Crimson Red
        ToolVisualOverlayStyle.PDF_MERGE_FUNNEL,
        ToolVisualOverlayStyle.PDF_SPLIT_PAGES,
        -> pdfCrimson to coral

        // Optimization & Compression Emerald Green
        ToolVisualOverlayStyle.COMPRESSION_GAUGE -> emerald to teal

        // Format Converters Sunset Orange
        ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE -> sunsetOrange to amber

        // Editors & Annotation Electric Royal Blue
        ToolVisualOverlayStyle.TEXT_LAYER_EDITOR,
        ToolVisualOverlayStyle.WATERMARK_BRAND_STAMP,
        -> blue to indigo

        // Scanner & OCR Vivid Teal Mint
        ToolVisualOverlayStyle.OCR_LASER_SCAN -> teal to cyan

        // Security & Lock Deep Sapphire Indigo
        ToolVisualOverlayStyle.VAULT_LOCK_SECURITY -> indigo to blue

        // AI & Smart Studio Luminous Violet-Magenta
        ToolVisualOverlayStyle.AI_SMART_SUMMARY -> videoViolet to cinemaPink

        // Photoshop / iLoveIMG Studio Cyan & Blue
        ToolVisualOverlayStyle.BG_CUTOUT_SPLIT,
        ToolVisualOverlayStyle.STUDIO_CROP_FRAME,
        ToolVisualOverlayStyle.PIXEL_RESIZE_SCALE,
        ToolVisualOverlayStyle.BENTO_COLLAGE_GRID,
        ToolVisualOverlayStyle.PHOTO_TUNE_SLIDERS,
        -> if (useSecondaryAccent) blue to cyan else cyan to teal

        ToolVisualOverlayStyle.EXAM_ID_PASSPORT,
        ToolVisualOverlayStyle.QR_BARCODE_SCANNER,
        -> teal to emerald

        ToolVisualOverlayStyle.DEV_CODE_FORMATTER -> skyBlue to indigo

        // iLoveVideo / Adobe Premiere & Audition Cinema Violet-Pink
        ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO -> videoViolet to cinemaPink

        // Finance & Daily Utilities Forest Emerald / Amber
        ToolVisualOverlayStyle.FINANCE_CALC_CHART -> emerald to amber
        ToolVisualOverlayStyle.UTILITY_NOTES_CALC -> sunsetOrange to videoViolet

        ToolVisualOverlayStyle.PDF_FORM_CHECKLIST -> pdfCrimson to sunsetOrange
        ToolVisualOverlayStyle.PDF_READER_REPAIR -> indigo to skyBlue

        ToolVisualOverlayStyle.TEXT_CASE_COUNTER -> if (useSecondaryAccent) {
            skyBlue to cyan
        } else {
            blue to teal
        }
    }

    return if (isDark) {
        EditorialStagePalette(
            accent = accent,
            altAccent = altAccent,
            stageBgStart = androidx.compose.ui.graphics.lerp(Color(0xFF0D1422), accent, 0.22f),
            stageBgEnd = androidx.compose.ui.graphics.lerp(Color(0xFF10192A), altAccent, 0.16f),
            paperSurface = Color(0xFF182438),
            paperShadow = Color(0x70020617),
            paperBorder = accent.copy(alpha = 0.56f),
            inkPrimary = Color(0xFFF8FAFC),
            inkMuted = Color(0xFF94A3B8),
            dotGridColor = accent.copy(alpha = 0.12f),
            chromeSurface = Color(0xEB0B1220),
            chromeBorder = accent.copy(alpha = 0.56f),
            onChromeTint = accent,
        )
    } else {
        EditorialStagePalette(
            accent = accent,
            altAccent = altAccent,
            stageBgStart = androidx.compose.ui.graphics.lerp(Color(0xFFFFFFFF), accent, 0.10f),
            stageBgEnd = androidx.compose.ui.graphics.lerp(Color(0xFFFFFFFF), altAccent, 0.15f),
            paperSurface = Color(0xFFFFFFFF),
            paperShadow = accent.copy(alpha = 0.16f),
            paperBorder = accent.copy(alpha = 0.36f),
            inkPrimary = Color(0xFF181C1B),
            inkMuted = Color(0xFF475569),
            dotGridColor = accent.copy(alpha = 0.12f),
            chromeSurface = Color(0xF5FFFFFF),
            chromeBorder = accent.copy(alpha = 0.34f),
            onChromeTint = accent,
        )
    }
}

/**
 * Draws an Adobe Acrobat / iLovePDF-style document sheet with drop shadow, folded dog-ear corner,
 * subtle stroke, and optional top extension badge tag (e.g. "PDF", "JPG", "ZIP", "DOC").
 */
private fun DrawScope.drawDogEarSheet(
    topLeft: Offset,
    sheetSize: Size,
    palette: EditorialStagePalette,
    ribbonColor: Color,
    ribbonLabel: String? = null,
    textMeasurer: TextMeasurer? = null,
    compact: Boolean = false,
    fillColor: Color = palette.paperSurface,
    borderColor: Color = palette.paperBorder,
) {
    val fold = minOf(sheetSize.width, sheetSize.height) * 0.22f
    val r = 4.dp.toPx()

    // Soft elevation shadow
    drawRoundRect(
        color = palette.paperShadow,
        topLeft = Offset(topLeft.x + 1.5.dp.toPx(), topLeft.y + 2.5.dp.toPx()),
        size = sheetSize,
        cornerRadius = CornerRadius(r, r),
    )

    val sheetPath = Path().apply {
        moveTo(topLeft.x + r, topLeft.y)
        lineTo(topLeft.x + sheetSize.width - fold, topLeft.y)
        lineTo(topLeft.x + sheetSize.width, topLeft.y + fold)
        lineTo(topLeft.x + sheetSize.width, topLeft.y + sheetSize.height - r)
        quadraticTo(
            topLeft.x + sheetSize.width,
            topLeft.y + sheetSize.height,
            topLeft.x + sheetSize.width - r,
            topLeft.y + sheetSize.height,
        )
        lineTo(topLeft.x + r, topLeft.y + sheetSize.height)
        quadraticTo(
            topLeft.x,
            topLeft.y + sheetSize.height,
            topLeft.x,
            topLeft.y + sheetSize.height - r,
        )
        lineTo(topLeft.x, topLeft.y + r)
        quadraticTo(topLeft.x, topLeft.y, topLeft.x + r, topLeft.y)
        close()
    }
    drawPath(sheetPath, color = fillColor)
    drawPath(sheetPath, color = borderColor, style = Stroke(width = if (compact) 1.dp.toPx() else 1.3.dp.toPx()))

    // Folded dog-ear triangle
    val foldPath = Path().apply {
        moveTo(topLeft.x + sheetSize.width - fold, topLeft.y)
        lineTo(topLeft.x + sheetSize.width - fold, topLeft.y + fold)
        lineTo(topLeft.x + sheetSize.width, topLeft.y + fold)
        close()
    }
    drawPath(foldPath, color = ribbonColor.copy(alpha = 0.24f))
    drawPath(foldPath, color = borderColor, style = Stroke(width = 0.9.dp.toPx()))

    // Adobe/iLovePDF signature colored badge ribbon
    if (!ribbonLabel.isNullOrBlank()) {
        val pillH = if (compact) sheetSize.height * 0.25f else sheetSize.height * 0.24f
        val pillW = sheetSize.width * 0.72f
        val pillLeft = topLeft.x + sheetSize.width * 0.12f
        val pillTop = topLeft.y + sheetSize.height * 0.16f
        drawRoundRect(
            color = ribbonColor,
            topLeft = Offset(pillLeft, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
        )
        if (!compact && textMeasurer != null && pillW >= 18.dp.toPx()) {
            val fontSize = if (pillH > 14.dp.toPx()) 8.sp else 6.5.sp
            val measured = textMeasurer.measure(
                text = ribbonLabel,
                style = TextStyle(
                    color = Color.White,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                ),
            )
            val tx = pillLeft + (pillW - measured.size.width) / 2f
            val ty = pillTop + (pillH - measured.size.height) / 2f
            if (measured.size.width <= pillW - 2f) {
                drawText(measured, topLeft = Offset(tx, ty))
            }
        }
    }
}

private fun DrawScope.drawCrispArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
) {
    drawLine(color = color, start = start, end = end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    val head = minOf(6.dp.toPx(), kotlin.math.abs(end.x - start.x) * 0.45f).coerceAtLeast(3.dp.toPx())
    val dir = if (end.x >= start.x) 1f else -1f
    drawLine(
        color = color,
        start = Offset(end.x - head * dir, end.y - head * 0.75f),
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(end.x - head * dir, end.y + head * 0.75f),
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
}

internal fun DrawScope.drawAdobeIlovePdfStage(
    style: ToolVisualOverlayStyle,
    palette: EditorialStagePalette,
    textMeasurer: TextMeasurer,
    compact: Boolean,
    animPhase: Float = 0f,
) {
    val w = size.width
    val h = size.height
    val accent = palette.accent
    val altAccent = palette.altAccent
    val wave = kotlin.math.sin(animPhase * Math.PI.toFloat() * 2f)

    // Subtle editorial drafting aura + precision dot matrix
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = 0.16f + 0.04f * wave),
                altAccent.copy(alpha = 0.07f),
                Color.Transparent,
            ),
            center = Offset(w * 0.60f, h * 0.44f),
            radius = maxOf(w, h) * 0.68f,
        ),
        radius = maxOf(w, h) * 0.68f,
        center = Offset(w * 0.60f, h * 0.44f),
    )

    val dotStep = if (compact) 10.dp.toPx() else 14.dp.toPx()
    val dotR = if (compact) 0.8.dp.toPx() else 1.dp.toPx()
    var dx = dotStep * 0.7f
    while (dx < w - 4f) {
        var dy = dotStep * 0.7f
        while (dy < h - 4f) {
            drawCircle(color = palette.dotGridColor, radius = dotR, center = Offset(dx, dy))
            dy += dotStep
        }
        dx += dotStep
    }

    // Center artwork bounds (offset right cleanly on full cards to clear top-left icon & bottom-left pill)
    val cx = if (compact) w * 0.47f else w * 0.56f
    val cy = if (compact) h * 0.46f else h * 0.45f
    val stageW = if (compact) w * 0.78f else minOf(w * 0.68f, h * 1.48f)
    val stageH = if (compact) h * 0.72f else h * 0.66f
    val left = cx - stageW / 2f
    val top = cy - stageH / 2f
    val right = cx + stageW / 2f
    val bottom = cy + stageH / 2f
    val stroke = if (compact) 1.5.dp.toPx() else 2.dp.toPx()

    when (style) {
        ToolVisualOverlayStyle.PDF_MERGE_FUNNEL -> {
            // Left: Two stacked offset Adobe/iLovePDF input sheets converging -> Right: Unified Master PDF sheet
            val smW = stageW * 0.28f
            val smH = stageH * 0.52f
            drawDogEarSheet(
                topLeft = Offset(left + stageW * 0.02f, cy - smH * 0.74f),
                sheetSize = Size(smW, smH),
                palette = palette,
                ribbonColor = altAccent,
                ribbonLabel = "1",
                textMeasurer = textMeasurer,
                compact = compact,
            )
            drawDogEarSheet(
                topLeft = Offset(left + stageW * 0.11f, cy - smH * 0.22f),
                sheetSize = Size(smW, smH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "2",
                textMeasurer = textMeasurer,
                compact = compact,
            )

            // Merge directional arrow
            drawCrispArrow(
                start = Offset(left + stageW * 0.42f, cy),
                end = Offset(cx + stageW * 0.08f, cy),
                color = accent,
                strokeWidth = stroke,
            )

            // Master unified PDF sheet on right
            val masterW = stageW * 0.36f
            val masterH = stageH * 0.88f
            val mLeft = right - masterW - stageW * 0.03f
            val mTop = cy - masterH / 2f
            drawDogEarSheet(
                topLeft = Offset(mLeft, mTop),
                sheetSize = Size(masterW, masterH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "PDF",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            for (i in 0..2) {
                val ly = mTop + masterH * (0.50f + i * 0.15f)
                drawLine(
                    color = if (i == 0) accent else palette.inkMuted.copy(alpha = 0.65f),
                    start = Offset(mLeft + masterW * 0.16f, ly),
                    end = Offset(mLeft + masterW * (if (i == 2) 0.56f else 0.82f), ly),
                    strokeWidth = stroke * 0.85f,
                    cap = StrokeCap.Round,
                )
            }
        }

        ToolVisualOverlayStyle.PDF_SPLIT_PAGES -> {
            // Left: Full stack page | Dashed cut shear | Right: Extracted highlighted PDF page
            val pW = stageW * 0.34f
            val pH = stageH * 0.82f
            val pTop = cy - pH / 2f
            val p1Left = cx - pW - 7.dp.toPx()
            val p2Left = cx + 7.dp.toPx()

            drawDogEarSheet(
                topLeft = Offset(p1Left, pTop + 2.5.dp.toPx()),
                sheetSize = Size(pW, pH),
                palette = palette,
                ribbonColor = palette.inkMuted,
                ribbonLabel = "1-3",
                textMeasurer = textMeasurer,
                compact = compact,
            )
            for (i in 0..1) {
                val ly = pTop + 2.5.dp.toPx() + pH * (0.54f + i * 0.17f)
                drawLine(
                    color = palette.inkMuted.copy(alpha = 0.55f),
                    start = Offset(p1Left + pW * 0.18f, ly),
                    end = Offset(p1Left + pW * 0.78f, ly),
                    strokeWidth = stroke * 0.75f,
                    cap = StrokeCap.Round,
                )
            }

            // Center dashed split line + cut circle marker
            drawLine(
                color = accent,
                start = Offset(cx, top - 2.dp.toPx()),
                end = Offset(cx, bottom + 2.dp.toPx()),
                strokeWidth = stroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)),
            )
            drawCircle(
                color = accent,
                radius = if (compact) 3.dp.toPx() else 4.dp.toPx(),
                center = Offset(cx, top + 2.dp.toPx()),
            )

            // Extracted Page 2
            drawDogEarSheet(
                topLeft = Offset(p2Left, pTop - 2.5.dp.toPx()),
                sheetSize = Size(pW, pH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "PDF",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            for (i in 0..1) {
                val ly = pTop - 2.5.dp.toPx() + pH * (0.54f + i * 0.17f)
                drawLine(
                    color = if (i == 0) accent else altAccent,
                    start = Offset(p2Left + pW * 0.18f, ly),
                    end = Offset(p2Left + pW * (if (i == 0) 0.80f else 0.62f), ly),
                    strokeWidth = stroke * 0.9f,
                    cap = StrokeCap.Round,
                )
            }
        }

        ToolVisualOverlayStyle.COMPRESSION_GAUGE -> {
            // Left: Oversized heavy sheet -> Squeeze arrow -> Right: Compact crisp Emerald optimized sheet + checkmark
            val bigW = stageW * 0.34f
            val bigH = stageH * 0.92f
            val bigLeft = left + stageW * 0.03f
            val bigTop = cy - bigH / 2f

            drawDogEarSheet(
                topLeft = Offset(bigLeft, bigTop),
                sheetSize = Size(bigW, bigH),
                palette = palette,
                ribbonColor = palette.inkMuted,
                ribbonLabel = "5MB",
                textMeasurer = textMeasurer,
                compact = compact,
            )
            for (i in 0..2) {
                val ly = bigTop + bigH * (0.50f + i * 0.15f)
                drawLine(
                    color = palette.inkMuted.copy(alpha = 0.50f),
                    start = Offset(bigLeft + bigW * 0.18f, ly),
                    end = Offset(bigLeft + bigW * 0.80f, ly),
                    strokeWidth = stroke * 0.75f,
                    cap = StrokeCap.Round,
                )
            }

            // Directional compress squeeze chevron arrow
            drawCrispArrow(
                start = Offset(bigLeft + bigW + 5.dp.toPx(), cy),
                end = Offset(cx + stageW * 0.10f, cy),
                color = accent,
                strokeWidth = stroke,
            )

            val smW = stageW * 0.28f
            val smH = stageH * 0.60f
            val smLeft = right - smW - stageW * 0.03f
            val smTop = cy - smH / 2f
            drawDogEarSheet(
                topLeft = Offset(smLeft, smTop),
                sheetSize = Size(smW, smH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "KB",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            // Crisp green checkmark below badge
            val ckY = smTop + smH * 0.66f
            val ckX = smLeft + smW * 0.50f
            val ckPath = Path().apply {
                moveTo(ckX - smW * 0.16f, ckY)
                lineTo(ckX - smW * 0.03f, ckY + smH * 0.12f)
                lineTo(ckX + smW * 0.20f, ckY - smH * 0.10f)
            }
            drawPath(
                path = ckPath,
                color = accent,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE -> {
            // Two distinct format sheets ("JPG/DOC" <-> "PDF") linked by crisp bidirectional swap arrows
            val cardW = stageW * 0.33f
            val cardH = stageH * 0.80f
            val c1Left = left + stageW * 0.03f
            val c2Left = right - cardW - stageW * 0.03f
            val cTop = cy - cardH / 2f

            drawDogEarSheet(
                topLeft = Offset(c1Left, cTop),
                sheetSize = Size(cardW, cardH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "SRC",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent.copy(alpha = 0.7f),
            )
            drawLine(
                color = palette.inkMuted.copy(alpha = 0.55f),
                start = Offset(c1Left + cardW * 0.18f, cTop + cardH * 0.58f),
                end = Offset(c1Left + cardW * 0.78f, cTop + cardH * 0.58f),
                strokeWidth = stroke * 0.8f,
                cap = StrokeCap.Round,
            )

            // Center swap arrows
            val midL = c1Left + cardW + 4.dp.toPx()
            val midR = c2Left - 4.dp.toPx()
            drawCrispArrow(Offset(midL, cy - 4.dp.toPx()), Offset(midR, cy - 4.dp.toPx()), altAccent, stroke * 0.9f)
            drawCrispArrow(Offset(midR, cy + 4.dp.toPx()), Offset(midL, cy + 4.dp.toPx()), accent, stroke * 0.9f)

            drawDogEarSheet(
                topLeft = Offset(c2Left, cTop),
                sheetSize = Size(cardW, cardH),
                palette = palette,
                ribbonColor = altAccent,
                ribbonLabel = "PDF",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = altAccent,
            )
            drawLine(
                color = altAccent,
                start = Offset(c2Left + cardW * 0.18f, cTop + cardH * 0.58f),
                end = Offset(c2Left + cardW * 0.78f, cTop + cardH * 0.58f),
                strokeWidth = stroke * 0.85f,
                cap = StrokeCap.Round,
            )
        }

        ToolVisualOverlayStyle.OCR_LASER_SCAN -> {
            // Viewfinder brackets around dog-eared scan page + glowing teal scan laser over extracted lines
            val docW = stageW * 0.56f
            val docH = stageH * 0.84f
            val dLeft = cx - docW / 2f
            val dTop = cy - docH / 2f
            drawDogEarSheet(
                topLeft = Offset(dLeft, dTop),
                sheetSize = Size(docW, docH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "OCR",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            for (i in 0..2) {
                val ly = dTop + docH * (0.48f + i * 0.15f)
                drawLine(
                    color = if (i <= 1) accent else palette.inkMuted.copy(alpha = 0.45f),
                    start = Offset(dLeft + docW * 0.16f, ly),
                    end = Offset(dLeft + docW * (if (i == 2) 0.58f else 0.82f), ly),
                    strokeWidth = stroke * 0.9f,
                    cap = StrokeCap.Round,
                )
            }
            // Corner viewfinder brackets
            val pad = 5.dp.toPx()
            val vL = dLeft - pad
            val vR = dLeft + docW + pad
            val vT = dTop - pad
            val vB = dTop + docH + pad
            val bLen = 8.dp.toPx()
            listOf(
                Offset(vL, vT) to Offset(vL + bLen, vT),
                Offset(vL, vT) to Offset(vL, vT + bLen),
                Offset(vR, vT) to Offset(vR - bLen, vT),
                Offset(vR, vT) to Offset(vR, vT + bLen),
                Offset(vL, vB) to Offset(vL + bLen, vB),
                Offset(vL, vB) to Offset(vL, vB - bLen),
                Offset(vR, vB) to Offset(vR - bLen, vB),
                Offset(vR, vB) to Offset(vR, vB - bLen),
            ).forEach { (s, e) ->
                drawLine(altAccent, s, e, strokeWidth = stroke, cap = StrokeCap.Round)
            }
            // Horizontal scan laser bar
            val scanFraction = if (animPhase == 0f) 0.64f else 0.30f + 0.50f * (0.5f + 0.5f * wave)
            val beamY = dTop + docH * scanFraction
            drawLine(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color(0xFF22D3EE), accent, Color.Transparent)),
                start = Offset(vL - 2.dp.toPx(), beamY),
                end = Offset(vR + 2.dp.toPx(), beamY),
                strokeWidth = stroke * 1.25f,
            )
        }

        ToolVisualOverlayStyle.VAULT_LOCK_SECURITY -> {
            // Document sheet layered behind a crisp security padlock shield
            val docW = stageW * 0.54f
            val docH = stageH * 0.84f
            val dLeft = cx - docW * 0.62f
            val dTop = cy - docH / 2f
            drawDogEarSheet(
                topLeft = Offset(dLeft, dTop),
                sheetSize = Size(docW, docH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "LOCK",
                textMeasurer = textMeasurer,
                compact = compact,
            )
            // Lock overlaid cleanly on right-front
            val lockW = minOf(stageW, stageH) * 0.44f
            val lockH = lockW * 0.78f
            val lCx = cx + stageW * 0.14f
            val lLeft = lCx - lockW / 2f
            val lTop = cy - lockH * 0.15f
            drawCircle(
                color = accent,
                radius = lockW * 0.28f,
                center = Offset(lCx, lTop),
                style = Stroke(width = stroke * 1.2f),
            )
            drawRoundRect(
                color = palette.paperSurface,
                topLeft = Offset(lLeft, lTop),
                size = Size(lockW, lockH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(lLeft, lTop),
                size = Size(lockW, lockH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = stroke),
            )
            drawCircle(color = accent, radius = 2.6.dp.toPx(), center = Offset(lCx, lTop + lockH * 0.42f))
            drawLine(accent, Offset(lCx, lTop + lockH * 0.45f), Offset(lCx, lTop + lockH * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
        }

        ToolVisualOverlayStyle.AI_SMART_SUMMARY -> {
            // Left: PDF Sheet -> Center: 4-point Adobe AI Assistant sparkle -> Right: Crisp Summary Insight Card
            val docW = stageW * 0.34f
            val docH = stageH * 0.80f
            val dLeft = left + stageW * 0.03f
            val dTop = cy - docH / 2f
            drawDogEarSheet(
                topLeft = Offset(dLeft, dTop),
                sheetSize = Size(docW, docH),
                palette = palette,
                ribbonColor = palette.inkMuted,
                ribbonLabel = "PDF",
                textMeasurer = textMeasurer,
                compact = compact,
            )

            // 4-point AI star
            val starR = if (compact) 6.dp.toPx() else 8.5.dp.toPx()
            val starPath = Path().apply {
                moveTo(cx, cy - starR)
                quadraticTo(cx, cy, cx + starR, cy)
                quadraticTo(cx, cy, cx, cy + starR)
                quadraticTo(cx, cy, cx - starR, cy)
                quadraticTo(cx, cy, cx, cy - starR)
                close()
            }
            drawPath(starPath, color = accent)

            // Summary insight card on right
            val cardW = stageW * 0.36f
            val cardH = stageH * 0.76f
            val cLeft = right - cardW - stageW * 0.02f
            val cTop = cy - cardH / 2f
            drawDogEarSheet(
                topLeft = Offset(cLeft, cTop),
                sheetSize = Size(cardW, cardH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "AI",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            for (i in 0..2) {
                val py = cTop + cardH * (0.50f + i * 0.15f)
                drawLine(
                    color = if (i == 0) accent else altAccent,
                    start = Offset(cLeft + cardW * 0.16f, py),
                    end = Offset(cLeft + cardW * (if (i == 2) 0.56f else 0.82f), py),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        ToolVisualOverlayStyle.WATERMARK_BRAND_STAMP -> {
            // Document sheet with bold diagonal stamp ribbon + verified seal
            val docW = stageW * 0.58f
            val docH = stageH * 0.86f
            val dLeft = cx - docW / 2f
            val dTop = cy - docH / 2f
            drawDogEarSheet(
                topLeft = Offset(dLeft, dTop),
                sheetSize = Size(docW, docH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "STAMP",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            drawLine(
                color = accent.copy(alpha = 0.75f),
                start = Offset(dLeft + docW * 0.16f, dTop + docH * 0.82f),
                end = Offset(dLeft + docW * 0.84f, dTop + docH * 0.44f),
                strokeWidth = stroke * 2.1f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = altAccent,
                radius = if (compact) 4.dp.toPx() else 5.5.dp.toPx(),
                center = Offset(dLeft + docW * 0.76f, dTop + docH * 0.76f),
            )
        }

        ToolVisualOverlayStyle.TEXT_LAYER_EDITOR -> {
            // Document sheet with dashed editable "Aa" bounding frame & 4 corner handles
            val docW = stageW * 0.66f
            val docH = stageH * 0.84f
            val dLeft = cx - docW / 2f
            val dTop = cy - docH / 2f
            drawDogEarSheet(
                topLeft = Offset(dLeft, dTop),
                sheetSize = Size(docW, docH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "EDIT",
                textMeasurer = textMeasurer,
                compact = compact,
            )
            val bW = docW * 0.78f
            val bH = docH * 0.40f
            val bLeft = cx - bW / 2f
            val bTop = dTop + docH * 0.48f
            drawRoundRect(
                color = accent.copy(alpha = 0.12f),
                topLeft = Offset(bLeft, bTop),
                size = Size(bW, bH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(bLeft, bTop),
                size = Size(bW, bH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = stroke * 0.85f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))),
            )
            drawLine(palette.inkPrimary, Offset(bLeft + bW * 0.14f, bTop + bH * 0.40f), Offset(bLeft + bW * 0.74f, bTop + bH * 0.40f), strokeWidth = stroke)
            drawLine(accent, Offset(bLeft + bW * 0.62f, bTop + bH * 0.22f), Offset(bLeft + bW * 0.62f, bTop + bH * 0.78f), strokeWidth = stroke)
        }

        ToolVisualOverlayStyle.PDF_FORM_CHECKLIST -> {
            // Adobe Fill & Sign Form sheet with checkboxes + form underline slots + signature squiggle
            val docW = stageW * 0.60f
            val docH = stageH * 0.88f
            val dLeft = cx - docW / 2f
            val dTop = cy - docH / 2f
            drawDogEarSheet(
                topLeft = Offset(dLeft, dTop),
                sheetSize = Size(docW, docH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "FORM",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            for (i in 0..1) {
                val rowY = dTop + docH * (0.49f + i * 0.18f)
                val boxSize = if (compact) 4.5.dp.toPx() else 6.5.dp.toPx()
                val bx = dLeft + docW * 0.15f
                drawRoundRect(
                    color = altAccent,
                    topLeft = Offset(bx, rowY - boxSize / 2f),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
                drawLine(
                    color = palette.inkPrimary.copy(alpha = 0.75f),
                    start = Offset(bx + boxSize + 4.dp.toPx(), rowY),
                    end = Offset(dLeft + docW * 0.84f, rowY),
                    strokeWidth = stroke * 0.85f,
                    cap = StrokeCap.Round,
                )
            }
            // Signature curve at bottom
            drawLine(
                color = accent,
                start = Offset(dLeft + docW * 0.20f, dTop + docH * 0.84f),
                end = Offset(dLeft + docW * 0.78f, dTop + docH * 0.80f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        ToolVisualOverlayStyle.PDF_READER_REPAIR -> {
            // Open two-page Acrobat reader / diagnostic seal
            val pW = stageW * 0.37f
            val pH = stageH * 0.80f
            val pTop = cy - pH / 2f
            drawDogEarSheet(
                topLeft = Offset(cx - pW - 2.dp.toPx(), pTop),
                sheetSize = Size(pW, pH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "READ",
                textMeasurer = textMeasurer,
                compact = compact,
            )
            drawDogEarSheet(
                topLeft = Offset(cx + 2.dp.toPx(), pTop),
                sheetSize = Size(pW, pH),
                palette = palette,
                ribbonColor = altAccent,
                ribbonLabel = "FIX",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            val badgeR = if (compact) 6.dp.toPx() else 8.5.dp.toPx()
            drawCircle(color = palette.paperSurface, radius = badgeR, center = Offset(cx, cy + pH * 0.14f))
            drawCircle(color = altAccent, radius = badgeR, center = Offset(cx, cy + pH * 0.14f), style = Stroke(width = stroke))
            drawLine(
                color = altAccent,
                start = Offset(cx - badgeR * 0.38f, cy + pH * 0.14f),
                end = Offset(cx - badgeR * 0.05f, cy + pH * 0.14f + badgeR * 0.32f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = altAccent,
                start = Offset(cx - badgeR * 0.05f, cy + pH * 0.14f + badgeR * 0.32f),
                end = Offset(cx + badgeR * 0.42f, cy + pH * 0.14f - badgeR * 0.28f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        ToolVisualOverlayStyle.BG_CUTOUT_SPLIT -> {
            // Left: Colored studio portrait card | Vertical slider split | Right: Crisp checkerboard transparency grid
            val cardCorner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            drawRoundRect(
                color = palette.paperShadow,
                topLeft = Offset(left + 1.5.dp.toPx(), top + 2.dp.toPx()),
                size = Size(stageW, stageH),
                cornerRadius = cardCorner,
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.22f),
                topLeft = Offset(left, top),
                size = Size(stageW, stageH),
                cornerRadius = cardCorner,
            )
            // Right checkerboard
            val midX = cx
            val cols = 4
            val rows = 4
            val cellW = (stageW / 2f) / cols
            val cellH = stageH / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isLight = (r + c) % 2 == 0
                    drawRect(
                        color = if (isLight) palette.paperSurface else palette.inkMuted.copy(alpha = 0.24f),
                        topLeft = Offset(midX + c * cellW, top + r * cellH),
                        size = Size(cellW, cellH),
                    )
                }
            }
            drawRoundRect(
                color = palette.paperBorder,
                topLeft = Offset(left, top),
                size = Size(stageW, stageH),
                cornerRadius = cardCorner,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            // Subject silhouette in center with glowing outline
            val headR = stageH * 0.18f
            val headC = Offset(cx, top + stageH * 0.35f)
            val sW = stageW * 0.40f
            val sH = stageH * 0.34f
            drawRoundRect(
                color = accent,
                topLeft = Offset(cx - sW / 2f, top + stageH * 0.56f),
                size = Size(sW, sH),
                cornerRadius = CornerRadius(sW * 0.45f, sW * 0.45f),
            )
            drawCircle(color = palette.paperSurface, radius = headR, center = headC)
            drawCircle(color = accent, radius = headR + 1.5.dp.toPx(), center = headC, style = Stroke(width = stroke))
            // Split slider divider
            drawLine(altAccent, Offset(midX, top - 2.dp.toPx()), Offset(midX, bottom + 2.dp.toPx()), strokeWidth = stroke)
            drawCircle(palette.paperSurface, radius = if (compact) 3.5.dp.toPx() else 5.dp.toPx(), center = Offset(midX, cy))
            drawCircle(altAccent, radius = if (compact) 3.5.dp.toPx() else 5.dp.toPx(), center = Offset(midX, cy), style = Stroke(width = stroke))
        }

        ToolVisualOverlayStyle.EXAM_ID_PASSPORT -> {
            // Crisp Passport ID photo card with light blue studio backdrop + signature strip + spec ticks
            val frameW = stageH * 0.78f
            val frameH = stageH * 0.94f
            val fLeft = cx - frameW / 2f
            val fTop = cy - frameH / 2f
            drawRoundRect(
                color = palette.paperShadow,
                topLeft = Offset(fLeft + 1.5.dp.toPx(), fTop + 2.dp.toPx()),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFE0F2FE),
                topLeft = Offset(fLeft, fTop),
                size = Size(frameW, frameH * 0.74f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawCircle(color = Color(0xFF0F3F66), radius = frameW * 0.20f, center = Offset(cx, fTop + frameH * 0.28f))
            drawRoundRect(
                color = Color(0xFF0F3F66),
                topLeft = Offset(cx - frameW * 0.34f, fTop + frameH * 0.49f),
                size = Size(frameW * 0.68f, frameH * 0.23f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(fLeft, fTop + frameH * 0.76f),
                size = Size(frameW, frameH * 0.22f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawLine(
                color = accent,
                start = Offset(fLeft + frameW * 0.16f, fTop + frameH * 0.87f),
                end = Offset(fLeft + frameW * 0.84f, fTop + frameH * 0.83f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(fLeft, fTop),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        ToolVisualOverlayStyle.STUDIO_CROP_FRAME -> {
            // 3x3 rule-of-thirds crop box with crisp L-bracket corners
            val cropW = stageW * 0.76f
            val cropH = stageH * 0.78f
            val cLeft = cx - cropW / 2f
            val cTop = cy - cropH / 2f
            val cRight = cLeft + cropW
            val cBottom = cTop + cropH

            drawRoundRect(
                color = palette.paperSurface,
                topLeft = Offset(cLeft, cTop),
                size = Size(cropW, cropH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRect(color = accent.copy(alpha = 0.12f), topLeft = Offset(cLeft, cTop), size = Size(cropW, cropH))
            for (i in 1..2) {
                val gxLine = cLeft + (cropW / 3f) * i
                val gyLine = cTop + (cropH / 3f) * i
                drawLine(accent.copy(alpha = 0.35f), Offset(gxLine, cTop), Offset(gxLine, cBottom), strokeWidth = 1f)
                drawLine(accent.copy(alpha = 0.35f), Offset(cLeft, gyLine), Offset(cRight, gyLine), strokeWidth = 1f)
            }
            val cornerLen = minOf(cropW, cropH) * 0.24f
            val thick = stroke * 1.3f
            drawLine(accent, Offset(cLeft, cTop), Offset(cLeft + cornerLen, cTop), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cLeft, cTop), Offset(cLeft, cTop + cornerLen), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cRight, cTop), Offset(cRight - cornerLen, cTop), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cRight, cTop), Offset(cRight, cTop + cornerLen), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cLeft, cBottom), Offset(cLeft + cornerLen, cBottom), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cLeft, cBottom), Offset(cLeft, cBottom - cornerLen), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cRight, cBottom), Offset(cRight - cornerLen, cBottom), thick, cap = StrokeCap.Round)
            drawLine(accent, Offset(cRight, cBottom), Offset(cRight, cBottom - cornerLen), thick, cap = StrokeCap.Round)
        }

        ToolVisualOverlayStyle.PIXEL_RESIZE_SCALE -> {
            // Outer HD target frame + inner original dashed box + diagonal expansion vector arrow
            val outW = stageW * 0.76f
            val outH = stageH * 0.80f
            val oLeft = cx - outW / 2f
            val oTop = cy - outH / 2f
            drawRoundRect(
                color = palette.paperSurface,
                topLeft = Offset(oLeft, oTop),
                size = Size(outW, outH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(oLeft, oTop),
                size = Size(outW, outH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = stroke),
            )
            val inW = outW * 0.52f
            val inH = outH * 0.52f
            val iLeft = oLeft + 5.dp.toPx()
            val iTop = oTop + outH - inH - 5.dp.toPx()
            drawRoundRect(
                color = altAccent.copy(alpha = 0.22f),
                topLeft = Offset(iLeft, iTop),
                size = Size(inW, inH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
                color = altAccent,
                topLeft = Offset(iLeft, iTop),
                size = Size(inW, inH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))),
            )
            val aStart = Offset(iLeft + inW, iTop)
            val aEnd = Offset(oLeft + outW - 5.dp.toPx(), oTop + 5.dp.toPx())
            drawLine(accent, aStart, aEnd, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(aEnd.x - 5.dp.toPx(), aEnd.y), aEnd, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(aEnd.x, aEnd.y + 5.dp.toPx()), aEnd, strokeWidth = stroke, cap = StrokeCap.Round)
        }

        ToolVisualOverlayStyle.BENTO_COLLAGE_GRID -> {
            // 3-panel Bento studio grid
            val gridW = stageW * 0.78f
            val gridH = stageH * 0.82f
            val gLeft = cx - gridW / 2f
            val gTop = cy - gridH / 2f
            val gap = 4.dp.toPx()
            val leftW = (gridW - gap) * 0.52f
            val rightW = gridW - gap - leftW
            val halfH = (gridH - gap) / 2f

            drawRoundRect(palette.paperSurface, Offset(gLeft, gTop), Size(leftW, gridH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(accent.copy(alpha = 0.16f), Offset(gLeft, gTop), Size(leftW, gridH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(accent, Offset(gLeft, gTop), Size(leftW, gridH), CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = Stroke(width = stroke))

            val rLeft = gLeft + leftW + gap
            drawRoundRect(palette.paperSurface, Offset(rLeft, gTop), Size(rightW, halfH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(altAccent.copy(alpha = 0.22f), Offset(rLeft, gTop), Size(rightW, halfH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(altAccent, Offset(rLeft, gTop), Size(rightW, halfH), CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = Stroke(width = 1.3.dp.toPx()))

            drawRoundRect(palette.paperSurface, Offset(rLeft, gTop + halfH + gap), Size(rightW, halfH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(accent.copy(alpha = 0.12f), Offset(rLeft, gTop + halfH + gap), Size(rightW, halfH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(palette.paperBorder, Offset(rLeft, gTop + halfH + gap), Size(rightW, halfH), CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = Stroke(width = 1.3.dp.toPx()))
        }

        ToolVisualOverlayStyle.PHOTO_TUNE_SLIDERS -> {
            // Crisp RGB/Studio adjustment tracks & circular thumb dials
            val cardW = stageW * 0.72f
            val cardH = stageH * 0.82f
            val cLeft = cx - cardW / 2f
            val cTop = cy - cardH / 2f
            drawRoundRect(palette.paperSurface, Offset(cLeft, cTop), Size(cardW, cardH), CornerRadius(7.dp.toPx(), 7.dp.toPx()))
            drawRoundRect(palette.paperBorder, Offset(cLeft, cTop), Size(cardW, cardH), CornerRadius(7.dp.toPx(), 7.dp.toPx()), style = Stroke(width = 1.2.dp.toPx()))

            val spanW = cardW * 0.56f
            val trackH = cardH * 0.64f
            val startX = cx - spanW / 2f
            val topY = cy - trackH / 2f
            val bottomY = topY + trackH
            val knobPositions = listOf(0.32f, 0.68f, 0.42f)
            val knobColors = listOf(accent, altAccent, Color(0xFF8B5CF6))

            for (i in 0..2) {
                val tx = startX + (spanW / 2f) * i
                drawLine(palette.inkMuted.copy(alpha = 0.25f), Offset(tx, topY), Offset(tx, bottomY), strokeWidth = stroke, cap = StrokeCap.Round)
                val ky = topY + trackH * knobPositions[i]
                drawLine(knobColors[i], Offset(tx, ky), Offset(tx, bottomY), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(palette.paperSurface, radius = if (compact) 3.dp.toPx() else 4.5.dp.toPx(), center = Offset(tx, ky))
                drawCircle(knobColors[i], radius = if (compact) 3.dp.toPx() else 4.5.dp.toPx(), center = Offset(tx, ky), style = Stroke(width = stroke))
            }
        }

        ToolVisualOverlayStyle.QR_BARCODE_SCANNER -> {
            // Crisp white QR frame with 3 finder squares + laser line
            val qrSize = minOf(stageW, stageH) * 0.86f
            val qLeft = cx - qrSize / 2f
            val qTop = cy - qrSize / 2f
            drawRoundRect(palette.paperShadow, Offset(qLeft + 1.dp.toPx(), qTop + 2.dp.toPx()), Size(qrSize, qrSize), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
            drawRoundRect(palette.paperSurface, Offset(qLeft, qTop), Size(qrSize, qrSize), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
            drawRoundRect(accent.copy(alpha = 0.65f), Offset(qLeft, qTop), Size(qrSize, qrSize), CornerRadius(6.dp.toPx(), 6.dp.toPx()), style = Stroke(width = 1.2.dp.toPx()))

            val finder = qrSize * 0.28f
            val pad = qrSize * 0.10f
            listOf(
                Offset(qLeft + pad, qTop + pad),
                Offset(qLeft + qrSize - pad - finder, qTop + pad),
                Offset(qLeft + pad, qTop + qrSize - pad - finder),
            ).forEach { pos ->
                drawRoundRect(accent, pos, Size(finder, finder), CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()), style = Stroke(width = stroke * 0.9f))
                drawRect(palette.inkPrimary, Offset(pos.x + finder * 0.28f, pos.y + finder * 0.28f), Size(finder * 0.44f, finder * 0.44f))
            }
            val dotSize = qrSize * 0.10f
            val dStartX = qLeft + qrSize * 0.54f
            val dStartY = qTop + qrSize * 0.54f
            for (r in 0..1) {
                for (c in 0..1) {
                    drawRect(
                        color = if ((r + c) % 2 == 0) accent else palette.inkPrimary,
                        topLeft = Offset(dStartX + c * (dotSize * 1.45f), dStartY + r * (dotSize * 1.45f)),
                        size = Size(dotSize, dotSize),
                    )
                }
            }
            val laserY = if (animPhase == 0f) cy else qTop + qrSize * (0.20f + 0.60f * (0.5f + 0.5f * wave))
            drawLine(altAccent, Offset(qLeft - 5.dp.toPx(), laserY), Offset(qLeft + qrSize + 5.dp.toPx(), laserY), strokeWidth = stroke)
        }

        ToolVisualOverlayStyle.TEXT_CASE_COUNTER -> {
            // Document card with top metric capsules + structured lines
            val cardW = stageW * 0.72f
            val cardH = stageH * 0.84f
            val cLeft = cx - cardW / 2f
            val cTop = cy - cardH / 2f
            drawDogEarSheet(
                topLeft = Offset(cLeft, cTop),
                sheetSize = Size(cardW, cardH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = "TEXT",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            for (i in 0..2) {
                val ly = cTop + cardH * (0.49f + i * 0.15f)
                drawLine(
                    color = if (i == 0) accent else palette.inkMuted.copy(alpha = 0.72f),
                    start = Offset(cLeft + cardW * 0.14f, ly),
                    end = Offset(cLeft + cardW * (if (i == 2) 0.58f else 0.82f), ly),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        ToolVisualOverlayStyle.DEV_CODE_FORMATTER -> {
            // Crisp IDE / JSON editor window with 3 window dots, "{ }", & valid green accent badge
            val winW = stageW * 0.80f
            val winH = stageH * 0.82f
            val wLeft = cx - winW / 2f
            val wTop = cy - winH / 2f
            val r = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            drawRoundRect(palette.paperShadow, Offset(wLeft + 1.5.dp.toPx(), wTop + 2.dp.toPx()), Size(winW, winH), r)
            drawRoundRect(palette.paperSurface, Offset(wLeft, wTop), Size(winW, winH), r)
            drawRoundRect(accent, Offset(wLeft, wTop), Size(winW, winH), r, style = Stroke(width = 1.3.dp.toPx()))
            // Header strip + 3 window dots
            val hdrH = winH * 0.24f
            drawRoundRect(accent.copy(alpha = 0.14f), Offset(wLeft, wTop), Size(winW, hdrH), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            val dotR = if (compact) 1.5.dp.toPx() else 2.2.dp.toPx()
            listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF10B981)).forEachIndexed { i, dc ->
                drawCircle(dc, radius = dotR, center = Offset(wLeft + 7.dp.toPx() + i * dotR * 3.1f, wTop + hdrH * 0.5f))
            }
            // Indented syntax lines
            val syntaxWidths = listOf(0.54f, 0.72f, 0.44f)
            val syntaxOffsets = listOf(0.14f, 0.24f, 0.14f)
            for (i in 0..2) {
                val sy = wTop + hdrH + (winH - hdrH) * (0.26f + i * 0.25f)
                drawLine(
                    color = if (i == 1) altAccent else accent,
                    start = Offset(wLeft + winW * syntaxOffsets[i], sy),
                    end = Offset(wLeft + winW * (syntaxOffsets[i] + syntaxWidths[i] * 0.72f), sy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO -> {
            // Crisp cinema card with equalizer audio spectrum bars + play indicator
            val cardW = stageW * 0.78f
            val cardH = stageH * 0.80f
            val cLeft = cx - cardW / 2f
            val cTop = cy - cardH / 2f
            val r = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            drawRoundRect(palette.paperShadow, Offset(cLeft + 1.5.dp.toPx(), cTop + 2.dp.toPx()), Size(cardW, cardH), r)
            drawRoundRect(palette.paperSurface, Offset(cLeft, cTop), Size(cardW, cardH), r)
            drawRoundRect(accent, Offset(cLeft, cTop), Size(cardW, cardH), r, style = Stroke(width = 1.3.dp.toPx()))

            // Symmetric waveform bars
            val heights = listOf(0.28f, 0.56f, 0.78f, 0.42f, 0.84f, 0.60f, 0.34f)
            val span = cardW * 0.72f
            val barStartX = cx - span / 2f
            val step = span / (heights.size - 1)
            heights.forEachIndexed { idx, frac ->
                val bx = barStartX + idx * step
                val harmonic = if (animPhase == 0f) 1f else 0.78f + 0.22f * kotlin.math.sin((animPhase + idx * 0.14f) * Math.PI.toFloat() * 2f)
                val bh = (cardH * 0.64f * frac * harmonic).coerceAtMost(cardH * 0.76f)
                drawLine(
                    color = if (idx % 2 == 0) accent else altAccent,
                    start = Offset(bx, cy - bh / 2f),
                    end = Offset(bx, cy + bh / 2f),
                    strokeWidth = stroke * 1.15f,
                    cap = StrokeCap.Round,
                )
            }
        }

        ToolVisualOverlayStyle.FINANCE_CALC_CHART,
        ToolVisualOverlayStyle.UTILITY_NOTES_CALC,
        -> {
            // Crisp financial / utility ledger sheet with ascending bar chart & growth trend dot
            val cardW = stageW * 0.74f
            val cardH = stageH * 0.84f
            val cLeft = cx - cardW / 2f
            val cTop = cy - cardH / 2f
            drawDogEarSheet(
                topLeft = Offset(cLeft, cTop),
                sheetSize = Size(cardW, cardH),
                palette = palette,
                ribbonColor = accent,
                ribbonLabel = if (style == ToolVisualOverlayStyle.FINANCE_CALC_CHART) "CALC" else "NOTE",
                textMeasurer = textMeasurer,
                compact = compact,
                borderColor = accent,
            )
            // 4 ascending bar columns
            val baseLineY = cTop + cardH * 0.84f
            val bars = listOf(0.20f, 0.32f, 0.40f, 0.52f)
            val barW = cardW * 0.11f
            val gap = cardW * 0.07f
            val bStart = cLeft + cardW * 0.16f
            bars.forEachIndexed { idx, frac ->
                val bh = cardH * 0.64f * frac
                val bx = bStart + idx * (barW + gap)
                drawRoundRect(
                    color = if (idx == 3) altAccent else accent.copy(alpha = 0.78f),
                    topLeft = Offset(bx, baseLineY - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}
