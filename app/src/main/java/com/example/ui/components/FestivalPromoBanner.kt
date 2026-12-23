package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.store.StoreUrlSanitizer
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

enum class PromoOccasionTheme(
    val wireKey: String,
    val displayTitle: String,
    val defaultBadge: String,
    val gradientColors: List<Color>,
    val accentColor: Color,
    val borderColor: Color,
    val icon: ImageVector,
) {
    DIWALI(
        wireKey = "DIWALI",
        displayTitle = "Diwali Special",
        defaultBadge = "DIWALI OFFER",
        gradientColors = listOf(Color(0xFF4A1308), Color(0xFF9A3412), Color(0xFFD97706)),
        accentColor = Color(0xFFFDE047),
        borderColor = Color(0xFFFBBF24),
        icon = Icons.Rounded.WbSunny,
    ),
    HOLI(
        wireKey = "HOLI",
        displayTitle = "Holi Festival",
        defaultBadge = "HOLI CELEBRATION",
        gradientColors = listOf(Color(0xFF86198F), Color(0xFFDB2777), Color(0xFF0284C7)),
        accentColor = Color(0xFFFEF08A),
        borderColor = Color(0xFFF472B6),
        icon = Icons.Rounded.Celebration,
    ),
    EID(
        wireKey = "EID",
        displayTitle = "Eid Mubarak",
        defaultBadge = "EID SPECIAL",
        gradientColors = listOf(Color(0xFF064E3B), Color(0xFF0F766E), Color(0xFF134E4A)),
        accentColor = Color(0xFFFCD34D),
        borderColor = Color(0xFF34D399),
        icon = Icons.Rounded.NightsStay,
    ),
    NEW_YEAR(
        wireKey = "NEW_YEAR",
        displayTitle = "New Year",
        defaultBadge = "NEW YEAR DEAL",
        gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF7C3AED)),
        accentColor = Color(0xFFFDE047),
        borderColor = Color(0xFFA78BFA),
        icon = Icons.Rounded.AutoAwesome,
    ),
    SUPER_OFFER(
        wireKey = "SUPER_OFFER",
        displayTitle = "Super Offer",
        defaultBadge = "SUPER OFFER",
        gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C), Color(0xFFEA580C)),
        accentColor = Color(0xFFFDE68A),
        borderColor = Color(0xFFFB923C),
        icon = Icons.Rounded.Star,
    ),
    FLASH_SALE(
        wireKey = "FLASH_SALE",
        displayTitle = "Flash Sale",
        defaultBadge = "FLASH SALE",
        gradientColors = listOf(Color(0xFF3B0764), Color(0xFF7E22CE), Color(0xFFDB2777)),
        accentColor = Color(0xFFFDE047),
        borderColor = Color(0xFFE879F9),
        icon = Icons.Rounded.Bolt,
    ),
    SPECIAL_DEAL(
        wireKey = "SPECIAL_DEAL",
        displayTitle = "Special Deal",
        defaultBadge = "SPECIAL DEAL",
        gradientColors = listOf(Color(0xFF0C4A6E), Color(0xFF0369A1), Color(0xFF0D9488)),
        accentColor = Color(0xFF99F6E4),
        borderColor = Color(0xFF38BDF8),
        icon = Icons.Rounded.LocalOffer,
    ),
    INDEPENDENCE(
        wireKey = "INDEPENDENCE",
        displayTitle = "Festive India",
        defaultBadge = "FESTIVE OFFER",
        gradientColors = listOf(Color(0xFFC2410C), Color(0xFF1E3A8A), Color(0xFF15803D)),
        accentColor = Color(0xFFFEF08A),
        borderColor = Color(0xFFFB923C),
        icon = Icons.Rounded.Celebration,
    ),
    DEFAULT(
        wireKey = "DEFAULT",
        displayTitle = "Featured Offer",
        defaultBadge = "LIMITED OFFER",
        gradientColors = listOf(Color(0xFF0F292E), Color(0xFF115E59), Color(0xFF0F766E)),
        accentColor = Color(0xFF5EEAD4),
        borderColor = Color(0xFF2DD4BF),
        icon = Icons.Rounded.LocalOffer,
    );

    companion object {
        fun fromWire(raw: String?, hintText: String = ""): PromoOccasionTheme {
            val clean = raw?.trim()?.uppercase(Locale.ROOT).orEmpty()
            entries.firstOrNull { it.wireKey == clean }?.let { return it }
            // Smart fallback inference from promo code/title when legacy records don't specify occasionTheme yet
            val hay = "$clean $hintText".lowercase(Locale.ROOT)
            return when {
                hay.contains("diwali") || hay.contains("deepavali") || hay.contains("dhanteras") -> DIWALI
                hay.contains("holi") || hay.contains("rang") -> HOLI
                hay.contains("eid") || hay.contains("ramzan") || hay.contains("ramadan") -> EID
                hay.contains("newyear") || hay.contains("new year") || hay.contains("2026") || hay.contains("2027") -> NEW_YEAR
                hay.contains("flash") || hay.contains("lightning") -> FLASH_SALE
                hay.contains("super") || hay.contains("mega") || hay.contains("bumper") -> SUPER_OFFER
                hay.contains("india") || hay.contains("republic") || hay.contains("independence") -> INDEPENDENCE
                hay.contains("special") || hay.contains("deal") || hay.contains("welcome") -> SPECIAL_DEAL
                else -> DEFAULT
            }
        }
    }
}

fun copyPromoCodeWithFeedback(context: Context, code: String) {
    val clean = code.trim().uppercase(Locale.ROOT)
    if (clean.isEmpty()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Promo Code", clean))
    Toast.makeText(context, "Promo code $clean copied!", Toast.LENGTH_SHORT).show()
}

@Composable
fun PromoCopyButton(
    code: String,
    accentColor: Color = Color(0xFFFDE047),
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    var copied by remember(code) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2200L)
            copied = false
        }
    }

    val popScale by animateFloatAsState(
        targetValue = if (copied && !reducedMotion) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "promo_copy_pop",
    )

    Surface(
        onClick = {
            copyPromoCodeWithFeedback(context, code)
            copied = true
        },
        shape = RoundedCornerShape(10.dp),
        color = if (copied) Color(0xFF10B981).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, if (copied) Color(0xFF34D399) else accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
            }
            .testTag("promo_copy_btn_${code.uppercase(Locale.ROOT)}"),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 6.dp else 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = if (copied) "Copied promo code" else "Copy promo code",
                tint = if (copied) Color(0xFF6EE7B7) else accentColor,
                modifier = Modifier.size(if (compact) 13.dp else 14.dp),
            )
            Text(
                text = if (copied) "Copied!" else "Copy",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (copied) Color(0xFFECFDF5) else Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Draws decorative occasion-specific festival artwork (lantern glow, color splashes,
 * crescent & stars, confetti, lightning rays) behind promo cards with zero bitmap bloat.
 */
@Composable
fun OccasionArtworkOverlay(
    theme: PromoOccasionTheme,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (theme) {
            PromoOccasionTheme.DIWALI -> {
                // Warm radial diya glow & golden sparkles
                drawCircle(
                    color = Color(0xFFFDE047).copy(alpha = 0.18f),
                    radius = h * 0.72f,
                    center = Offset(w * 0.88f, h * 0.18f),
                )
                drawCircle(
                    color = Color(0xFFFB923C).copy(alpha = 0.22f),
                    radius = h * 0.45f,
                    center = Offset(w * 0.12f, h * 0.92f),
                )
                // Decorative golden diamond lanterns
                val stars = listOf(
                    Offset(w * 0.78f, h * 0.25f) to 10f,
                    Offset(w * 0.90f, h * 0.52f) to 7f,
                    Offset(w * 0.68f, h * 0.18f) to 6f,
                    Offset(w * 0.84f, h * 0.76f) to 8f,
                )
                stars.forEach { (pt, r) ->
                    val path = Path().apply {
                        moveTo(pt.x, pt.y - r)
                        lineTo(pt.x + r * 0.7f, pt.y)
                        lineTo(pt.x, pt.y + r)
                        lineTo(pt.x - r * 0.7f, pt.y)
                        close()
                    }
                    drawPath(path, Color(0xFFFDE047).copy(alpha = 0.42f))
                }
            }
            PromoOccasionTheme.HOLI -> {
                // Vibrant color splashes
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.20f), radius = h * 0.55f, center = Offset(w * 0.90f, h * 0.16f))
                drawCircle(Color(0xFF22D3EE).copy(alpha = 0.22f), radius = h * 0.46f, center = Offset(w * 0.72f, h * 0.85f))
                drawCircle(Color(0xFFF472B6).copy(alpha = 0.24f), radius = h * 0.36f, center = Offset(w * 0.15f, h * 0.12f))
                drawCircle(Color(0xFF4ADE80).copy(alpha = 0.22f), radius = 14f, center = Offset(w * 0.82f, h * 0.48f))
                drawCircle(Color(0xFFFB923C).copy(alpha = 0.28f), radius = 10f, center = Offset(w * 0.64f, h * 0.32f))
            }
            PromoOccasionTheme.EID -> {
                // Emerald-gold crescent halo and stars
                val cx = w * 0.88f
                val cy = h * 0.28f
                drawCircle(Color(0xFFFCD34D).copy(alpha = 0.20f), radius = h * 0.56f, center = Offset(cx, cy))
                drawCircle(Color(0xFFFDE68A).copy(alpha = 0.35f), radius = 22f, center = Offset(cx, cy))
                drawCircle(Color(0xFF0F766E).copy(alpha = 0.92f), radius = 18f, center = Offset(cx + 8f, cy - 4f))
                drawCircle(Color(0xFFFDE68A).copy(alpha = 0.45f), radius = 4f, center = Offset(w * 0.74f, h * 0.22f))
                drawCircle(Color(0xFFFDE68A).copy(alpha = 0.35f), radius = 3f, center = Offset(w * 0.80f, h * 0.64f))
            }
            PromoOccasionTheme.NEW_YEAR -> {
                // Confetti & firework rings
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.16f), radius = h * 0.60f, center = Offset(w * 0.86f, h * 0.24f))
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.18f), radius = h * 0.42f, center = Offset(w * 0.16f, h * 0.85f))
                listOf(
                    Offset(w * 0.76f, h * 0.20f) to Color(0xFFFDE047),
                    Offset(w * 0.88f, h * 0.44f) to Color(0xFFF472B6),
                    Offset(w * 0.92f, h * 0.72f) to Color(0xFF38BDF8),
                    Offset(w * 0.70f, h * 0.62f) to Color(0xFF4ADE80),
                ).forEach { (pt, col) ->
                    drawCircle(col.copy(alpha = 0.45f), radius = 5f, center = pt)
                }
            }
            else -> {
                // Editorial geometric orbs for Flash Sale, Super Offer, Special Deal, Default
                drawCircle(theme.accentColor.copy(alpha = 0.14f), radius = h * 0.65f, center = Offset(w * 0.92f, h * 0.14f))
                drawCircle(Color.White.copy(alpha = 0.08f), radius = h * 0.45f, center = Offset(w * 0.10f, h * 0.95f))
            }
        }
    }
}

/**
 * Renders the promo banner background: custom uploaded data-URI or https:// URL image with a
 * multi-stop dark readability gradient scrim, falling back cleanly to the selected occasion
 * gradient + vector artwork while loading, on error, or when no image is set.
 */
@Composable
fun PromoBannerBackgroundLayer(
    occasionTheme: PromoOccasionTheme,
    bannerImageUrl: String,
    modifier: Modifier = Modifier,
) {
    val safeSrc = remember(bannerImageUrl) {
        StoreUrlSanitizer.safeBannerImageSource(bannerImageUrl).orEmpty()
    }
    val dataBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = safeSrc) {
        if (safeSrc.startsWith("data:image", ignoreCase = true) && safeSrc.contains(",")) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val b64 = safeSrc.substringAfter(",")
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            value = null
        }
    }
    var remoteLoaded by remember(safeSrc) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(Brush.linearGradient(occasionTheme.gradientColors)),
    ) {
        OccasionArtworkOverlay(theme = occasionTheme, modifier = Modifier.matchParentSize())

        if (dataBitmap != null) {
            Image(
                bitmap = dataBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else if (StoreUrlSanitizer.safeHttpUrl(safeSrc) != null) {
            AsyncImage(
                model = safeSrc,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { remoteLoaded = true },
                onError = { remoteLoaded = false },
                modifier = Modifier.matchParentSize(),
            )
        }

        if (dataBitmap != null || remoteLoaded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xBD080D12),
                                Color(0x94080D12),
                                Color(0xDE080D12),
                            ),
                        ),
                    ),
            )
        }
    }
}

/**
 * Rich, festival-styled Promo Offer Card used across Store Cart, Store Home, and Subscription Plans.
 * Supports custom banner background image (URL or uploaded Data URI), custom Banner Title,
 * Purpose / Offer Reason pill, complete offer text (never a bare number), 1-tap Copy button with
 * "Copied!" feedback, and Apply action.
 */
@Composable
fun FestivalPromoOfferCard(
    code: String,
    fullOfferText: String,
    subtitleText: String,
    occasionTheme: PromoOccasionTheme,
    bannerTitle: String = "",
    promoPurpose: String = "",
    bannerImageUrl: String = "",
    isApplied: Boolean = false,
    onApplyClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cleanTitle = bannerTitle.trim()
    val cleanPurpose = promoPurpose.trim()
    val reducedMotion = rememberReducedMotion()
    val appliedScale by animateFloatAsState(
        targetValue = if (isApplied && !reducedMotion) 1.015f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "promo_card_applied_scale",
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isApplied) Color(0xFF34D399) else occasionTheme.borderColor.copy(alpha = 0.78f),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240),
        label = "promo_card_border",
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = appliedScale
                scaleY = appliedScale
            }
            .fasynqBouncyLaunch(targetScale = 0.97f, enabled = onApplyClick != null)
            .clip(RoundedCornerShape(18.dp))
            .then(if (onApplyClick != null) Modifier.clickable(onClick = onApplyClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isApplied) 1.5.dp else 1.dp,
            color = animatedBorderColor,
        ),
    ) {
        Box {
            PromoBannerBackgroundLayer(
                occasionTheme = occasionTheme,
                bannerImageUrl = bannerImageUrl,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.36f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = occasionTheme.icon,
                                contentDescription = null,
                                tint = occasionTheme.accentColor,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = occasionTheme.defaultBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = occasionTheme.accentColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    if (cleanPurpose.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.38f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Text(
                                text = cleanPurpose,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (isApplied) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF10B981),
                        ) {
                            Text(
                                text = "APPLIED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (cleanTitle.isNotEmpty()) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = fullOfferText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = occasionTheme.accentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = fullOfferText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.36f),
                        border = BorderStroke(1.dp, occasionTheme.accentColor.copy(alpha = 0.62f)),
                    ) {
                        Text(
                            text = code.uppercase(Locale.ROOT),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = occasionTheme.accentColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                    PromoCopyButton(
                        code = code,
                        accentColor = occasionTheme.accentColor,
                        compact = true,
                    )
                    if (onApplyClick != null) {
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = onApplyClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isApplied) Color(0xFF10B981) else Color.White,
                                contentColor = if (isApplied) Color.White else Color(0xFF141413),
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 34.dp),
                        ) {
                            if (isApplied) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = if (isApplied) "Applied" else "Apply",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
