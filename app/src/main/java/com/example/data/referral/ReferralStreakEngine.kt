package com.example.data.referral

import com.example.data.billing.BillingConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.random.Random

data class StreakEvaluation(
    val streakCount: Int,
    val lastOpenDay: String,
    val streakStartAtMs: Long,
    val streakStatus: String,
    val changed: Boolean,
)

sealed interface WithdrawalValidationResult {
    data object Valid : WithdrawalValidationResult
    data class Invalid(val reason: String) : WithdrawalValidationResult
}

object ReferralStreakEngine {

    private const val DAY_MS = 86_400_000L
    const val STREAK_TARGET_DAYS = 7
    const val STREAK_WINDOW_DAYS = 15L
    private val MONTH_CODES = arrayOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC",
    )
    val GIFT_VOUCHER_BRANDS = listOf("Flipkart", "Amazon", "Zomato", "Myntra", "PhonePe")

    fun generateFsqCode(
        nowMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): String {
        val monthFormat = SimpleDateFormat("M", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val monthIdx = (monthFormat.format(Date(nowMs)).toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val numericSuffix = random.nextInt(1000, 10000)
        return "FSQ${MONTH_CODES[monthIdx]}$numericSuffix"
    }

    fun utcDayKey(nowMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(nowMs))
    }

    fun daysBetweenDayKeys(earlierKey: String, laterKey: String): Long {
        if (earlierKey.isBlank() || laterKey.isBlank()) return Long.MAX_VALUE
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val earlier = runCatching { formatter.parse(earlierKey)?.time }.getOrNull() ?: return Long.MAX_VALUE
        val later = runCatching { formatter.parse(laterKey)?.time }.getOrNull() ?: return Long.MAX_VALUE
        return (later - earlier) / DAY_MS
    }

    fun evaluateDailyStreak(
        currentCount: Int,
        lastOpenDay: String,
        streakStartAtMs: Long,
        currentStatus: String,
        nowMs: Long = System.currentTimeMillis(),
    ): StreakEvaluation {
        val today = utcDayKey(nowMs)
        if (currentStatus == "COMPLETED" || currentStatus == "EXPIRED") {
            return StreakEvaluation(
                streakCount = currentCount,
                lastOpenDay = lastOpenDay,
                streakStartAtMs = streakStartAtMs,
                streakStatus = currentStatus,
                changed = false,
            )
        }

        val effectiveStart = if (streakStartAtMs > 0L) streakStartAtMs else nowMs
        val elapsedMs = nowMs - effectiveStart
        if (elapsedMs > STREAK_WINDOW_DAYS * DAY_MS && currentCount < STREAK_TARGET_DAYS) {
            return StreakEvaluation(
                streakCount = currentCount,
                lastOpenDay = lastOpenDay.ifBlank { today },
                streakStartAtMs = effectiveStart,
                streakStatus = "EXPIRED",
                changed = currentStatus != "EXPIRED",
            )
        }

        if (lastOpenDay == today && currentCount > 0) {
            return StreakEvaluation(
                streakCount = currentCount,
                lastOpenDay = lastOpenDay,
                streakStartAtMs = effectiveStart,
                streakStatus = currentStatus.ifBlank { "IN_PROGRESS" },
                changed = false,
            )
        }

        val dayGap = daysBetweenDayKeys(lastOpenDay, today)
        val nextCount = when {
            lastOpenDay.isBlank() || currentCount <= 0 -> 1
            dayGap == 1L -> (currentCount + 1).coerceAtMost(STREAK_TARGET_DAYS)
            dayGap > 1L -> 1 // Missed 1+ day -> resets cleanly back to Day 1
            else -> currentCount
        }
        val nextStatus = if (nextCount >= STREAK_TARGET_DAYS) "COMPLETED" else "IN_PROGRESS"

        return StreakEvaluation(
            streakCount = nextCount,
            lastOpenDay = today,
            streakStartAtMs = effectiveStart,
            streakStatus = nextStatus,
            changed = true,
        )
    }

    fun commissionForDurationDays(durationDays: Int, config: BillingConfig): Double {
        return when {
            durationDays >= 360 -> config.commission1yInr
            durationDays >= 85 -> config.commission3mInr
            durationDays >= 28 -> config.commission30dInr
            else -> 0.0
        }
    }

    fun daysRemainingInStreakWindow(
        streakStartAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        if (streakStartAtMs <= 0L) return STREAK_WINDOW_DAYS.toInt()
        val remainingMs = (streakStartAtMs + STREAK_WINDOW_DAYS * DAY_MS) - nowMs
        if (remainingMs <= 0L) return 0
        return ceil(remainingMs.toDouble() / DAY_MS.toDouble()).toInt().coerceIn(0, STREAK_WINDOW_DAYS.toInt())
    }

    fun daysRemainingForWithdrawalEligibility(
        accountCreatedAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        minUsageDays: Int = 15,
    ): Int {
        if (minUsageDays <= 0) return 0
        if (accountCreatedAtMs <= 0L) return minUsageDays
        val requiredMs = minUsageDays.toLong() * DAY_MS
        val remainingMs = (accountCreatedAtMs + requiredMs) - nowMs
        if (remainingMs <= 0L) return 0
        return ceil(remainingMs.toDouble() / DAY_MS.toDouble()).toInt()
    }

    fun validateWithdrawal(
        method: String,
        amountInr: Double,
        availableBalanceInr: Double,
        voucherBrand: String,
        upiId: String,
        bankAccountNumber: String,
        bankIfsc: String,
        accountHolderName: String,
        daysRemainingEligibility: Int,
        config: BillingConfig,
    ): WithdrawalValidationResult {
        if (daysRemainingEligibility > 0) {
            return WithdrawalValidationResult.Invalid(
                "Minimum ${config.minUsageDaysForWithdrawal}-day usage eligibility active ($daysRemainingEligibility day(s) remaining).",
            )
        }
        if (amountInr <= 0.0 || amountInr > availableBalanceInr) {
            return WithdrawalValidationResult.Invalid("Amount exceeds your available balance.")
        }
        return when (method) {
            "GIFT_VOUCHER" -> {
                if (amountInr < config.minVoucherInr) {
                    WithdrawalValidationResult.Invalid("Minimum Gift Voucher withdrawal is ₹${config.minVoucherInr.toInt()}.")
                } else if (voucherBrand !in GIFT_VOUCHER_BRANDS) {
                    WithdrawalValidationResult.Invalid("Please select a supported Gift Voucher brand.")
                } else {
                    WithdrawalValidationResult.Valid
                }
            }
            "UPI" -> {
                val trimmedUpi = upiId.trim()
                if (amountInr < config.minBankUpiInr) {
                    WithdrawalValidationResult.Invalid("Minimum UPI withdrawal is ₹${config.minBankUpiInr.toInt()}.")
                } else if (!trimmedUpi.contains("@") || trimmedUpi.length < 5) {
                    WithdrawalValidationResult.Invalid("Enter a valid UPI ID (e.g. name@bank).")
                } else {
                    WithdrawalValidationResult.Valid
                }
            }
            "BANK" -> {
                val cleanAcc = bankAccountNumber.trim()
                val cleanIfsc = bankIfsc.trim().uppercase(Locale.US)
                if (amountInr < config.minBankUpiInr) {
                    WithdrawalValidationResult.Invalid("Minimum Bank withdrawal is ₹${config.minBankUpiInr.toInt()}.")
                } else if (cleanAcc.length !in 6..34 || !cleanAcc.all { it.isDigit() }) {
                    WithdrawalValidationResult.Invalid("Enter a valid numeric bank account number.")
                } else if (cleanIfsc.length !in 8..15 || !cleanIfsc.all { it.isLetterOrDigit() }) {
                    WithdrawalValidationResult.Invalid("Enter a valid bank IFSC code.")
                } else if (accountHolderName.trim().length < 2) {
                    WithdrawalValidationResult.Invalid("Enter the bank account holder name.")
                } else {
                    WithdrawalValidationResult.Valid
                }
            }
            else -> WithdrawalValidationResult.Invalid("Unsupported withdrawal method.")
        }
    }

    fun buildReferralShareMessage(referralCode: String, officialShareUrl: String): String {
        val safeUrl = officialShareUrl.trim().takeIf {
            it.startsWith("https://") || it.startsWith("http://")
        } ?: "https://minesaf.in/fasynq"
        return "Try Fasynq by Minesaf.in for fast on-device PDF & Image tools. " +
            "Use my referral code $referralCode — both of us earn ₹10 after a 7-day consecutive streak (within 15 days): $safeUrl"
    }
}
