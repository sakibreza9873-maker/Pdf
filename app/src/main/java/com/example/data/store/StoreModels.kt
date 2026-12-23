package com.example.data.store

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

enum class StoreSectionTab(val labelEn: String, val labelHi: String) {
    SHOPPING("Shopping", "शॉपिंग"),
    EBOOKS("E-books", "ई-बुक्स"),
    COURSES("Courses", "कोर्सेस"),
}

enum class StoreSortOption(val label: String) {
    RECOMMENDED("Recommended"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    HIGHEST_DISCOUNT("Highest Discount"),
    HIGHEST_RATED("Highest Rated"),
    NEWEST("Newest First"),
}

enum class StoreQuickFilter(val label: String) {
    ALL("All"),
    FREE_ONLY("Free Only"),
    ON_OFFER("Big Discounts"),
    UNLOCKED_ONLY("Unlocked / Enrolled"),
}

enum class StoreItemType(val wireValue: String) {
    SHOPPING("SHOPPING"),
    EBOOK("EBOOK"),
    COURSE("COURSE");

    companion object {
        fun fromWire(raw: String?): StoreItemType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: SHOPPING
    }
}

enum class EbookDeliveryMode(val wireValue: String, val label: String) {
    DOWNLOADABLE("DOWNLOADABLE", "Downloadable"),
    IN_APP_READ_ONLY("IN_APP_READ_ONLY", "In-App Read Only"),
    EXTERNAL_LINK("EXTERNAL_LINK", "External Store");

    companion object {
        fun fromWire(raw: String?): EbookDeliveryMode =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: DOWNLOADABLE
    }
}

@Keep
@IgnoreExtraProperties
data class PlatformLink(
    val platform: String = "",
    val priceInr: Double = 0.0,
    val url: String = "",
    val buttonText: String = "Buy Now",
    val badgeText: String = "",
)

@Keep
@IgnoreExtraProperties
data class CourseLesson(
    val title: String = "",
    val videoUrl: String = "",
    val durationLabel: String = "",
    val isDemo: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class StoreCategory(
    val categoryId: String = "",
    val name: String = "",
    val slug: String = "",
    val iconKey: String = "tag",
    val sortOrder: Int = 0,
    val active: Boolean = true,
)

@Keep
@IgnoreExtraProperties
data class StoreItem(
    val itemId: String = "",
    val itemType: StoreItemType = StoreItemType.SHOPPING,
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val keywords: List<String> = emptyList(),
    val thumbnailUrl: String = "",
    val galleryUrls: List<String> = emptyList(),
    val badgeLabel: String = "",
    val highlights: List<String> = emptyList(),
    val priceInr: Double = 0.0,
    val mrpInr: Double = 0.0,
    val customDiscountPercent: Int = 0,
    val isFree: Boolean = false,
    val active: Boolean = true,
    val featured: Boolean = false,
    val clickCount: Long = 0L,
    val detailViewCount: Long = 0L,
    val buttonClickCount: Long = 0L,
    val redirectCount: Long = 0L,
    val marketRating: Double = 0.0,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    // Shopping-specific
    val budgetTier: String = "BUDGET",
    val platformLinks: List<PlatformLink> = emptyList(),
    // E-book-specific
    val authorName: String = "",
    val deliveryMode: EbookDeliveryMode = EbookDeliveryMode.DOWNLOADABLE,
    val ebookReaderType: String = "PDF_IN_APP", // "PDF_IN_APP" / "IN_APP_PDF" or "RICH_TEXT"
    val pdfChunkCount: Int = 0,
    val pdfFileName: String = "",
    val pdfSizeBytes: Long = 0L,
    val audioUrl: String = "",
    val audioChunkCount: Int = 0,
    val audioFileName: String = "",
    val audioSizeBytes: Long = 0L,
    val audioMimeType: String = "",
    val enableReadAloud: Boolean = true,
    val protectScreenshots: Boolean = true,
    val downloadUrl: String = "",
    val readerContent: String = "",
    val readerUrl: String = "",
    val externalPlatform: String = "",
    val externalUrl: String = "",
    val externalButtonText: String = "Order Now",
    val externalButtons: List<PlatformLink> = emptyList(),
    val pageCount: Int = 0,
    // Course-specific
    val instructorName: String = "",
    val courseLevel: String = "",
    val courseLanguage: String = "",
    val hasFreeDemo: Boolean = false,
    val demoVideoUrl: String = "",
    val videoUrl: String = "",
    val durationLabel: String = "",
    val lessons: List<CourseLesson> = emptyList(),
) {
    val effectiveFree: Boolean
        get() = isFree || priceInr <= 0.0

    val lowestPriceInr: Double
        get() = if (itemType == StoreItemType.SHOPPING && platformLinks.isNotEmpty()) {
            platformLinks.mapNotNull { it.priceInr.takeIf { p -> p > 0.0 } }.minOrNull() ?: priceInr
        } else {
            priceInr
        }

    val discountPercent: Int
        get() {
            if (customDiscountPercent in 1..99) return customDiscountPercent
            val base = lowestPriceInr
            return if (mrpInr > base && base > 0.0) {
                (((mrpInr - base) / mrpInr) * 100.0).toInt().coerceIn(1, 99)
            } else {
                0
            }
        }

    val resolvedGalleryUrls: List<String>
        get() = (listOf(thumbnailUrl) + galleryUrls)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    val usesInAppPdfReader: Boolean
        get() = ebookReaderType.equals("IN_APP_PDF", ignoreCase = true) ||
            ebookReaderType.equals("PDF_IN_APP", ignoreCase = true) ||
            pdfChunkCount > 0 ||
            downloadUrl.trim().lowercase().substringBefore("?").endsWith(".pdf") ||
            downloadUrl.trim().startsWith("data:application/pdf", ignoreCase = true)

    val hasAttachedAudio: Boolean
        get() = audioChunkCount > 0 || audioUrl.isNotBlank()

    val resolvedExternalButtons: List<PlatformLink>
        get() {
            if (externalButtons.isNotEmpty()) return externalButtons
            if (externalUrl.isNotBlank()) {
                return listOf(
                    PlatformLink(
                        platform = externalPlatform.ifBlank { "External Store" },
                        priceInr = priceInr,
                        url = externalUrl,
                        buttonText = externalButtonText.ifBlank { "Order Now" },
                    ),
                )
            }
            return emptyList()
        }
}

@Keep
@IgnoreExtraProperties
data class StorePromo(
    val promoId: String = "",
    val code: String = "",
    val label: String = "",
    val discountType: String = "PERCENT", // FLAT or PERCENT
    val discountValue: Double = 0.0,
    val minCartInr: Double = 0.0,
    val scope: String = "ALL", // ALL, EBOOK, COURSE, SUBSCRIPTION
    val occasionTheme: String = "DEFAULT", // DIWALI, HOLI, EID, NEW_YEAR, SUPER_OFFER, FLASH_SALE, SPECIAL_DEAL, INDEPENDENCE, DEFAULT
    val bannerTitle: String = "",
    val promoPurpose: String = "",
    val bannerImageUrl: String = "",
    val targetUserId: String = "",
    val targetFsqId: String = "",
    val targetEmail: String = "",
    val maxTotalUses: Int = 0, // 0 = unlimited
    val maxUsesPerUser: Int = 1,
    val usedCount: Int = 0,
    val expiresAtMs: Long = 0L, // 0 = no expiry
    val active: Boolean = true,
)

@Keep
@IgnoreExtraProperties
data class StoreOrderItem(
    val itemId: String = "",
    val title: String = "",
    val itemType: String = "EBOOK",
    val priceInr: Double = 0.0,
    val thumbnailUrl: String = "",
    val deliveryMode: String = "",
)

@Keep
@IgnoreExtraProperties
data class StoreOrder(
    val orderId: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val items: List<StoreOrderItem> = emptyList(),
    val itemIds: List<String> = emptyList(),
    val subtotalInr: Double = 0.0,
    val promoCode: String = "",
    val promoId: String = "",
    val discountInr: Double = 0.0,
    val finalPaidInr: Double = 0.0,
    val currency: String = "INR",
    val paymentMode: String = "TEST",
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val razorpaySignature: String = "",
    val status: String = "PENDING",
    val failureReason: String = "",
    val unlockedByAdmin: Boolean = false,
    val adminNote: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class StoreLibraryEntry(
    val itemId: String = "",
    val itemType: String = "EBOOK",
    val title: String = "",
    val thumbnailUrl: String = "",
    val orderId: String = "",
    val unlockedBy: String = "PAYMENT",
    val lastReadPage: Int = 0,
    val lastReadProgress: Double = 0.0,
    val unlockedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class StoreBehaviorProfile(
    val categoryClicks: Map<String, Int> = emptyMap(),
    val keywordCounts: Map<String, Int> = emptyMap(),
    val avgClickedPriceInr: Double = 0.0,
    val clickedPriceSamples: Int = 0,
    val recentItemIds: List<String> = emptyList(),
    val updatedAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class StoreIssueReport(
    val reportId: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val orderId: String = "",
    val paymentId: String = "",
    val itemIds: List<String> = emptyList(),
    val itemSummary: String = "",
    val orderType: String = "STORE",
    val issueMessage: String = "",
    val screenshotRef: String = "",
    val status: String = "OPEN",
    val adminNote: String = "",
    val resolvedAtMs: Long = 0L,
    val createdAtMs: Long = 0L,
)

data class StorePromoValidationResult(
    val isValid: Boolean,
    val promo: StorePromo? = null,
    val discountInr: Double = 0.0,
    val finalPayableInr: Double = 0.0,
    val amountPaise: Int = 0,
    val message: String = "",
)

data class StoreCartSummary(
    val items: List<StoreItem> = emptyList(),
    val subtotalInr: Double = 0.0,
    val appliedPromo: StorePromo? = null,
    val discountInr: Double = 0.0,
    val finalPayableInr: Double = 0.0,
    val amountPaise: Int = 0,
    val promoMessage: String? = null,
    val promoIsError: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class StoreReview(
    val reviewId: String = "",
    val itemId: String = "",
    val itemType: String = "EBOOK",
    val itemTitle: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val likeCount: Int = 0,
    val likedByUids: List<String> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class StoreComment(
    val commentId: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val userName: String = "",
    val comment: String = "",
    val isPinned: Boolean = false,
    val pinnedAtMs: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

data class StoreRatingSummary(
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val starCounts: Map<Int, Int> = emptyMap(),
) {
    companion object {
        fun fromReviews(reviews: List<StoreReview>): StoreRatingSummary {
            if (reviews.isEmpty()) return StoreRatingSummary()
            val counts = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
            var sum = 0
            for (r in reviews) {
                val star = r.rating.coerceIn(1, 5)
                counts[star] = (counts[star] ?: 0) + 1
                sum += star
            }
            val avg = sum.toDouble() / reviews.size.toDouble()
            return StoreRatingSummary(
                averageRating = avg,
                reviewCount = reviews.size,
                starCounts = counts,
            )
        }
    }
}
