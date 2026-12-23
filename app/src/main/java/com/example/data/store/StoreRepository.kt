package com.example.data.store

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class StoreRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id).trim()
        if (dbId.isNotEmpty() && dbId != "(default)") {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }

    fun observeCategories(): Flow<List<StoreCategory>> = callbackFlow {
        val reg: ListenerRegistration = db.collection("store_categories")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeCategories error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().mapNotNull { doc ->
                    parseCategory(doc)
                }.filter { it.active }
                    .sortedWith(compareBy<StoreCategory> { it.sortOrder }.thenBy { it.name.lowercase() })
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeItems(): Flow<List<StoreItem>> = callbackFlow {
        val reg = db.collection("store_items")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeItems error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().mapNotNull { parseItem(it) }
                    .filter { it.active }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observePromos(): Flow<List<StorePromo>> = callbackFlow {
        val reg = db.collection("store_promos")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observePromos error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().mapNotNull { parsePromo(it) }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeUserOrders(uid: String): Flow<List<StoreOrder>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("store_orders")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeUserOrders error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { parseOrder(it) }
                    .sortedByDescending { it.createdAtMs }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeUserLibrary(uid: String): Flow<Map<String, StoreLibraryEntry>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("users")
            .document(uid)
            .collection("storeLibrary")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeUserLibrary error: ${err.message}")
                    return@addSnapshotListener
                }
                val map = snap?.documents.orEmpty()
                    .mapNotNull { parseLibraryEntry(it) }
                    .associateBy { it.itemId }
                trySend(map)
            }
        awaitClose { reg.remove() }
    }

    fun observeUserBehavior(uid: String): Flow<StoreBehaviorProfile> = callbackFlow {
        if (uid.isBlank()) {
            trySend(StoreBehaviorProfile())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("users")
            .document(uid)
            .collection("storeBehavior")
            .document("profile")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeUserBehavior error: ${err.message}")
                    return@addSnapshotListener
                }
                trySend(if (snap != null && snap.exists()) parseBehavior(snap) else StoreBehaviorProfile())
            }
        awaitClose { reg.remove() }
    }

    fun observeUserIssueReports(uid: String): Flow<List<StoreIssueReport>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("store_issue_reports")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeUserIssueReports error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { parseIssueReport(it) }
                    .sortedByDescending { it.createdAtMs }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllReviews(): Flow<List<StoreReview>> = callbackFlow {
        val reg = db.collection("store_reviews")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeAllReviews error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { parseReview(it) }
                    .sortedByDescending { it.createdAtMs }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllComments(): Flow<List<StoreComment>> = callbackFlow {
        val reg = db.collection("store_comments")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeAllComments error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { parseComment(it) }
                    .sortedWith(
                        compareByDescending<StoreComment> { it.isPinned }
                            .thenByDescending { if (it.isPinned) it.pinnedAtMs else 0L }
                            .thenByDescending { it.createdAtMs },
                    )
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchUserPromoRedemptionCounts(uid: String, promoIds: List<String>): Map<String, Int> {
        if (uid.isBlank() || promoIds.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, Int>()
        for (pid in promoIds.distinct().take(25)) {
            runCatching {
                val snap = db.collection("store_promos")
                    .document(pid)
                    .collection("redemptions")
                    .document(uid)
                    .get()
                    .await()
                val cnt = (snap.get("count") as? Number)?.toInt() ?: 0
                if (cnt > 0) result[pid] = cnt
            }
        }
        return result
    }

    suspend fun persistBehaviorProfile(uid: String, profile: StoreBehaviorProfile) {
        if (uid.isBlank()) return
        runCatching {
            db.collection("users")
                .document(uid)
                .collection("storeBehavior")
                .document("profile")
                .set(
                    mapOf(
                        "categoryClicks" to profile.categoryClicks,
                        "keywordCounts" to profile.keywordCounts,
                        "avgClickedPriceInr" to profile.avgClickedPriceInr,
                        "clickedPriceSamples" to profile.clickedPriceSamples,
                        "recentItemIds" to profile.recentItemIds.take(30),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
        }.onFailure { Log.w(TAG, "persistBehaviorProfile failed: ${it.message}") }
    }

    suspend fun incrementItemClickCount(itemId: String, @Suppress("UNUSED_PARAMETER") currentCount: Long = 0L) {
        if (itemId.isBlank()) return
        runCatching {
            db.collection("store_items")
                .document(itemId)
                .update(
                    mapOf(
                        "clickCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        }.onFailure { Log.w(TAG, "incrementItemClickCount skipped: ${it.message}") }
    }

    suspend fun recordShoppingAnalytics(
        itemId: String,
        incrementDetailView: Boolean = false,
        incrementButtonClick: Boolean = false,
        incrementRedirect: Boolean = false,
    ) {
        if (itemId.isBlank()) return
        if (!incrementDetailView && !incrementButtonClick && !incrementRedirect) return
        val updates = hashMapOf<String, Any>(
            "clickCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (incrementDetailView) updates["detailViewCount"] = FieldValue.increment(1L)
        if (incrementButtonClick) updates["buttonClickCount"] = FieldValue.increment(1L)
        if (incrementRedirect) updates["redirectCount"] = FieldValue.increment(1L)
        runCatching {
            db.collection("store_items")
                .document(itemId)
                .update(updates)
                .await()
        }.onFailure { Log.w(TAG, "recordShoppingAnalytics skipped: ${it.message}") }
    }

    suspend fun submitOrUpdateReview(
        uid: String,
        fsqId: String,
        userName: String,
        userEmail: String,
        item: StoreItem,
        rating: Int,
        comment: String,
    ): Result<StoreReview> {
        return try {
            require(uid.isNotBlank()) { "Please sign in to submit a review." }
            require(item.itemType == StoreItemType.EBOOK || item.itemType == StoreItemType.COURSE) {
                "Reviews are only available for E-books and Courses."
            }
            val cleanRating = rating.coerceIn(1, 5)
            val cleanComment = comment.trim().take(1000)
            require(cleanComment.length >= 2) { "Please write at least 2 characters for your review." }

            val safeName = userName.trim().ifBlank { "Fasynq Member" }.take(80)
            val reviewId = "${item.itemId}__$uid"
            val docRef = db.collection("store_reviews").document(reviewId)
            val existing = docRef.get().await()

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "userName" to safeName,
                        "itemTitle" to item.title.take(160),
                        "rating" to cleanRating,
                        "comment" to cleanComment,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "reviewId" to reviewId,
                        "itemId" to item.itemId,
                        "itemType" to item.itemType.wireValue,
                        "itemTitle" to item.title.take(160),
                        "userId" to uid,
                        "fsqId" to fsqId.ifBlank { uid.take(10) }.take(24),
                        "userName" to safeName,
                        "userEmail" to userEmail.take(120),
                        "rating" to cleanRating,
                        "comment" to cleanComment,
                        "likeCount" to 0,
                        "likedByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }

            Result.success(
                StoreReview(
                    reviewId = reviewId,
                    itemId = item.itemId,
                    itemType = item.itemType.wireValue,
                    itemTitle = item.title,
                    userId = uid,
                    fsqId = fsqId,
                    userName = safeName,
                    rating = cleanRating,
                    comment = cleanComment,
                    likeCount = if (existing.exists()) ((existing.get("likeCount") as? Number)?.toInt() ?: 0) else 0,
                    likedByUids = if (existing.exists()) {
                        (existing.get("likedByUids") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
                    } else {
                        emptyList()
                    },
                    createdAtMs = if (existing.exists()) timestampMs(existing.get("createdAt")) else System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "submitOrUpdateReview failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun toggleReviewLike(reviewId: String, uid: String): Result<Boolean> {
        return try {
            require(uid.isNotBlank()) { "Please sign in to like reviews." }
            require(reviewId.isNotBlank()) { "Invalid review." }
            val docRef = db.collection("store_reviews").document(reviewId)
            val nowLiked = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) throw IllegalStateException("Review not found.")
                val oldLikes = (snap.get("likedByUids") as? List<*>)
                    ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                    ?.distinct()
                    .orEmpty()
                val oldCount = ((snap.get("likeCount") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
                val alreadyLiked = uid in oldLikes
                val newLikes = if (alreadyLiked) oldLikes.filterNot { it == uid } else oldLikes + uid
                val newCount = if (alreadyLiked) (oldCount - 1).coerceAtLeast(0) else oldCount + 1
                tx.update(
                    docRef,
                    mapOf(
                        "likedByUids" to newLikes,
                        "likeCount" to newCount,
                    ),
                )
                !alreadyLiked
            }.await()
            Result.success(nowLiked)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "toggleReviewLike failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun submitShoppingComment(
        uid: String,
        fsqId: String,
        userName: String,
        userEmail: String,
        item: StoreItem,
        comment: String,
    ): Result<StoreComment> {
        return try {
            require(uid.isNotBlank()) { "Please sign in to post a comment." }
            require(item.itemType == StoreItemType.SHOPPING) {
                "Comments are available on Shopping products."
            }
            val cleanComment = comment.trim().take(600)
            require(cleanComment.length >= 2) { "Please write at least 2 characters." }
            val safeName = userName.trim().ifBlank { "Fasynq Shopper" }.take(80)
            val commentId = "cmt_${System.currentTimeMillis()}_${(1000..9999).random()}"
            val docRef = db.collection("store_comments").document(commentId)
            docRef.set(
                mapOf(
                    "commentId" to commentId,
                    "itemId" to item.itemId,
                    "itemTitle" to item.title.take(160),
                    "userId" to uid,
                    "fsqId" to fsqId.ifBlank { uid.take(10) }.take(24),
                    "userName" to safeName,
                    "userEmail" to userEmail.take(120),
                    "comment" to cleanComment,
                    "isPinned" to false,
                    "pinnedAtMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            val now = System.currentTimeMillis()
            Result.success(
                StoreComment(
                    commentId = commentId,
                    itemId = item.itemId,
                    itemTitle = item.title,
                    userId = uid,
                    fsqId = fsqId,
                    userName = safeName,
                    comment = cleanComment,
                    isPinned = false,
                    pinnedAtMs = 0L,
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "submitShoppingComment failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingComment(commentId: String): Result<Unit> {
        return try {
            require(commentId.isNotBlank())
            db.collection("store_comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "deleteShoppingComment failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun createPendingStoreOrder(
        uid: String,
        fsqId: String,
        userName: String,
        userEmail: String,
        items: List<StoreItem>,
        subtotalInr: Double,
        promo: StorePromo?,
        discountInr: Double,
        finalPaidInr: Double,
        paymentMode: String,
    ): Result<StoreOrder> = runCatching {
        val orderId = "FSQORD_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6).uppercase()}"
        val orderItems = items.map { item ->
            StoreOrderItem(
                itemId = item.itemId,
                title = item.title,
                itemType = item.itemType.wireValue,
                priceInr = item.priceInr,
                thumbnailUrl = item.thumbnailUrl,
                deliveryMode = item.deliveryMode.wireValue,
            )
        }
        val itemIds = items.map { it.itemId }
        val payload = hashMapOf<String, Any>(
            "orderId" to orderId,
            "userId" to uid,
            "fsqId" to fsqId.ifBlank { uid.take(10) },
            "userName" to userName.take(80),
            "userEmail" to userEmail.take(120),
            "items" to orderItems.map { oi ->
                mapOf(
                    "itemId" to oi.itemId,
                    "title" to oi.title,
                    "itemType" to oi.itemType,
                    "priceInr" to oi.priceInr,
                    "thumbnailUrl" to oi.thumbnailUrl.take(1200),
                    "deliveryMode" to oi.deliveryMode,
                )
            },
            "itemIds" to itemIds,
            "subtotalInr" to StorePromoEngine.roundInr(subtotalInr),
            "promoCode" to (promo?.code ?: ""),
            "promoId" to (promo?.promoId ?: ""),
            "discountInr" to StorePromoEngine.roundInr(discountInr),
            "finalPaidInr" to StorePromoEngine.roundInr(finalPaidInr),
            "currency" to "INR",
            "paymentMode" to if (finalPaidInr <= 0.0) "FREE" else if (paymentMode == "LIVE") "LIVE" else "TEST",
            "razorpayOrderId" to "",
            "razorpayPaymentId" to "",
            "razorpaySignature" to "",
            "status" to if (finalPaidInr <= 0.0) "PAID_UNLOCKED" else "PENDING",
            "failureReason" to "",
            "unlockedByAdmin" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("store_orders").document(orderId).set(payload).await()

        val createdOrder = StoreOrder(
            orderId = orderId,
            userId = uid,
            fsqId = fsqId,
            userName = userName,
            userEmail = userEmail,
            items = orderItems,
            itemIds = itemIds,
            subtotalInr = StorePromoEngine.roundInr(subtotalInr),
            promoCode = promo?.code ?: "",
            promoId = promo?.promoId ?: "",
            discountInr = StorePromoEngine.roundInr(discountInr),
            finalPaidInr = StorePromoEngine.roundInr(finalPaidInr),
            paymentMode = if (finalPaidInr <= 0.0) "FREE" else paymentMode,
            status = if (finalPaidInr <= 0.0) "PAID_UNLOCKED" else "PENDING",
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis(),
        )

        if (finalPaidInr <= 0.0) {
            unlockOrderItemsForUser(uid, createdOrder, unlockedBy = if (subtotalInr <= 0.0) "FREE" else "PAYMENT")
            if (promo != null) {
                recordPromoRedemption(uid, promo, orderId)
            }
            logStoreActivity(uid, fsqId, userEmail, "STORE_FREE_UNLOCK", "Unlocked ${items.size} item(s) via Order $orderId")
        }
        createdOrder
    }

    suspend fun completePaidStoreOrder(
        uid: String,
        fsqId: String,
        userEmail: String,
        order: StoreOrder,
        razorpayPaymentId: String,
        razorpayOrderId: String,
        razorpaySignature: String,
        promo: StorePromo?,
    ): Result<StoreOrder> = runCatching {
        db.collection("store_orders")
            .document(order.orderId)
            .update(
                mapOf(
                    "razorpayPaymentId" to razorpayPaymentId,
                    "razorpayOrderId" to razorpayOrderId,
                    "razorpaySignature" to razorpaySignature,
                    "status" to "PAID_UNLOCKED",
                    "failureReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()

        val completed = order.copy(
            razorpayPaymentId = razorpayPaymentId,
            razorpayOrderId = razorpayOrderId,
            razorpaySignature = razorpaySignature,
            status = "PAID_UNLOCKED",
            updatedAtMs = System.currentTimeMillis(),
        )
        unlockOrderItemsForUser(uid, completed, unlockedBy = "PAYMENT")
        if (promo != null) {
            recordPromoRedemption(uid, promo, order.orderId)
        }
        logStoreActivity(
            uid = uid,
            fsqId = fsqId,
            userEmail = userEmail,
            actionType = "STORE_PAYMENT_UNLOCKED",
            details = "Paid ${StorePromoEngine.formatInr(order.finalPaidInr)} ($razorpayPaymentId) for ${order.items.size} item(s)",
        )
        completed
    }

    suspend fun unlockFreeSingleItem(
        uid: String,
        fsqId: String,
        userName: String,
        userEmail: String,
        item: StoreItem,
    ): Result<Unit> = runCatching {
        db.collection("users")
            .document(uid)
            .collection("storeLibrary")
            .document(item.itemId)
            .set(
                mapOf(
                    "itemId" to item.itemId,
                    "itemType" to item.itemType.wireValue,
                    "title" to item.title,
                    "thumbnailUrl" to item.thumbnailUrl.take(1200),
                    "orderId" to "",
                    "unlockedBy" to "FREE",
                    "lastReadPage" to 0,
                    "lastReadProgress" to 0.0,
                    "unlockedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
            )
            .await()
        logStoreActivity(uid, fsqId, userEmail, "STORE_FREE_ITEM", "Claimed free ${item.itemType.wireValue}: ${item.title}")
    }

    suspend fun markOrderCancelledOrFailed(
        orderId: String,
        status: String,
        reason: String,
    ) {
        if (orderId.isBlank()) return
        runCatching {
            db.collection("store_orders")
                .document(orderId)
                .update(
                    mapOf(
                        "status" to status,
                        "failureReason" to reason.take(240),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        }.onFailure { Log.w(TAG, "markOrderCancelledOrFailed skipped: ${it.message}") }
    }

    suspend fun saveReaderProgress(
        uid: String,
        itemId: String,
        lastReadPage: Int,
        lastReadProgress: Double,
    ) {
        if (uid.isBlank() || itemId.isBlank()) return
        runCatching {
            db.collection("users")
                .document(uid)
                .collection("storeLibrary")
                .document(itemId)
                .update(
                    mapOf(
                        "lastReadPage" to lastReadPage.coerceAtLeast(0),
                        "lastReadProgress" to lastReadProgress.coerceIn(0.0, 1.0),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        }.onFailure { Log.w(TAG, "saveReaderProgress failed: ${it.message}") }
    }

    suspend fun submitIssueReport(
        uid: String,
        fsqId: String,
        userName: String,
        userEmail: String,
        orderId: String,
        paymentId: String,
        itemIds: List<String>,
        itemSummary: String,
        orderType: String,
        issueMessage: String,
        screenshotRef: String,
    ): Result<String> = runCatching {
        val reportId = "FSQREP_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5).uppercase()}"
        val payload = mapOf(
            "reportId" to reportId,
            "userId" to uid,
            "fsqId" to fsqId.ifBlank { uid.take(10) },
            "userName" to userName.take(80),
            "userEmail" to userEmail.take(120),
            "orderId" to orderId.trim().take(80),
            "paymentId" to paymentId.trim().take(80),
            "itemIds" to itemIds.take(30),
            "itemSummary" to itemSummary.take(240),
            "orderType" to if (orderType == "SUBSCRIPTION") "SUBSCRIPTION" else "STORE",
            "issueMessage" to issueMessage.trim().take(1200),
            "screenshotRef" to screenshotRef.take(320000),
            "status" to "OPEN",
            "adminNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("store_issue_reports").document(reportId).set(payload).await()
        logStoreActivity(uid, fsqId, userEmail, "STORE_ISSUE_REPORTED", "Reported issue on $orderId: ${issueMessage.take(100)}")
        reportId
    }

    /**
     * Reassembles a chunked 15–25 MB+ E-book PDF (or optional audio track) from Firestore
     * directly to local app cache in constant memory with smooth progress updates.
     */
    suspend fun downloadChunkedFileToCache(
        itemId: String,
        expectedChunkCount: Int,
        fileName: String,
        expectedSizeBytes: Long = 0L,
        subcollection: String = "fileChunks",
        cacheSubDir: String = "store_pdfs",
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(itemId.isNotBlank()) { "Invalid E-book ID." }
            val cacheDir = File(appContext.cacheDir, cacheSubDir).apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "${itemId}.pdf" }
            val cacheTag = "${expectedChunkCount}_${expectedSizeBytes.coerceAtLeast(0L)}"
            val outFile = File(cacheDir, "${itemId}_${cacheTag}_$safeName")
            if (outFile.exists() && outFile.length() > 100L) {
                onProgress(1f)
                return@runCatching outFile
            }

            val colRef = db.collection("store_items")
                .document(itemId)
                .collection(subcollection)

            val tmpFile = File(cacheDir, "${itemId}_${System.currentTimeMillis()}.tmp")
            var writtenChunks = 0
            try {
                FileOutputStream(tmpFile).use { fos ->
                    if (expectedChunkCount > 0) {
                        // Stream chunk_0..chunk_{N-1} in small batches so 20MB+ files never spike RAM
                        val total = expectedChunkCount
                        for (idx in 0 until total) {
                            val docSnap = colRef.document("chunk_$idx").get().await()
                            val b64Part = docSnap.getString("data")
                            if (b64Part.isNullOrBlank()) {
                                // Fall back to full scan below if naming differed
                                writtenChunks = -1
                                break
                            }
                            val bytes = Base64.decode(b64Part, Base64.DEFAULT)
                            fos.write(bytes)
                            writtenChunks += 1
                            onProgress(((idx + 1).toFloat() / total.toFloat()).coerceIn(0.03f, 0.99f))
                        }
                    }

                    if (writtenChunks <= 0) {
                        // Fallback: query whole subcollection ordered by chunkIndex
                        fos.channel.truncate(0L)
                        val snap = colRef.get().await()
                        val chunks = snap.documents
                            .mapNotNull { doc ->
                                val idx = (doc.get("chunkIndex") as? Number)?.toInt() ?: return@mapNotNull null
                                val data = doc.getString("data")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                                idx to data
                            }
                            .sortedBy { it.first }
                        require(chunks.isNotEmpty()) {
                            if (subcollection == "audioChunks") {
                                "Audio file chunks not found. Ask Admin to re-upload the audio track."
                            } else {
                                "PDF file chunks not found. Ask Admin to re-upload the PDF."
                            }
                        }
                        chunks.forEachIndexed { idx, (_, b64Part) ->
                            val bytes = Base64.decode(b64Part, Base64.DEFAULT)
                            fos.write(bytes)
                            writtenChunks += 1
                            onProgress(((idx + 1).toFloat() / chunks.size.toFloat()).coerceIn(0.05f, 0.99f))
                        }
                    }
                    fos.flush()
                }
                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                onProgress(1f)
                outFile
            } catch (e: Exception) {
                tmpFile.delete()
                throw e
            }
        }
    }

    suspend fun downloadChunkedAudioToCache(
        itemId: String,
        expectedChunkCount: Int,
        fileName: String,
        expectedSizeBytes: Long = 0L,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = downloadChunkedFileToCache(
        itemId = itemId,
        expectedChunkCount = expectedChunkCount,
        fileName = fileName.ifBlank { "${itemId}_audio.mp3" },
        expectedSizeBytes = expectedSizeBytes,
        subcollection = "audioChunks",
        cacheSubDir = "store_audio",
        onProgress = onProgress,
    )

    private suspend fun unlockOrderItemsForUser(
        uid: String,
        order: StoreOrder,
        unlockedBy: String,
    ) {
        for (oi in order.items) {
            if (oi.itemId.isBlank()) continue
            val libRef = db.collection("users")
                .document(uid)
                .collection("storeLibrary")
                .document(oi.itemId)
            val existing = runCatching { libRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) continue
            libRef.set(
                mapOf(
                    "itemId" to oi.itemId,
                    "itemType" to oi.itemType,
                    "title" to oi.title,
                    "thumbnailUrl" to oi.thumbnailUrl.take(1200),
                    "orderId" to order.orderId,
                    "unlockedBy" to unlockedBy,
                    "lastReadPage" to 0,
                    "lastReadProgress" to 0.0,
                    "unlockedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    private suspend fun recordPromoRedemption(uid: String, promo: StorePromo, orderId: String) {
        runCatching {
            val promoRef = db.collection("store_promos").document(promo.promoId)
            val snap = promoRef.get().await()
            val curUsed = (snap.get("usedCount") as? Number)?.toInt() ?: promo.usedCount
            promoRef.update(
                mapOf(
                    "usedCount" to curUsed + 1,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            val redRef = promoRef.collection("redemptions").document(uid)
            val redSnap = redRef.get().await()
            val prevCount = (redSnap.get("count") as? Number)?.toInt() ?: 0
            if (prevCount == 0) {
                redRef.set(
                    mapOf(
                        "userId" to uid,
                        "count" to 1,
                        "lastOrderId" to orderId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                redRef.update(
                    mapOf(
                        "userId" to uid,
                        "count" to prevCount + 1,
                        "lastOrderId" to orderId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }.onFailure { Log.w(TAG, "recordPromoRedemption warning: ${it.message}") }
    }

    private suspend fun logStoreActivity(
        uid: String,
        fsqId: String,
        userEmail: String,
        actionType: String,
        details: String,
    ) {
        runCatching {
            val actId = "act_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            db.collection("user_activity").document(actId).set(
                mapOf(
                    "userId" to uid,
                    "fsqId" to fsqId.ifBlank { uid.take(10) },
                    "userEmail" to userEmail.take(120),
                    "actionType" to actionType.take(60),
                    "details" to details.take(280),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    // -------------------------------------------------------------------------
    // Safe Document Parsers
    // -------------------------------------------------------------------------

    private fun parseCategory(doc: DocumentSnapshot): StoreCategory? {
        val name = doc.getString("name")?.trim().orEmpty()
        if (name.isEmpty()) return null
        return StoreCategory(
            categoryId = doc.getString("categoryId")?.ifBlank { doc.id } ?: doc.id,
            name = name,
            slug = doc.getString("slug").orEmpty(),
            iconKey = doc.getString("iconKey")?.ifBlank { "tag" } ?: "tag",
            sortOrder = (doc.get("sortOrder") as? Number)?.toInt() ?: 0,
            active = doc.getBoolean("active") ?: true,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseItem(doc: DocumentSnapshot): StoreItem? {
        val title = doc.getString("title")?.trim().orEmpty()
        if (title.isEmpty()) return null
        val keywords = (doc.get("keywords") as? List<*>)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
        val gallery = (doc.get("galleryUrls") as? List<*>)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
        val highlights = (doc.get("highlights") as? List<*>)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
        val platformLinks = (doc.get("platformLinks") as? List<*>)
            ?.mapNotNull { raw ->
                val m = raw as? Map<String, Any?> ?: return@mapNotNull null
                val url = (m["url"] as? String)?.trim().orEmpty()
                if (url.isEmpty()) return@mapNotNull null
                PlatformLink(
                    platform = (m["platform"] as? String)?.trim().orEmpty(),
                    priceInr = (m["priceInr"] as? Number)?.toDouble() ?: 0.0,
                    url = url,
                    buttonText = (m["buttonText"] as? String)?.trim()?.ifBlank { "Buy Now" } ?: "Buy Now",
                    badgeText = (m["badgeText"] as? String)?.trim().orEmpty(),
                )
            }
            .orEmpty()
        val lessons = (doc.get("lessons") as? List<*>)
            ?.mapNotNull { raw ->
                val m = raw as? Map<String, Any?> ?: return@mapNotNull null
                val lTitle = (m["title"] as? String)?.trim().orEmpty()
                val lUrl = (m["videoUrl"] as? String)?.trim().orEmpty()
                if (lTitle.isEmpty() && lUrl.isEmpty()) return@mapNotNull null
                CourseLesson(
                    title = lTitle.ifBlank { "Lesson" },
                    videoUrl = lUrl,
                    durationLabel = (m["durationLabel"] as? String)?.trim().orEmpty(),
                    isDemo = (m["isDemo"] as? Boolean) ?: false,
                )
            }
            .orEmpty()

        val externalButtons = (doc.get("externalButtons") as? List<*>)
            ?.mapNotNull { raw ->
                val m = raw as? Map<String, Any?> ?: return@mapNotNull null
                val url = (m["url"] as? String)?.trim().orEmpty()
                if (url.isEmpty()) return@mapNotNull null
                val label = (m["label"] as? String)?.trim()
                    ?: (m["buttonText"] as? String)?.trim()
                    ?: "Open"
                PlatformLink(
                    platform = (m["platform"] as? String)?.trim().orEmpty(),
                    priceInr = (m["priceInr"] as? Number)?.toDouble() ?: 0.0,
                    url = url,
                    buttonText = label.ifBlank { "Open" },
                    badgeText = (m["badgeText"] as? String)?.trim().orEmpty(),
                )
            }
            .orEmpty()

        val price = (doc.get("priceInr") as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
        val isFree = doc.getBoolean("isFree") ?: (price <= 0.0)
        return StoreItem(
            itemId = doc.getString("itemId")?.ifBlank { doc.id } ?: doc.id,
            itemType = StoreItemType.fromWire(doc.getString("itemType")),
            title = title,
            category = doc.getString("category")?.trim().orEmpty(),
            description = doc.getString("description")?.trim().orEmpty(),
            keywords = keywords,
            thumbnailUrl = doc.getString("thumbnailUrl")?.trim().orEmpty(),
            galleryUrls = gallery,
            badgeLabel = doc.getString("badgeLabel")?.trim().orEmpty(),
            highlights = highlights,
            priceInr = price,
            mrpInr = (doc.get("mrpInr") as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
            customDiscountPercent = ((doc.get("discountPercent") as? Number)?.toInt() ?: 0).coerceIn(0, 99),
            isFree = isFree,
            active = doc.getBoolean("active") ?: true,
            featured = doc.getBoolean("featured") ?: false,
            clickCount = (doc.get("clickCount") as? Number)?.toLong() ?: 0L,
            detailViewCount = (doc.get("detailViewCount") as? Number)?.toLong() ?: 0L,
            buttonClickCount = (doc.get("buttonClickCount") as? Number)?.toLong() ?: 0L,
            redirectCount = (doc.get("redirectCount") as? Number)?.toLong() ?: 0L,
            marketRating = ((doc.get("marketRating") as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, 5.0),
            createdAtMs = timestampMs(doc.get("createdAt")),
            updatedAtMs = timestampMs(doc.get("updatedAt")),
            budgetTier = doc.getString("budgetTier")?.trim()?.ifBlank { "BUDGET" } ?: "BUDGET",
            platformLinks = platformLinks,
            authorName = doc.getString("authorName")?.trim().orEmpty(),
            deliveryMode = EbookDeliveryMode.fromWire(doc.getString("deliveryMode")),
            ebookReaderType = doc.getString("ebookReaderType")?.trim()?.uppercase()?.ifBlank { "PDF_IN_APP" } ?: "PDF_IN_APP",
            pdfChunkCount = (doc.get("pdfChunkCount") as? Number)?.toInt() ?: 0,
            pdfFileName = doc.getString("pdfFileName")?.trim().orEmpty(),
            pdfSizeBytes = (doc.get("pdfSizeBytes") as? Number)?.toLong() ?: 0L,
            audioUrl = doc.getString("audioUrl")?.trim().orEmpty(),
            audioChunkCount = (doc.get("audioChunkCount") as? Number)?.toInt() ?: 0,
            audioFileName = doc.getString("audioFileName")?.trim().orEmpty(),
            audioSizeBytes = (doc.get("audioSizeBytes") as? Number)?.toLong() ?: 0L,
            audioMimeType = doc.getString("audioMimeType")?.trim().orEmpty(),
            enableReadAloud = doc.getBoolean("enableReadAloud") ?: true,
            protectScreenshots = doc.getBoolean("protectScreenshots") ?: true,
            downloadUrl = doc.getString("downloadUrl")?.trim().orEmpty(),
            readerContent = doc.getString("readerContent").orEmpty(),
            readerUrl = doc.getString("readerUrl")?.trim().orEmpty(),
            externalPlatform = doc.getString("externalPlatform")?.trim().orEmpty(),
            externalUrl = doc.getString("externalUrl")?.trim().orEmpty(),
            externalButtonText = doc.getString("externalButtonText")?.trim()?.ifBlank { "Order Now" } ?: "Order Now",
            externalButtons = externalButtons,
            pageCount = (doc.get("pageCount") as? Number)?.toInt() ?: 0,
            instructorName = doc.getString("instructorName")?.trim().orEmpty(),
            courseLevel = doc.getString("courseLevel")?.trim().orEmpty(),
            courseLanguage = doc.getString("courseLanguage")?.trim().orEmpty(),
            hasFreeDemo = doc.getBoolean("hasFreeDemo") ?: false,
            demoVideoUrl = doc.getString("demoVideoUrl")?.trim().orEmpty(),
            videoUrl = doc.getString("videoUrl")?.trim().orEmpty(),
            durationLabel = doc.getString("durationLabel")?.trim().orEmpty(),
            lessons = lessons,
        )
    }

    private fun parsePromo(doc: DocumentSnapshot): StorePromo? {
        val code = doc.getString("code")?.trim().orEmpty()
        if (code.isEmpty()) return null
        return StorePromo(
            promoId = doc.getString("promoId")?.ifBlank { doc.id } ?: doc.id,
            code = code.uppercase(),
            label = doc.getString("label")?.trim().orEmpty(),
            discountType = doc.getString("discountType")?.trim()?.uppercase() ?: "PERCENT",
            discountValue = (doc.get("discountValue") as? Number)?.toDouble() ?: 0.0,
            minCartInr = (doc.get("minCartInr") as? Number)?.toDouble() ?: 0.0,
            scope = doc.getString("scope")?.trim()?.uppercase() ?: "ALL",
            occasionTheme = doc.getString("occasionTheme")?.trim()?.uppercase()?.ifBlank { "DEFAULT" } ?: "DEFAULT",
            bannerTitle = doc.getString("bannerTitle")?.trim().orEmpty(),
            promoPurpose = doc.getString("promoPurpose")?.trim().orEmpty(),
            bannerImageUrl = StoreUrlSanitizer.safeBannerImageSource(doc.getString("bannerImageUrl")).orEmpty(),
            targetUserId = doc.getString("targetUserId")?.trim().orEmpty(),
            targetFsqId = doc.getString("targetFsqId")?.trim().orEmpty(),
            targetEmail = doc.getString("targetEmail")?.trim().orEmpty(),
            maxTotalUses = (doc.get("maxTotalUses") as? Number)?.toInt() ?: 0,
            maxUsesPerUser = (doc.get("maxUsesPerUser") as? Number)?.toInt()?.coerceAtLeast(1) ?: 1,
            usedCount = (doc.get("usedCount") as? Number)?.toInt() ?: 0,
            expiresAtMs = (doc.get("expiresAtMs") as? Number)?.toLong() ?: 0L,
            active = doc.getBoolean("active") ?: true,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseOrder(doc: DocumentSnapshot): StoreOrder? {
        val orderId = doc.getString("orderId")?.ifBlank { doc.id } ?: doc.id
        val rawItems = (doc.get("items") as? List<*>).orEmpty().mapNotNull { raw ->
            val m = raw as? Map<String, Any?> ?: return@mapNotNull null
            StoreOrderItem(
                itemId = (m["itemId"] as? String).orEmpty(),
                title = (m["title"] as? String).orEmpty(),
                itemType = (m["itemType"] as? String).orEmpty(),
                priceInr = (m["priceInr"] as? Number)?.toDouble() ?: 0.0,
                thumbnailUrl = (m["thumbnailUrl"] as? String).orEmpty(),
                deliveryMode = (m["deliveryMode"] as? String).orEmpty(),
            )
        }
        val itemIds = (doc.get("itemIds") as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
            .orEmpty()
        return StoreOrder(
            orderId = orderId,
            userId = doc.getString("userId").orEmpty(),
            fsqId = doc.getString("fsqId").orEmpty(),
            userName = doc.getString("userName").orEmpty(),
            userEmail = doc.getString("userEmail").orEmpty(),
            items = rawItems,
            itemIds = itemIds,
            subtotalInr = (doc.get("subtotalInr") as? Number)?.toDouble() ?: 0.0,
            promoCode = doc.getString("promoCode").orEmpty(),
            promoId = doc.getString("promoId").orEmpty(),
            discountInr = (doc.get("discountInr") as? Number)?.toDouble() ?: 0.0,
            finalPaidInr = (doc.get("finalPaidInr") as? Number)?.toDouble() ?: 0.0,
            currency = doc.getString("currency") ?: "INR",
            paymentMode = doc.getString("paymentMode") ?: "TEST",
            razorpayOrderId = doc.getString("razorpayOrderId").orEmpty(),
            razorpayPaymentId = doc.getString("razorpayPaymentId").orEmpty(),
            razorpaySignature = doc.getString("razorpaySignature").orEmpty(),
            status = doc.getString("status") ?: "PENDING",
            failureReason = doc.getString("failureReason").orEmpty(),
            unlockedByAdmin = doc.getBoolean("unlockedByAdmin") ?: false,
            adminNote = doc.getString("adminNote").orEmpty(),
            createdAtMs = timestampMs(doc.get("createdAt")),
            updatedAtMs = timestampMs(doc.get("updatedAt")),
        )
    }

    private fun parseLibraryEntry(doc: DocumentSnapshot): StoreLibraryEntry? {
        val itemId = doc.getString("itemId")?.ifBlank { doc.id } ?: doc.id
        return StoreLibraryEntry(
            itemId = itemId,
            itemType = doc.getString("itemType") ?: "EBOOK",
            title = doc.getString("title").orEmpty(),
            thumbnailUrl = doc.getString("thumbnailUrl").orEmpty(),
            orderId = doc.getString("orderId").orEmpty(),
            unlockedBy = doc.getString("unlockedBy") ?: "PAYMENT",
            lastReadPage = (doc.get("lastReadPage") as? Number)?.toInt() ?: 0,
            lastReadProgress = (doc.get("lastReadProgress") as? Number)?.toDouble() ?: 0.0,
            unlockedAtMs = timestampMs(doc.get("unlockedAt")),
            updatedAtMs = timestampMs(doc.get("updatedAt")),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseBehavior(doc: DocumentSnapshot): StoreBehaviorProfile {
        val catMap = (doc.get("categoryClicks") as? Map<String, Any?>).orEmpty()
            .mapNotNull { (k, v) -> (v as? Number)?.toInt()?.let { k to it } }
            .toMap()
        val kwMap = (doc.get("keywordCounts") as? Map<String, Any?>).orEmpty()
            .mapNotNull { (k, v) -> (v as? Number)?.toInt()?.let { k to it } }
            .toMap()
        val recent = (doc.get("recentItemIds") as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
            .orEmpty()
        return StoreBehaviorProfile(
            categoryClicks = catMap,
            keywordCounts = kwMap,
            avgClickedPriceInr = (doc.get("avgClickedPriceInr") as? Number)?.toDouble() ?: 0.0,
            clickedPriceSamples = (doc.get("clickedPriceSamples") as? Number)?.toInt() ?: 0,
            recentItemIds = recent,
            updatedAtMs = timestampMs(doc.get("updatedAt")),
        )
    }

    private fun parseIssueReport(doc: DocumentSnapshot): StoreIssueReport? {
        val reportId = doc.getString("reportId")?.ifBlank { doc.id } ?: doc.id
        return StoreIssueReport(
            reportId = reportId,
            userId = doc.getString("userId").orEmpty(),
            fsqId = doc.getString("fsqId").orEmpty(),
            userName = doc.getString("userName").orEmpty(),
            userEmail = doc.getString("userEmail").orEmpty(),
            orderId = doc.getString("orderId").orEmpty(),
            paymentId = doc.getString("paymentId").orEmpty(),
            itemIds = (doc.get("itemIds") as? List<*>)
                ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                .orEmpty(),
            itemSummary = doc.getString("itemSummary").orEmpty(),
            orderType = doc.getString("orderType") ?: "STORE",
            issueMessage = doc.getString("issueMessage").orEmpty(),
            screenshotRef = doc.getString("screenshotRef").orEmpty(),
            status = doc.getString("status") ?: "OPEN",
            adminNote = doc.getString("adminNote").orEmpty(),
            resolvedAtMs = timestampMs(doc.get("resolvedAt")),
            createdAtMs = timestampMs(doc.get("createdAt")),
        )
    }

    private fun parseReview(doc: DocumentSnapshot): StoreReview? {
        val itemId = doc.getString("itemId")?.trim().orEmpty()
        val comment = doc.getString("comment")?.trim().orEmpty()
        if (itemId.isEmpty() || comment.isEmpty()) return null
        val itemType = doc.getString("itemType")?.trim()?.uppercase().orEmpty()
        if (itemType != "EBOOK" && itemType != "COURSE") return null
        val rating = ((doc.get("rating") as? Number)?.toInt() ?: 5).coerceIn(1, 5)
        val likedBy = (doc.get("likedByUids") as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
            .orEmpty()
        val likeCount = ((doc.get("likeCount") as? Number)?.toInt() ?: likedBy.size).coerceAtLeast(0)
        return StoreReview(
            reviewId = doc.getString("reviewId")?.ifBlank { doc.id } ?: doc.id,
            itemId = itemId,
            itemType = itemType,
            itemTitle = doc.getString("itemTitle")?.trim().orEmpty(),
            userId = doc.getString("userId")?.trim().orEmpty(),
            fsqId = doc.getString("fsqId")?.trim().orEmpty(),
            userName = doc.getString("userName")?.trim()?.ifBlank { "Verified Reader" } ?: "Verified Reader",
            rating = rating,
            comment = comment,
            likeCount = likeCount,
            likedByUids = likedBy,
            createdAtMs = timestampMs(doc.get("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)),
            updatedAtMs = timestampMs(doc.get("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)),
        )
    }

    private fun parseComment(doc: DocumentSnapshot): StoreComment? {
        val itemId = doc.getString("itemId")?.trim().orEmpty()
        val comment = doc.getString("comment")?.trim().orEmpty()
        if (itemId.isEmpty() || comment.isEmpty()) return null
        return StoreComment(
            commentId = doc.getString("commentId")?.ifBlank { doc.id } ?: doc.id,
            itemId = itemId,
            itemTitle = doc.getString("itemTitle")?.trim().orEmpty(),
            userId = doc.getString("userId")?.trim().orEmpty(),
            fsqId = doc.getString("fsqId")?.trim().orEmpty(),
            userName = doc.getString("userName")?.trim()?.ifBlank { "Fasynq Shopper" } ?: "Fasynq Shopper",
            comment = comment,
            isPinned = doc.getBoolean("isPinned") ?: false,
            pinnedAtMs = (doc.get("pinnedAtMs") as? Number)?.toLong() ?: 0L,
            createdAtMs = timestampMs(doc.get("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)),
            updatedAtMs = timestampMs(doc.get("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)),
        )
    }

    private fun timestampMs(value: Any?): Long = when (value) {
        is Timestamp -> value.toDate().time
        is Number -> value.toLong()
        else -> 0L
    }

    companion object {
        private const val TAG = "StoreRepository"
    }
}
