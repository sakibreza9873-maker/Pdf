package com.example.engine

import kotlin.math.pow
import kotlin.math.round

data class GstCalculationResult(
    val netAmount: Double,
    val gstAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double,
    val ratePercent: Double,
    val inclusive: Boolean,
)

data class EmiCalculationResult(
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayable: Double,
    val principal: Double,
    val months: Int,
)

object CalculatorMath {

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    fun calculateGst(
        amount: Double,
        ratePercent: Double,
        inclusive: Boolean,
    ): GstCalculationResult {
        val safeAmt = amount.coerceAtLeast(0.0)
        val safeRate = ratePercent.coerceIn(0.0, 100.0)
        val (net, gst, total) = if (inclusive) {
            val base = safeAmt / (1.0 + safeRate / 100.0)
            Triple(base, safeAmt - base, safeAmt)
        } else {
            val tax = safeAmt * (safeRate / 100.0)
            Triple(safeAmt, tax, safeAmt + tax)
        }
        val halfTax = gst / 2.0
        return GstCalculationResult(
            netAmount = round2(net),
            gstAmount = round2(gst),
            cgstAmount = round2(halfTax),
            sgstAmount = round2(halfTax),
            igstAmount = round2(gst),
            totalAmount = round2(total),
            ratePercent = safeRate,
            inclusive = inclusive,
        )
    }

    fun calculateEmi(
        principal: Double,
        annualRatePercent: Double,
        tenureMonths: Int,
    ): EmiCalculationResult {
        val p = principal.coerceAtLeast(0.0)
        val n = tenureMonths.coerceAtLeast(1)
        val monthlyRate = annualRatePercent.coerceAtLeast(0.0) / 12.0 / 100.0
        val emi = if (monthlyRate == 0.0) {
            p / n
        } else {
            val factor = (1.0 + monthlyRate).pow(n.toDouble())
            (p * monthlyRate * factor) / (factor - 1.0)
        }
        val total = emi * n
        val interest = (total - p).coerceAtLeast(0.0)
        return EmiCalculationResult(
            monthlyEmi = round2(emi),
            totalInterest = round2(interest),
            totalPayable = round2(total),
            principal = round2(p),
            months = n,
        )
    }

    fun convertLengthMeters(value: Double, fromUnit: String, toUnit: String): Double {
        val toMeter = mapOf(
            "mm" to 0.001,
            "cm" to 0.01,
            "in" to 0.0254,
            "ft" to 0.3048,
            "m" to 1.0,
            "km" to 1000.0,
        )
        val meters = value * (toMeter[fromUnit] ?: 1.0)
        return meters / (toMeter[toUnit] ?: 1.0)
    }

    fun convertWeightGrams(value: Double, fromUnit: String, toUnit: String): Double {
        val toGrams = mapOf(
            "mg" to 0.001,
            "g" to 1.0,
            "kg" to 1000.0,
            "oz" to 28.3495,
            "lb" to 453.592,
        )
        val grams = value * (toGrams[fromUnit] ?: 1.0)
        return grams / (toGrams[toUnit] ?: 1.0)
    }

    fun convertTemperature(value: Double, fromUnit: String, toUnit: String): Double {
        val celsius = when (fromUnit) {
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        return when (toUnit) {
            "°F" -> celsius * 9.0 / 5.0 + 32.0
            "K" -> celsius + 273.15
            else -> celsius
        }
    }
}
