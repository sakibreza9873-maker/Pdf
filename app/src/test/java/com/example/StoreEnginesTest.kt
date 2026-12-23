package com.example

import com.example.data.store.StoreBehaviorProfile
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StorePlatformDetector
import com.example.data.store.StorePromo
import com.example.data.store.StorePromoEngine
import com.example.data.store.StoreRecommendationEngine
import com.example.data.store.StoreUrlSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreEnginesTest {

    @Test
    fun recommendationEngine_boostsClickedCategoryAndBudgetRange() {
        val beautyBudget = StoreItem(
            itemId = "b1",
            itemType = StoreItemType.SHOPPING,
            title = "Vitamin C Glow Serum",
            category = "Beauty",
            keywords = listOf("skincare", "beauty", "serum"),
            priceInr = 299.0,
            active = true,
        )
        val beautyLuxury = StoreItem(
            itemId = "b2",
            itemType = StoreItemType.SHOPPING,
            title = "Luxury Spa Kit",
            category = "Beauty",
            keywords = listOf("skincare", "beauty"),
            priceInr = 4999.0,
            active = true,
        )
        val gadgetExpensive = StoreItem(
            itemId = "g1",
            itemType = StoreItemType.SHOPPING,
            title = "Pro Studio Monitor",
            category = "Electronics",
            keywords = listOf("audio", "studio"),
            priceInr = 9500.0,
            active = true,
        )

        val behavior = StoreBehaviorProfile(
            categoryClicks = mapOf("beauty" to 6, "electronics" to 1),
            keywordCounts = mapOf("skincare" to 3, "serum" to 2),
            avgClickedPriceInr = 320.0,
            clickedPriceSamples = 4,
        )

        val ranked = StoreRecommendationEngine.rankItems(
            items = listOf(gadgetExpensive, beautyLuxury, beautyBudget),
            behavior = behavior,
        )

        assertEquals("b1", ranked.first().itemId)
        assertEquals("b2", ranked[1].itemId)
        assertEquals("g1", ranked[2].itemId)
    }

    @Test
    fun promoEngine_enforcesMinCartValueAndAppliesDiscountOnMultiItemCart() {
        val ebook = StoreItem(
            itemId = "eb1",
            itemType = StoreItemType.EBOOK,
            title = "Android Architecture Guide",
            priceInr = 250.0,
            active = true,
        )
        val course = StoreItem(
            itemId = "cr1",
            itemType = StoreItemType.COURSE,
            title = "Kotlin Coroutines Bootcamp",
            priceInr = 350.0,
            active = true,
        )
        val promo = StorePromo(
            promoId = "p1",
            code = "SAVE10",
            discountType = "PERCENT",
            discountValue = 10.0,
            minCartInr = 500.0,
            scope = "ALL",
            maxTotalUses = 10,
            maxUsesPerUser = 1,
            usedCount = 2,
            active = true,
        )

        // Single ₹250 item fails ₹500 minimum clearly
        val belowMin = StorePromoEngine.validateAndCalculate(
            codeInput = "SAVE10",
            cartItems = listOf(ebook),
            promos = listOf(promo),
            userUid = "u1",
            userFsqId = "FSQ12345",
            userEmail = "user@example.com",
        )
        assertFalse(belowMin.isValid)
        assertTrue(belowMin.message.contains("250"))

        // Multi-item cart (₹250 + ₹350 = ₹600 >= ₹500) succeeds with 10% = ₹60 OFF -> ₹540
        val cartOk = StorePromoEngine.validateAndCalculate(
            codeInput = "save10",
            cartItems = listOf(ebook, course),
            promos = listOf(promo),
            userUid = "u1",
            userFsqId = "FSQ12345",
            userEmail = "user@example.com",
        )
        assertTrue(cartOk.isValid)
        assertEquals(60.0, cartOk.discountInr, 0.01)
        assertEquals(540.0, cartOk.finalPayableInr, 0.01)
        assertEquals(54000, cartOk.amountPaise)
    }

    @Test
    fun promoEngine_enforcesSingleUserTargetAndPerUserAndGlobalLimits() {
        val item = StoreItem(
            itemId = "eb2",
            itemType = StoreItemType.EBOOK,
            title = "Design Handbook",
            priceInr = 400.0,
            active = true,
        )
        val vipPromo = StorePromo(
            promoId = "vip1",
            code = "VIP100",
            discountType = "FLAT",
            discountValue = 100.0,
            minCartInr = 0.0,
            scope = "ALL",
            targetFsqId = "FSQVIP99",
            maxTotalUses = 5,
            maxUsesPerUser = 1,
            usedCount = 0,
            active = true,
        )

        val wrongUser = StorePromoEngine.validateAndCalculate(
            codeInput = "VIP100",
            cartItems = listOf(item),
            promos = listOf(vipPromo),
            userUid = "u2",
            userFsqId = "FSQOTHER1",
            userEmail = "other@example.com",
        )
        assertFalse(wrongUser.isValid)

        val rightUser = StorePromoEngine.validateAndCalculate(
            codeInput = "VIP100",
            cartItems = listOf(item),
            promos = listOf(vipPromo),
            userUid = "u1",
            userFsqId = "FSQVIP99",
            userEmail = "vip@example.com",
        )
        assertTrue(rightUser.isValid)
        assertEquals(300.0, rightUser.finalPayableInr, 0.01)

        // Already redeemed once by same user
        val secondTry = StorePromoEngine.validateAndCalculate(
            codeInput = "VIP100",
            cartItems = listOf(item),
            promos = listOf(vipPromo),
            userUid = "u1",
            userFsqId = "FSQVIP99",
            userEmail = "vip@example.com",
            userRedemptionCountByPromoId = mapOf("vip1" to 1),
        )
        assertFalse(secondTry.isValid)
    }

    @Test
    fun platformDetectorAndUrlSanitizer_workSafely() {
        assertEquals("Amazon", StorePlatformDetector.detect("Amazon", "https://amzn.to/abc").displayName)
        assertEquals("Flipkart", StorePlatformDetector.detect("", "https://www.flipkart.com/item").displayName)
        assertEquals("Meesho", StorePlatformDetector.detect("Meesho", "").displayName)
        assertEquals("JioMart", StorePlatformDetector.detect("JioMart", "").displayName)

        assertNull(StoreUrlSanitizer.safeHttpUrl("javascript:alert(1)"))
        assertNull(StoreUrlSanitizer.safeHttpUrl("file:///etc/passwd"))
        assertEquals(
            "https://www.youtube.com/embed/dQw4w9WgXcQ?playsinline=1&rel=0",
            StoreUrlSanitizer.toEmbeddableVideoUrl("https://youtu.be/dQw4w9WgXcQ"),
        )
    }

    @Test
    fun promoOfferFormatting_showsFullClearOfferTextNeverBareNumber() {
        val pctMinPromo = StorePromo(
            promoId = "p_diwali",
            code = "DIWALI10",
            discountType = "PERCENT",
            discountValue = 10.0,
            minCartInr = 500.0,
            scope = "ALL",
            occasionTheme = "DIWALI",
            active = true,
        )
        assertEquals(
            "10% OFF on Orders above ₹500",
            StorePromoEngine.formatFullOfferLabel(pctMinPromo),
        )

        val flatEbookPromo = StorePromo(
            promoId = "p_book",
            code = "BOOK100",
            discountType = "FLAT",
            discountValue = 100.0,
            minCartInr = 0.0,
            scope = "EBOOK",
            occasionTheme = "SPECIAL_DEAL",
            active = true,
        )
        assertEquals(
            "₹100 FLAT OFF on E-books",
            StorePromoEngine.formatFullOfferLabel(flatEbookPromo),
        )

        val subPromo = com.example.data.billing.PromoCodeConfig(
            code = "SUB15",
            discountType = "PERCENT",
            discountValue = 15.0,
            isEnabled = true,
            label = "Diwali Special",
            occasionTheme = "DIWALI",
        )
        assertEquals("15% OFF on Subscriptions", subPromo.formatFullOfferLabel())
    }

    @Test
    fun ebookExternalButtons_mergesLegacyAndMultipleCustomButtons() {
        val multiBtnBook = StoreItem(
            itemId = "eb_multi",
            itemType = StoreItemType.EBOOK,
            title = "Growth Playbook",
            externalPlatform = "Amazon",
            externalUrl = "https://amazon.in/dp/B001",
            externalButtonText = "Buy on Amazon",
            externalButtons = listOf(
                com.example.data.store.PlatformLink(
                    platform = "Google Play Books",
                    buttonText = "Read on Play Books",
                    url = "https://play.google.com/store/books/details?id=123",
                ),
                com.example.data.store.PlatformLink(
                    platform = "Custom",
                    buttonText = "Read More",
                    url = "https://minesaf.in/playbook",
                ),
            ),
            active = true,
        )
        assertEquals(2, multiBtnBook.resolvedExternalButtons.size)
        assertEquals("Read on Play Books", multiBtnBook.resolvedExternalButtons.first().buttonText)

        val legacyBook = StoreItem(
            itemId = "eb_legacy",
            itemType = StoreItemType.EBOOK,
            title = "Legacy Book",
            externalPlatform = "Meesho",
            externalUrl = "https://meesho.com/book",
            externalButtonText = "Order on Meesho",
            active = true,
        )
        assertEquals(1, legacyBook.resolvedExternalButtons.size)
        assertEquals("Order on Meesho", legacyBook.resolvedExternalButtons.first().buttonText)
    }
}

