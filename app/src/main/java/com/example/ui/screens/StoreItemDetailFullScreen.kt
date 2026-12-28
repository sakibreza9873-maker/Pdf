package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.account.UserAccount
import com.example.data.store.CourseLesson
import com.example.data.store.EbookDeliveryMode
import com.example.data.store.PlatformLink
import com.example.data.store.StoreComment
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StorePlatformDetector
import com.example.data.store.StorePromo
import com.example.data.store.StorePromoEngine
import com.example.data.store.StoreRatingSummary
import com.example.data.store.StoreReview
import com.example.ui.components.DigitalRatingBadge
import com.example.ui.components.FestivalPromoOfferCard
import com.example.ui.components.MarketRatingBadge
import com.example.ui.components.PlatformComparisonCard
import com.example.ui.components.PlatformLogoMark
import com.example.ui.components.PromoOccasionTheme
import com.example.ui.components.ShoppingCommentsSectionCard
import com.example.ui.components.StoreReviewsSectionCard
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import java.util.Locale

private val DetailHeadlineLg = TextStyle(
    fontFamily = SpaceGroteskFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 27.sp,
    lineHeight = 33.sp,
    letterSpacing = (-0.5).sp,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreItemDetailFullScreen(
    item: StoreItem,
    isUnlocked: Boolean,
    isInCart: Boolean,
    cartCount: Int,
    isCheckoutBusy: Boolean,
    savedProgressFraction: Double = 0.0,
    savedLessonIndex: Int = 0,
    reviews: List<StoreReview> = emptyList(),
    ratingSummary: StoreRatingSummary = StoreRatingSummary(),
    isSubmittingReview: Boolean = false,
    likingReviewIds: Set<String> = emptySet(),
    comments: List<StoreComment> = emptyList(),
    isSubmittingComment: Boolean = false,
    eligiblePromos: List<StorePromo>,
    allPromos: List<StorePromo>,
    userRedemptions: Map<String, Int>,
    userProfile: UserAccount?,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onPlatformClick: (PlatformLink) -> Unit,
    onExternalEbookClick: () -> Unit,
    onBuyWithPromo: (String?) -> Unit,
    onAddToCart: () -> Unit,
    onReadEbook: () -> Unit,
    onDownloadEbook: () -> Unit,
    onWatchCourse: (demoOnly: Boolean, startLessonIndex: Int) -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit = { _, _ -> },
    onToggleLikeReview: (StoreReview) -> Unit = {},
    onSubmitComment: (comment: String, onDone: (Boolean) -> Unit) -> Unit = { _, _ -> },
    onDeleteComment: (StoreComment) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    var singlePromoInput by remember(item.itemId) { mutableStateOf("") }
    var appliedSinglePromo by remember(item.itemId) { mutableStateOf<String?>(null) }
    var courseSectionTab by remember(item.itemId) { mutableIntStateOf(0) } // 0 = Overview, 1 = Curriculum
    var fullPreviewImageUrl by remember(item.itemId) { mutableStateOf<String?>(null) }

    BackHandler(onBack = {
        if (fullPreviewImageUrl != null) {
            fullPreviewImageUrl = null
        } else {
            onBack()
        }
    })

    // Full-screen image inspector overlay when tapping "Full Preview"
    if (fullPreviewImageUrl != null) {
        val reduceMotion = rememberReducedMotion()
        val modalScale = remember { Animatable(if (reduceMotion) 1f else 0.92f) }
        val modalAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
        LaunchedEffect(fullPreviewImageUrl, reduceMotion) {
            if (reduceMotion) {
                modalScale.snapTo(1f)
                modalAlpha.snapTo(1f)
            } else {
                launch {
                    modalScale.animateTo(
                        1f,
                        spring(dampingRatio = 0.78f, stiffness = 260f),
                    )
                }
                launch {
                    modalAlpha.animateTo(1f, tween(180))
                }
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = modalScale.value
                    scaleY = modalScale.value
                    alpha = modalAlpha.value
                }
                .testTag("store_detail_full_image_preview"),
            color = Color.Black,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                StoreThumbnailImage(
                    url = fullPreviewImageUrl.orEmpty(),
                    itemType = item.itemType,
                    contentDescription = item.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 56.dp),
                )
                Surface(
                    onClick = { fullPreviewImageUrl = null },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .testTag("store_detail_close_full_preview"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Full Preview", tint = Color.White)
                    }
                }
                Text(
                    text = item.title,
                    style = AccountType.TitleMd,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(16.dp),
                )
            }
        }
        return
    }

    val isDigitalPaid = (
        (item.itemType == StoreItemType.EBOOK && item.deliveryMode != EbookDeliveryMode.EXTERNAL_LINK) ||
            item.itemType == StoreItemType.COURSE
        ) && !item.effectiveFree && !isUnlocked

    val singleSummary = remember(item, appliedSinglePromo, allPromos, userRedemptions, userProfile) {
        StorePromoEngine.calculateCartSummary(
            cartItems = listOf(item),
            appliedPromoCode = appliedSinglePromo,
            promos = allPromos,
            userUid = userProfile?.userId.orEmpty(),
            userFsqId = userProfile?.fsqId.orEmpty(),
            userEmail = userProfile?.email.orEmpty(),
            userRedemptionCountByPromoId = userRedemptions,
        )
    }

    val typeLabel = when (item.itemType) {
        StoreItemType.SHOPPING -> "SHOPPING DEAL"
        StoreItemType.EBOOK -> "DIGITAL E-BOOK"
        StoreItemType.COURSE -> "VIDEO COURSE"
    }

    val discountPct = item.discountPercent
    val sortedShoppingLinks = remember(item.platformLinks) {
        item.platformLinks.sortedBy { if (it.priceInr > 0.0) it.priceInr else Double.MAX_VALUE }
    }
    val bestShoppingPrice = remember(sortedShoppingLinks) {
        sortedShoppingLinks.firstOrNull { it.priceInr > 0.0 }?.priceInr
    }

    val resolvedCourseLessons = remember(item) {
        if (item.itemType != StoreItemType.COURSE) {
            emptyList()
        } else {
            val list = mutableListOf<CourseLesson>()
            if (item.hasFreeDemo && item.demoVideoUrl.isNotBlank()) {
                list += CourseLesson(
                    title = "Free Demo Preview",
                    videoUrl = item.demoVideoUrl,
                    durationLabel = "Demo",
                    isDemo = true,
                )
            }
            if (item.lessons.isNotEmpty()) {
                list += item.lessons
            } else if (item.videoUrl.isNotBlank()) {
                list += CourseLesson(
                    title = "Full Course Video",
                    videoUrl = item.videoUrl,
                    durationLabel = item.durationLabel.ifBlank { "Full" },
                    isDemo = item.effectiveFree,
                )
            }
            list
        }
    }

    val galleryUrls = remember(item.thumbnailUrl, item.galleryUrls) {
        item.resolvedGalleryUrls.ifEmpty { listOf(item.thumbnailUrl) }
    }
    val pagerState = rememberPagerState(pageCount = { galleryUrls.size.coerceAtLeast(1) })
    val savingsInr = remember(item.mrpInr, item.lowestPriceInr) {
        (item.mrpInr - item.lowestPriceInr).coerceAtLeast(0.0)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_item_detail_fullscreen"),
        color = palette.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                // Contextual Detail Header matching Bento Editorial Glass specs
                val reduceDetailMotion = rememberReducedMotion()
                val detailCartScale = remember { Animatable(1f) }
                LaunchedEffect(cartCount, reduceDetailMotion) {
                    if (!reduceDetailMotion && cartCount > 0) {
                        detailCartScale.snapTo(1.22f)
                        detailCartScale.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        )
                    } else {
                        detailCartScale.snapTo(1f)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBack)
                                .testTag("store_detail_back_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to Store",
                                        tint = palette.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = typeLabel,
                                style = AccountType.LabelSm,
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.title,
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = detailCartScale.value
                                scaleY = detailCartScale.value
                            }
                            .clip(CircleShape)
                            .clickable(onClick = onOpenCart)
                            .testTag("store_detail_cart_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        if (cartCount > 0) {
                                            Badge(
                                                containerColor = palette.primary,
                                                contentColor = palette.onPrimary,
                                            ) {
                                                Text("$cartCount", style = AccountType.LabelSm)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingCart,
                                        contentDescription = "Open Cart",
                                        tint = palette.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (item.itemType) {
                        // ==========================================
                        // 1. SHOPPING PRODUCT DETAIL VIEW
                        // ==========================================
                        StoreItemType.SHOPPING -> {
                            // 1A. Gallery Card
                            item(key = "detail_shopping_gallery") {
                                Surface(
                                    shape = StudioGrid.ShapeBentoTile,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fasynqCardEntrance(delayMillis = 0),
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .background(palette.surfaceContainerLow),
                                        ) {
                                            if (galleryUrls.size > 1) {
                                                HorizontalPager(
                                                    state = pagerState,
                                                    modifier = Modifier.fillMaxSize(),
                                                ) { page ->
                                                    StoreThumbnailImage(
                                                        url = galleryUrls[page],
                                                        itemType = StoreItemType.SHOPPING,
                                                        contentDescription = "${item.title} photo ${page + 1}",
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clickable { fullPreviewImageUrl = galleryUrls[page] },
                                                    )
                                                }
                                            } else {
                                                val primaryImg = galleryUrls.firstOrNull().orEmpty()
                                                StoreThumbnailImage(
                                                    url = primaryImg,
                                                    itemType = StoreItemType.SHOPPING,
                                                    contentDescription = item.title,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clickable {
                                                            if (primaryImg.isNotBlank()) fullPreviewImageUrl = primaryImg
                                                        },
                                                )
                                            }

                                            if (discountPct > 0 || item.badgeLabel.isNotBlank()) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = palette.tertiaryContainer,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(12.dp),
                                                ) {
                                                    Text(
                                                        text = item.badgeLabel.ifBlank { "$discountPct% OFF" }.uppercase(),
                                                        style = AccountType.LabelSm,
                                                        color = palette.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }

                                            val activeUrl = galleryUrls.getOrNull(pagerState.currentPage).orEmpty()
                                            if (activeUrl.isNotBlank()) {
                                                Surface(
                                                    onClick = { fullPreviewImageUrl = activeUrl },
                                                    shape = CircleShape,
                                                    color = palette.cardSurface,
                                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(12.dp)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("detail_hero_full_preview_btn"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Fullscreen,
                                                            contentDescription = null,
                                                            tint = palette.onSurface,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(
                                                            text = "Full Preview",
                                                            style = AccountType.LabelSm,
                                                            color = palette.onSurface,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (galleryUrls.size > 1) {
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                itemsIndexed(galleryUrls) { idx, imgUrl ->
                                                    val selected = pagerState.currentPage == idx
                                                    Surface(
                                                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(
                                                            width = if (selected) 2.dp else 1.dp,
                                                            color = if (selected) palette.primary else palette.outlineVariant,
                                                        ),
                                                        modifier = Modifier
                                                            .size(56.dp)
                                                            .testTag("detail_gallery_thumb_$idx"),
                                                    ) {
                                                        StoreThumbnailImage(
                                                            url = imgUrl,
                                                            itemType = StoreItemType.SHOPPING,
                                                            contentDescription = "Photo ${idx + 1}",
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.outlineVariant)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${sortedShoppingLinks.size.coerceAtLeast(1)} Verified Store${if (sortedShoppingLinks.size == 1) "" else "s"} • ${pagerState.currentPage + 1}/${galleryUrls.size.coerceAtLeast(1)} Images",
                                                style = AccountType.BodySm,
                                                color = palette.onSurfaceVariant,
                                            )
                                            if (item.category.isNotBlank()) {
                                                Text(
                                                    text = "#${item.category}",
                                                    style = AccountType.LabelSm,
                                                    color = palette.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 1B. Price, Rating & Details Card
                            item(key = "detail_shopping_info") {
                                Surface(
                                    shape = StudioGrid.ShapeBentoTile,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fasynqCardEntrance(delayMillis = 40),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (item.marketRating > 0.0) {
                                                MarketRatingBadge(
                                                    rating = item.marketRating,
                                                    compact = false,
                                                    modifier = Modifier.testTag("detail_shopping_market_rating"),
                                                )
                                            } else {
                                                Spacer(Modifier.width(1.dp))
                                            }
                                            if (savingsInr >= 1.0) {
                                                Text(
                                                    text = "Save ${StorePromoEngine.formatInr(savingsInr)}",
                                                    style = AccountType.LabelSm,
                                                    color = palette.primary,
                                                )
                                            }
                                        }

                                        Text(
                                            text = item.title,
                                            style = AccountType.HeadlineMd,
                                            color = palette.onSurface,
                                        )

                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = if (item.lowestPriceInr > 0.0) {
                                                    StorePromoEngine.formatInr(item.lowestPriceInr)
                                                } else {
                                                    "Check Live Price"
                                                },
                                                style = DetailHeadlineLg,
                                                color = palette.primary,
                                            )
                                            if (item.mrpInr > item.lowestPriceInr && item.lowestPriceInr > 0.0) {
                                                Text(
                                                    text = StorePromoEngine.formatInr(item.mrpInr),
                                                    style = AccountType.BodyMd,
                                                    textDecoration = TextDecoration.LineThrough,
                                                    color = palette.onSurfaceVariant,
                                                    modifier = Modifier.padding(bottom = 3.dp),
                                                )
                                            }
                                        }

                                        if (item.description.isNotBlank()) {
                                            HorizontalDivider(color = palette.outlineVariant)
                                            Text(
                                                text = item.description,
                                                style = AccountType.BodyMd,
                                                color = palette.onSurfaceVariant,
                                            )
                                        }

                                        if (item.highlights.isNotEmpty()) {
                                            HorizontalDivider(color = palette.outlineVariant)
                                            Text(
                                                text = "Key Highlights",
                                                style = AccountType.LabelLg,
                                                color = palette.onSurface,
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                item.highlights.forEach { hl ->
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = palette.primary,
                                                            modifier = Modifier
                                                                .padding(top = 2.dp)
                                                                .size(16.dp),
                                                        )
                                                        Text(
                                                            text = hl,
                                                            style = AccountType.BodyMd,
                                                            color = palette.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (item.keywords.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                item.keywords.take(8).forEach { tag ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = palette.surfaceContainerLow,
                                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                                    ) {
                                                        Text(
                                                            text = "#$tag",
                                                            style = AccountType.LabelSm,
                                                            color = palette.primary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 1C. Compare Prices Across Stores
                            item(key = "detail_shopping_platforms") {
                                Surface(
                                    shape = StudioGrid.ShapeBentoTile,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fasynqCardEntrance(delayMillis = 80),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Compare Prices Across Stores",
                                                style = AccountType.TitleMd,
                                                color = palette.onSurface,
                                            )
                                            Text(
                                                text = "${sortedShoppingLinks.size} STORE${if (sortedShoppingLinks.size == 1) "" else "S"}",
                                                style = AccountType.LabelSm,
                                                color = palette.primary,
                                            )
                                        }

                                        if (sortedShoppingLinks.isEmpty()) {
                                            Text(
                                                text = "No platform store links attached yet.",
                                                style = AccountType.BodySm,
                                                color = palette.onSurfaceVariant,
                                            )
                                        } else {
                                            sortedShoppingLinks.forEachIndexed { idx, link ->
                                                val isBestPrice = bestShoppingPrice != null && link.priceInr > 0.0 && link.priceInr == bestShoppingPrice && sortedShoppingLinks.size > 1
                                                PlatformComparisonCard(
                                                    link = link,
                                                    mrpInr = item.mrpInr,
                                                    isBestPrice = isBestPrice,
                                                    index = idx,
                                                    itemId = item.itemId,
                                                    onClick = { onPlatformClick(link) },
                                                )
                                            }
                                        }

                                        if (item.externalButtons.isNotEmpty()) {
                                            HorizontalDivider(color = palette.outlineVariant)
                                            Text(
                                                text = "More Actions",
                                                style = AccountType.LabelLg,
                                                color = palette.onSurface,
                                            )
                                            item.externalButtons.forEachIndexed { idx, btn ->
                                                val brand = StorePlatformDetector.detect(btn.platform, btn.url)
                                                OutlinedButton(
                                                    onClick = { onPlatformClick(btn) },
                                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 46.dp)
                                                        .testTag("detail_shopping_custom_btn_${idx}_${item.itemId}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                ) {
                                                    PlatformLogoMark(brand = brand, size = 20.dp)
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = btn.buttonText.ifBlank { "Open ${brand.displayName}" },
                                                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                        color = palette.onSurface,
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 1D. Shopping Comments Section (NO review form on Shopping!)
                            item(key = "detail_shopping_comments_section") {
                                ShoppingCommentsSectionCard(
                                    itemId = item.itemId,
                                    currentUserId = userProfile?.userId.orEmpty(),
                                    isCommentBlocked = userProfile?.isCommentBlocked == true,
                                    comments = comments,
                                    isSubmitting = isSubmittingComment,
                                    onSubmitComment = onSubmitComment,
                                    onDeleteOwnComment = onDeleteComment,
                                )
                            }
                        }

                        // ==========================================
                        // 2. DIGITAL E-BOOK DETAIL VIEW
                        // ==========================================
                        StoreItemType.EBOOK -> {
                            // 2A. Cover, In-App Reader & Audio Bar, and Primary 2-Button Row
                            item(key = "detail_ebook_hero_card") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Surface(
                                                onClick = {
                                                    if (item.thumbnailUrl.isNotBlank()) fullPreviewImageUrl = item.thumbnailUrl
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = palette.surfaceContainerLow,
                                                border = BorderStroke(1.dp, palette.outlineVariant),
                                                modifier = Modifier
                                                    .width(96.dp)
                                                    .height(128.dp)
                                                    .testTag("detail_hero_full_preview_btn"),
                                            ) {
                                                StoreThumbnailImage(
                                                    url = item.thumbnailUrl,
                                                    itemType = StoreItemType.EBOOK,
                                                    contentDescription = item.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }

                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 128.dp),
                                                verticalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    val topPill = when {
                                                        isUnlocked -> "UNLOCKED"
                                                        item.effectiveFree -> "FREE"
                                                        discountPct > 0 -> "$discountPct% OFF"
                                                        item.badgeLabel.isNotBlank() -> item.badgeLabel.uppercase()
                                                        else -> "E-BOOK"
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isUnlocked) palette.secondaryContainer else palette.tertiaryContainer,
                                                    ) {
                                                        Text(
                                                            text = topPill,
                                                            style = AccountType.LabelSm,
                                                            color = if (isUnlocked) palette.onSecondaryContainer else palette.onTertiaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = item.title,
                                                        style = AccountType.TitleLg,
                                                        color = palette.onSurface,
                                                    )
                                                    val metaText = buildList {
                                                        if (item.authorName.isNotBlank()) add("By ${item.authorName}")
                                                        if (item.usesInAppPdfReader) add("PDF")
                                                        if (item.pageCount > 0) add("${item.pageCount} Pages")
                                                        if (item.pdfSizeBytes > 0L) {
                                                            add(String.format(Locale.US, "%.2f MB", item.pdfSizeBytes / (1024.0 * 1024.0)))
                                                        }
                                                    }.joinToString(" • ")
                                                    if (metaText.isNotBlank()) {
                                                        Text(
                                                            text = metaText,
                                                            style = AccountType.BodySm,
                                                            color = palette.onSurfaceVariant,
                                                        )
                                                    }
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.Bottom,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Text(
                                                        text = when {
                                                            isUnlocked -> "Unlocked"
                                                            item.effectiveFree -> "FREE"
                                                            else -> StorePromoEngine.formatInr(item.priceInr)
                                                        },
                                                        style = AccountType.HeadlineMd,
                                                        color = palette.primary,
                                                    )
                                                    if (!isUnlocked && item.mrpInr > item.priceInr && item.priceInr > 0.0) {
                                                        Text(
                                                            text = StorePromoEngine.formatInr(item.mrpInr),
                                                            style = AccountType.BodyMd,
                                                            textDecoration = TextDecoration.LineThrough,
                                                            color = palette.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // In-App Reader & Audio Strip
                                        if (item.deliveryMode != EbookDeliveryMode.EXTERNAL_LINK) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = palette.surfaceContainerLow,
                                                border = BorderStroke(1.dp, palette.outlineVariant),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                                            contentDescription = null,
                                                            tint = palette.primary,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                        Column {
                                                            Text(
                                                                text = "In-App Reader & Audio",
                                                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                                color = palette.onSurface,
                                                            )
                                                            Text(
                                                                text = if (item.protectScreenshots && item.deliveryMode == EbookDeliveryMode.IN_APP_READ_ONLY) {
                                                                    "Screenshot protected • Read & Listen"
                                                                } else {
                                                                    "Voice selector • Read & Listen"
                                                                },
                                                                style = AccountType.BodySm,
                                                                color = palette.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            when {
                                                                isUnlocked -> onReadEbook()
                                                                item.hasFreeDemo -> onReadEbook()
                                                                item.effectiveFree -> onBuyWithPromo(null)
                                                                else -> if (item.thumbnailUrl.isNotBlank()) fullPreviewImageUrl = item.thumbnailUrl
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = palette.cardSurface,
                                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                                    ) {
                                                        Text(
                                                            text = if (isUnlocked) "Open" else "Preview",
                                                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.primary,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // 2-Button Action Row inside Cover Card
                                        when {
                                            item.deliveryMode == EbookDeliveryMode.EXTERNAL_LINK -> {
                                                val primaryExt = item.resolvedExternalButtons.firstOrNull()
                                                val ctaLabel = primaryExt?.buttonText?.ifBlank { null }
                                                    ?: item.externalButtonText.ifBlank {
                                                        if (item.externalPlatform.isNotBlank()) "Open on ${item.externalPlatform}" else "Order Now"
                                                    }
                                                Button(
                                                    onClick = onExternalEbookClick,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.primary,
                                                        contentColor = palette.onPrimary,
                                                    ),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("detail_ebook_external_cta"),
                                                ) {
                                                    Text(ctaLabel, style = AccountType.LabelLg)
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }

                                            isUnlocked -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Button(
                                                        onClick = onReadEbook,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.primary,
                                                            contentColor = palette.onPrimary,
                                                        ),
                                                        shape = RoundedCornerShape(14.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("detail_unlocked_ebook_cta"),
                                                    ) {
                                                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Read & Listen", style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold))
                                                    }
                                                    if (item.deliveryMode == EbookDeliveryMode.DOWNLOADABLE) {
                                                        OutlinedButton(
                                                            onClick = onDownloadEbook,
                                                            shape = RoundedCornerShape(14.dp),
                                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .testTag("detail_ebook_download_btn"),
                                                        ) {
                                                            Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("Download PDF", style = AccountType.LabelMd, color = palette.onSurface)
                                                        }
                                                    }
                                                }
                                            }

                                            item.effectiveFree -> {
                                                Button(
                                                    onClick = { onBuyWithPromo(null) },
                                                    enabled = !isCheckoutBusy,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.primary,
                                                        contentColor = palette.onPrimary,
                                                    ),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("detail_unlock_free_cta"),
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Unlock Free Now", style = AccountType.LabelLg)
                                                }
                                            }

                                            else -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (isInCart) onOpenCart() else onAddToCart()
                                                        },
                                                        shape = RoundedCornerShape(14.dp),
                                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            containerColor = if (isInCart) palette.secondaryContainer else palette.cardSurface,
                                                            contentColor = palette.onSurface,
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("detail_add_cart_btn"),
                                                    ) {
                                                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = if (isInCart) "View Cart" else "Add to Cart",
                                                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                    Button(
                                                        onClick = { onBuyWithPromo(singleSummary.appliedPromo?.code) },
                                                        enabled = !isCheckoutBusy,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.primary,
                                                            contentColor = palette.onPrimary,
                                                        ),
                                                        shape = RoundedCornerShape(14.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("detail_buy_now_button"),
                                                    ) {
                                                        Text(
                                                            text = if (singleSummary.finalPayableInr <= 0.0) {
                                                                "Unlock Free"
                                                            } else {
                                                                "Pay ${StorePromoEngine.formatInr(singleSummary.finalPayableInr)}"
                                                            },
                                                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2B. Offers & Instant Checkout Card
                            if (isDigitalPaid) {
                                item(key = "detail_ebook_promo_checkout") {
                                    OffersAndCheckoutCard(
                                        palette = palette,
                                        singlePromoInput = singlePromoInput,
                                        appliedSinglePromo = appliedSinglePromo,
                                        singleSummary = singleSummary,
                                        eligiblePromos = eligiblePromos,
                                        onPromoInputChange = { singlePromoInput = it.uppercase() },
                                        onApplyPromo = { appliedSinglePromo = it },
                                    )
                                }
                            }

                            // 2C. About / Highlights / External Store Options Card (if populated)
                            if (item.description.isNotBlank() || item.highlights.isNotEmpty() || item.resolvedExternalButtons.isNotEmpty() || item.keywords.isNotEmpty()) {
                                item(key = "detail_ebook_about_card") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = palette.cardSurface,
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            if (ratingSummary.reviewCount > 0) {
                                                DigitalRatingBadge(
                                                    summary = ratingSummary,
                                                    modifier = Modifier.testTag("detail_digital_rating_summary"),
                                                )
                                            }
                                            if (item.description.isNotBlank()) {
                                                Text(
                                                    text = "About this E-book",
                                                    style = AccountType.TitleMd,
                                                    color = palette.onSurface,
                                                )
                                                Text(
                                                    text = item.description,
                                                    style = AccountType.BodyMd,
                                                    color = palette.onSurfaceVariant,
                                                )
                                            }
                                            if (item.highlights.isNotEmpty()) {
                                                HorizontalDivider(color = palette.outlineVariant)
                                                Text(
                                                    text = "Key Highlights",
                                                    style = AccountType.LabelLg,
                                                    color = palette.onSurface,
                                                )
                                                item.highlights.forEach { hl ->
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.primary, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                                                        Text(hl, style = AccountType.BodyMd, color = palette.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                            if (item.resolvedExternalButtons.isNotEmpty()) {
                                                HorizontalDivider(color = palette.outlineVariant)
                                                Text(
                                                    text = "External Store Options",
                                                    style = AccountType.LabelLg,
                                                    color = palette.onSurface,
                                                )
                                                item.resolvedExternalButtons.forEachIndexed { idx, btn ->
                                                    val brand = StorePlatformDetector.detect(btn.platform, btn.url)
                                                    OutlinedButton(
                                                        onClick = {
                                                            openSafeExternalLink(context, btn.url) { err ->
                                                                android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 46.dp)
                                                            .testTag("detail_ebook_ext_btn_${idx}_${item.itemId}"),
                                                    ) {
                                                        PlatformLogoMark(brand = brand, size = 20.dp)
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(btn.buttonText.ifBlank { "Open on ${brand.displayName}" }, style = AccountType.LabelMd, color = palette.onSurface)
                                                        Spacer(Modifier.width(6.dp))
                                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                            if (item.keywords.isNotEmpty()) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    item.keywords.take(8).forEach { tag ->
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = palette.surfaceContainerLow,
                                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                                        ) {
                                                            Text(
                                                                text = "#$tag",
                                                                style = AccountType.LabelSm,
                                                                color = palette.primary,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2D. Ratings & Reviews
                            item(key = "detail_ebook_reviews_section") {
                                StoreReviewsSectionCard(
                                    itemId = item.itemId,
                                    itemType = item.itemType,
                                    isUnlocked = isUnlocked,
                                    currentUserId = userProfile?.userId.orEmpty(),
                                    reviews = reviews,
                                    ratingSummary = ratingSummary,
                                    isSubmitting = isSubmittingReview,
                                    likingReviewIds = likingReviewIds,
                                    onSubmitReview = onSubmitReview,
                                    onToggleLikeReview = onToggleLikeReview,
                                )
                            }
                        }

                        // ==========================================
                        // 3. VIDEO COURSE DETAIL VIEW
                        // ==========================================
                        StoreItemType.COURSE -> {
                            // 3A. 16:9 Video Preview Hero Card
                            item(key = "detail_course_hero") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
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
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clickable {
                                                        if (isUnlocked || item.effectiveFree || item.hasFreeDemo) {
                                                            onWatchCourse(!isUnlocked && !item.effectiveFree, -1)
                                                        } else if (item.thumbnailUrl.isNotBlank()) {
                                                            fullPreviewImageUrl = item.thumbnailUrl
                                                        }
                                                    },
                                            )

                                            val topPill = when {
                                                isUnlocked -> "ENROLLED"
                                                item.effectiveFree -> "FREE ACCESS"
                                                discountPct > 0 -> "$discountPct% OFF"
                                                else -> ""
                                            }
                                            if (topPill.isNotBlank()) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isUnlocked) palette.secondaryContainer else palette.tertiaryContainer,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(12.dp),
                                                ) {
                                                    Text(
                                                        text = topPill,
                                                        style = AccountType.LabelSm,
                                                        color = if (isUnlocked) palette.onSecondaryContainer else palette.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }

                                            if (isUnlocked || item.effectiveFree || item.hasFreeDemo) {
                                                Surface(
                                                    onClick = { onWatchCourse(!isUnlocked && !item.effectiveFree, -1) },
                                                    shape = CircleShape,
                                                    color = palette.primary,
                                                    shadowElevation = 4.dp,
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .testTag("detail_course_hero_play_btn"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.onPrimary, modifier = Modifier.size(20.dp))
                                                        Text(
                                                            text = if (isUnlocked || item.effectiveFree) "Play Course" else "Watch Free Demo",
                                                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.onPrimary,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.outlineVariant)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = buildString {
                                                    append("${resolvedCourseLessons.size.coerceAtLeast(1)} Video Lesson${if (resolvedCourseLessons.size == 1) "" else "s"}")
                                                    if (item.durationLabel.isNotBlank()) append(" • ${item.durationLabel}")
                                                },
                                                style = AccountType.BodySm,
                                                color = palette.onSurfaceVariant,
                                            )
                                            if (item.category.isNotBlank()) {
                                                Text(
                                                    text = "#${item.category}",
                                                    style = AccountType.LabelSm,
                                                    color = palette.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3B. Course Price, Instructor & Action Buttons Card
                            item(key = "detail_course_summary_card") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (ratingSummary.reviewCount > 0) {
                                                DigitalRatingBadge(
                                                    summary = ratingSummary,
                                                    modifier = Modifier.testTag("detail_digital_rating_summary"),
                                                )
                                            } else if (item.hasFreeDemo && !isUnlocked) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = palette.secondaryContainer,
                                                ) {
                                                    Text(
                                                        text = "Free Demo Included",
                                                        style = AccountType.LabelSm,
                                                        color = palette.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                            if (savingsInr >= 1.0 && !isUnlocked && !item.effectiveFree) {
                                                Text(
                                                    text = "Save ${StorePromoEngine.formatInr(savingsInr)}",
                                                    style = AccountType.LabelSm,
                                                    color = palette.primary,
                                                )
                                            }
                                        }

                                        Text(
                                            text = item.title,
                                            style = AccountType.HeadlineMd,
                                            color = palette.onSurface,
                                        )

                                        if (item.instructorName.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.secondaryContainer),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = item.instructorName.trim().firstOrNull()?.uppercase() ?: "I",
                                                        style = AccountType.LabelSm,
                                                        color = palette.onSecondaryContainer,
                                                    )
                                                }
                                                Column {
                                                    Text("Instructor", style = AccountType.BodySm, color = palette.onSurfaceVariant)
                                                    Text(item.instructorName, style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold), color = palette.onSurface)
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = when {
                                                    isUnlocked -> "Enrolled"
                                                    item.effectiveFree -> "FREE"
                                                    else -> StorePromoEngine.formatInr(item.priceInr)
                                                },
                                                style = DetailHeadlineLg,
                                                color = palette.primary,
                                            )
                                            if (!isUnlocked && item.mrpInr > item.priceInr && item.priceInr > 0.0) {
                                                Text(
                                                    text = StorePromoEngine.formatInr(item.mrpInr),
                                                    style = AccountType.BodyMd,
                                                    textDecoration = TextDecoration.LineThrough,
                                                    color = palette.onSurfaceVariant,
                                                    modifier = Modifier.padding(bottom = 3.dp),
                                                )
                                            }
                                        }

                                        if (isUnlocked && resolvedCourseLessons.isNotEmpty()) {
                                            val clampedProg = savedProgressFraction.toFloat().coerceIn(0f, 1f)
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = palette.secondaryContainer,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Text("Your Course Progress", style = AccountType.LabelSm, color = palette.onSecondaryContainer)
                                                        Text(
                                                            "Lesson ${(savedLessonIndex + 1).coerceAtMost(resolvedCourseLessons.size)} of ${resolvedCourseLessons.size}",
                                                            style = AccountType.LabelSm,
                                                            color = palette.onSecondaryContainer,
                                                        )
                                                    }
                                                    LinearProgressIndicator(
                                                        progress = { if (clampedProg > 0f) clampedProg else (1f / resolvedCourseLessons.size.coerceAtLeast(1)) },
                                                        color = palette.primary,
                                                        trackColor = palette.cardSurface,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(CircleShape),
                                                    )
                                                }
                                            }
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (item.durationLabel.isNotBlank()) DetailMetaPill(Icons.Rounded.Schedule, item.durationLabel, palette)
                                            if (item.courseLevel.isNotBlank()) DetailMetaPill(Icons.Rounded.School, item.courseLevel, palette)
                                            if (item.courseLanguage.isNotBlank()) DetailMetaPill(Icons.Rounded.Language, item.courseLanguage, palette)
                                            if (resolvedCourseLessons.isNotEmpty()) DetailMetaPill(Icons.Rounded.PlayCircle, "${resolvedCourseLessons.size} Lessons", palette)
                                        }

                                        // Course Action Buttons
                                        when {
                                            isUnlocked -> {
                                                Button(
                                                    onClick = { onWatchCourse(false, savedLessonIndex) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("detail_unlocked_course_cta"),
                                                ) {
                                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = if (savedLessonIndex > 0) "Continue Learning" else "Start Full Course",
                                                        style = AccountType.LabelLg,
                                                    )
                                                }
                                            }

                                            item.effectiveFree -> {
                                                Button(
                                                    onClick = { onBuyWithPromo(null) },
                                                    enabled = !isCheckoutBusy,
                                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("detail_unlock_free_cta"),
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Enroll Free & Start Learning", style = AccountType.LabelLg)
                                                }
                                            }

                                            else -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    if (item.hasFreeDemo) {
                                                        OutlinedButton(
                                                            onClick = { onWatchCourse(true, 0) },
                                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                                            shape = RoundedCornerShape(14.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                                            modifier = Modifier
                                                                .heightIn(min = 48.dp)
                                                                .testTag("detail_course_bottom_demo_btn"),
                                                        ) {
                                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primary, modifier = Modifier.size(17.dp))
                                                            Spacer(Modifier.width(3.dp))
                                                            Text("Demo", style = AccountType.LabelMd, color = palette.onSurface)
                                                        }
                                                    }
                                                    OutlinedButton(
                                                        onClick = { if (isInCart) onOpenCart() else onAddToCart() },
                                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            containerColor = if (isInCart) palette.secondaryContainer else palette.cardSurface,
                                                            contentColor = palette.onSurface,
                                                        ),
                                                        shape = RoundedCornerShape(14.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("detail_add_cart_btn"),
                                                    ) {
                                                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(if (isInCart) "Cart" else "Add Cart", style = AccountType.LabelMd, maxLines = 1)
                                                    }
                                                    Button(
                                                        onClick = { onBuyWithPromo(singleSummary.appliedPromo?.code) },
                                                        enabled = !isCheckoutBusy,
                                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                                        shape = RoundedCornerShape(14.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                                        modifier = Modifier
                                                            .weight(1.1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("detail_buy_now_button"),
                                                    ) {
                                                        Text(
                                                            text = if (singleSummary.finalPayableInr <= 0.0) {
                                                                "Unlock Free"
                                                            } else {
                                                                "Pay ${StorePromoEngine.formatInr(singleSummary.finalPayableInr)}"
                                                            },
                                                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3C. Overview | Curriculum Tabbed Card
                            item(key = "detail_course_tabs") {
                                Surface(
                                    shape = StudioGrid.ShapeBentoTile,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        val reduceMotion = rememberReducedMotion()
                                        val courseTabs = listOf("Overview", "Lessons (${resolvedCourseLessons.size})")
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = palette.surfaceContainerLow,
                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            BoxWithConstraints(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(4.dp),
                                            ) {
                                                val gap = 4.dp
                                                val slotW = ((maxWidth - gap) / 2f).coerceAtLeast(0.dp)
                                                val pillX by animateDpAsState(
                                                    targetValue = (slotW + gap) * courseSectionTab,
                                                    animationSpec = if (reduceMotion) tween(0) else spring(
                                                        dampingRatio = 0.76f,
                                                        stiffness = 210f,
                                                    ),
                                                    label = "detail_course_tab_pill",
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .offset(x = pillX)
                                                        .width(slotW)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(palette.primary),
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                                ) {
                                                    courseTabs.forEachIndexed { idx, label ->
                                                        val active = courseSectionTab == idx
                                                        val textColor by animateColorAsState(
                                                            targetValue = if (active) palette.onPrimary else palette.onSurfaceVariant,
                                                            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                                                            label = "detail_course_tab_txt_$idx",
                                                        )
                                                        Surface(
                                                            onClick = { courseSectionTab = idx },
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = Color.Transparent,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .fasynqBouncyLaunch(targetScale = 0.96f)
                                                                .testTag("detail_course_tab_$idx"),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                                                Text(
                                                                    text = label,
                                                                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = textColor,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (courseSectionTab == 0) {
                                            if (item.highlights.isNotEmpty()) {
                                                Text("What You'll Learn", style = AccountType.TitleMd, color = palette.onSurface)
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    item.highlights.forEach { point ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.primary, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                                                            Text(point, style = AccountType.BodyMd, color = palette.onSurface)
                                                        }
                                                    }
                                                }
                                                HorizontalDivider(color = palette.outlineVariant)
                                            }
                                            if (item.description.isNotBlank()) {
                                                Text("Course Overview", style = AccountType.TitleMd, color = palette.onSurface)
                                                Text(item.description, style = AccountType.BodyMd, color = palette.onSurfaceVariant)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = palette.surfaceContainerLow,
                                                border = BorderStroke(1.dp, palette.outlineVariant),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("This course includes", style = AccountType.LabelLg, color = palette.onSurface)
                                                    CourseIncludeRow(Icons.Rounded.PlayCircle, "${resolvedCourseLessons.size.coerceAtLeast(1)} in-app HD video lesson(s)", palette)
                                                    CourseIncludeRow(Icons.Rounded.Verified, "Lifetime access inside Fasynq Library", palette)
                                                    if (item.hasFreeDemo && !isUnlocked) {
                                                        CourseIncludeRow(Icons.Rounded.PlayArrow, "Free demo preview available right now", palette)
                                                    }
                                                }
                                            }
                                        } else {
                                            if (resolvedCourseLessons.isEmpty()) {
                                                Text(
                                                    text = "Lessons will appear here as soon as the instructor attaches video streams.",
                                                    style = AccountType.BodySm,
                                                    color = palette.onSurfaceVariant,
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    resolvedCourseLessons.forEachIndexed { idx, lesson ->
                                                        val canPlayLesson = isUnlocked || lesson.isDemo || item.effectiveFree
                                                        val isCurrentResume = isUnlocked && idx == savedLessonIndex
                                                        Surface(
                                                            onClick = {
                                                                if (canPlayLesson) {
                                                                    onWatchCourse(!isUnlocked && lesson.isDemo, idx)
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = if (isCurrentResume) palette.secondaryContainer else palette.surfaceContainerLow,
                                                            border = BorderStroke(
                                                                width = if (isCurrentResume) 1.5.dp else 1.dp,
                                                                color = if (isCurrentResume) palette.primary else palette.outlineVariant,
                                                            ),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("detail_course_lesson_$idx"),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(32.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (isCurrentResume) palette.primary else palette.cardSurface),
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    Text(
                                                                        text = String.format(Locale.US, "%02d", idx + 1),
                                                                        style = AccountType.LabelSm,
                                                                        color = if (isCurrentResume) palette.onPrimary else palette.onSurface,
                                                                    )
                                                                }
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = lesson.title.ifBlank { "Lesson ${idx + 1}" },
                                                                        style = AccountType.LabelLg,
                                                                        color = if (isCurrentResume) palette.onSecondaryContainer else palette.onSurface,
                                                                        maxLines = 2,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                    val sub = buildString {
                                                                        append(
                                                                            when {
                                                                                lesson.isDemo && !isUnlocked -> "Free Preview"
                                                                                canPlayLesson -> "Tap to play in-app"
                                                                                else -> "Enroll to unlock"
                                                                            },
                                                                        )
                                                                        if (lesson.durationLabel.isNotBlank()) append(" • ${lesson.durationLabel}")
                                                                    }
                                                                    Text(
                                                                        text = sub,
                                                                        style = AccountType.BodySm,
                                                                        color = if (lesson.isDemo && !isUnlocked) palette.primary else palette.onSurfaceVariant,
                                                                    )
                                                                }
                                                                Icon(
                                                                    imageVector = if (canPlayLesson) Icons.Rounded.PlayCircle else Icons.Rounded.Lock,
                                                                    contentDescription = if (canPlayLesson) "Play Lesson" else "Locked",
                                                                    tint = if (canPlayLesson) palette.primary else palette.onSurfaceVariant,
                                                                    modifier = Modifier.size(22.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3D. Offers & Instant Checkout Card
                            if (isDigitalPaid) {
                                item(key = "detail_course_promo_checkout") {
                                    OffersAndCheckoutCard(
                                        palette = palette,
                                        singlePromoInput = singlePromoInput,
                                        appliedSinglePromo = appliedSinglePromo,
                                        singleSummary = singleSummary,
                                        eligiblePromos = eligiblePromos,
                                        onPromoInputChange = { singlePromoInput = it.uppercase() },
                                        onApplyPromo = { appliedSinglePromo = it },
                                    )
                                }
                            }

                            // 3E. Ratings & Reviews
                            item(key = "detail_course_reviews_section") {
                                StoreReviewsSectionCard(
                                    itemId = item.itemId,
                                    itemType = item.itemType,
                                    isUnlocked = isUnlocked,
                                    currentUserId = userProfile?.userId.orEmpty(),
                                    reviews = reviews,
                                    ratingSummary = ratingSummary,
                                    isSubmitting = isSubmittingReview,
                                    likingReviewIds = likingReviewIds,
                                    onSubmitReview = onSubmitReview,
                                    onToggleLikeReview = onToggleLikeReview,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OffersAndCheckoutCard(
    palette: SplashAuthPalette,
    singlePromoInput: String,
    appliedSinglePromo: String?,
    singleSummary: com.example.data.store.StoreCartSummary,
    eligiblePromos: List<StorePromo>,
    onPromoInputChange: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
) {
    Surface(
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalOffer,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Offers & Instant Checkout",
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = singlePromoInput,
                    onValueChange = onPromoInputChange,
                    placeholder = {
                        Text("Enter promo code", style = AccountType.BodyMd, color = palette.onSurfaceVariant)
                    },
                    singleLine = true,
                    textStyle = AccountType.BodyMd.copy(color = palette.onSurface),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceContainerLow,
                        unfocusedContainerColor = palette.surfaceContainerLow,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outlineVariant,
                        cursorColor = palette.primary,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_promo_input"),
                )
                Button(
                    onClick = { onApplyPromo(singlePromoInput.trim().uppercase()) },
                    enabled = singlePromoInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("detail_promo_apply"),
                ) {
                    Text("Apply", style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold))
                }
            }

            if (!singleSummary.promoMessage.isNullOrBlank()) {
                Text(
                    text = singleSummary.promoMessage,
                    style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                    color = if (singleSummary.promoIsError) palette.onErrorContainer else palette.primary,
                )
            }

            if (eligiblePromos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(eligiblePromos.take(6), key = { it.promoId.ifBlank { it.code } }) { p ->
                        val occ = PromoOccasionTheme.fromWire(
                            p.occasionTheme,
                            "${p.code} ${p.bannerTitle} ${p.promoPurpose} ${p.label}",
                        )
                        FestivalPromoOfferCard(
                            code = p.code,
                            fullOfferText = StorePromoEngine.formatFullOfferLabel(p),
                            subtitleText = p.label.ifBlank { "Tap Apply or Copy code" },
                            occasionTheme = occ,
                            bannerTitle = p.bannerTitle,
                            promoPurpose = p.promoPurpose,
                            bannerImageUrl = p.bannerImageUrl,
                            isApplied = appliedSinglePromo.equals(p.code, ignoreCase = true),
                            onApplyClick = {
                                onPromoInputChange(p.code)
                                onApplyPromo(p.code)
                            },
                            modifier = Modifier.width(248.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.outlineVariant)

            if (singleSummary.discountInr > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Promo Discount (${singleSummary.appliedPromo?.code.orEmpty()})",
                        style = AccountType.BodySm,
                        color = palette.primary,
                    )
                    Text(
                        text = "-${StorePromoEngine.formatInr(singleSummary.discountInr)}",
                        style = AccountType.LabelMd,
                        color = palette.primary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total Payable", style = AccountType.BodyMd, color = palette.onSurfaceVariant)
                Text(
                    text = StorePromoEngine.formatInr(singleSummary.finalPayableInr),
                    style = AccountType.TitleLg,
                    color = palette.primary,
                )
            }
        }
    }
}

@Composable
private fun CourseIncludeRow(
    icon: ImageVector,
    text: String,
    palette: SplashAuthPalette,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = AccountType.BodySm,
            color = palette.onSurfaceVariant,
        )
    }
}

@Composable
private fun DetailMetaPill(
    icon: ImageVector,
    label: String,
    palette: SplashAuthPalette,
) {
    Surface(
        shape = CircleShape,
        color = palette.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onSecondaryContainer,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = AccountType.LabelSm,
                color = palette.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
