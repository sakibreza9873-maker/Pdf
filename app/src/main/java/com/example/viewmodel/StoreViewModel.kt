package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.RazorpayOrderClient
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import com.example.data.store.EbookDeliveryMode
import com.example.data.store.StoreBehaviorProfile
import com.example.data.store.StoreCartSummary
import com.example.data.store.StoreCategory
import com.example.data.store.StoreComment
import com.example.data.store.StoreIssueReport
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StoreLibraryEntry
import com.example.data.store.StoreOrder
import com.example.data.store.StorePromo
import com.example.data.store.StorePromoEngine
import com.example.data.store.StoreQuickFilter
import com.example.data.store.StoreRatingSummary
import com.example.data.store.StoreRecommendationEngine
import com.example.data.store.StoreRepository
import com.example.data.store.StoreReview
import com.example.data.store.StoreSectionTab
import com.example.data.store.StoreSortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoreCheckoutLaunch(
    val order: StoreOrder,
    val promo: StorePromo?,
    val amountPaise: Int,
    val description: String,
    val prefillName: String,
    val prefillEmail: String,
    val razorpayKeyId: String,
    val razorpayMode: String,
    val clearCartOnSuccess: Boolean,
    val razorpayBackendUrl: String = "",
)

data class StoreUiState(
    val selectedTab: StoreSectionTab = StoreSectionTab.SHOPPING,
    val searchQuery: String = "",
    val selectedCategory: String = "ALL",
    val categories: List<StoreCategory> = emptyList(),
    val allItems: List<StoreItem> = emptyList(),
    val promos: List<StorePromo> = emptyList(),
    val userPromoRedemptions: Map<String, Int> = emptyMap(),
    val orders: List<StoreOrder> = emptyList(),
    val library: Map<String, StoreLibraryEntry> = emptyMap(),
    val behavior: StoreBehaviorProfile = StoreBehaviorProfile(),
    val issueReports: List<StoreIssueReport> = emptyList(),
    val cartItemIds: List<String> = emptyList(),
    val appliedPromoCode: String = "",
    val promoInputText: String = "",
    val isCheckoutBusy: Boolean = false,
    val activeCheckoutLaunch: StoreCheckoutLaunch? = null,
    val statusBanner: String? = null,
    val statusIsError: Boolean = false,
    val selectedItemDetail: StoreItem? = null,
    val activeReaderItem: StoreItem? = null,
    val activeCoursePlayerItem: StoreItem? = null,
    val activeCourseDemoMode: Boolean = false,
    val activeCourseStartLessonIndex: Int = -1,
    val showCartSheet: Boolean = false,
    val showLibrarySheet: Boolean = false,
    val issueReportTargetOrder: StoreOrder? = null,
    val isSubmittingIssue: Boolean = false,
    val reviewsByItemId: Map<String, List<StoreReview>> = emptyMap(),
    val isSubmittingReview: Boolean = false,
    val likingReviewIds: Set<String> = emptySet(),
    val commentsByItemId: Map<String, List<StoreComment>> = emptyMap(),
    val isSubmittingComment: Boolean = false,
    val sortOption: StoreSortOption = StoreSortOption.RECOMMENDED,
    val quickFilter: StoreQuickFilter = StoreQuickFilter.ALL,
) {
    val unlockedItemIds: Set<String>
        get() = library.keys

    fun reviewsForItem(itemId: String): List<StoreReview> =
        reviewsByItemId[itemId].orEmpty()

    fun commentsForItem(itemId: String): List<StoreComment> =
        commentsByItemId[itemId].orEmpty()

    fun ratingSummaryForItem(itemId: String): StoreRatingSummary =
        StoreRatingSummary.fromReviews(reviewsForItem(itemId))

    val cartItems: List<StoreItem>
        get() = cartItemIds.mapNotNull { id ->
            allItems.firstOrNull { it.itemId == id && it.active && id !in unlockedItemIds }
        }

    fun rankedItemsForCurrentTab(): List<StoreItem> {
        val targetType = when (selectedTab) {
            StoreSectionTab.SHOPPING -> StoreItemType.SHOPPING
            StoreSectionTab.EBOOKS -> StoreItemType.EBOOK
            StoreSectionTab.COURSES -> StoreItemType.COURSE
        }
        val tabItems = allItems.filter { it.itemType == targetType && it.active }
        val baseRanked = StoreRecommendationEngine.rankItems(
            items = tabItems,
            behavior = behavior,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
        )
        val filtered = when (quickFilter) {
            StoreQuickFilter.ALL -> baseRanked
            StoreQuickFilter.FREE_ONLY -> baseRanked.filter {
                if (it.itemType == StoreItemType.SHOPPING) it.lowestPriceInr <= 0.0 else it.effectiveFree || it.hasFreeDemo
            }
            StoreQuickFilter.ON_OFFER -> baseRanked.filter { it.discountPercent >= 20 }
            StoreQuickFilter.UNLOCKED_ONLY -> baseRanked.filter { it.itemId in unlockedItemIds }
        }
        return when (sortOption) {
            StoreSortOption.RECOMMENDED -> filtered
            StoreSortOption.PRICE_LOW_HIGH -> filtered.sortedBy { it.lowestPriceInr }
            StoreSortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { it.lowestPriceInr }
            StoreSortOption.HIGHEST_DISCOUNT -> filtered.sortedByDescending { it.discountPercent }
            StoreSortOption.HIGHEST_RATED -> filtered.sortedByDescending { item ->
                if (item.itemType == StoreItemType.SHOPPING) {
                    item.marketRating
                } else {
                    ratingSummaryForItem(item.itemId).averageRating
                }
            }
            StoreSortOption.NEWEST -> filtered.sortedByDescending { it.createdAtMs }
        }
    }

    fun recommendedHighlights(limit: Int = 6): List<StoreItem> {
        val targetType = when (selectedTab) {
            StoreSectionTab.SHOPPING -> StoreItemType.SHOPPING
            StoreSectionTab.EBOOKS -> StoreItemType.EBOOK
            StoreSectionTab.COURSES -> StoreItemType.COURSE
        }
        val tabItems = allItems.filter { it.itemType == targetType && it.active }
        if (behavior.categoryClicks.isEmpty() && behavior.keywordCounts.isEmpty() && behavior.clickedPriceSamples == 0) {
            return tabItems.filter { it.featured }.take(limit)
        }
        return StoreRecommendationEngine.rankItems(
            items = tabItems,
            behavior = behavior,
            searchQuery = "",
            selectedCategory = "ALL",
        ).take(limit)
    }

    fun cartSummary(profile: UserAccount?): StoreCartSummary {
        return StorePromoEngine.calculateCartSummary(
            cartItems = cartItems,
            appliedPromoCode = appliedPromoCode.ifBlank { null },
            promos = promos,
            userUid = profile?.userId.orEmpty(),
            userFsqId = profile?.fsqId.orEmpty(),
            userEmail = profile?.email.orEmpty(),
            userRedemptionCountByPromoId = userPromoRedemptions,
        )
    }

    fun eligibleVisiblePromos(profile: UserAccount?): List<StorePromo> {
        val now = System.currentTimeMillis()
        val uid = profile?.userId.orEmpty()
        val fsq = profile?.fsqId.orEmpty()
        val email = profile?.email.orEmpty()
        return promos.filter { p ->
            if (!p.active) return@filter false
            if (p.scope.equals("SUBSCRIPTION", ignoreCase = true)) return@filter false
            if (p.expiresAtMs > 0L && now > p.expiresAtMs) return@filter false
            if (p.maxTotalUses > 0 && p.usedCount >= p.maxTotalUses) return@filter false
            val userUses = userPromoRedemptions[p.promoId] ?: 0
            if (userUses >= p.maxUsesPerUser.coerceAtLeast(1)) return@filter false
            val locked = p.targetUserId.isNotBlank() || p.targetFsqId.isNotBlank() || p.targetEmail.isNotBlank()
            if (locked) {
                val ok = (p.targetUserId.isNotBlank() && p.targetUserId == uid) ||
                    (p.targetFsqId.isNotBlank() && p.targetFsqId.equals(fsq, ignoreCase = true)) ||
                    (p.targetEmail.isNotBlank() && p.targetEmail.equals(email, ignoreCase = true))
                if (!ok) return@filter false
            }
            true
        }
    }
}

class StoreViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StoreRepository(application)
    private val _uiState = MutableStateFlow(StoreUiState())
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    private var boundUid: String? = null
    private var collectorJobs: MutableList<Job> = mutableListOf()
    private val verifyingOrderIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun bindUser(uid: String) {
        if (uid.isBlank() || boundUid == uid) return
        boundUid = uid
        collectorJobs.forEach { it.cancel() }
        collectorJobs.clear()

        collectorJobs += viewModelScope.launch {
            repository.observeCategories().collect { cats ->
                _uiState.update { it.copy(categories = cats) }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeItems().collect { items ->
                _uiState.update { state ->
                    val refreshedDetail = state.selectedItemDetail?.let { cur ->
                        items.firstOrNull { it.itemId == cur.itemId } ?: cur
                    }
                    val refreshedReader = state.activeReaderItem?.let { cur ->
                        items.firstOrNull { it.itemId == cur.itemId } ?: cur
                    }
                    val refreshedPlayer = state.activeCoursePlayerItem?.let { cur ->
                        items.firstOrNull { it.itemId == cur.itemId } ?: cur
                    }
                    state.copy(
                        allItems = items,
                        selectedItemDetail = refreshedDetail,
                        activeReaderItem = refreshedReader,
                        activeCoursePlayerItem = refreshedPlayer,
                    )
                }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observePromos().collect { promos ->
                _uiState.update { it.copy(promos = promos) }
                val redemptions = repository.fetchUserPromoRedemptionCounts(uid, promos.map { it.promoId })
                _uiState.update { it.copy(userPromoRedemptions = redemptions) }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeUserOrders(uid).collect { orders ->
                _uiState.update { it.copy(orders = orders) }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeUserLibrary(uid).collect { lib ->
                _uiState.update { state ->
                    // Automatically remove newly unlocked items from cart
                    state.copy(
                        library = lib,
                        cartItemIds = state.cartItemIds.filterNot { it in lib.keys },
                    )
                }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeUserBehavior(uid).collect { behavior ->
                _uiState.update { it.copy(behavior = behavior) }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeUserIssueReports(uid).collect { reports ->
                _uiState.update { it.copy(issueReports = reports) }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeAllReviews().collect { reviews ->
                _uiState.update { it.copy(reviewsByItemId = reviews.groupBy { r -> r.itemId }) }
            }
        }
        collectorJobs += viewModelScope.launch {
            repository.observeAllComments().collect { comments ->
                _uiState.update { it.copy(commentsByItemId = comments.groupBy { c -> c.itemId }) }
            }
        }
    }

    fun selectTab(tab: StoreSectionTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedCategory = "ALL",
            )
        }
    }

    fun selectCategory(categoryName: String) {
        _uiState.update { it.copy(selectedCategory = categoryName) }
    }

    fun selectSortOption(option: StoreSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun selectQuickFilter(filter: StoreQuickFilter) {
        _uiState.update { it.copy(quickFilter = filter) }
    }

    fun resetFiltersAndSort() {
        _uiState.update {
            it.copy(
                sortOption = StoreSortOption.RECOMMENDED,
                quickFilter = StoreQuickFilter.ALL,
                selectedCategory = "ALL",
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun commitSearchSignal(query: String) {
        val uid = boundUid ?: return
        val clean = query.trim()
        if (clean.length < 2) return
        val updated = StoreRecommendationEngine.updateBehaviorAfterSearch(_uiState.value.behavior, clean)
        _uiState.update { it.copy(behavior = updated) }
        viewModelScope.launch {
            repository.persistBehaviorProfile(uid, updated)
        }
    }

    fun recordItemClick(item: StoreItem) {
        val uid = boundUid ?: return
        val updated = StoreRecommendationEngine.updateBehaviorAfterClick(_uiState.value.behavior, item)
        _uiState.update { it.copy(behavior = updated) }
        viewModelScope.launch {
            repository.persistBehaviorProfile(uid, updated)
            repository.incrementItemClickCount(item.itemId, item.clickCount)
        }
    }

    fun recordShoppingActionClick(item: StoreItem, didRedirect: Boolean) {
        val uid = boundUid ?: return
        val updated = StoreRecommendationEngine.updateBehaviorAfterClick(_uiState.value.behavior, item)
        _uiState.update { it.copy(behavior = updated) }
        viewModelScope.launch {
            repository.persistBehaviorProfile(uid, updated)
            repository.recordShoppingAnalytics(
                itemId = item.itemId,
                incrementDetailView = false,
                incrementButtonClick = true,
                incrementRedirect = didRedirect,
            )
        }
    }

    fun openItemDetail(item: StoreItem) {
        if (item.itemType == StoreItemType.SHOPPING) {
            val uid = boundUid
            if (uid != null) {
                val updated = StoreRecommendationEngine.updateBehaviorAfterClick(_uiState.value.behavior, item)
                _uiState.update { it.copy(behavior = updated) }
                viewModelScope.launch {
                    repository.persistBehaviorProfile(uid, updated)
                    repository.recordShoppingAnalytics(
                        itemId = item.itemId,
                        incrementDetailView = true,
                        incrementButtonClick = false,
                        incrementRedirect = false,
                    )
                }
            }
        } else {
            recordItemClick(item)
        }
        _uiState.update { it.copy(selectedItemDetail = item) }
    }

    fun submitReview(
        item: StoreItem,
        rating: Int,
        comment: String,
        profile: UserAccount?,
        onResult: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        val uid = boundUid ?: profile?.userId.orEmpty()
        if (uid.isBlank()) {
            val msg = "Please sign in with Google to submit a review."
            setBanner(msg, isError = true)
            onResult(false, msg)
            return
        }
        if (item.itemType != StoreItemType.EBOOK && item.itemType != StoreItemType.COURSE) {
            return
        }
        if (item.itemId !in _uiState.value.unlockedItemIds) {
            val msg = "Purchase or unlock this ${if (item.itemType == StoreItemType.COURSE) "course" else "e-book"} first to leave a review."
            setBanner(msg, isError = true)
            onResult(false, msg)
            return
        }
        val cleanComment = comment.trim()
        if (cleanComment.length < 2) {
            val msg = "Please write a short review comment before submitting."
            onResult(false, msg)
            return
        }
        if (_uiState.value.isSubmittingReview) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingReview = true) }
            val res = repository.submitOrUpdateReview(
                uid = uid,
                fsqId = profile?.fsqId.orEmpty(),
                userName = profile?.displayName.orEmpty(),
                userEmail = profile?.email.orEmpty(),
                item = item,
                rating = rating.coerceIn(1, 5),
                comment = cleanComment,
            )
            val msg = if (res.isSuccess) {
                "Thank you! Your review has been published."
            } else {
                res.exceptionOrNull()?.message ?: "Could not publish review. Please try again."
            }
            _uiState.update {
                it.copy(
                    isSubmittingReview = false,
                    statusBanner = msg,
                    statusIsError = res.isFailure,
                )
            }
            onResult(res.isSuccess, msg)
        }
    }

    fun toggleReviewLike(review: StoreReview, profile: UserAccount?) {
        val uid = boundUid ?: profile?.userId.orEmpty()
        if (uid.isBlank()) {
            setBanner("Please sign in with Google to like reviews.", isError = true)
            return
        }
        if (review.reviewId in _uiState.value.likingReviewIds) return
        viewModelScope.launch {
            _uiState.update { it.copy(likingReviewIds = it.likingReviewIds + review.reviewId) }
            val res = repository.toggleReviewLike(review.reviewId, uid)
            _uiState.update {
                it.copy(
                    likingReviewIds = it.likingReviewIds - review.reviewId,
                    statusBanner = if (res.isFailure) res.exceptionOrNull()?.message ?: "Could not update like." else it.statusBanner,
                    statusIsError = if (res.isFailure) true else it.statusIsError,
                )
            }
        }
    }

    fun submitShoppingComment(
        item: StoreItem,
        comment: String,
        profile: UserAccount?,
        onResult: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        val uid = boundUid ?: profile?.userId.orEmpty()
        if (uid.isBlank()) {
            val msg = "Please sign in with Google to post a comment."
            setBanner(msg, isError = true)
            onResult(false, msg)
            return
        }
        if (item.itemType != StoreItemType.SHOPPING) return
        if (profile?.isCommentBlocked == true) {
            val msg = "Commenting is currently restricted for your account."
            setBanner(msg, isError = true)
            onResult(false, msg)
            return
        }
        val clean = comment.trim()
        if (clean.length < 2) {
            onResult(false, "Please write at least 2 characters.")
            return
        }
        if (_uiState.value.isSubmittingComment) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingComment = true) }
            val res = repository.submitShoppingComment(
                uid = uid,
                fsqId = profile?.fsqId.orEmpty(),
                userName = profile?.displayName.orEmpty(),
                userEmail = profile?.email.orEmpty(),
                item = item,
                comment = clean,
            )
            val msg = if (res.isSuccess) {
                "Comment posted."
            } else {
                res.exceptionOrNull()?.message ?: "Unable to post comment right now."
            }
            _uiState.update {
                it.copy(
                    isSubmittingComment = false,
                    statusBanner = if (res.isFailure) msg else it.statusBanner,
                    statusIsError = if (res.isFailure) true else it.statusIsError,
                )
            }
            onResult(res.isSuccess, msg)
        }
    }

    fun deleteShoppingComment(comment: StoreComment) {
        val uid = boundUid ?: return
        if (comment.userId != uid) return
        viewModelScope.launch {
            val res = repository.deleteShoppingComment(comment.commentId)
            if (res.isFailure) {
                setBanner(res.exceptionOrNull()?.message ?: "Could not delete comment.", isError = true)
            }
        }
    }

    fun closeItemDetail() {
        _uiState.update { it.copy(selectedItemDetail = null) }
    }

    fun openEbookReader(item: StoreItem) {
        _uiState.update {
            it.copy(
                activeReaderItem = item,
                selectedItemDetail = null,
                showLibrarySheet = false,
            )
        }
    }

    fun closeEbookReader() {
        _uiState.update { it.copy(activeReaderItem = null) }
    }

    fun saveEbookProgress(itemId: String, pageIndex: Int, progress: Double) {
        val uid = boundUid ?: return
        viewModelScope.launch {
            repository.saveReaderProgress(uid, itemId, pageIndex, progress)
        }
    }

    suspend fun loadChunkedPdfFile(
        item: StoreItem,
        onProgress: (Float) -> Unit = {},
    ): Result<java.io.File> {
        return repository.downloadChunkedFileToCache(
            itemId = item.itemId,
            expectedChunkCount = item.pdfChunkCount,
            fileName = item.pdfFileName.ifBlank { "${item.itemId}.pdf" },
            expectedSizeBytes = item.pdfSizeBytes,
            onProgress = onProgress,
        )
    }

    suspend fun loadChunkedAudioFile(
        item: StoreItem,
        onProgress: (Float) -> Unit = {},
    ): Result<java.io.File> {
        return repository.downloadChunkedAudioToCache(
            itemId = item.itemId,
            expectedChunkCount = item.audioChunkCount,
            fileName = item.audioFileName.ifBlank { "${item.itemId}_audio.mp3" },
            expectedSizeBytes = item.audioSizeBytes,
            onProgress = onProgress,
        )
    }

    fun openCoursePlayer(item: StoreItem, demoOnly: Boolean, startLessonIndex: Int = -1) {
        recordItemClick(item)
        _uiState.update {
            it.copy(
                activeCoursePlayerItem = item,
                activeCourseDemoMode = demoOnly,
                activeCourseStartLessonIndex = startLessonIndex,
                selectedItemDetail = null,
                showLibrarySheet = false,
            )
        }
    }

    fun closeCoursePlayer() {
        _uiState.update {
            it.copy(
                activeCoursePlayerItem = null,
                activeCourseDemoMode = false,
                activeCourseStartLessonIndex = -1,
            )
        }
    }

    fun setShowCartSheet(show: Boolean) {
        _uiState.update { it.copy(showCartSheet = show) }
    }

    fun setShowLibrarySheet(show: Boolean) {
        _uiState.update { it.copy(showLibrarySheet = show) }
    }

    fun openIssueReportDialog(order: StoreOrder) {
        _uiState.update { it.copy(issueReportTargetOrder = order) }
    }

    fun dismissIssueReportDialog() {
        _uiState.update { it.copy(issueReportTargetOrder = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null, statusIsError = false) }
    }

    fun addToCart(item: StoreItem) {
        val state = _uiState.value
        if (item.itemType == StoreItemType.SHOPPING) return
        if (item.itemType == StoreItemType.EBOOK && item.deliveryMode == EbookDeliveryMode.EXTERNAL_LINK) return
        if (item.itemId in state.unlockedItemIds) {
            setBanner("Already unlocked in My Library.", isError = false)
            return
        }
        if (item.effectiveFree) {
            setBanner("This item is free — tap Get Free to unlock immediately.", isError = false)
            return
        }
        if (item.itemId in state.cartItemIds) {
            setBanner("Already in your Cart.", isError = false)
            return
        }
        _uiState.update {
            it.copy(
                cartItemIds = it.cartItemIds + item.itemId,
                statusBanner = "Added '${item.title}' to Cart.",
                statusIsError = false,
            )
        }
    }

    fun removeFromCart(itemId: String) {
        _uiState.update {
            it.copy(cartItemIds = it.cartItemIds.filterNot { id -> id == itemId })
        }
    }

    fun updatePromoInput(code: String) {
        _uiState.update { it.copy(promoInputText = code.uppercase()) }
    }

    fun applyPromoCode(code: String, profile: UserAccount?) {
        val clean = code.trim().uppercase()
        val state = _uiState.value
        val result = StorePromoEngine.validateAndCalculate(
            codeInput = clean,
            cartItems = state.cartItems,
            promos = state.promos,
            userUid = profile?.userId.orEmpty(),
            userFsqId = profile?.fsqId.orEmpty(),
            userEmail = profile?.email.orEmpty(),
            userRedemptionCountByPromoId = state.userPromoRedemptions,
        )
        _uiState.update {
            it.copy(
                promoInputText = clean,
                appliedPromoCode = if (result.isValid) clean else "",
                statusBanner = result.message,
                statusIsError = !result.isValid,
            )
        }
    }

    fun clearAppliedPromo() {
        _uiState.update { it.copy(appliedPromoCode = "", promoInputText = "") }
    }

    fun claimFreeItem(item: StoreItem, profile: UserAccount?) {
        val uid = boundUid ?: profile?.userId ?: return
        if (!item.effectiveFree) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckoutBusy = true) }
            val res = repository.unlockFreeSingleItem(
                uid = uid,
                fsqId = profile?.fsqId.orEmpty(),
                userName = profile?.displayName.orEmpty(),
                userEmail = profile?.email.orEmpty(),
                item = item,
            )
            _uiState.update {
                it.copy(
                    isCheckoutBusy = false,
                    statusBanner = if (res.isSuccess) {
                        "Unlocked '${item.title}' in My Library!"
                    } else {
                        "Could not unlock item: ${res.exceptionOrNull()?.message ?: "Please try again"}"
                    },
                    statusIsError = res.isFailure,
                )
            }
        }
    }

    fun startSingleItemCheckout(
        item: StoreItem,
        promoCode: String?,
        billingConfig: BillingConfig,
        profile: UserAccount?,
    ) {
        if (item.effectiveFree) {
            claimFreeItem(item, profile)
            return
        }
        startItemsCheckout(
            items = listOf(item),
            promoCode = promoCode,
            billingConfig = billingConfig,
            profile = profile,
            clearCartOnSuccess = false,
        )
    }

    fun startCartCheckout(
        billingConfig: BillingConfig,
        profile: UserAccount?,
    ) {
        val state = _uiState.value
        val items = state.cartItems
        if (items.isEmpty()) {
            setBanner("Your Cart is empty.", isError = true)
            return
        }
        startItemsCheckout(
            items = items,
            promoCode = state.appliedPromoCode.ifBlank { null },
            billingConfig = billingConfig,
            profile = profile,
            clearCartOnSuccess = true,
        )
    }

    private fun startItemsCheckout(
        items: List<StoreItem>,
        promoCode: String?,
        billingConfig: BillingConfig,
        profile: UserAccount?,
        clearCartOnSuccess: Boolean,
    ) {
        val uid = boundUid ?: profile?.userId.orEmpty()
        if (uid.isBlank()) {
            setBanner("Sign in with Google to purchase items.", isError = true)
            return
        }
        if (!billingConfig.storeEnabled) {
            setBanner("Store checkout is currently paused by Admin.", isError = true)
            return
        }
        if (_uiState.value.isCheckoutBusy) return

        val state = _uiState.value
        val summary = StorePromoEngine.calculateCartSummary(
            cartItems = items,
            appliedPromoCode = promoCode,
            promos = state.promos,
            userUid = uid,
            userFsqId = profile?.fsqId.orEmpty(),
            userEmail = profile?.email.orEmpty(),
            userRedemptionCountByPromoId = state.userPromoRedemptions,
        )
        if (!promoCode.isNullOrBlank() && summary.promoIsError) {
            setBanner(summary.promoMessage ?: "Promo code is not valid for this order.", isError = true)
            return
        }

        // If paid (> ₹0), verify Google Play Billing, Google Pay UPI, or Razorpay is ready before creating PENDING order
        if (summary.finalPayableInr > 0.0) {
            val gpayOrPlayReady =
                com.example.data.billing.FasynqPaymentMethodState.selected == com.example.data.billing.FasynqPaymentMethod.GOOGLE_PAY &&
                    billingConfig.storeEnabled &&
                    summary.amountPaise >= 100 &&
                    ((billingConfig.playBillingEnabled && billingConfig.playProductIdStoreDefault.isNotBlank()) ||
                        (billingConfig.googlePayEnabled && RazorpayCheckoutHelper.isValidUpiId(billingConfig.googlePayUpiId)))
            if (!gpayOrPlayReady) {
                if (!billingConfig.razorpayEnabled) {
                    setBanner("This payment option is currently unavailable. Please choose another method.", isError = true)
                    return
                }
                val readinessCheck = RazorpayCheckoutHelper.validateCheckoutReady(
                    razorpayKeyId = billingConfig.razorpayKeyId,
                    paymentMode = billingConfig.razorpayMode,
                    amountPaise = summary.amountPaise.toLong(),
                    subscriptionEnabled = billingConfig.storeEnabled,
                    secretConfigured = billingConfig.razorpaySecretConfigured,
                )
                if (readinessCheck.isFailure) {
                    setBanner(
                        readinessCheck.exceptionOrNull()?.localizedMessage
                            ?: "Payments are temporarily unavailable. Please try again later.",
                        isError = true,
                    )
                    return
                }
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckoutBusy = true) }
            val createResult = repository.createPendingStoreOrder(
                uid = uid,
                fsqId = profile?.fsqId.orEmpty(),
                userName = profile?.displayName.orEmpty(),
                userEmail = profile?.email.orEmpty(),
                items = items,
                subtotalInr = summary.subtotalInr,
                promo = summary.appliedPromo,
                discountInr = summary.discountInr,
                finalPaidInr = summary.finalPayableInr,
                paymentMode = billingConfig.razorpayMode,
            )
            val order = createResult.getOrNull()
            if (order == null) {
                _uiState.update {
                    it.copy(
                        isCheckoutBusy = false,
                        statusBanner = "Could not start checkout: ${createResult.exceptionOrNull()?.message ?: "Try again"}",
                        statusIsError = true,
                    )
                }
                return@launch
            }

            if (summary.finalPayableInr <= 0.0) {
                val refreshedRedemptions = repository.fetchUserPromoRedemptionCounts(uid, state.promos.map { it.promoId })
                _uiState.update {
                    it.copy(
                        isCheckoutBusy = false,
                        cartItemIds = if (clearCartOnSuccess) emptyList() else it.cartItemIds,
                        appliedPromoCode = if (clearCartOnSuccess) "" else it.appliedPromoCode,
                        promoInputText = if (clearCartOnSuccess) "" else it.promoInputText,
                        showCartSheet = false,
                        userPromoRedemptions = refreshedRedemptions,
                        statusBanner = "Order ${order.orderId} unlocked! Available now in My Library.",
                        statusIsError = false,
                    )
                }
                return@launch
            }

            var preparedOrder = order
            val backendUrl = billingConfig.razorpayBackendUrl.trim()
            if (RazorpayOrderClient.isValidBackendUrl(backendUrl)) {
                val idToken = runCatching {
                    Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                }.getOrDefault("")
                if (idToken.isBlank()) {
                    repository.markOrderCancelledOrFailed(order.orderId, "FAILED", "Session expired before order creation.")
                    _uiState.update {
                        it.copy(
                            isCheckoutBusy = false,
                            statusBanner = "Session expired. Please sign in with Google again.",
                            statusIsError = true,
                        )
                    }
                    return@launch
                }
                val serverOrderRes = RazorpayOrderClient.createServerOrder(
                    backendUrl = backendUrl,
                    firebaseIdToken = idToken,
                    subscriptionId = order.orderId,
                    planId = "store_order",
                    amountPaise = summary.amountPaise.toLong(),
                )
                val serverOrder = serverOrderRes.getOrNull()
                if (serverOrder == null) {
                    val errMsg = serverOrderRes.exceptionOrNull()?.localizedMessage
                        ?: "Failed to create verified payment order."
                    repository.markOrderCancelledOrFailed(order.orderId, "FAILED", errMsg)
                    _uiState.update {
                        it.copy(
                            isCheckoutBusy = false,
                            statusBanner = errMsg,
                            statusIsError = true,
                        )
                    }
                    return@launch
                }
                preparedOrder = order.copy(razorpayOrderId = serverOrder.orderId)
            }

            val desc = if (items.size == 1) {
                items.first().title.take(80)
            } else {
                "Fasynq Store (${items.size} items)"
            }
            _uiState.update {
                it.copy(
                    activeCheckoutLaunch = StoreCheckoutLaunch(
                        order = preparedOrder,
                        promo = summary.appliedPromo,
                        amountPaise = summary.amountPaise,
                        description = desc,
                        prefillName = profile?.displayName.orEmpty().ifBlank { "Fasynq User" },
                        prefillEmail = profile?.email.orEmpty(),
                        razorpayKeyId = billingConfig.razorpayKeyId.trim(),
                        razorpayMode = billingConfig.razorpayMode,
                        clearCartOnSuccess = clearCartOnSuccess,
                        razorpayBackendUrl = backendUrl,
                    ),
                )
            }
        }
    }

    fun onRazorpayStoreSuccess(
        launch: StoreCheckoutLaunch,
        paymentId: String,
        razorpayOrderId: String,
        signature: String,
        profile: UserAccount?,
    ) {
        val uid = boundUid ?: profile?.userId.orEmpty()
        val orderId = launch.order.orderId
        if (orderId.isBlank() || !verifyingOrderIds.add(orderId)) return
        val resolvedOrderId = razorpayOrderId.trim().ifBlank { launch.order.razorpayOrderId }
        _uiState.update {
            it.copy(
                isCheckoutBusy = true,
                activeCheckoutLaunch = null,
                statusBanner = "Verifying Store payment securely...",
                statusIsError = false,
            )
        }
        viewModelScope.launch {
            try {
                val backendUrl = launch.razorpayBackendUrl
                val idToken = if (RazorpayOrderClient.isValidBackendUrl(backendUrl)) {
                    runCatching {
                        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                    }.getOrDefault("")
                } else {
                    ""
                }
                when (
                    val verification = RazorpayOrderClient.verifyCapturedPaymentOutcome(
                        backendUrl = backendUrl,
                        firebaseIdToken = idToken,
                        referenceId = orderId,
                        razorpayOrderId = resolvedOrderId,
                        razorpayPaymentId = paymentId,
                        razorpaySignature = signature,
                    )
                ) {
                    is RazorpayOrderClient.PaymentVerificationOutcome.PendingVerification -> {
                        repository.markOrderCancelledOrFailed(orderId, "PENDING_VERIFICATION", verification.reason)
                        _uiState.update {
                            it.copy(
                                isCheckoutBusy = false,
                                statusBanner = verification.reason,
                                statusIsError = true,
                            )
                        }
                        return@launch
                    }
                    is RazorpayOrderClient.PaymentVerificationOutcome.Rejected -> {
                        repository.markOrderCancelledOrFailed(orderId, "FAILED", verification.reason)
                        _uiState.update {
                            it.copy(
                                isCheckoutBusy = false,
                                statusBanner = "Payment verification failed: ${verification.reason}",
                                statusIsError = true,
                            )
                        }
                        return@launch
                    }
                    is RazorpayOrderClient.PaymentVerificationOutcome.Verified,
                    RazorpayOrderClient.PaymentVerificationOutcome.RequiresRepositoryConfirmation -> Unit
                }

                val res = repository.completePaidStoreOrder(
                    uid = uid,
                    fsqId = profile?.fsqId.orEmpty(),
                    userEmail = profile?.email.orEmpty(),
                    order = launch.order,
                    razorpayPaymentId = paymentId,
                    razorpayOrderId = resolvedOrderId,
                    razorpaySignature = signature,
                    promo = launch.promo,
                )
                val refreshedRedemptions = repository.fetchUserPromoRedemptionCounts(
                    uid,
                    _uiState.value.promos.map { it.promoId },
                )
                _uiState.update {
                    it.copy(
                        isCheckoutBusy = false,
                        activeCheckoutLaunch = null,
                        cartItemIds = if (launch.clearCartOnSuccess && res.isSuccess) emptyList() else it.cartItemIds,
                        appliedPromoCode = if (launch.clearCartOnSuccess && res.isSuccess) "" else it.appliedPromoCode,
                        promoInputText = if (launch.clearCartOnSuccess && res.isSuccess) "" else it.promoInputText,
                        showCartSheet = false,
                        selectedItemDetail = null,
                        userPromoRedemptions = refreshedRedemptions,
                        statusBanner = if (res.isSuccess) {
                            "Payment verified ($paymentId)! Unlocked in My Library."
                        } else {
                            "Payment received ($paymentId), verification sync failed. Tap 'Report Issue' in Order History for instant manual unlock."
                        },
                        statusIsError = res.isFailure,
                    )
                }
            } finally {
                verifyingOrderIds.remove(orderId)
            }
        }
    }

    fun onRazorpayStoreError(
        launch: StoreCheckoutLaunch,
        code: Int,
        reason: String,
    ) {
        val status = if (code == 0) "CANCELLED" else "FAILED"
        viewModelScope.launch {
            repository.markOrderCancelledOrFailed(launch.order.orderId, status, reason)
            _uiState.update {
                it.copy(
                    isCheckoutBusy = false,
                    activeCheckoutLaunch = null,
                    statusBanner = if (status == "CANCELLED") {
                        "Payment cancelled. No amount was charged."
                    } else {
                        "Payment failed: $reason"
                    },
                    statusIsError = status != "CANCELLED",
                )
            }
        }
    }

    fun onRazorpayStoreDismissed(launch: StoreCheckoutLaunch) {
        viewModelScope.launch {
            repository.markOrderCancelledOrFailed(launch.order.orderId, "CANCELLED", "Checkout dismissed by user")
            _uiState.update {
                it.copy(
                    isCheckoutBusy = false,
                    activeCheckoutLaunch = null,
                )
            }
        }
    }

    fun submitIssueReport(
        order: StoreOrder,
        message: String,
        screenshotRef: String,
        profile: UserAccount?,
    ) {
        val uid = boundUid ?: profile?.userId.orEmpty()
        if (uid.isBlank()) return
        val cleanMsg = message.trim()
        if (cleanMsg.length < 5) {
            setBanner("Please describe the issue in at least 5 characters.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingIssue = true) }
            val summary = order.items.joinToString(", ") { it.title }.ifBlank { "Store Order" }
            val res = repository.submitIssueReport(
                uid = uid,
                fsqId = profile?.fsqId.orEmpty(),
                userName = profile?.displayName.orEmpty(),
                userEmail = profile?.email.orEmpty(),
                orderId = order.orderId,
                paymentId = order.razorpayPaymentId,
                itemIds = order.itemIds,
                itemSummary = summary,
                orderType = "STORE",
                issueMessage = cleanMsg,
                screenshotRef = screenshotRef,
            )
            _uiState.update {
                it.copy(
                    isSubmittingIssue = false,
                    issueReportTargetOrder = if (res.isSuccess) null else it.issueReportTargetOrder,
                    statusBanner = if (res.isSuccess) {
                        "Issue report submitted (${res.getOrNull()}). Admin will verify and unlock promptly."
                    } else {
                        "Could not submit report: ${res.exceptionOrNull()?.message ?: "Try again"}"
                    },
                    statusIsError = res.isFailure,
                )
            }
        }
    }

    private fun setBanner(msg: String, isError: Boolean) {
        _uiState.update { it.copy(statusBanner = msg, statusIsError = isError) }
    }
}
