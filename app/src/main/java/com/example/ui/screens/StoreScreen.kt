package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.SafePickerLaunchers
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.store.EbookDeliveryMode
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StorePromoEngine
import com.example.data.store.StoreQuickFilter
import com.example.data.store.StoreSectionTab
import com.example.data.store.StoreSortOption
import com.example.ui.components.CourseSpotlightCard
import com.example.ui.components.EbookSpotlightCard
import com.example.ui.components.FasynqStoreHeroVectorIllustration
import com.example.ui.components.FestivalPromoOfferCard
import com.example.ui.components.PromoOccasionTheme
import com.example.ui.components.ReferenceCourseCard
import com.example.ui.components.ReferenceEbookCard
import com.example.ui.components.ReferenceShoppingProductCard
import com.example.ui.components.ShoppingSpotlightDealCard
import com.example.ui.components.categoryIconForName
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.fasynqPressScale
import com.example.ui.theme.rememberReducedMotion
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreScreen(
    storeViewModel: StoreViewModel,
    billingConfig: BillingConfig,
    userProfile: UserAccount?,
    isHindi: Boolean,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by storeViewModel.uiState.collectAsStateWithLifecycle()
    var showFilterSortDialog by remember { mutableStateOf(false) }

    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    // Working Android Voice / Mic Search launcher
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                storeViewModel.updateSearchQuery(spoken)
                storeViewModel.commitSearchSignal(spoken)
            }
        }
    }

    val launchVoiceSearch: () -> Unit = {
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isHindi) "hi-IN" else Locale.getDefault().toLanguageTag())
                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    when (state.selectedTab) {
                        StoreSectionTab.SHOPPING -> "Speak product, brand or category..."
                        StoreSectionTab.EBOOKS -> "Speak e-book title or author..."
                        StoreSectionTab.COURSES -> "Speak course or topic..."
                    },
                )
            }
            SafePickerLaunchers.launch(
                launcher = voiceSearchLauncher,
                input = intent,
                context = context,
                fallbackErrorMessage = "Voice search is not available on this device.",
            )
        }.onFailure {
            android.widget.Toast.makeText(
                context,
                "Voice search is not available on this device.",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val triggerEbookDownload: (StoreItem) -> Unit = { item ->
        if (item.pdfChunkCount > 0) {
            android.widget.Toast.makeText(context, "Preparing ${item.title} PDF...", android.widget.Toast.LENGTH_SHORT).show()
            scope.launch {
                storeViewModel.loadChunkedPdfFile(item).onSuccess { cached ->
                    exportCachedPdfToDownloads(context, cached, item.title) { msg, _ ->
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                    }
                }.onFailure { err ->
                    android.widget.Toast.makeText(context, err.message ?: "PDF download failed", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        } else {
            downloadUnlockedEbook(context, item) { msg, _ ->
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    val rankedItems = remember(
        state.allItems,
        state.selectedTab,
        state.searchQuery,
        state.selectedCategory,
        state.behavior,
        state.sortOption,
        state.quickFilter,
        state.reviewsByItemId,
        state.library,
    ) {
        state.rankedItemsForCurrentTab()
    }
    val recommended = remember(state.allItems, state.selectedTab, state.behavior) {
        state.recommendedHighlights(limit = 6)
    }
    val spotlightItem = remember(recommended, rankedItems) {
        recommended.firstOrNull() ?: rankedItems.firstOrNull()
    }
    val cartSummary = remember(state.cartItemIds, state.allItems, state.appliedPromoCode, state.promos, state.userPromoRedemptions, userProfile) {
        state.cartSummary(userProfile)
    }
    val eligiblePromos = remember(state.promos, state.userPromoRedemptions, userProfile) {
        state.eligibleVisiblePromos(userProfile)
    }

    // Category chips for ALL 3 tabs with mandatory "All Deals" / "All E-books" / "All Courses" as first chip
    val activeTabCategories = remember(state.selectedTab, state.categories, state.allItems) {
        val targetType = when (state.selectedTab) {
            StoreSectionTab.SHOPPING -> StoreItemType.SHOPPING
            StoreSectionTab.EBOOKS -> StoreItemType.EBOOK
            StoreSectionTab.COURSES -> StoreItemType.COURSE
        }
        val fromItems = state.allItems
            .filter { it.itemType == targetType && it.active && it.category.isNotBlank() }
            .map { it.category.trim() }
        val fromAdmin = if (state.selectedTab == StoreSectionTab.SHOPPING) {
            state.categories.filter { it.active }.map { it.name.trim() }
        } else {
            emptyList()
        }
        listOf("ALL") + (fromAdmin + fromItems).filter { it.isNotBlank() }.distinctBy { it.lowercase(Locale.ROOT) }
    }

    val hasActiveFilterOrSort = state.sortOption != StoreSortOption.RECOMMENDED || state.quickFilter != StoreQuickFilter.ALL

    // Full-screen protected overlays
    val activeReader = state.activeReaderItem
    if (activeReader != null) {
        val savedPage = state.library[activeReader.itemId]?.lastReadPage ?: 0
        ProtectedEbookReaderScreen(
            item = activeReader,
            initialPage = savedPage,
            onLoadChunkedPdf = { target, onProg -> storeViewModel.loadChunkedPdfFile(target, onProg) },
            onLoadChunkedAudio = { target, onProg -> storeViewModel.loadChunkedAudioFile(target, onProg) },
            onSaveProgress = { page, frac ->
                storeViewModel.saveEbookProgress(activeReader.itemId, page, frac)
            },
            onBack = { storeViewModel.closeEbookReader() },
        )
        return
    }

    val activeCourse = state.activeCoursePlayerItem
    if (activeCourse != null) {
        val isUnlocked = activeCourse.itemId in state.unlockedItemIds || activeCourse.effectiveFree
        val savedLessonIdx = state.library[activeCourse.itemId]?.lastReadPage ?: 0
        InAppCoursePlayerScreen(
            item = activeCourse,
            isUnlocked = isUnlocked,
            demoOnly = state.activeCourseDemoMode,
            initialLessonIndex = if (state.activeCourseStartLessonIndex >= 0) {
                state.activeCourseStartLessonIndex
            } else if (isUnlocked && savedLessonIdx > 0) {
                savedLessonIdx
            } else {
                -1
            },
            onSaveProgress = { lessonIdx, frac ->
                if (activeCourse.itemId in state.unlockedItemIds) {
                    storeViewModel.saveEbookProgress(activeCourse.itemId, lessonIdx, frac)
                }
            },
            onBuyClick = {
                storeViewModel.startSingleItemCheckout(
                    item = activeCourse,
                    promoCode = null,
                    billingConfig = billingConfig,
                    profile = userProfile,
                )
            },
            onAddToCartClick = { storeViewModel.addToCart(activeCourse) },
            onBack = { storeViewModel.closeCoursePlayer() },
        )
        return
    }

    if (state.showCartSheet) {
        StoreCartOverlayScreen(
            cartSummary = cartSummary,
            promoInputText = state.promoInputText,
            eligiblePromos = eligiblePromos,
            isCheckoutBusy = state.isCheckoutBusy,
            onPromoInputChange = { storeViewModel.updatePromoInput(it) },
            onApplyPromo = { storeViewModel.applyPromoCode(it, userProfile) },
            onClearPromo = { storeViewModel.clearAppliedPromo() },
            onRemoveItem = { storeViewModel.removeFromCart(it) },
            onCheckoutCart = { storeViewModel.startCartCheckout(billingConfig, userProfile) },
            onClose = { storeViewModel.setShowCartSheet(false) },
        )
        return
    }

    if (state.showLibrarySheet) {
        StoreLibraryAndOrdersOverlayScreen(
            library = state.library,
            allItems = state.allItems,
            orders = state.orders,
            issueReports = state.issueReports,
            onReadEbook = { storeViewModel.openEbookReader(it) },
            onDownloadEbook = { item -> triggerEbookDownload(item) },
            onWatchCourse = { storeViewModel.openCoursePlayer(it, demoOnly = false) },
            onReportIssue = { storeViewModel.openIssueReportDialog(it) },
            onClose = { storeViewModel.setShowLibrarySheet(false) },
        )
        state.issueReportTargetOrder?.let { targetOrder ->
            StoreIssueReportDialog(
                order = targetOrder,
                isSubmitting = state.isSubmittingIssue,
                onSubmit = { msg, shot ->
                    storeViewModel.submitIssueReport(targetOrder, msg, shot, userProfile)
                },
                onDismiss = { storeViewModel.dismissIssueReportDialog() },
            )
        }
        return
    }

    // Dedicated Full-Screen Detail Page for Shopping Products, E-books & Courses
    val detailItem = state.selectedItemDetail
    if (detailItem != null) {
        val isUnlocked = detailItem.itemId in state.unlockedItemIds
        val savedEntry = state.library[detailItem.itemId]
        val detailReviews = state.reviewsForItem(detailItem.itemId)
        val detailRatingSummary = state.ratingSummaryForItem(detailItem.itemId)
        val detailComments = state.commentsForItem(detailItem.itemId)
        StoreItemDetailFullScreen(
            item = detailItem,
            isUnlocked = isUnlocked,
            isInCart = detailItem.itemId in state.cartItemIds,
            cartCount = state.cartItemIds.size,
            isCheckoutBusy = state.isCheckoutBusy,
            savedProgressFraction = savedEntry?.lastReadProgress ?: 0.0,
            savedLessonIndex = savedEntry?.lastReadPage ?: 0,
            reviews = detailReviews,
            ratingSummary = detailRatingSummary,
            isSubmittingReview = state.isSubmittingReview,
            likingReviewIds = state.likingReviewIds,
            comments = detailComments,
            isSubmittingComment = state.isSubmittingComment,
            eligiblePromos = eligiblePromos,
            allPromos = state.promos,
            userRedemptions = state.userPromoRedemptions,
            userProfile = userProfile,
            onBack = { storeViewModel.closeItemDetail() },
            onOpenCart = {
                storeViewModel.closeItemDetail()
                storeViewModel.setShowCartSheet(true)
            },
            onPlatformClick = { link ->
                val didRedirect = openSafeExternalLink(context, link.url) { err ->
                    android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                }
                if (detailItem.itemType == StoreItemType.SHOPPING) {
                    storeViewModel.recordShoppingActionClick(detailItem, didRedirect = didRedirect)
                }
            },
            onExternalEbookClick = {
                openSafeExternalLink(context, detailItem.externalUrl) { err ->
                    android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onBuyWithPromo = { promoCode ->
                storeViewModel.startSingleItemCheckout(
                    item = detailItem,
                    promoCode = promoCode,
                    billingConfig = billingConfig,
                    profile = userProfile,
                )
            },
            onAddToCart = { storeViewModel.addToCart(detailItem) },
            onReadEbook = { storeViewModel.openEbookReader(detailItem) },
            onDownloadEbook = { triggerEbookDownload(detailItem) },
            onWatchCourse = { demoOnly, lessonIdx ->
                storeViewModel.openCoursePlayer(detailItem, demoOnly = demoOnly, startLessonIndex = lessonIdx)
            },
            onSubmitReview = { rating, comment ->
                storeViewModel.submitReview(detailItem, rating, comment, userProfile)
            },
            onToggleLikeReview = { rev ->
                storeViewModel.toggleReviewLike(rev, userProfile)
            },
            onSubmitComment = { commentText, onDone ->
                storeViewModel.submitShoppingComment(detailItem, commentText, userProfile) { ok, _ ->
                    onDone(ok)
                }
            },
            onDeleteComment = { comment ->
                storeViewModel.deleteShoppingComment(comment)
            },
        )
        return
    }

    // Main 2027 Bento Editorial Glass Store Hub
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.surface,
    ) {
        Box(
            modifier = StudioGlass.ambientBackdropModifier(
                Modifier
                    .fillMaxSize()
                    .testTag("store_main_screen"),
            ),
            contentAlignment = Alignment.TopCenter,
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 108.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Editorial Header: Bundled Personal Logo + Store Title + Library Pill & Bouncing Cart Circle
            item(key = "store_top_header") {
                val reduceMotion = rememberReducedMotion()
                val cartBadgeScale = remember { Animatable(1f) }
                LaunchedEffect(cartSummary.items.size, reduceMotion) {
                    if (!reduceMotion && cartSummary.items.isNotEmpty()) {
                        cartBadgeScale.snapTo(1.24f)
                        cartBadgeScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    } else {
                        cartBadgeScale.snapTo(1f)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .fasynqCardEntrance(delayMillis = 0),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = if (isDark) 0.30f else 0.16f)),
                            shadowElevation = if (isDark) 0.dp else 2.dp,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fasynq_logo),
                                contentDescription = "Fasynq logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                            )
                        }
                        Text(
                            text = if (isHindi) "स्टोर" else "Store",
                            style = AccountType.HeadlineMd,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { storeViewModel.setShowLibrarySheet(true) },
                            shape = CircleShape,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .fasynqBouncyLaunch(targetScale = 0.94f)
                                .testTag("store_open_library_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.LibraryBooks,
                                    contentDescription = "My Library",
                                    tint = palette.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "${state.library.size}",
                                    style = AccountType.LabelSm,
                                    color = palette.onSurface,
                                )
                            }
                        }

                        Surface(
                            onClick = { storeViewModel.setShowCartSheet(true) },
                            shape = CircleShape,
                            color = palette.primary,
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = cartBadgeScale.value
                                    scaleY = cartBadgeScale.value
                                }
                                .fasynqBouncyLaunch(targetScale = 0.92f)
                                .testTag("store_open_cart_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        if (cartSummary.items.isNotEmpty()) {
                                            Badge(
                                                containerColor = palette.tertiaryContainer,
                                                contentColor = palette.onTertiaryContainer,
                                            ) {
                                                Text("${cartSummary.items.size}", style = AccountType.LabelSm)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingCart,
                                        contentDescription = "Open Store Cart",
                                        tint = palette.onPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Status Banner (checkout / cart / promo feedback)
            if (!state.statusBanner.isNullOrBlank()) {
                item(key = "store_status_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (state.statusIsError) palette.errorContainer else palette.secondaryContainer,
                        border = BorderStroke(1.dp, if (state.statusIsError) palette.onErrorContainer.copy(alpha = 0.25f) else palette.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.statusBanner.orEmpty(),
                                style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                                color = if (state.statusIsError) palette.onErrorContainer else palette.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { storeViewModel.clearBanner() },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = if (state.statusIsError) palette.onErrorContainer else palette.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Editorial Search Bar with Voice Mic + Filter & Sort Icon
            item(key = "store_search_bar") {
                val placeholderText = when (state.selectedTab) {
                    StoreSectionTab.SHOPPING -> "Search products, brands, deals..."
                    StoreSectionTab.EBOOKS -> "Search e-books, authors, topics..."
                    StoreSectionTab.COURSES -> "Search courses, instructors, skills..."
                }
                var isStoreSearchFocused by remember { mutableStateOf(false) }
                val storeSearchBorder by animateColorAsState(
                    targetValue = if (isStoreSearchFocused || state.searchQuery.isNotBlank()) palette.primary else palette.outlineVariant,
                    animationSpec = tween(durationMillis = FasynqMotion.SearchFocusMs),
                    label = "store_search_border",
                )
                Surface(
                    shape = StudioGrid.ShapeBentoTile,
                    color = palette.cardSurface,
                    border = BorderStroke(StudioGrid.HairlineBorder, storeSearchBorder),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = placeholderText,
                                    style = AccountType.BodyMd,
                                    color = palette.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = { storeViewModel.updateSearchQuery(it) },
                                singleLine = true,
                                textStyle = AccountType.BodyMd.copy(color = palette.onSurface),
                                cursorBrush = SolidColor(palette.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { storeViewModel.commitSearchSignal(state.searchQuery) },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isStoreSearchFocused = it.isFocused }
                                    .testTag("store_search_input"),
                            )
                        }
                        if (state.searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { storeViewModel.updateSearchQuery("") },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear Search",
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = launchVoiceSearch,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("store_voice_search_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { showFilterSortDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("store_filter_sort_icon"),
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Filter and sort",
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                if (hasActiveFilterOrSort) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary)
                                            .align(Alignment.TopEnd),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. 3-Tab Mode Switcher with Elastic Sliding Indicator: Shopping | E-books | Courses
            item(key = "store_mode_tabs") {
                val reduceMotion = rememberReducedMotion()
                val tabs = StoreSectionTab.entries
                val selectedIdx = tabs.indexOf(state.selectedTab).coerceAtLeast(0)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fasynqCardEntrance(delayMillis = 50),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(5.dp),
                    ) {
                        val gap = 4.dp
                        val itemCount = tabs.size.coerceAtLeast(1)
                        val slotWidth = ((maxWidth - gap * (itemCount - 1)) / itemCount).coerceAtLeast(0.dp)
                        val pillOffset by animateDpAsState(
                            targetValue = (slotWidth + gap) * selectedIdx,
                            animationSpec = if (reduceMotion) tween(0) else spring(
                                dampingRatio = 0.74f,
                                stiffness = 260f,
                            ),
                            label = "store_mode_pill_offset",
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = pillOffset)
                                .width(slotWidth)
                                .height(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(palette.primary),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            tabs.forEach { tab ->
                                val selected = state.selectedTab == tab
                                val contentTint by animateColorAsState(
                                    targetValue = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
                                    label = "store_mode_tab_tint_${tab.name}",
                                )
                                Surface(
                                    onClick = { storeViewModel.selectTab(tab) },
                                    shape = RoundedCornerShape(13.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.95f)
                                        .testTag("store_subtab_${tab.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val icon = when (tab) {
                                            StoreSectionTab.SHOPPING -> Icons.Rounded.ShoppingBag
                                            StoreSectionTab.EBOOKS -> Icons.AutoMirrored.Rounded.MenuBook
                                            StoreSectionTab.COURSES -> Icons.Rounded.PlayCircle
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = contentTint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isHindi) tab.labelHi else tab.labelEn,
                                            style = AccountType.LabelMd.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = contentTint,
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

            // 4. Category Chips Row ("All Deals" / "All E-books" / "All Courses" + Categories)
            item(key = "store_category_chips") {
                val allChipLabel = when (state.selectedTab) {
                    StoreSectionTab.SHOPPING -> "All Deals"
                    StoreSectionTab.EBOOKS -> "All E-books"
                    StoreSectionTab.COURSES -> "All Courses"
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeTabCategories, key = { "${state.selectedTab.name}_cat_$it" }) { cat ->
                        val selected = state.selectedCategory.equals(cat, ignoreCase = true)
                        val isAllChip = cat == "ALL"
                        Surface(
                            onClick = { storeViewModel.selectCategory(cat) },
                            shape = CircleShape,
                            color = if (selected) palette.secondaryContainer else palette.cardSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) palette.primary else palette.outlineVariant,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .fasynqBouncyLaunch(targetScale = 0.94f)
                                .testTag("store_cat_$cat"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (!isAllChip) {
                                    Icon(
                                        imageVector = categoryIconForName(cat),
                                        contentDescription = null,
                                        tint = if (selected) palette.onSecondaryContainer else palette.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = if (isAllChip) allChipLabel else cat,
                                    style = AccountType.LabelMd.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) palette.onSecondaryContainer else palette.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 5. Spotlight Banner Card (when not actively filtering search)
            if (state.searchQuery.isBlank() && spotlightItem != null) {
                item(key = "store_spotlight_card_${spotlightItem.itemId}") {
                    val isUnlocked = spotlightItem.itemId in state.unlockedItemIds
                    when (state.selectedTab) {
                        StoreSectionTab.SHOPPING -> ShoppingSpotlightDealCard(
                            item = spotlightItem,
                            onClick = { storeViewModel.openItemDetail(spotlightItem) },
                        )

                        StoreSectionTab.EBOOKS -> EbookSpotlightCard(
                            item = spotlightItem,
                            isUnlocked = isUnlocked,
                            ratingSummary = state.ratingSummaryForItem(spotlightItem.itemId),
                            onCardClick = { storeViewModel.openItemDetail(spotlightItem) },
                            onPrimaryAction = {
                                when {
                                    spotlightItem.deliveryMode == EbookDeliveryMode.EXTERNAL_LINK -> {
                                        val firstUrl = spotlightItem.resolvedExternalButtons.firstOrNull()?.url
                                            ?: spotlightItem.externalUrl
                                        if (firstUrl.isNotBlank()) {
                                            storeViewModel.recordItemClick(spotlightItem)
                                            openSafeExternalLink(context, firstUrl) { err ->
                                                android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            storeViewModel.openItemDetail(spotlightItem)
                                        }
                                    }
                                    isUnlocked -> storeViewModel.openEbookReader(spotlightItem)
                                    spotlightItem.effectiveFree -> storeViewModel.claimFreeItem(spotlightItem, userProfile)
                                    else -> storeViewModel.openItemDetail(spotlightItem)
                                }
                            },
                        )

                        StoreSectionTab.COURSES -> CourseSpotlightCard(
                            item = spotlightItem,
                            isUnlocked = isUnlocked,
                            ratingSummary = state.ratingSummaryForItem(spotlightItem.itemId),
                            onCardClick = { storeViewModel.openItemDetail(spotlightItem) },
                            onPrimaryAction = {
                                when {
                                    isUnlocked -> storeViewModel.openCoursePlayer(spotlightItem, demoOnly = false)
                                    spotlightItem.hasFreeDemo -> storeViewModel.openCoursePlayer(spotlightItem, demoOnly = true)
                                    spotlightItem.effectiveFree -> storeViewModel.claimFreeItem(spotlightItem, userProfile)
                                    else -> storeViewModel.openItemDetail(spotlightItem)
                                }
                            },
                        )
                    }
                }
            }

            // 6. Active Offers & Promo Codes Rail (Shopping, E-books & Courses)
            if (eligiblePromos.isNotEmpty()) {
                val tabPromos = eligiblePromos.filter { p ->
                    val sc = p.scope.uppercase()
                    sc == "ALL" ||
                        (state.selectedTab == StoreSectionTab.SHOPPING && sc == "SHOPPING") ||
                        (state.selectedTab == StoreSectionTab.EBOOKS && sc == "EBOOK") ||
                        (state.selectedTab == StoreSectionTab.COURSES && sc == "COURSE")
                }
                if (tabPromos.isNotEmpty()) {
                    item(key = "store_promos_rail") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isHindi) "फेस्टिव ऑफर्स और प्रोमो कोड" else "Active Offers & Promo Codes",
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(tabPromos, key = { "promo_${it.promoId}" }) { promo ->
                                    val occ = PromoOccasionTheme.fromWire(
                                        promo.occasionTheme,
                                        "${promo.code} ${promo.bannerTitle} ${promo.promoPurpose} ${promo.label}",
                                    )
                                    FestivalPromoOfferCard(
                                        code = promo.code,
                                        fullOfferText = StorePromoEngine.formatFullOfferLabel(promo),
                                        subtitleText = promo.label.ifBlank { "Copy code & apply at checkout" },
                                        occasionTheme = occ,
                                        bannerTitle = promo.bannerTitle,
                                        promoPurpose = promo.promoPurpose,
                                        bannerImageUrl = promo.bannerImageUrl,
                                        modifier = Modifier.width(264.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Editorial Section Header + Filter & Sort Trigger
            item(key = "store_section_heading") {
                val sectionTitle = when (state.selectedTab) {
                    StoreSectionTab.SHOPPING -> "Best Deals For You"
                    StoreSectionTab.EBOOKS -> "All Digital Books"
                    StoreSectionTab.COURSES -> "Trending & All Courses"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sectionTitle,
                        style = AccountType.TitleLg,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFilterSortDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("store_section_filter_sort_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Filter & Sort",
                            tint = palette.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Filter & Sort",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
                        )
                    }
                }
            }

            // Active Filter Pill Summary
            if (hasActiveFilterOrSort) {
                item(key = "store_active_filter_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Active: ${state.sortOption.label}" +
                                if (state.quickFilter != StoreQuickFilter.ALL) " • ${state.quickFilter.label}" else "",
                            style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                            color = palette.primary,
                        )
                        TextButton(onClick = { storeViewModel.resetFiltersAndSort() }) {
                            Text("Reset", style = AccountType.LabelMd, color = palette.primary)
                        }
                    }
                }
            }

            // 8. 2-Column Equal-Height Grid or Empty State
            if (rankedItems.isEmpty()) {
                item(key = "store_empty_state") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FasynqStoreHeroVectorIllustration(
                                modifier = Modifier
                                    .width(128.dp)
                                    .height(76.dp),
                                animated = false,
                            )
                            Text(
                                text = if (state.searchQuery.isNotBlank()) {
                                    "No items matched \"${state.searchQuery}\""
                                } else {
                                    "No items listed here yet"
                                },
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Products, E-books, and Courses published in the Admin Panel appear here instantly.",
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                val rows = rankedItems.chunked(2)
                items(rows, key = { row -> row.joinToString("_") { it.itemId } }) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { item ->
                            val isUnlocked = item.itemId in state.unlockedItemIds
                            val isInCart = item.itemId in state.cartItemIds
                            val cardMod = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                            when (item.itemType) {
                                StoreItemType.SHOPPING -> ReferenceShoppingProductCard(
                                    item = item,
                                    onCardClick = { storeViewModel.openItemDetail(item) },
                                    onPlatformClick = { link ->
                                        val didRedirect = openSafeExternalLink(context, link.url) { err ->
                                            android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                        storeViewModel.recordShoppingActionClick(item, didRedirect = didRedirect)
                                    },
                                    modifier = cardMod,
                                )

                                StoreItemType.EBOOK -> ReferenceEbookCard(
                                    item = item,
                                    isUnlocked = isUnlocked,
                                    isInCart = isInCart,
                                    ratingSummary = state.ratingSummaryForItem(item.itemId),
                                    onCardClick = { storeViewModel.openItemDetail(item) },
                                    onBuyNow = {
                                        storeViewModel.recordItemClick(item)
                                        storeViewModel.openItemDetail(item)
                                    },
                                    onAddToCart = {
                                        storeViewModel.recordItemClick(item)
                                        storeViewModel.addToCart(item)
                                    },
                                    onGetFree = {
                                        storeViewModel.recordItemClick(item)
                                        storeViewModel.claimFreeItem(item, userProfile)
                                    },
                                    onReadNow = { storeViewModel.openEbookReader(item) },
                                    onDownloadNow = { triggerEbookDownload(item) },
                                    onExternalLinkClick = { link ->
                                        storeViewModel.recordItemClick(item)
                                        openSafeExternalLink(context, link.url) { err ->
                                            android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = cardMod,
                                )

                                StoreItemType.COURSE -> ReferenceCourseCard(
                                    item = item,
                                    isUnlocked = isUnlocked,
                                    isInCart = isInCart,
                                    ratingSummary = state.ratingSummaryForItem(item.itemId),
                                    onCardClick = { storeViewModel.openItemDetail(item) },
                                    onWatchDemo = { storeViewModel.openCoursePlayer(item, demoOnly = true) },
                                    onWatchFull = { storeViewModel.openCoursePlayer(item, demoOnly = false) },
                                    onBuyNow = {
                                        storeViewModel.recordItemClick(item)
                                        storeViewModel.openItemDetail(item)
                                    },
                                    onAddToCart = {
                                        storeViewModel.recordItemClick(item)
                                        storeViewModel.addToCart(item)
                                    },
                                    onEnrollFree = {
                                        storeViewModel.recordItemClick(item)
                                        storeViewModel.claimFreeItem(item, userProfile)
                                    },
                                    modifier = cardMod,
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        }
    }

    // Filter & Sort Dialog
    if (showFilterSortDialog) {
        StoreFilterAndSortDialog(
            currentSort = state.sortOption,
            currentFilter = state.quickFilter,
            isShoppingTab = state.selectedTab == StoreSectionTab.SHOPPING,
            palette = palette,
            onSelectSort = { storeViewModel.selectSortOption(it) },
            onSelectFilter = { storeViewModel.selectQuickFilter(it) },
            onReset = {
                storeViewModel.resetFiltersAndSort()
                showFilterSortDialog = false
            },
            onDismiss = { showFilterSortDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoreFilterAndSortDialog(
    currentSort: StoreSortOption,
    currentFilter: StoreQuickFilter,
    isShoppingTab: Boolean,
    palette: SplashAuthPalette,
    onSelectSort: (StoreSortOption) -> Unit,
    onSelectFilter: (StoreQuickFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = "Filter & Sort",
                style = AccountType.HeadlineMd,
                color = palette.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Sort By",
                    style = AccountType.LabelLg,
                    color = palette.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StoreSortOption.entries.forEach { option ->
                        val selected = option == currentSort
                        Surface(
                            onClick = { onSelectSort(option) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.secondaryContainer else palette.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.primary else palette.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("store_sort_opt_${option.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = option.label,
                                    style = AccountType.BodyMd.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (selected) palette.onSecondaryContainer else palette.onSurface,
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.outlineVariant)

                Text(
                    text = "Quick Filter",
                    style = AccountType.LabelLg,
                    color = palette.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StoreQuickFilter.entries
                        .filter { !(isShoppingTab && it == StoreQuickFilter.UNLOCKED_ONLY) }
                        .forEach { filter ->
                            val selected = filter == currentFilter
                            Surface(
                                onClick = { onSelectFilter(filter) },
                                shape = CircleShape,
                                color = if (selected) palette.primary else palette.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.primary else palette.outlineVariant,
                                ),
                                modifier = Modifier.testTag("store_filter_opt_${filter.name.lowercase()}"),
                            ) {
                                Text(
                                    text = filter.label,
                                    style = AccountType.LabelMd,
                                    color = if (selected) palette.onPrimary else palette.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onReset) {
                Text("Reset", style = AccountType.LabelMd, color = palette.primary)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                ),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("Apply", style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold))
            }
        },
    )
}
