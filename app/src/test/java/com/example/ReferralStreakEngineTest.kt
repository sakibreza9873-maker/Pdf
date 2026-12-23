package com.example

import com.example.data.billing.BillingConfig
import com.example.data.referral.ReferralStreakEngine
import com.example.data.referral.WithdrawalValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        for (step in 1..6) {
            eval = ReferralStreakEngine.evaluateDailyStreak(
                eval.streakCount, eval.lastOpenDay, eval.streakStartAtMs, eval.streakStatus, day1 + (6L + step) * dayMs,
            )
        }
        assertEquals(7, eval.streakCount)
        assertEquals("COMPLETED", eval.streakStatus)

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
    fun validatesPercentageCommissionAndMonthlyDateWindowAndMinimums51VoucherAnd100BankUpi() {
        val cfg = BillingConfig()
        assertEquals(10.0, cfg.referralCommissionPercent, 0.001)
        assertEquals(51.0, cfg.minVoucherInr, 0.001)
        assertEquals(100.0, cfg.minBankUpiInr, 0.001)
        assertEquals(25, cfg.withdrawalStartDay)
        assertEquals(29, cfg.withdrawalEndDay)

        // Percentage commission calculation (default 10% and admin-edited 25%)
        assertEquals(23.48, ReferralStreakEngine.calculatePercentageCommission(234.82, 10.0), 0.001)
        assertEquals(58.71, ReferralStreakEngine.calculatePercentageCommission(234.82, 25.0), 0.001)

        // Monthly withdrawal date window (blocked 1st..24th and 30th..31st; allowed 25th..29th)
        for (day in 1..24) {
            assertFalse(
                "Day $day should be blocked",
                ReferralStreakEngine.isWithdrawalWindowOpen(cfg, overrideDayOfMonth = day),
            )
        }
        for (day in 25..29) {
            assertTrue(
                "Day $day should be open",
                ReferralStreakEngine.isWithdrawalWindowOpen(cfg, overrideDayOfMonth = day),
            )
        }
        assertFalse(ReferralStreakEngine.isWithdrawalWindowOpen(cfg, overrideDayOfMonth = 30))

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
            enforceDateWindow = false,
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
            enforceDateWindow = false,
        )
        assertTrue(validVoucher is WithdrawalValidationResult.Valid)

        // Rejected ₹99 UPI (min ₹100)
        val lowUpi = ReferralStreakEngine.validateWithdrawal(
            method = "UPI",
            amountInr = 99.0,
            availableBalanceInr = 1500.0,
            voucherBrand = "",
            upiId = "user@okaxis",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = cfg,
            enforceDateWindow = false,
        )
        assertTrue(lowUpi is WithdrawalValidationResult.Invalid)

        // Valid ₹100 UPI
        val validUpi = ReferralStreakEngine.validateWithdrawal(
            method = "UPI",
            amountInr = 100.0,
            availableBalanceInr = 1500.0,
            voucherBrand = "",
            upiId = "user@okaxis",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = cfg,
            enforceDateWindow = false,
        )
        assertTrue(validUpi is WithdrawalValidationResult.Valid)
    }

    @Test
    fun formatsBlockedDaysAndCustomAdminRulesDynamically() {
        val defaultCfg = BillingConfig()
        assertEquals("Blocked 1st–24th, 30th–31st", ReferralStreakEngine.blockedWithdrawalDaysDescription(defaultCfg))
        assertEquals("10%", ReferralStreakEngine.formatPercentLabel(defaultCfg.referralCommissionPercent))
        assertEquals("₹51", ReferralStreakEngine.formatThresholdInr(defaultCfg.minVoucherInr))

        val customCfg = BillingConfig(
            referralCommissionPercent = 12.5,
            minVoucherInr = 200.0,
            minBankUpiInr = 1000.0,
            withdrawalStartDay = 10,
            withdrawalEndDay = 15,
            withdrawalAllowedDays = "10-15",
        )
        assertEquals("10th to 15th of each month", ReferralStreakEngine.withdrawalWindowDescription(customCfg))
        assertEquals("Blocked 1st–9th, 16th–31st", ReferralStreakEngine.blockedWithdrawalDaysDescription(customCfg))
        assertEquals("12.5%", ReferralStreakEngine.formatPercentLabel(customCfg.referralCommissionPercent))
        assertEquals("₹200", ReferralStreakEngine.formatThresholdInr(customCfg.minVoucherInr))
        assertEquals("₹1000", ReferralStreakEngine.formatThresholdInr(customCfg.minBankUpiInr))
        assertTrue(ReferralStreakEngine.isWithdrawalWindowOpen(customCfg, overrideDayOfMonth = 12))
        assertFalse(ReferralStreakEngine.isWithdrawalWindowOpen(customCfg, overrideDayOfMonth = 26))

        val rejectedCustom = ReferralStreakEngine.validateWithdrawal(
            method = "GIFT_VOUCHER",
            amountInr = 150.0,
            availableBalanceInr = 500.0,
            voucherBrand = "Amazon",
            upiId = "",
            bankAccountNumber = "",
            bankIfsc = "",
            accountHolderName = "",
            daysRemainingEligibility = 0,
            config = customCfg,
            enforceDateWindow = false,
        )
        assertTrue(rejectedCustom is WithdrawalValidationResult.Invalid)
    }
}
