package com.example

import com.example.data.billing.BillingConfig
import com.example.data.referral.ReferralStreakEngine
import com.example.data.referral.WithdrawalValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ReferralStreakEngineTest {

    @Test
    fun generatesPermanentFsqCodeMatchingFirestorePattern() {
        val code = ReferralStreakEngine.generateFsqCode(
            nowMs = 1_795_824_000_000L,
            random = Random(7),
        )
        assertTrue(code.matches(Regex("^FSQ[A-Z]{3}[0-9]{4}$")))
    }

    @Test
    fun streakRequires7ConsecutiveDaysResetsOnMissAndExpiresAfter15Days() {
        val dayMs = 86_400_000L
        val day1 = 1_795_000_000_000L
        var eval = ReferralStreakEngine.evaluateDailyStreak(0, "", 0L, "NONE", day1)
        assertEquals(1, eval.streakCount)
        assertEquals("IN_PROGRESS", eval.streakStatus)
        assertEquals(15, ReferralStreakEngine.daysRemainingInStreakWindow(eval.streakStartAtMs, day1))

        // Consecutive Days 2 -> 5 remain IN_PROGRESS (Update 1.0 requires 7 consecutive days)
        for (offset in 1..4) {
            eval = ReferralStreakEngine.evaluateDailyStreak(
                eval.streakCount, eval.lastOpenDay, eval.streakStartAtMs, eval.streakStatus, day1 + offset * dayMs,
            )
            assertEquals(offset + 1, eval.streakCount)
            assertEquals("IN_PROGRESS", eval.streakStatus)
        }

        // Miss 1 day -> resets cleanly back to Day 1
        eval = ReferralStreakEngine.evaluateDailyStreak(
            eval.streakCount, eval.lastOpenDay, eval.streakStartAtMs, eval.streakStatus, day1 + 6L * dayMs,
        )
        assertEquals(1, eval.streakCount)
        assertEquals("IN_PROGRESS", eval.streakStatus)

        // Complete 7 consecutive days starting from day 6 (days 7..12 -> within 15-day window!)
        for (step in 1..6) {
            eval = ReferralStreakEngine.evaluateDailyStreak(
                eval.streakCount, eval.lastOpenDay, eval.streakStartAtMs, eval.streakStatus, day1 + (6L + step) * dayMs,
            )
        }
        assertEquals(7, eval.streakCount)
        assertEquals("COMPLETED", eval.streakStatus)

        // Separate scenario: past 15 days without reaching 7 -> EXPIRED (₹0)
        val evalExpired = ReferralStreakEngine.evaluateDailyStreak(
            currentCount = 4,
            lastOpenDay = ReferralStreakEngine.utcDayKey(day1 + 10L * dayMs),
            streakStartAtMs = day1,
            currentStatus = "IN_PROGRESS",
            nowMs = day1 + 16L * dayMs,
        )
        assertEquals("EXPIRED", evalExpired.streakStatus)
        assertEquals(0, ReferralStreakEngine.daysRemainingInStreakWindow(day1, day1 + 16L * dayMs))
    }

    @Test
    fun validatesUpdate10BonusAndWithdrawalMinimums51VoucherAnd301BankUpi() {
        val cfg = BillingConfig()
        assertEquals(10.0, cfg.signupBonusInr, 0.001)
        assertEquals(51.0, cfg.minVoucherInr, 0.001)
        assertEquals(301.0, cfg.minBankUpiInr, 0.001)

        assertEquals(0.0, ReferralStreakEngine.commissionForDurationDays(7, cfg), 0.001)
        assertEquals(39.0, ReferralStreakEngine.commissionForDurationDays(30, cfg), 0.001)
        assertEquals(99.0, ReferralStreakEngine.commissionForDurationDays(90, cfg), 0.001)
        assertEquals(159.0, ReferralStreakEngine.commissionForDurationDays(365, cfg), 0.001)

        // Blocked before 15-day eligibility
        val ineligible = ReferralStreakEngine.validateWithdrawal(
            method = "GIFT_VOUCHER",
            amountInr = 60.0,
            availableBalanceInr = 500.0,
            voucherBrand = "Amazon",
            upiId = "",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 4,
            config = cfg,
        )
        assertTrue(ineligible is WithdrawalValidationResult.Invalid)

        // Rejected ₹50 Gift Voucher (min ₹51)
        val lowVoucher = ReferralStreakEngine.validateWithdrawal(
            method = "GIFT_VOUCHER",
            amountInr = 50.0,
            availableBalanceInr = 500.0,
            voucherBrand = "Flipkart",
            upiId = "",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = cfg,
        )
        assertTrue(lowVoucher is WithdrawalValidationResult.Invalid)

        // Valid ₹51 Gift Voucher
        val validVoucher = ReferralStreakEngine.validateWithdrawal(
            method = "GIFT_VOUCHER",
            amountInr = 51.0,
            availableBalanceInr = 500.0,
            voucherBrand = "PhonePe",
            upiId = "",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = cfg,
        )
        assertTrue(validVoucher is WithdrawalValidationResult.Valid)

        // Rejected ₹300 UPI (min ₹301)
        val lowUpi = ReferralStreakEngine.validateWithdrawal(
            method = "UPI",
            amountInr = 300.0,
            availableBalanceInr = 1500.0,
            voucherBrand = "",
            upiId = "user@okaxis",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = cfg,
        )
        assertTrue(lowUpi is WithdrawalValidationResult.Invalid)

        // Valid ₹301 UPI
        val validUpi = ReferralStreakEngine.validateWithdrawal(
            method = "UPI",
            amountInr = 301.0,
            availableBalanceInr = 1500.0,
            voucherBrand = "",
            upiId = "user@okaxis",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = cfg,
        )
        assertTrue(validUpi is WithdrawalValidationResult.Valid)
    }
}
