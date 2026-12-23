package com.example.engine

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

data class SipEmiResult(
    val investedAmount: Double,
    val totalReturnsOrInterest: Double,
    val finalOrTotalPayable: Double,
    val monthlyEmi: Double = 0.0,
)

data class AgeDiffReport(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val nextBirthdayDays: Long,
)

data class BmiHealthReport(
    val bmi: Double,
    val category: String,
    val healthyWeightMinKg: Double,
    val healthyWeightMaxKg: Double,
    val dailyCaloriesEstimate: Int,
    val waterLiters: Double,
)

data class UnitValueCompareResult(
    val unitPriceA: Double,
    val unitPriceB: Double,
    val betterChoice: String,
    val savingsPercent: Double,
)

/**
 * Pure Kotlin computation engine for the 10 new Daily, Math & Utility tools:
 * sip_compound_calculator, age_date_diff_calculator, bmi_health_calculator,
 * percentage_split_tip_calc, stopwatch_lap_timer, random_picker_dice_spinner,
 * breathing_box_timer, unit_price_value_comparator, scientific_constants_ref,
 * morse_code_translator
 */
object DailyUtilityMathEngine {

    val allNewDailyToolIds: Set<String> = setOf(
        "sip_compound_calculator",
        "age_date_diff_calculator",
        "bmi_health_calculator",
        "percentage_split_tip_calc",
        "stopwatch_lap_timer",
        "random_picker_dice_spinner",
        "breathing_box_timer",
        "unit_price_value_comparator",
        "scientific_constants_ref",
        "morse_code_translator",
    )

    fun calculateSip(monthlyAmount: Double, annualRatePct: Double, years: Int): SipEmiResult {
        val safeAmt = monthlyAmount.coerceAtLeast(0.0)
        val months = (years.coerceIn(1, 50)) * 12
        val r = (annualRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
        val invested = safeAmt * months
        val maturity = if (r <= 0.0) {
            invested
        } else {
            safeAmt * (((1 + r).pow(months) - 1) / r) * (1 + r)
        }
        return SipEmiResult(
            investedAmount = invested,
            totalReturnsOrInterest = (maturity - invested).coerceAtLeast(0.0),
            finalOrTotalPayable = maturity,
        )
    }

    fun calculateLoanEmi(principal: Double, annualRatePct: Double, years: Int): SipEmiResult {
        val p = principal.coerceAtLeast(0.0)
        val months = (years.coerceIn(1, 40)) * 12
        val r = (annualRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
        val emi = if (r <= 0.0) {
            p / months
        } else {
            val factor = (1 + r).pow(months)
            p * r * factor / (factor - 1)
        }
        val total = emi * months
        return SipEmiResult(
            investedAmount = p,
            totalReturnsOrInterest = (total - p).coerceAtLeast(0.0),
            finalOrTotalPayable = total,
            monthlyEmi = emi,
        )
    }

    fun computeAgeAndDateDiff(startDate: LocalDate, endDate: LocalDate = LocalDate.now()): AgeDiffReport {
        val (from, to) = if (startDate.isAfter(endDate)) endDate to startDate else startDate to endDate
        val period = Period.between(from, to)
        val totalDays = ChronoUnit.DAYS.between(from, to)
        var nextBday = from.withYear(to.year)
        if (!nextBday.isAfter(to)) {
            nextBday = nextBday.plusYears(1)
        }
        val daysToBday = ChronoUnit.DAYS.between(to, nextBday)
        return AgeDiffReport(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            nextBirthdayDays = daysToBday,
        )
    }

    fun calculateBmiAndHealth(weightKg: Double, heightCm: Double, ageYears: Int = 28): BmiHealthReport {
        val w = weightKg.coerceIn(15.0, 300.0)
        val hm = (heightCm.coerceIn(80.0, 250.0)) / 100.0
        val bmi = w / (hm * hm)
        val cat = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val minW = 18.5 * hm * hm
        val maxW = 24.9 * hm * hm
        val bmr = (10.0 * w + 6.25 * heightCm - 5.0 * ageYears.coerceIn(10, 100) + 5.0) * 1.375
        val water = (w * 0.035).coerceIn(1.5, 5.5)
        return BmiHealthReport(
            bmi = bmi,
            category = cat,
            healthyWeightMinKg = minW,
            healthyWeightMaxKg = maxW,
            dailyCaloriesEstimate = bmr.roundToInt(),
            waterLiters = water,
        )
    }

    fun calculateGstAndTip(
        baseAmount: Double,
        gstPercent: Double,
        tipPercent: Double,
        splitPeople: Int,
        gstInclusive: Boolean = false,
    ): String {
        val amt = baseAmount.coerceAtLeast(0.0)
        val gst = gstPercent.coerceAtLeast(0.0)
        val tip = tipPercent.coerceAtLeast(0.0)
        val people = splitPeople.coerceAtLeast(1)

        val preTax: Double
        val taxAmt: Double
        if (gstInclusive) {
            preTax = amt / (1.0 + gst / 100.0)
            taxAmt = amt - preTax
        } else {
            preTax = amt
            taxAmt = amt * (gst / 100.0)
        }
        val afterTax = preTax + taxAmt
        val tipAmt = afterTax * (tip / 100.0)
        val total = afterTax + tipAmt
        val perPerson = total / people
        return buildString {
            appendLine("Pre-Tax Amount: ₹${fmt2(preTax)}")
            appendLine("Tax / GST (${fmt2(gst)}%): ₹${fmt2(taxAmt)}")
            appendLine("Tip (${fmt2(tip)}%): ₹${fmt2(tipAmt)}")
            appendLine("Grand Total: ₹${fmt2(total)}")
            append("Per Person ($people): ₹${fmt2(perPerson)}")
        }
    }

    fun formatStopwatchMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val mins = (safe / 60_000L)
        val secs = (safe % 60_000L) / 1000L
        val centis = (safe % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
    }

    fun compareUnitPrices(priceA: Double, qtyA: Double, priceB: Double, qtyB: Double): UnitValueCompareResult {
        val unitA = priceA.coerceAtLeast(0.0) / qtyA.coerceAtLeast(0.0001)
        val unitB = priceB.coerceAtLeast(0.0) / qtyB.coerceAtLeast(0.0001)
        return when {
            unitA < unitB -> {
                val save = ((unitB - unitA) / unitB) * 100.0
                UnitValueCompareResult(unitA, unitB, "Pack A is better value", save)
            }
            unitB < unitA -> {
                val save = ((unitA - unitB) / unitA) * 100.0
                UnitValueCompareResult(unitA, unitB, "Pack B is better value", save)
            }
            else -> UnitValueCompareResult(unitA, unitB, "Equal value per unit", 0.0)
        }
    }

    fun pickRandomItem(itemsCsvOrLines: String): String {
        val entries = itemsCsvOrLines.split(Regex("[,\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (entries.isEmpty()) return "Enter comma or line-separated options first"
        return entries[Random.nextInt(entries.size)]
    }

    data class ConstantEntry(val symbol: String, val name: String, val value: String, val unit: String)

    val scientificConstants: List<ConstantEntry> = listOf(
        ConstantEntry("c", "Speed of Light (vacuum)", "299,792,458", "m/s"),
        ConstantEntry("g", "Standard Gravity (Earth)", "9.80665", "m/s²"),
        ConstantEntry("π", "Pi (Circle ratio)", "3.14159265359", "dimensionless"),
        ConstantEntry("e", "Euler's Number", "2.71828182846", "dimensionless"),
        ConstantEntry("h", "Planck Constant", "6.62607015 × 10⁻³⁴", "J·s"),
        ConstantEntry("Nₐ", "Avogadro Constant", "6.02214076 × 10²³", "mol⁻¹"),
        ConstantEntry("kB", "Boltzmann Constant", "1.380649 × 10⁻²³", "J/K"),
        ConstantEntry("G", "Gravitational Constant", "6.67430 × 10⁻¹¹", "m³·kg⁻¹·s⁻²"),
        ConstantEntry("R", "Ideal Gas Constant", "8.3144626", "J/(mol·K)"),
        ConstantEntry("e⁻", "Elementary Charge", "1.60217663 × 10⁻¹⁹", "C"),
    )

    private val morseMap: Map<Char, String> = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
        '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..",
        '9' to "----.", '.' to ".-.-.-", ',' to "--..--", '?' to "..--..",
    )

    private val reverseMorseMap: Map<String, Char> = morseMap.entries.associate { (k, v) -> v to k }

    fun textToMorse(input: String): String =
        input.uppercase(Locale.US).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            .joinToString(" / ") { word ->
                word.mapNotNull { ch -> morseMap[ch] }.joinToString(" ")
            }

    fun morseToText(morse: String): String =
        morse.trim().split(Regex("\\s*/\\s*|\\s{3,}"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { wordCode ->
                wordCode.trim().split(Regex("\\s+"))
                    .mapNotNull { code -> reverseMorseMap[code] }
                    .joinToString("")
            }

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
