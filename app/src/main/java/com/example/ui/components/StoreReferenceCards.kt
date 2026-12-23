package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.store.EbookDeliveryMode
import com.example.data.store.PlatformLink
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StorePlatformDetector
import com.example.data.store.StorePromoEngine
import com.example.data.store.StoreRatingSummary
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.SplashAuthPalette
import com.example.ui.screens.StoreThumbnailImage
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqPressScale
import java.util.Locale

// Unified Fasynq Store palette tokens (mint-teal Update 5.0)
internal val StoreOceanBlue = Color(0xFF005F55)
internal val StoreOceanDeep = Color(0xFF0B7A6E)
internal val StoreMintBg = Color(0xFFE4FAF4)
internal val StoreMintText = Color(0xFF005F55)
internal val StoreDealCoralBg = Color(0xFFE4FAF4)
internal val StoreDealCoralText = Color(0xFF005F55)
internal val StorePriceTeal = Color(0xFF005F55)
internal val StoreStarAmber = Color(0xFFD97706)

@Composable
internal fun storeEditorialPalette(): SplashAuthPalette {
    return SplashAuthColors.current
}

fun categoryIconForName(name: String): ImageVector {
    val n = name.lowercase(Locale.ROOT)
    return when {
        "electr" in n || "phone" in n || "laptop" in n || "audio" in n -> Icons.Rounded.Devices
        "beauty" in n || "care" in n || "skin" in n || "health" in n -> Icons.Rounded.Spa
        "fashion" in n || "cloth" in n || "wear" in n -> Icons.Rounded.Checkroom
        "book" in n || "guide" in n || "study" in n -> Icons.AutoMirrored.Rounded.MenuBook
        "gadget" in n || "smart" in n || "watch" in n -> Icons.Rounded.Watch
        "finance" in n || "trad" in n || "stock" in n || "wealth" in n -> Icons.AutoMirrored.Rounded.TrendingUp
        "business" in n || "career" in n -> Icons.Rounded.Work
        "exam" in n || "prep" in n || "note" in n -> Icons.Rounded.EditNote
        "self" in n || "mind" in n || "habit" in n || "help" in n -> Icons.Rounded.Lightbulb
        "tech" in n || "cod" in n || "ai" in n || "python" in n || "dev" in n -> Icons.Rounded.Code
        "market" in n || "social" in n || "growth" in n -> Icons.Rounded.Campaign
        else -> Icons.Rounded.Category
    }
}

/**
 * Neo-Mint Editorial Shopping Spotlight Deal Card at top of Shopping tab.
 */
@Composable
fun ShoppingSpotlightDealCard(
    item: StoreItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    val discountPct = item.discountPercent
    val kickerText = buildString {
        append(item.badgeLabel.ifBlank { "SUPER DEAL" }.uppercase())
        if (discountPct > 0) append(" • $discountPct% OFF")
    }
    val platformSummary = remember(item.platformLinks) {
        item.platformLinks
            .map { StorePlatformDetector.detect(it.platform, it.url).displayName }
            .distinct()
            .take(2)
            .joinToString(" • ")
            .ifBlank { item.category.ifBlank { "Verified Deal" } }
    }

    Surface(
        onClick = onClick,
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.97f)
            .testTag("store_shopping_spotlight_${item.itemId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier.size(80.dp),
            ) {
                StoreThumbnailImage(
                    url = item.thumbnailUrl,
                    itemType = StoreItemType.SHOPPING,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.tertiaryContainer,
                ) {
                    Text(
                        text = kickerText,
                        style = AccountType.LabelSm,
                        color = palette.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = item.title,
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (item.lowestPriceInr > 0.0) {
                                StorePromoEngine.formatInr(item.lowestPriceInr)
                            } else {
                                "Check Deal"
                            },
                            style = AccountType.TitleMd,
                            color = palette.primary,
                        )
                        if (item.mrpInr > item.lowestPriceInr && item.lowestPriceInr > 0.0) {
                            Text(
                                text = StorePromoEngine.formatInr(item.mrpInr),
                                style = AccountType.BodySm,
                                textDecoration = TextDecoration.LineThrough,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = platformSummary,
                        style = AccountType.BodySm,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Neo-Mint Editorial 2-Column Shopping Product Card.
 */
@Composable
fun ReferenceShoppingProductCard(
    item: StoreItem,
    onCardClick: () -> Unit,
    onPlatformClick: (PlatformLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    val discountPct = item.discountPercent
    val sortedLinks = remember(item.platformLinks) {
        item.platformLinks.sortedBy { if (it.priceInr > 0.0) it.priceInr else Double.MAX_VALUE }
    }
    val savingsInr = remember(item.mrpInr, item.lowestPriceInr) {
        (item.mrpInr - item.lowestPriceInr).coerceAtLeast(0.0)
    }
    val badgeText = item.badgeLabel.ifBlank {
        if (discountPct > 0) "$discountPct% OFF" else ""
    }
    val storeMetaLabel = remember(sortedLinks, item.category) {
        when {
            sortedLinks.size > 1 -> "${sortedLinks.size} Stores"
            sortedLinks.size == 1 -> StorePlatformDetector.detect(
                sortedLinks.first().platform,
                sortedLinks.first().url,
            ).displayName
            else -> item.category.ifBlank { "Verified" }
        }
    }
    val primaryLink = sortedLinks.firstOrNull()
    val ctaLabel = remember(sortedLinks) {
        when {
            sortedLinks.size > 1 -> "Compare ${sortedLinks.size}"
            sortedLinks.size == 1 -> {
                val brand = StorePlatformDetector.detect(sortedLinks.first().platform, sortedLinks.first().url)
                val custom = sortedLinks.first().buttonText.trim()
                if (custom.isNotBlank() && !custom.equals("Buy Now", ignoreCase = true) && custom.length <= 16) {
                    custom
                } else {
                    "${brand.displayName} Deal"
                }
            }
            else -> "View Deal"
        }
    }

    Surface(
        onClick = onCardClick,
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.96f)
            .testTag("store_shopping_card_${item.itemId}"),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(palette.surfaceContainerLow),
                ) {
                    StoreThumbnailImage(
                        url = item.thumbnailUrl,
                        itemType = StoreItemType.SHOPPING,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (badgeText.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = palette.tertiaryContainer,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = badgeText.uppercase(),
                                style = AccountType.LabelSm,
                                color = palette.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (sortedLinks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            sortedLinks.take(3).forEach { link ->
                                val brand = StorePlatformDetector.detect(link.platform, link.url)
                                Surface(
                                    shape = CircleShape,
                                    color = palette.cardSurface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier.size(22.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        PlatformLogoMark(brand = brand, size = 16.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = storeMetaLabel,
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (item.marketRating > 0.0) {
                            Text(
                                text = String.format(Locale.US, "%.1f ★", item.marketRating),
                                style = AccountType.LabelSm,
                                color = palette.primary,
                                modifier = Modifier.testTag("shopping_market_rating_${item.itemId}"),
                            )
                        }
                    }

                    Text(
                        text = item.title,
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (item.lowestPriceInr > 0.0) {
                                StorePromoEngine.formatInr(item.lowestPriceInr)
                            } else {
                                "Check Deal"
                            },
                            style = AccountType.TitleMd,
                            color = palette.primary,
                        )
                        if (item.mrpInr > item.lowestPriceInr && item.lowestPriceInr > 0.0) {
                            Text(
                                text = StorePromoEngine.formatInr(item.mrpInr),
                                style = AccountType.BodySm,
                                textDecoration = TextDecoration.LineThrough,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }

                    if (savingsInr >= 1.0) {
                        Text(
                            text = "Save ${StorePromoEngine.formatInr(savingsInr)}",
                            style = AccountType.BodySm,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            ) {
                Button(
                    onClick = {
                        if (sortedLinks.size == 1 && primaryLink != null) {
                            onPlatformClick(primaryLink)
                        } else {
                            onCardClick()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("shopping_platform_row_${item.itemId}_0"),
                ) {
                    Text(
                        text = ctaLabel,
                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Neo-Mint Editorial E-book Spotlight Banner Card.
 */
@Composable
fun EbookSpotlightCard(
    item: StoreItem,
    isUnlocked: Boolean,
    ratingSummary: StoreRatingSummary,
    onCardClick: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    val modeBadge = when {
        item.deliveryMode == EbookDeliveryMode.EXTERNAL_LINK -> item.externalPlatform.ifBlank { "EXTERNAL LINK" }.uppercase()
        isUnlocked -> "UNLOCKED • AUDIO READY"
        item.deliveryMode == EbookDeliveryMode.DOWNLOADABLE -> "PDF DOWNLOAD • AUDIO"
        else -> "IN-APP READER • AUDIO"
    }
    val subtitle = when {
        item.deliveryMode == EbookDeliveryMode.IN_APP_READ_ONLY -> "Read & Listen • Screenshot Protected"
        item.deliveryMode == EbookDeliveryMode.DOWNLOADABLE -> "Read & Listen • Downloadable PDF"
        else -> buildList {
            if (item.authorName.isNotBlank()) add("By ${item.authorName}")
            if (item.pageCount > 0) add("${item.pageCount} Pages")
        }.joinToString(" • ").ifBlank { "External Book Store" }
    }

    Surface(
        onClick = onCardClick,
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.97f)
            .testTag("store_ebook_spotlight_${item.itemId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier
                    .width(64.dp)
                    .height(88.dp),
            ) {
                StoreThumbnailImage(
                    url = item.thumbnailUrl,
                    itemType = StoreItemType.EBOOK,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.secondaryContainer,
                ) {
                    Text(
                        text = modeBadge,
                        style = AccountType.LabelSm,
                        color = palette.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = item.title,
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            isUnlocked -> "Read & Listen"
                            item.effectiveFree -> "FREE • Unlock Now"
                            else -> StorePromoEngine.formatInr(item.priceInr)
                        },
                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primary,
                    )
                    if (ratingSummary.reviewCount > 0) {
                        Text(
                            text = String.format(Locale.US, "%.1f ★ (%d)", ratingSummary.averageRating, ratingSummary.reviewCount),
                            style = AccountType.LabelSm,
                            color = palette.primary,
                        )
                    } else {
                        Surface(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(10.dp),
                            color = palette.primary,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = if (isUnlocked) "Open" else "Preview",
                                style = AccountType.LabelSm,
                                color = palette.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Neo-Mint Editorial 2-Column E-book Card.
 */
@Composable
fun ReferenceEbookCard(
    item: StoreItem,
    isUnlocked: Boolean,
    isInCart: Boolean,
    ratingSummary: StoreRatingSummary,
    onCardClick: () -> Unit,
    onBuyNow: () -> Unit,
    onAddToCart: () -> Unit,
    onGetFree: () -> Unit,
    onReadNow: () -> Unit,
    onDownloadNow: () -> Unit,
    onExternalLinkClick: (PlatformLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    val discountPct = item.discountPercent
    val topBadge = when {
        isUnlocked -> "UNLOCKED"
        item.effectiveFree -> "FREE"
        discountPct > 0 -> "$discountPct% OFF"
        item.badgeLabel.isNotBlank() -> item.badgeLabel.uppercase()
        else -> ""
    }
    val modeLabel = when {
        item.deliveryMode == EbookDeliveryMode.EXTERNAL_LINK -> item.externalPlatform.ifBlank { "External" }
        item.deliveryMode == EbookDeliveryMode.DOWNLOADABLE -> "Paid PDF"
        else -> "In-App Reader"
    }
    val ratingText = when {
        ratingSummary.reviewCount > 0 -> String.format(Locale.US, "%.1f ★", ratingSummary.averageRating)
        item.marketRating > 0.0 -> String.format(Locale.US, "%.1f ★", item.marketRating)
        else -> "Audio"
    }
    val authorLine = buildList {
        if (item.authorName.isNotBlank()) add("By ${item.authorName}")
        if (item.pageCount > 0) add("${item.pageCount} Pages") else add(if (item.usesInAppPdfReader) "PDF" else "Digital")
    }.joinToString(" • ")

    Surface(
        onClick = onCardClick,
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.96f)
            .testTag("store_ebook_card_${item.itemId}"),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .background(palette.surfaceContainerLow),
                ) {
                    StoreThumbnailImage(
                        url = item.thumbnailUrl,
                        itemType = StoreItemType.EBOOK,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (topBadge.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = if (isUnlocked) palette.secondaryContainer else palette.tertiaryContainer,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = topBadge,
                                style = AccountType.LabelSm,
                                color = if (isUnlocked) palette.onSecondaryContainer else palette.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = modeLabel,
                            style = AccountType.BodySm,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = ratingText,
                            style = AccountType.LabelSm,
                            color = palette.primary,
                        )
                    }

                    Text(
                        text = item.title,
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = authorLine,
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = when {
                                isUnlocked -> "Unlocked"
                                item.effectiveFree -> "FREE"
                                else -> StorePromoEngine.formatInr(item.priceInr)
                            },
                            style = AccountType.TitleMd,
                            color = palette.primary,
                        )
                        if (!isUnlocked && item.mrpInr > item.priceInr && item.priceInr > 0.0) {
                            Text(
                                text = StorePromoEngine.formatInr(item.mrpInr),
                                style = AccountType.BodySm,
                                textDecoration = TextDecoration.LineThrough,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    item.deliveryMode == EbookDeliveryMode.EXTERNAL_LINK -> {
                        val firstExt = item.resolvedExternalButtons.firstOrNull()
                        Button(
                            onClick = {
                                if (firstExt != null) onExternalLinkClick(firstExt) else onCardClick()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = firstExt?.buttonText?.ifBlank { "Open Link" } ?: "Open Link",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    isUnlocked -> {
                        Button(
                            onClick = onReadNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Read & Listen",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.deliveryMode == EbookDeliveryMode.DOWNLOADABLE) {
                            Surface(
                                onClick = onDownloadNow,
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceContainerLow,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Download PDF",
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    item.effectiveFree -> {
                        Button(
                            onClick = onGetFree,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Unlock Free",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = onBuyNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = if (item.hasFreeDemo) "Read Preview" else "Preview & Buy",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = onAddToCart,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isInCart) palette.secondaryContainer else palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isInCart) palette.primary else palette.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isInCart) Icons.Rounded.CheckCircle else Icons.Rounded.AddShoppingCart,
                                    contentDescription = if (isInCart) "In Cart" else "Add to Cart",
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Neo-Mint Editorial Course Spotlight Card.
 */
@Composable
fun CourseSpotlightCard(
    item: StoreItem,
    isUnlocked: Boolean,
    ratingSummary: StoreRatingSummary,
    onCardClick: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    val discountPct = item.discountPercent
    val lessonCount = item.lessons.size.coerceAtLeast(if (item.videoUrl.isNotBlank()) 1 else 0)
    val badgeText = when {
        isUnlocked -> "ENROLLED • FULL ACCESS"
        item.hasFreeDemo -> "FREE DEMO AVAILABLE"
        discountPct > 0 -> "FEATURED • $discountPct% OFF"
        else -> item.badgeLabel.ifBlank { "VIDEO COURSE" }.uppercase()
    }
    val metaLine = buildList {
        if (lessonCount > 0) add("$lessonCount Lesson${if (lessonCount == 1) "" else "s"}")
        if (item.durationLabel.isNotBlank()) add(item.durationLabel)
        if (item.instructorName.isNotBlank()) add(item.instructorName)
    }.joinToString(" • ")

    Surface(
        onClick = onCardClick,
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.97f)
            .testTag("store_course_spotlight_${item.itemId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceContainerLow),
            ) {
                StoreThumbnailImage(
                    url = item.thumbnailUrl,
                    itemType = StoreItemType.COURSE,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = palette.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.secondaryContainer,
                ) {
                    Text(
                        text = badgeText,
                        style = AccountType.LabelSm,
                        color = palette.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = item.title,
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            isUnlocked -> "Enrolled"
                            item.effectiveFree -> "FREE"
                            else -> StorePromoEngine.formatInr(item.priceInr)
                        },
                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primary,
                    )
                    Surface(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.primary,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = when {
                                isUnlocked -> "Watch"
                                item.hasFreeDemo -> "Free Demo"
                                else -> "View"
                            },
                            style = AccountType.LabelSm,
                            color = palette.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Neo-Mint Editorial 2-Column Video Course Card.
 */
@Composable
fun ReferenceCourseCard(
    item: StoreItem,
    isUnlocked: Boolean,
    isInCart: Boolean,
    ratingSummary: StoreRatingSummary,
    onCardClick: () -> Unit,
    onWatchDemo: () -> Unit,
    onWatchFull: () -> Unit,
    onBuyNow: () -> Unit,
    onAddToCart: () -> Unit,
    onEnrollFree: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    val discountPct = item.discountPercent
    val lessonCount = item.lessons.size.coerceAtLeast(if (item.videoUrl.isNotBlank()) 1 else 0)
    val metaLine = buildList {
        if (lessonCount > 0) add("$lessonCount Lesson${if (lessonCount == 1) "" else "s"}")
        if (item.durationLabel.isNotBlank()) add(item.durationLabel)
    }.joinToString(" • ").ifBlank { item.category.ifBlank { "Video Course" } }

    val statusText = when {
        isUnlocked -> "Enrolled"
        item.hasFreeDemo -> "Free Demo"
        else -> "HD Video"
    }
    val ratingText = when {
        ratingSummary.reviewCount > 0 -> String.format(Locale.US, "%.1f ★", ratingSummary.averageRating)
        item.marketRating > 0.0 -> String.format(Locale.US, "%.1f ★", item.marketRating)
        else -> "HD"
    }
    val topBadge = when {
        isUnlocked -> "ENROLLED"
        item.effectiveFree -> "FREE"
        discountPct > 0 -> "$discountPct% OFF"
        else -> ""
    }

    Surface(
        onClick = onCardClick,
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.96f)
            .testTag("store_course_card_${item.itemId}"),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(palette.surfaceContainerLow),
                ) {
                    StoreThumbnailImage(
                        url = item.thumbnailUrl,
                        itemType = StoreItemType.COURSE,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (topBadge.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = if (isUnlocked) palette.secondaryContainer else palette.tertiaryContainer,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = topBadge,
                                style = AccountType.LabelSm,
                                color = if (isUnlocked) palette.onSecondaryContainer else palette.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play video",
                                tint = palette.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusText,
                            style = AccountType.BodySm,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = ratingText,
                            style = AccountType.LabelSm,
                            color = palette.primary,
                        )
                    }

                    Text(
                        text = item.title,
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = metaLine,
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = when {
                                isUnlocked -> "Unlocked"
                                item.effectiveFree -> "FREE"
                                else -> StorePromoEngine.formatInr(item.priceInr)
                            },
                            style = AccountType.TitleMd,
                            color = palette.primary,
                        )
                        if (!isUnlocked && item.mrpInr > item.priceInr && item.priceInr > 0.0) {
                            Text(
                                text = StorePromoEngine.formatInr(item.mrpInr),
                                style = AccountType.BodySm,
                                textDecoration = TextDecoration.LineThrough,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    isUnlocked -> {
                        Button(
                            onClick = onWatchFull,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Watch Course",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    item.effectiveFree -> {
                        Button(
                            onClick = onEnrollFree,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Enroll Free",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = if (item.hasFreeDemo) onWatchDemo else onBuyNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = if (item.hasFreeDemo) "Preview Demo" else "Enroll & Watch",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = onAddToCart,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isInCart) palette.secondaryContainer else palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isInCart) palette.primary else palette.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isInCart) Icons.Rounded.CheckCircle else Icons.Rounded.AddShoppingCart,
                                    contentDescription = if (isInCart) "In Cart" else "Add to Cart",
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
