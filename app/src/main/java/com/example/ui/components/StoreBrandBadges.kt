package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.store.DetectedPlatformBrand
import com.example.data.store.PlatformBrandKey
import com.example.data.store.PlatformLink
import com.example.data.store.StorePlatformDetector
import com.example.data.store.StorePromoEngine

/**
 * Crisp vector / custom Canvas brand emblem for major Indian & global shopping platforms
 * (Flipkart, Amazon, Meesho, JioMart, Myntra, Nykaa, AJIO, Croma, Tata CLiQ, Blinkit, etc.)
 * replacing generic 2-letter text initials.
 */
@Composable
fun PlatformLogoMark(
    brand: DetectedPlatformBrand,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val corner = (size.value * 0.28f).dp
    val primary = Color(brand.accentHex)
    val secondary = Color(brand.secondaryHex)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(
                when (brand.brandKey) {
                    PlatformBrandKey.MEESHO -> Brush.linearGradient(listOf(Color(0xFF8E1B7B), Color(0xFFF43397)))
                    PlatformBrandKey.MYNTRA -> Brush.linearGradient(listOf(Color(0xFFFF3F6C), Color(0xFFFF902A)))
                    PlatformBrandKey.FLIPKART -> Brush.linearGradient(listOf(Color(0xFF1D63DC), Color(0xFF2874F0)))
                    PlatformBrandKey.AMAZON -> Brush.linearGradient(listOf(Color(0xFF131921), Color(0xFF232F3E)))
                    PlatformBrandKey.JIOMART -> Brush.linearGradient(listOf(Color(0xFF0078AD), Color(0xFF005B87)))
                    PlatformBrandKey.NYKAA -> Brush.linearGradient(listOf(Color(0xFFFC2779), Color(0xFFE01564)))
                    PlatformBrandKey.BLINKIT -> Brush.linearGradient(listOf(Color(0xFFF8CB46), Color(0xFFF5B82E)))
                    else -> Brush.linearGradient(listOf(primary, primary.copy(alpha = 0.85f)))
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (brand.brandKey) {
            PlatformBrandKey.AMAZON -> {
                // Stylized bold lowercase "a" + signature warm-orange curved smile arrow
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "a",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.50f).sp,
                        lineHeight = (size.value * 0.50f).sp,
                        modifier = Modifier.padding(bottom = (size.value * 0.14f).dp),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        val strokeW = (w * 0.085f).coerceAtLeast(1.6f)
                        val smile = Path().apply {
                            moveTo(w * 0.20f, h * 0.72f)
                            quadraticTo(w * 0.50f, h * 0.90f, w * 0.80f, h * 0.69f)
                        }
                        drawPath(
                            path = smile,
                            color = Color(0xFFFF9900),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                        val tip = Path().apply {
                            moveTo(w * 0.72f, h * 0.66f)
                            lineTo(w * 0.82f, h * 0.68f)
                            lineTo(w * 0.77f, h * 0.78f)
                        }
                        drawPath(
                            path = tip,
                            color = Color(0xFFFF9900),
                            style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
            }

            PlatformBrandKey.FLIPKART -> {
                // Iconic Flipkart yellow shopping-bag emblem + bold italic blue "f"
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        // Yellow shopping bag body
                        drawRoundRect(
                            color = Color(0xFFFFE500),
                            topLeft = Offset(w * 0.17f, h * 0.28f),
                            size = Size(w * 0.66f, h * 0.56f),
                            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                        )
                        // Bag handle arc
                        val handle = Path().apply {
                            moveTo(w * 0.34f, h * 0.30f)
                            quadraticTo(w * 0.50f, h * 0.09f, w * 0.66f, h * 0.30f)
                        }
                        drawPath(
                            path = handle,
                            color = Color(0xFFFFE500),
                            style = Stroke(width = (w * 0.09f).coerceAtLeast(1.8f), cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "f",
                        color = Color(0xFF1D63DC),
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = (size.value * 0.48f).sp,
                        lineHeight = (size.value * 0.48f).sp,
                        modifier = Modifier.padding(top = (size.value * 0.12f).dp),
                    )
                }
            }

            PlatformBrandKey.MEESHO -> {
                // Signature Meesho twin-arch ribbon "m" drawn cleanly on Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val strokeW = (w * 0.115f).coerceAtLeast(2.0f)
                    val mPath = Path().apply {
                        moveTo(w * 0.19f, h * 0.72f)
                        lineTo(w * 0.19f, h * 0.43f)
                        quadraticTo(w * 0.19f, h * 0.26f, w * 0.345f, h * 0.26f)
                        quadraticTo(w * 0.50f, h * 0.26f, w * 0.50f, h * 0.43f)
                        lineTo(w * 0.50f, h * 0.70f)
                        moveTo(w * 0.50f, h * 0.43f)
                        quadraticTo(w * 0.50f, h * 0.26f, w * 0.655f, h * 0.26f)
                        quadraticTo(w * 0.81f, h * 0.26f, w * 0.81f, h * 0.43f)
                        lineTo(w * 0.81f, h * 0.72f)
                    }
                    drawPath(
                        path = mPath,
                        color = Color.White,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    // Subtle golden dot accent
                    drawCircle(
                        color = Color(0xFFFFD60A),
                        radius = w * 0.06f,
                        center = Offset(w * 0.82f, h * 0.22f),
                    )
                }
            }

            PlatformBrandKey.JIOMART -> {
                // JioMart emblem: crimson inner circle + crisp white shopping cart glyph
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        drawCircle(
                            color = Color(0xFFE31E24),
                            radius = w * 0.37f,
                            center = Offset(w * 0.50f, h * 0.50f),
                        )
                        val sw = (w * 0.075f).coerceAtLeast(1.5f)
                        val cart = Path().apply {
                            moveTo(w * 0.28f, h * 0.38f)
                            lineTo(w * 0.36f, h * 0.38f)
                            lineTo(w * 0.43f, h * 0.60f)
                            lineTo(w * 0.68f, h * 0.60f)
                            lineTo(w * 0.73f, h * 0.44f)
                            lineTo(w * 0.39f, h * 0.44f)
                        }
                        drawPath(cart, Color.White, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.46f, h * 0.69f))
                        drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.65f, h * 0.69f))
                    }
                }
            }

            PlatformBrandKey.MYNTRA -> {
                // Iconic colorful geometric "M" ribbon mark
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val sw = (w * 0.12f).coerceAtLeast(2.2f)
                    val path = Path().apply {
                        moveTo(w * 0.20f, h * 0.74f)
                        lineTo(w * 0.32f, h * 0.28f)
                        lineTo(w * 0.50f, h * 0.58f)
                        lineTo(w * 0.68f, h * 0.28f)
                        lineTo(w * 0.80f, h * 0.74f)
                    }
                    drawPath(path, Color.White, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }

            PlatformBrandKey.NYKAA -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "N",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.54f).sp,
                    )
                }
            }

            PlatformBrandKey.AJIO -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "A",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.54f).sp,
                    )
                }
            }

            PlatformBrandKey.CROMA -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val sw = (w * 0.11f).coerceAtLeast(2f)
                    drawArc(
                        color = Color(0xFF12DAA8),
                        startAngle = 40f,
                        sweepAngle = 280f,
                        useCenter = false,
                        topLeft = Offset(w * 0.22f, h * 0.22f),
                        size = Size(w * 0.56f, h * 0.56f),
                        style = Stroke(width = sw, cap = StrokeCap.Round),
                    )
                }
            }

            PlatformBrandKey.BLINKIT -> {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Blinkit",
                    tint = Color(0xFF0C831F),
                    modifier = Modifier.size((size.value * 0.62f).dp),
                )
            }

            PlatformBrandKey.PLAY_BOOKS -> {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Google Play Books",
                    tint = Color.White,
                    modifier = Modifier.size((size.value * 0.66f).dp),
                )
            }

            PlatformBrandKey.KINDLE -> {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = "Kindle",
                    tint = Color.White,
                    modifier = Modifier.size((size.value * 0.56f).dp),
                )
            }

            PlatformBrandKey.UDEMY -> {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = "Udemy",
                    tint = Color.White,
                    modifier = Modifier.size((size.value * 0.58f).dp),
                )
            }

            PlatformBrandKey.TATA_CLIQ, PlatformBrandKey.SNAPDEAL -> {
                Icon(
                    imageVector = Icons.Rounded.LocalMall,
                    contentDescription = brand.displayName,
                    tint = Color.White,
                    modifier = Modifier.size((size.value * 0.56f).dp),
                )
            }

            PlatformBrandKey.CUSTOM -> {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = brand.displayName,
                    tint = Color.White,
                    modifier = Modifier.size((size.value * 0.56f).dp),
                )
            }
        }
    }
}

/**
 * Compact, Flipkart/Amazon/Meesho-style platform pill for Shopping feed cards.
 * Keeps cards crisp, tight, and scannable without bloated multi-line bars.
 */
@Composable
fun PlatformCompactChip(
    link: PlatformLink,
    isBestPrice: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = StorePlatformDetector.detect(link.platform, link.url)
    val accent = if (brand.brandKey == PlatformBrandKey.AMAZON) Color(0xFFD97706) else Color(brand.accentHex)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isBestPrice) {
            Color(0xFF15803D).copy(alpha = 0.09f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isBestPrice) 1.25.dp else 1.dp,
            color = if (isBestPrice) Color(0xFF15803D).copy(alpha = 0.55f) else accent.copy(alpha = 0.30f),
        ),
        modifier = modifier.heightIn(min = 40.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PlatformLogoMark(brand = brand, size = 22.dp)
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = brand.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (isBestPrice) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF15803D)),
                        )
                    }
                }
                val sub = if (link.priceInr > 0.0) {
                    StorePromoEngine.formatInr(link.priceInr)
                } else {
                    link.buttonText.ifBlank { "Check Deal" }
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isBestPrice) Color(0xFF15803D) else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open ${brand.displayName}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/**
 * Neo-Mint Editorial platform comparison row card for the full-screen Shopping Product Detail page.
 */
@Composable
fun PlatformComparisonCard(
    link: PlatformLink,
    mrpInr: Double,
    isBestPrice: Boolean,
    index: Int,
    itemId: String,
    onClick: () -> Unit,
) {
    val palette = storeEditorialPalette()
    val brand = StorePlatformDetector.detect(link.platform, link.url)
    val discountPct = if (mrpInr > link.priceInr && link.priceInr > 0.0) {
        (((mrpInr - link.priceInr) / mrpInr) * 100.0).toInt().coerceIn(1, 95)
    } else {
        0
    }
    val titleSuffix = when {
        link.badgeText.isNotBlank() -> " • ${link.badgeText}"
        isBestPrice -> " • Best Price"
        else -> ""
    }
    val subText = if (link.priceInr > 0.0) {
        buildString {
            append(StorePromoEngine.formatInr(link.priceInr))
            if (discountPct > 0 && mrpInr > link.priceInr) {
                append(" ($discountPct% off ${StorePromoEngine.formatInr(mrpInr)})")
            }
        }
    } else {
        "Tap to check live price"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isBestPrice) palette.secondaryContainer else palette.surfaceContainerLow,
        border = BorderStroke(
            width = if (isBestPrice) 1.5.dp else 1.dp,
            color = if (isBestPrice) palette.primary else palette.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlatformLogoMark(brand = brand, size = 36.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${brand.displayName}$titleSuffix",
                    style = com.example.ui.screens.AccountType.LabelLg,
                    color = if (isBestPrice) palette.onSecondaryContainer else palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subText,
                    style = com.example.ui.screens.AccountType.BodySm,
                    color = if (isBestPrice) palette.onSecondaryContainer else palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBestPrice) palette.primary else palette.cardSurface,
                    contentColor = if (isBestPrice) palette.onPrimary else palette.onSurface,
                ),
                border = if (isBestPrice) null else BorderStroke(1.dp, palette.outlineVariant),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .testTag("detail_platform_btn_${index}_$itemId"),
            ) {
                Text(
                    text = link.buttonText.ifBlank { "Buy Now" },
                    style = com.example.ui.screens.AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
        }
    }
}
