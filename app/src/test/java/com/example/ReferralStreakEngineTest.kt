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
    fun streakAdvancesOnConsecutiveDaysResetsOnMissAndExpiresAfter15Days() {
        val dayMs = 86_400_000L
        val day1 = 1_795_000_000_000L
        val eval1 = ReferralStreakEngine.evaluateDailyStreak(0, "", 0L, "NONE", day1)
        assertEquals(1, eval1.streakCount)
        assertEquals("IN_PROGRESS", eval1.streakStatus)

        // Consecutive Day 2
        val eval2 = ReferralStreakEngine.evaluateDailyStreak(
            eval1.streakCount, eval1.lastOpenDay, eval1.streakStartAtMs, eval1.streakStatus, day1 + dayMs,
        )
        assertEquals(2, eval2.streakCount)

        // Miss 1 day -> jumps to Day 4 -> resets to Day 1
        val evalMiss = ReferralStreakEngine.evaluateDailyStreak(
            eval2.streakCount, eval2.lastOpenDay, eval2.streakStartAtMs, eval2.streakStatus, day1 + 3L * dayMs,
        )
        assertEquals(1, evalMiss.streakCount)
        assertEquals("IN_PROGRESS", evalMiss.streakStatus)

        // Past 15 days without reaching 5 -> EXPIRED
        val evalExpired = ReferralStreakEngine.evaluateDailyStreak(
            evalMiss.streakCount, evalMiss.lastOpenDay, evalMiss.streakStartAtMs, evalMiss.streakStatus, day1 + 16L * dayMs,
        )
        assertEquals("EXPIRED", evalExpired.streakStatus)
    }

    @Test
    fun validatesCommissionTiersAndWithdrawalMinimumsAnd15DayEligibility() {
        val cfg = BillingConfig()
        assertEquals(0.0, ReferralStreakEngine.commissionForDurationDays(7, cfg), 0.001)
        assertEquals(39.0, ReferralStreakEngine.commissionForDurationDays(30, cfg), 0.001)
        assertEquals(99.0, ReferralStreakEngine.commissionForDurationDays(90, cfg), 0.001)
        assertEquals(159.0, ReferralStreakEngine.commissionForDurationDays(365, cfg), 0.001)

        // Blocked before 15-day eligibility
        val ineligible = ReferralStreakEngine.validateWithdrawal(
            method = "GIFT_VOUCHER",
            amountInr = 250.0,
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

        // Valid ₹200 Gift Voucher
        val validVoucher = ReferralStreakEngine.validateWithdrawal(
            method = "GIFT_VOUCHER",
            amountInr = 200.0,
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

        // Rejected ₹900 UPI (min ₹1,000)
        val lowUpi = ReferralStreakEngine.validateWithdrawal(
            method = "UPI",
            amountInr = 900.0,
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
    }
}
