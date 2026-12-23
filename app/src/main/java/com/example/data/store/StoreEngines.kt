package com.example.data.store

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-JVM recommendation & search ranking engine for the Fasynq Store.
 * Dynamically adapts item ordering to each user's category affinity, search keywords,
 * and preferred price/budget range across Shopping, E-books, and Courses.
 */
object StoreRecommendationEngine {

    fun rankItems(
        items: List<StoreItem>,
        behavior: StoreBehaviorProfile,
        searchQuery: String = "",
        selectedCategory: String = "ALL",
    ): List<StoreItem> {
        val activeItems = items.filter { it.active }
        val normalizedQuery = searchQuery.trim().lowercase(Locale.ROOT)
        val queryTokens = normalizedQuery
            .split(Regex("[\\s,._-]+"))
            .map { it.trim() }
            .filter { it.length >= 2 }

        val categoryFiltered = if (selectedCategory.equals("ALL", ignoreCase = true) || selectedCategory.isBlank()) {
            activeItems
        } else {
            activeItems.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }

        val queryFiltered = if (normalizedQuery.isEmpty()) {
            categoryFiltered
        } else {
            categoryFiltered.filter { item ->
                matchesQuery(item, normalizedQuery, queryTokens)
            }
        }

        val totalCategoryClicks = behavior.categoryClicks.values.sum().coerceAtLeast(1)
        val topKeywords = behavior.keywordCounts.entries
            .sortedByDescending { it.value }
            .take(15)
            .associate { it.key.lowercase(Locale.ROOT) to it.value }

        return queryFiltered.sortedWith(
            compareByDescending<StoreItem> { item ->
                scoreItem(
                    item = item,
                    behavior = behavior,
                    totalCategoryClicks = totalCategoryClicks,
                    topKeywords = topKeywords,
                    normalizedQuery = normalizedQuery,
                    queryTokens = queryTokens,
                )
            }.thenByDescending { it.featured }
                .thenByDescending { it.createdAtMs },
        )
    }

    private fun matchesQuery(
        item: StoreItem,
        normalizedQuery: String,
        queryTokens: List<String>,
    ): Boolean {
        val title = item.title.lowercase(Locale.ROOT)
        val category = item.category.lowercase(Locale.ROOT)
        val desc = item.description.lowercase(Locale.ROOT)
        val author = item.authorName.lowercase(Locale.ROOT)
        val instructor = item.instructorName.lowercase(Locale.ROOT)
        val keywords = item.keywords.joinToString(" ").lowercase(Locale.ROOT)
        val platforms = item.platformLinks.joinToString(" ") { it.platform }.lowercase(Locale.ROOT)
        val combined = "$title $category $desc $author $instructor $keywords $platforms"
        if (combined.contains(normalizedQuery)) return true
        if (queryTokens.isEmpty()) return false
        return queryTokens.all { token -> combined.contains(token) }
    }

    internal fun scoreItem(
        item: StoreItem,
        behavior: StoreBehaviorProfile,
        totalCategoryClicks: Int,
        topKeywords: Map<String, Int>,
        normalizedQuery: String,
        queryTokens: List<String>,
    ): Double {
        var score = 0.0

        // 1. Live search relevance boost (Title > Category/Keywords > Description)
        if (normalizedQuery.isNotEmpty()) {
            val title = item.title.lowercase(Locale.ROOT)
            val category = item.category.lowercase(Locale.ROOT)
            val keywords = item.keywords.map { it.lowercase(Locale.ROOT) }
            if (title.startsWith(normalizedQuery)) score += 90.0
            else if (title.contains(normalizedQuery)) score += 60.0
            if (category.contains(normalizedQuery)) score += 40.0
            if (keywords.any { it.contains(normalizedQuery) }) score += 45.0
            for (tok in queryTokens) {
                if (title.contains(tok)) score += 20.0
                if (keywords.any { it.contains(tok) }) score += 16.0
                if (category.contains(tok)) score += 14.0
            }
        }

        // 2. Category affinity boost (e.g., Beauty clicked frequently boosts Beauty items)
        val catKey = item.category.trim().lowercase(Locale.ROOT)
        if (catKey.isNotEmpty()) {
            val catClicks = behavior.categoryClicks.entries
                .firstOrNull { it.key.equals(catKey, ignoreCase = true) }
                ?.value ?: 0
            if (catClicks > 0) {
                val share = catClicks.toDouble() / totalCategoryClicks.toDouble()
                score += (catClicks.coerceAtMost(20) * 3.5) + (share * 55.0)
            }
        }

        // 3. Historical keyword / search interest boost
        if (topKeywords.isNotEmpty()) {
            val searchable = (
                "${item.title} ${item.category} ${item.description} " +
                    item.keywords.joinToString(" ")
                ).lowercase(Locale.ROOT)
            var kwScore = 0.0
            for ((kw, weight) in topKeywords) {
                if (kw.length >= 2 && searchable.contains(kw)) {
                    kwScore += min(weight, 10) * 4.0
                }
            }
            score += min(kwScore, 50.0)
        }

        // 4. Budget / price range preference boost
        if (behavior.clickedPriceSamples >= 2 && behavior.avgClickedPriceInr > 0.0) {
            val itemPrice = item.lowestPriceInr
            if (itemPrice > 0.0) {
                val targetPrice = behavior.avgClickedPriceInr
                val diffRatio = abs(itemPrice - targetPrice) / max(targetPrice, 100.0)
                val proximityBoost = (1.0 - min(diffRatio, 1.5) / 1.5) * 30.0
                score += proximityBoost
                // If user prefers lower-budget items (<= ₹500 avg), give extra lift to budget items
                if (targetPrice <= 500.0 && itemPrice <= targetPrice * 1.25) {
                    score += 12.0
                }
            } else if (item.effectiveFree && behavior.avgClickedPriceInr <= 300.0) {
                score += 10.0
            }
        }

        // 5. Featured & global engagement signals
        if (item.featured) score += 14.0
        score += min(item.clickCount.toDouble() * 0.4, 16.0)

        // Slight freshness tiebreaker if already interacted with very recently
        if (item.itemId in behavior.recentItemIds.take(3)) {
            score += 4.0
        }

        return score
    }

    fun updateBehaviorAfterClick(
        current: StoreBehaviorProfile,
        item: StoreItem,
        nowMs: Long = System.currentTimeMillis(),
    ): StoreBehaviorProfile {
        val nextCatClicks = current.categoryClicks.toMutableMap()
        val cat = item.category.trim().lowercase(Locale.ROOT)
        if (cat.isNotEmpty()) {
            nextCatClicks[cat] = (nextCatClicks[cat] ?: 0) + 1
        }

        val nextKeywords = current.keywordCounts.toMutableMap()
        val itemTokens = (item.keywords + item.category)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.length >= 2 }
            .distinct()
        for (tok in itemTokens.take(8)) {
            nextKeywords[tok] = (nextKeywords[tok] ?: 0) + 1
        }
        val trimmedKeywords = nextKeywords.entries
            .sortedByDescending { it.value }
            .take(30)
            .associate { it.key to it.value }

        val clickedPrice = item.lowestPriceInr
        val (nextAvg, nextSamples) = if (clickedPrice > 0.0) {
            val samples = current.clickedPriceSamples + 1
            val avg = ((current.avgClickedPriceInr * current.clickedPriceSamples) + clickedPrice) / samples
            avg to samples
        } else {
            current.avgClickedPriceInr to current.clickedPriceSamples
        }

        val nextRecent = (listOf(item.itemId) + current.recentItemIds.filterNot { it == item.itemId }).take(25)
        return StoreBehaviorProfile(
            categoryClicks = nextCatClicks,
            keywordCounts = trimmedKeywords,
            avgClickedPriceInr = roundMoney(nextAvg),
            clickedPriceSamples = nextSamples,
            recentItemIds = nextRecent,
            updatedAtMs = nowMs,
        )
    }

    fun updateBehaviorAfterSearch(
        current: StoreBehaviorProfile,
        query: String,
        nowMs: Long = System.currentTimeMillis(),
    ): StoreBehaviorProfile {
        val tokens = query.trim().lowercase(Locale.ROOT)
            .split(Regex("[\\s,._-]+"))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
        if (tokens.isEmpty()) return current

        val nextKeywords = current.keywordCounts.toMutableMap()
        for (tok in tokens.take(6)) {
            nextKeywords[tok] = (nextKeywords[tok] ?: 0) + 2
        }
        val trimmed = nextKeywords.entries
            .sortedByDescending { it.value }
            .take(30)
            .associate { it.key to it.value }

        return current.copy(
            keywordCounts = trimmed,
            updatedAtMs = nowMs,
        )
    }

    private fun roundMoney(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}

/**
 * Pure-JVM Promo Code validation & multi-item Cart calculation engine.
 * Supports Flat (₹) & Percentage (%) discounts, minimum cart amount, single-user targeting,
 * multi-user global redemption limits, per-user redemption limits, and expiry.
 */
object StorePromoEngine {

    fun roundInr(value: Double): Double = (value.coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0

    fun toPaise(inr: Double): Int = (inr.coerceAtLeast(0.0) * 100.0).roundToInt()

    fun formatDiscountBadge(promo: StorePromo): String {
        return if (promo.discountType.equals("FLAT", ignoreCase = true)) {
            "${formatInr(promo.discountValue)} FLAT OFF"
        } else {
            val pct = if (promo.discountValue % 1.0 == 0.0) {
                promo.discountValue.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", promo.discountValue)
            }
            "$pct% OFF"
        }
    }

    fun formatFullOfferLabel(promo: StorePromo): String {
        val core = formatDiscountBadge(promo)
        val scopeLabel = when (promo.scope.uppercase(Locale.ROOT)) {
            "SHOPPING" -> "on Store Shopping"
            "EBOOK" -> "on E-books"
            "COURSE" -> "on Courses"
            "SUBSCRIPTION" -> "on Subscriptions"
            else -> "on Orders"
        }
        return buildString {
            append(core)
            append(" ")
            append(scopeLabel)
            if (promo.minCartInr > 0.0) {
                append(" above ${formatInr(promo.minCartInr)}")
            }
        }
    }

    fun formatInr(amount: Double): String {
        val rounded = roundInr(amount)
        return if (rounded % 1.0 == 0.0) {
            "₹${rounded.toInt()}"
        } else {
            "₹${String.format(Locale.US, "%.2f", rounded)}"
        }
    }

    fun validateAndCalculate(
        codeInput: String,
        cartItems: List<StoreItem>,
        promos: List<StorePromo>,
        userUid: String,
        userFsqId: String,
        userEmail: String,
        userRedemptionCountByPromoId: Map<String, Int> = emptyMap(),
        nowMs: Long = System.currentTimeMillis(),
    ): StorePromoValidationResult {
        val subtotal = roundInr(cartItems.sumOf { it.priceInr.coerceAtLeast(0.0) })
        val cleanCode = codeInput.trim().uppercase(Locale.ROOT)
        if (cleanCode.isEmpty()) {
            return StorePromoValidationResult(
                isValid = false,
                finalPayableInr = subtotal,
                amountPaise = toPaise(subtotal),
                message = "Enter a promo code to apply.",
            )
        }
        if (cartItems.isEmpty() || subtotal <= 0.0) {
            return StorePromoValidationResult(
                isValid = false,
                finalPayableInr = subtotal,
                amountPaise = toPaise(subtotal),
                message = "Add a paid E-book or Course before applying a promo code.",
            )
        }

        val promo = promos.firstOrNull { it.code.trim().equals(cleanCode, ignoreCase = true) }
            ?: return StorePromoValidationResult(
                isValid = false,
                finalPayableInr = subtotal,
                amountPaise = toPaise(subtotal),
                message = "Promo code '$cleanCode' was not found.",
            )

        return evaluatePromo(
            promo = promo,
            cartItems = cartItems,
            subtotal = subtotal,
            userUid = userUid,
            userFsqId = userFsqId,
            userEmail = userEmail,
            userUsedCount = userRedemptionCountByPromoId[promo.promoId] ?: 0,
            nowMs = nowMs,
        )
    }

    fun evaluatePromo(
        promo: StorePromo,
        cartItems: List<StoreItem>,
        subtotal: Double,
        userUid: String,
        userFsqId: String,
        userEmail: String,
        userUsedCount: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): StorePromoValidationResult {
        val safeSubtotal = roundInr(subtotal)
        if (!promo.active) {
            return invalid(safeSubtotal, "Promo code '${promo.code}' is currently inactive.")
        }
        if (promo.expiresAtMs > 0L && nowMs > promo.expiresAtMs) {
            return invalid(safeSubtotal, "Promo code '${promo.code}' has expired.")
        }

        // Single-user lock check (by UID, FSQ ID, or Email)
        val hasTargetLock = promo.targetUserId.isNotBlank() ||
            promo.targetFsqId.isNotBlank() ||
            promo.targetEmail.isNotBlank()
        if (hasTargetLock) {
            val uidMatch = promo.targetUserId.isNotBlank() && promo.targetUserId.equals(userUid, ignoreCase = false)
            val fsqMatch = promo.targetFsqId.isNotBlank() && promo.targetFsqId.equals(userFsqId, ignoreCase = true)
            val emailMatch = promo.targetEmail.isNotBlank() && promo.targetEmail.equals(userEmail.trim(), ignoreCase = true)
            if (!uidMatch && !fsqMatch && !emailMatch) {
                return invalid(safeSubtotal, "Promo code '${promo.code}' is reserved for another account.")
            }
        }

        // Global usage limit check
        if (promo.maxTotalUses > 0 && promo.usedCount >= promo.maxTotalUses) {
            return invalid(safeSubtotal, "Promo code '${promo.code}' has reached its maximum redemptions.")
        }

        // Per-user usage limit check
        val perUserLimit = promo.maxUsesPerUser.coerceAtLeast(1)
        if (userUsedCount >= perUserLimit) {
            return invalid(safeSubtotal, "You have already used '${promo.code}' the maximum number of times.")
        }

        // Scope check (ALL / SHOPPING / EBOOK / COURSE / SUBSCRIPTION)
        if (promo.scope.equals("SUBSCRIPTION", ignoreCase = true)) {
            return invalid(safeSubtotal, "'${promo.code}' applies to Subscription plans. Use it on the Plans tab.")
        }
        val eligibleItems = when (promo.scope.uppercase(Locale.ROOT)) {
            "SHOPPING" -> cartItems.filter { it.itemType == StoreItemType.SHOPPING }
            "EBOOK" -> cartItems.filter { it.itemType == StoreItemType.EBOOK }
            "COURSE" -> cartItems.filter { it.itemType == StoreItemType.COURSE }
            else -> cartItems
        }
        if (eligibleItems.isEmpty()) {
            val scopeLabel = when (promo.scope.uppercase(Locale.ROOT)) {
                "SHOPPING" -> "Store Shopping deals"
                "EBOOK" -> "E-books"
                else -> "Courses"
            }
            return invalid(safeSubtotal, "'${promo.code}' applies only to $scopeLabel.")
        }
        val eligibleSubtotal = roundInr(eligibleItems.sumOf { it.priceInr.coerceAtLeast(0.0) })

        // Minimum order / cart value rule (e.g., ₹500 minimum)
        if (promo.minCartInr > 0.0 && eligibleSubtotal + 0.001 < promo.minCartInr) {
            val shortfall = roundInr(promo.minCartInr - eligibleSubtotal)
            return invalid(
                safeSubtotal,
                "Add ${formatInr(shortfall)} more to reach the ${formatInr(promo.minCartInr)} minimum for '${promo.code}'.",
            )
        }

        val rawDiscount = when (promo.discountType.uppercase(Locale.ROOT)) {
            "FLAT" -> promo.discountValue.coerceAtLeast(0.0)
            else -> eligibleSubtotal * (promo.discountValue.coerceIn(0.0, 100.0) / 100.0)
        }
        val discountInr = roundInr(min(rawDiscount, eligibleSubtotal))
        val finalPayable = roundInr(max(0.0, safeSubtotal - discountInr))
        val savingsText = if (promo.discountType.equals("FLAT", ignoreCase = true)) {
            "${formatInr(discountInr)} OFF applied"
        } else {
            "${promo.discountValue.toInt()}% OFF (${formatInr(discountInr)} saved)"
        }

        return StorePromoValidationResult(
            isValid = true,
            promo = promo,
            discountInr = discountInr,
            finalPayableInr = finalPayable,
            amountPaise = toPaise(finalPayable),
            message = "${promo.code}: $savingsText",
        )
    }

    fun calculateCartSummary(
        cartItems: List<StoreItem>,
        appliedPromoCode: String?,
        promos: List<StorePromo>,
        userUid: String,
        userFsqId: String,
        userEmail: String,
        userRedemptionCountByPromoId: Map<String, Int> = emptyMap(),
        nowMs: Long = System.currentTimeMillis(),
    ): StoreCartSummary {
        val subtotal = roundInr(cartItems.sumOf { it.priceInr.coerceAtLeast(0.0) })
        if (appliedPromoCode.isNullOrBlank()) {
            return StoreCartSummary(
                items = cartItems,
                subtotalInr = subtotal,
                finalPayableInr = subtotal,
                amountPaise = toPaise(subtotal),
            )
        }
        val res = validateAndCalculate(
            codeInput = appliedPromoCode,
            cartItems = cartItems,
            promos = promos,
            userUid = userUid,
            userFsqId = userFsqId,
            userEmail = userEmail,
            userRedemptionCountByPromoId = userRedemptionCountByPromoId,
            nowMs = nowMs,
        )
        return StoreCartSummary(
            items = cartItems,
            subtotalInr = subtotal,
            appliedPromo = if (res.isValid) res.promo else null,
            discountInr = if (res.isValid) res.discountInr else 0.0,
            finalPayableInr = res.finalPayableInr,
            amountPaise = res.amountPaise,
            promoMessage = res.message,
            promoIsError = !res.isValid,
        )
    }

    private fun invalid(subtotal: Double, message: String) = StorePromoValidationResult(
        isValid = false,
        finalPayableInr = subtotal,
        amountPaise = toPaise(subtotal),
        message = message,
    )
}

enum class PlatformBrandKey {
    AMAZON,
    FLIPKART,
    MEESHO,
    JIOMART,
    MYNTRA,
    AJIO,
    NYKAA,
    CROMA,
    TATA_CLIQ,
    SNAPDEAL,
    BLINKIT,
    PLAY_BOOKS,
    KINDLE,
    UDEMY,
    CUSTOM,
}

data class DetectedPlatformBrand(
    val displayName: String,
    val badgeCode: String,
    val accentHex: Long,
    val secondaryHex: Long = accentHex,
    val brandKey: PlatformBrandKey = PlatformBrandKey.CUSTOM,
)

/**
 * Auto-detects major Indian & global e-commerce / bookstore platforms from platform names or URLs.
 */
object StorePlatformDetector {
    fun detect(platformName: String, url: String = ""): DetectedPlatformBrand {
        val hay = "$platformName $url".lowercase(Locale.ROOT)
        return when {
            hay.contains("amazon") || hay.contains("amzn") ->
                DetectedPlatformBrand("Amazon", "AMZ", 0xFF131921L, 0xFFFF9900L, PlatformBrandKey.AMAZON)
            hay.contains("flipkart") || hay.contains("fkrt") ->
                DetectedPlatformBrand("Flipkart", "FLK", 0xFF2874F0L, 0xFFFFE500L, PlatformBrandKey.FLIPKART)
            hay.contains("meesho") ->
                DetectedPlatformBrand("Meesho", "MSH", 0xFF9F2089L, 0xFFF43397L, PlatformBrandKey.MEESHO)
            hay.contains("jiomart") || hay.contains("jio") ->
                DetectedPlatformBrand("JioMart", "JIO", 0xFF0078ADL, 0xFFE31E24L, PlatformBrandKey.JIOMART)
            hay.contains("myntra") ->
                DetectedPlatformBrand("Myntra", "MYN", 0xFFFF3F6CL, 0xFFFF912FL, PlatformBrandKey.MYNTRA)
            hay.contains("ajio") ->
                DetectedPlatformBrand("AJIO", "AJO", 0xFF2C4152L, 0xFFE2E8F0L, PlatformBrandKey.AJIO)
            hay.contains("nykaa") ->
                DetectedPlatformBrand("Nykaa", "NYK", 0xFFFC2779L, 0xFFFFC1D9L, PlatformBrandKey.NYKAA)
            hay.contains("croma") ->
                DetectedPlatformBrand("Croma", "CRM", 0xFF121212L, 0xFF12DAA8L, PlatformBrandKey.CROMA)
            hay.contains("tatacliq") || hay.contains("tata cliq") ->
                DetectedPlatformBrand("Tata CLiQ", "CLQ", 0xFF991B1BL, 0xFFEF4444L, PlatformBrandKey.TATA_CLIQ)
            hay.contains("snapdeal") ->
                DetectedPlatformBrand("Snapdeal", "SNP", 0xFFE40046L, 0xFFFFFFFFL, PlatformBrandKey.SNAPDEAL)
            hay.contains("blinkit") ->
                DetectedPlatformBrand("Blinkit", "BLK", 0xFFF8CB46L, 0xFF0C831FL, PlatformBrandKey.BLINKIT)
            hay.contains("play.google") || hay.contains("google play") ->
                DetectedPlatformBrand("Play Books", "GPB", 0xFF0F9D58L, 0xFF4285F4L, PlatformBrandKey.PLAY_BOOKS)
            hay.contains("kindle") ->
                DetectedPlatformBrand("Kindle", "KND", 0xFF1A73E8L, 0xFF93C5FDL, PlatformBrandKey.KINDLE)
            hay.contains("udemy") ->
                DetectedPlatformBrand("Udemy", "UDM", 0xFFA435F0L, 0xFFE9D5FFL, PlatformBrandKey.UDEMY)
            else -> {
                val label = platformName.trim().ifBlank { "Store" }
                val code = label.replace(Regex("[^A-Za-z0-9]"), "").take(3).uppercase(Locale.ROOT).ifBlank { "WEB" }
                DetectedPlatformBrand(label, code, 0xFF0D9488L, 0xFF5EEAD4L, PlatformBrandKey.CUSTOM)
            }
        }
    }
}

object StoreUrlSanitizer {
    fun safeHttpUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        return if (lower.startsWith("https://") || lower.startsWith("http://")) trimmed else null
    }

    fun safeBannerImageSource(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return trimmed
        }
        val isSafeRasterDataUri =
            (lower.startsWith("data:image/jpeg;base64,") ||
                lower.startsWith("data:image/jpg;base64,") ||
                lower.startsWith("data:image/png;base64,") ||
                lower.startsWith("data:image/webp;base64,")) &&
                trimmed.length <= 450_000
        return if (isSafeRasterDataUri) trimmed else null
    }

    fun isDirectVideoStream(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT).substringBefore('?')
        return lower.endsWith(".mp4") ||
            lower.endsWith(".m3u8") ||
            lower.endsWith(".webm") ||
            lower.endsWith(".mov") ||
            lower.endsWith(".3gp") ||
            lower.startsWith("data:video/")
    }

    fun toEmbeddableVideoUrl(rawUrl: String): String? {
        val safe = safeHttpUrl(rawUrl) ?: return null
        val lower = safe.lowercase(Locale.ROOT)
        // YouTube watch / short / share / live links -> clean embed URL
        if (lower.contains("youtube.com/watch")) {
            val vid = safe.substringAfter("v=").substringBefore("&").trim()
            if (vid.matches(Regex("^[A-Za-z0-9_-]{6,20}$"))) {
                return "https://www.youtube.com/embed/$vid?playsinline=1&rel=0"
            }
        }
        if (lower.contains("youtu.be/")) {
            val vid = safe.substringAfter("youtu.be/").substringBefore("?").substringBefore("/").trim()
            if (vid.matches(Regex("^[A-Za-z0-9_-]{6,20}$"))) {
                return "https://www.youtube.com/embed/$vid?playsinline=1&rel=0"
            }
        }
        if (lower.contains("youtube.com/shorts/")) {
            val vid = safe.substringAfter("shorts/").substringBefore("?").substringBefore("/").trim()
            if (vid.matches(Regex("^[A-Za-z0-9_-]{6,20}$"))) {
                return "https://www.youtube.com/embed/$vid?playsinline=1&rel=0"
            }
        }
        if (lower.contains("youtube.com/live/")) {
            val vid = safe.substringAfter("live/").substringBefore("?").substringBefore("/").trim()
            if (vid.matches(Regex("^[A-Za-z0-9_-]{6,20}$"))) {
                return "https://www.youtube.com/embed/$vid?playsinline=1&rel=0"
            }
        }
        if (lower.contains("vimeo.com/") && !lower.contains("player.vimeo.com/")) {
            val vid = safe.substringAfter("vimeo.com/").substringBefore("?").substringBefore("/").trim()
            if (vid.matches(Regex("^[0-9]{5,15}$"))) {
                return "https://player.vimeo.com/video/$vid"
            }
        }
        if (lower.contains("drive.google.com/file/d/")) {
            val fid = safe.substringAfter("/file/d/").substringBefore("/").trim()
            if (fid.matches(Regex("^[A-Za-z0-9_-]{10,80}$"))) {
                return "https://drive.google.com/file/d/$fid/preview"
            }
        }
        return safe
    }
}
