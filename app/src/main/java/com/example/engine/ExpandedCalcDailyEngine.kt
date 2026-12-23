package com.example.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class CalcSpec(
    val label1: String,
    val default1: String,
    val label2: String,
    val default2: String,
    val label3: String = "",
    val default3: String = "",
    val hasModeToggle: Boolean = false,
    val modeALabel: String = "Add / Forward",
    val modeBLabel: String = "Reverse / Alt",
)

/**
 * Real mathematical & scientific computation engine for all 36 Finance, Tax, Health,
 * Student, Unit & Science calculators (`calc_*`).
 */
object ExpandedCalcDailyEngine {

    val expandedCalcToolIds: Set<String> = setOf(
        "calc_emi_loan_amortizer", "calc_gst_tax_splitter", "calc_fd_maturity_planner",
        "calc_rd_monthly_saver", "calc_ppf_15yr_corpus", "calc_cagr_growth_rate",
        "calc_profit_margin_markup", "calc_discount_sale_price", "calc_break_even_units",
        "calc_fuel_trip_cost", "calc_electricity_bill_kwh", "calc_hourly_freelance_rate",
        "calc_bmr_tdee_calories", "calc_daily_water_intake", "calc_ideal_weight_range",
        "calc_body_fat_navy_est", "calc_sleep_cycle_bedtime", "calc_pace_speed_running",
        "calc_gpa_cgpa_percent", "calc_attendance_bunk_safe", "calc_countdown_days_left",
        "calc_area_paint_tiles", "calc_ohms_law_power", "calc_resistor_color_bands",
        "calc_quadratic_roots_solver", "calc_prime_factors_gcd_lcm", "calc_triangle_area_hyp",
        "calc_circle_sphere_geom", "calc_temp_c_f_k_conv", "calc_length_metric_imp",
        "calc_weight_mass_conv", "calc_data_storage_tb_gb", "calc_speed_knots_mach",
        "calc_pressure_bar_psi", "calc_cooking_cup_ml_grams", "calc_probability_npr_ncr",
    )

    fun isExpandedCalcTool(toolId: String): Boolean = toolId in expandedCalcToolIds

    fun specFor(toolId: String): CalcSpec = when (toolId) {
        "calc_emi_loan_amortizer" -> CalcSpec("Loan Principal (₹)", "1500000", "Annual Rate (%)", "8.5", "Tenure (Months)", "120")
        "calc_gst_tax_splitter" -> CalcSpec("Amount (₹)", "10000", "GST Slab (%)", "18", hasModeToggle = true, modeALabel = "Add GST (+)", modeBLabel = "Extract GST (-)")
        "calc_fd_maturity_planner" -> CalcSpec("Deposit (₹)", "200000", "Annual Rate (%)", "7.25", "Years", "5")
        "calc_rd_monthly_saver" -> CalcSpec("Monthly Deposit (₹)", "5000", "Annual Rate (%)", "7.0", "Months", "36")
        "calc_ppf_15yr_corpus" -> CalcSpec("Yearly Deposit (₹)", "150000", "PPF Rate (%)", "7.1", "Years (>=15)", "15")
        "calc_cagr_growth_rate" -> CalcSpec("Initial Value (₹)", "100000", "Final Value (₹)", "245000", "Years", "5")
        "calc_profit_margin_markup" -> CalcSpec("Cost Price (₹)", "450", "Selling Price (₹)", "650")
        "calc_discount_sale_price" -> CalcSpec("Marked Price (₹)", "2499", "Discount (%)", "25", "Tax (%)", "12")
        "calc_break_even_units" -> CalcSpec("Fixed Monthly Cost (₹)", "60000", "Price per Unit (₹)", "500", "Variable Cost/Unit (₹)", "200")
        "calc_fuel_trip_cost" -> CalcSpec("Distance (km)", "360", "Mileage (km/L)", "18", "Fuel Price (₹/L) | Riders", "105")
        "calc_electricity_bill_kwh" -> CalcSpec("Power (Watts)", "1500", "Hours / Day", "6", "Rate (₹ / kWh)", "7.5")
        "calc_hourly_freelance_rate" -> CalcSpec("Target Annual Income (₹)", "1800000", "Billable Hrs / Week", "30", "Overhead Weeks Off", "4")
        "calc_bmr_tdee_calories" -> CalcSpec("Weight (kg)", "70", "Height (cm)", "174", "Age (yrs)", "27", hasModeToggle = true, modeALabel = "Male", modeBLabel = "Female")
        "calc_daily_water_intake" -> CalcSpec("Body Weight (kg)", "68", "Exercise Mins / Day", "45")
        "calc_ideal_weight_range" -> CalcSpec("Height (cm)", "172", "Current Weight (kg)", "72", hasModeToggle = true, modeALabel = "Male", modeBLabel = "Female")
        "calc_body_fat_navy_est" -> CalcSpec("Height (cm)", "175", "Waist (cm)", "84", "Neck (cm)", "38")
        "calc_sleep_cycle_bedtime" -> CalcSpec("Bedtime Hour (0-23)", "23", "Bedtime Minute (0-59)", "0")
        "calc_pace_speed_running" -> CalcSpec("Distance (km)", "10", "Total Minutes", "52")
        "calc_gpa_cgpa_percent" -> CalcSpec("Score / CGPA", "8.6", "Scale (10 or 4)", "10", hasModeToggle = true, modeALabel = "CGPA → %", modeBLabel = "% → CGPA")
        "calc_attendance_bunk_safe" -> CalcSpec("Classes Attended", "42", "Total Classes Held", "52", "Min Required (%)", "75")
        "calc_countdown_days_left" -> CalcSpec("Target Date (YYYY-MM-DD)", "2027-05-15", "Daily Study Hrs", "4")
        "calc_area_paint_tiles" -> CalcSpec("Length (ft)", "14", "Width (ft)", "12", "Wall Height (ft)", "10")
        "calc_ohms_law_power" -> CalcSpec("Voltage V (Volts)", "12", "Resistance R (Ohms)", "100")
        "calc_resistor_color_bands" -> CalcSpec("Band 1,2 (0-9 e.g. 1,0)", "1,0", "Multiplier Power (0-6)", "2", "Tolerance % (1/2/5/10)", "5")
        "calc_quadratic_roots_solver" -> CalcSpec("a (x² coeff)", "1", "b (x coeff)", "-5", "c (constant)", "6")
        "calc_prime_factors_gcd_lcm" -> CalcSpec("Number A", "84", "Number B", "126")
        "calc_triangle_area_hyp" -> CalcSpec("Side A", "6", "Side B", "8", "Side C (blank=Right)", "")
        "calc_circle_sphere_geom" -> CalcSpec("Radius r", "7", "Height (Cylinder, opt)", "10")
        "calc_temp_c_f_k_conv" -> CalcSpec("Value", "37", "Source (C / F / K)", "C")
        "calc_length_metric_imp" -> CalcSpec("Meters", "100", "Multiplier", "1")
        "calc_weight_mass_conv" -> CalcSpec("Kilograms", "70", "Multiplier", "1")
        "calc_data_storage_tb_gb" -> CalcSpec("Size in GB", "25", "Internet Speed (Mbps)", "100")
        "calc_speed_knots_mach" -> CalcSpec("Speed in km/h", "120", "Trip Distance (km)", "240")
        "calc_pressure_bar_psi" -> CalcSpec("Pressure in PSI", "32", "Source Unit (PSI/BAR)", "PSI")
        "calc_cooking_cup_ml_grams" -> CalcSpec("Cups (240ml)", "1.5", "Scale Servings (x)", "2")
        "calc_probability_npr_ncr" -> CalcSpec("n (Total Items)", "10", "r (Chosen Items)", "3")
        else -> CalcSpec("Value A", "10", "Value B", "2")
    }

    fun compute(toolId: String, v1: String, v2: String, v3: String, altMode: Boolean): String {
        val a = v1.trim().toDoubleOrNull() ?: 0.0
        val b = v2.trim().toDoubleOrNull() ?: 0.0
        val c = v3.trim().toDoubleOrNull() ?: 0.0
        return runCatching {
            when (toolId) {
                "calc_emi_loan_amortizer" -> {
                    val p = max(0.0, a)
                    val r = max(0.0, b) / 12.0 / 100.0
                    val n = max(1, c.roundToInt())
                    val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
                    val totalPay = emi * n
                    val interest = totalPay - p
                    fmt("Monthly EMI: ₹%,.0f", emi) + "\n" +
                        fmt("Total Interest: ₹%,.0f", interest) + "\n" +
                        fmt("Total Payable: ₹%,.0f", totalPay) + "\n" +
                        fmt("Interest Share: %.1f%%", if (totalPay > 0) (interest / totalPay) * 100 else 0.0)
                }
                "calc_gst_tax_splitter" -> {
                    val rate = max(0.0, b)
                    if (!altMode) {
                        val gst = a * rate / 100.0
                        fmt("Base Price: ₹%,.2f\nCGST (%.1f%%): ₹%,.2f\nSGST (%.1f%%): ₹%,.2f\nTotal Incl. GST: ₹%,.2f", a, rate / 2, gst / 2, rate / 2, gst / 2, a + gst)
                    } else {
                        val base = a / (1.0 + rate / 100.0)
                        val gst = a - base
                        fmt("Gross Price: ₹%,.2f\nBase Excl. GST: ₹%,.2f\nCGST + SGST (%.1f%%): ₹%,.2f", a, base, rate, gst)
                    }
                }
                "calc_fd_maturity_planner" -> {
                    val yrs = max(0.25, c)
                    val r = max(0.0, b) / 100.0
                    val mat = a * (1 + r / 4.0).pow(4.0 * yrs)
                    fmt("Invested: ₹%,.0f\nMaturity Value: ₹%,.0f\nInterest Earned: ₹%,.0f (Quarterly Comp)", a, mat, mat - a)
                }
                "calc_rd_monthly_saver" -> {
                    val m = max(1, c.roundToInt())
                    val r = max(0.0, b) / 100.0 / 4.0
                    var mat = 0.0
                    for (i in 1..m) {
                        mat += a * (1 + r).pow((m - i + 1) / 3.0)
                    }
                    val inv = a * m
                    fmt("Monthly RD: ₹%,.0f × %d mo\nTotal Deposited: ₹%,.0f\nEst. Maturity: ₹%,.0f\nInterest Gain: ₹%,.0f", a, m, inv, mat, mat - inv)
                }
                "calc_ppf_15yr_corpus" -> {
                    val yrs = max(1, c.roundToInt())
                    val r = max(0.0, b) / 100.0
                    var bal = 0.0
                    repeat(yrs) { bal = (bal + a) * (1.0 + r) }
                    val inv = a * yrs
                    fmt("Total Invested (%dy): ₹%,.0f\nTax-Free Corpus: ₹%,.0f\nTotal Interest: ₹%,.0f", yrs, inv, bal, bal - inv)
                }
                "calc_cagr_growth_rate" -> {
                    require(a > 0 && b > 0 && c > 0) { "Enter positive values & years" }
                    val cagr = ((b / a).pow(1.0 / c) - 1.0) * 100.0
                    val absPct = ((b - a) / a) * 100.0
                    fmt("CAGR: %.2f%% / year\nAbsolute Return: %.1f%%\nGain: ₹%,.0f", cagr, absPct, b - a)
                }
                "calc_profit_margin_markup" -> {
                    val profit = b - a
                    val margin = if (b != 0.0) (profit / b) * 100.0 else 0.0
                    val markup = if (a != 0.0) (profit / a) * 100.0 else 0.0
                    fmt("Profit: ₹%,.2f\nGross Margin: %.2f%%\nMarkup: %.2f%%", profit, margin, markup)
                }
                "calc_discount_sale_price" -> {
                    val discounted = a * (1.0 - b / 100.0)
                    val taxed = discounted * (1.0 + c / 100.0)
                    fmt("Marked: ₹%,.2f\nDiscount Saved: ₹%,.2f\nAfter Discount: ₹%,.2f\nFinal Incl. %.1f%% Tax: ₹%,.2f", a, a - discounted, discounted, c, taxed)
                }
                "calc_break_even_units" -> {
                    val contrib = b - c
                    require(contrib > 0) { "Selling Price must exceed Variable Cost" }
                    val units = a / contrib
                    fmt("Contribution / Unit: ₹%,.2f\nBreak-Even Volume: %.0f units\nBreak-Even Revenue: ₹%,.0f", contrib, kotlin.math.ceil(units), kotlin.math.ceil(units) * b)
                }
                "calc_fuel_trip_cost" -> {
                    val mileage = max(0.1, b)
                    val liters = a / mileage
                    val cost = liters * c
                    fmt("Fuel Required: %.2f Liters\nTotal Fuel Cost: ₹%,.0f\nCost / km: ₹%.2f\n2-Rider Split: ₹%,.0f each", liters, cost, cost / max(1.0, a), cost / 2.0)
                }
                "calc_electricity_bill_kwh" -> {
                    val kwhDay = (a * b) / 1000.0
                    val kwhMonth = kwhDay * 30.0
                    fmt("Daily Usage: %.2f kWh (₹%.2f)\nMonthly (30d): %.1f kWh\nEstimated Bill: ₹%,.0f", kwhDay, kwhDay * c, kwhMonth, kwhMonth * c)
                }
                "calc_hourly_freelance_rate" -> {
                    val workWeeks = (52.0 - c.coerceIn(0.0, 26.0)).coerceAtLeast(1.0)
                    val hrsYr = workWeeks * max(1.0, b)
                    val rate = a / hrsYr
                    fmt("Billable Hours / Year: %.0f hrs\nHourly Rate: ₹%,.0f / hr\nDaily (8h) Day Rate: ₹%,.0f", hrsYr, rate, rate * 8.0)
                }
                "calc_bmr_tdee_calories" -> {
                    val bmr = 10.0 * a + 6.25 * b - 5.0 * c + if (!altMode) 5.0 else -161.0
                    fmt("Basal BMR: %.0f kcal/day\nSedentary (×1.2): %.0f kcal\nModerate Active (×1.55): %.0f kcal\nFat Loss Target (-400): %.0f kcal", bmr, bmr * 1.2, bmr * 1.55, max(1200.0, bmr * 1.55 - 400))
                }
                "calc_daily_water_intake" -> {
                    val liters = (a * 0.033) + (b / 30.0) * 0.35
                    val glasses = (liters / 0.25).roundToInt()
                    fmt("Daily Target: %.2f Liters\nStandard Glasses (250ml): %d glasses", liters, glasses)
                }
                "calc_ideal_weight_range" -> {
                    val m = max(0.5, b / 100.0)
                    val minW = 18.5 * m * m
                    val maxW = 24.9 * m * m
                    val inches = b / 2.54
                    val devine = (if (!altMode) 50.0 else 45.5) + 2.3 * max(0.0, inches - 60.0)
                    fmt("Healthy BMI Band: %.1f – %.1f kg\nDevine Ideal: %.1f kg", minW, maxW, devine)
                }
                "calc_body_fat_navy_est" -> {
                    val diff = max(1.0, b - c)
                    val bf = 495.0 / (1.0324 - 0.19077 * log10(diff) + 0.15456 * log10(max(50.0, a))) - 450.0
                    fmt("Estimated Body Fat: %.1f%%\nLean Body Mass Ratio: %.1f%%", bf.coerceIn(3.0, 60.0), (100.0 - bf).coerceIn(40.0, 97.0))
                }
                "calc_sleep_cycle_bedtime" -> {
                    val baseMin = (a.roundToInt().coerceIn(0, 23) * 60) + b.roundToInt().coerceIn(0, 59) + 15
                    fun fmtTime(totalMin: Int): String {
                        val m = ((totalMin % 1440) + 1440) % 1440
                        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
                    }
                    "Includes 15m fall-asleep buffer:\n• 4 Cycles (6h 00m): ${fmtTime(baseMin + 360)}\n• 5 Cycles (7h 30m · Ideal): ${fmtTime(baseMin + 450)}\n• 6 Cycles (9h 00m · Deep): ${fmtTime(baseMin + 540)}"
                }
                "calc_pace_speed_running" -> {
                    val dist = max(0.1, a)
                    val paceKm = b / dist
                    val speed = dist / (max(0.1, b) / 60.0)
                    fmt("Pace: %d:%02d min/km\nSpeed: %.2f km/h\nEst. 5K Time: %.0f min\nEst. 10K Time: %.0f min", paceKm.toInt(), ((paceKm - paceKm.toInt()) * 60).roundToInt(), speed, paceKm * 5.0, paceKm * 10.0)
                }
                "calc_gpa_cgpa_percent" -> {
                    val scale = if (b == 4.0) 4.0 else 10.0
                    if (!altMode) {
                        val pct = if (scale == 10.0) a * 9.5 else (a / 4.0) * 100.0
                        fmt("CGPA %.2f / %.0f\nCBSE/Std Percentage: %.1f%%\nDirect Scale %%: %.1f%%", a, scale, pct, (a / scale) * 100.0)
                    } else {
                        val cgpa = if (scale == 10.0) a / 9.5 else (a / 100.0) * 4.0
                        fmt("%.1f%% → %.2f CGPA (on %.0f-pt scale)", a, cgpa, scale)
                    }
                }
                "calc_attendance_bunk_safe" -> {
                    val att = max(0, a.roundToInt())
                    val tot = max(1, b.roundToInt())
                    val req = c.coerceIn(1.0, 99.0) / 100.0
                    val curPct = (att.toDouble() / tot) * 100.0
                    if (att.toDouble() / tot >= req) {
                        val safeSkips = kotlin.math.floor((att / req) - tot).toInt().coerceAtLeast(0)
                        fmt("Current: %.1f%% (%d / %d)\nSAFE! You can miss up to %d more class(es) and stay >= %.0f%%.", curPct, att, tot, safeSkips, req * 100)
                    } else {
                        val need = kotlin.math.ceil((req * tot - att) / (1.0 - req)).toInt().coerceAtLeast(0)
                        fmt("Current: %.1f%% (%d / %d)\nAttend %d consecutive class(es) to reach %.0f%%.", curPct, att, tot, need, req * 100)
                    }
                }
                "calc_countdown_days_left" -> {
                    val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val target = df.parse(v1.trim()) ?: Date()
                    val diffDays = ((target.time - System.currentTimeMillis()) / 86_400_000L)
                    val studyHrs = max(0L, diffDays) * max(0.0, b)
                    "Target Date: ${v1.trim()}\nDays Remaining: $diffDays days (${diffDays / 7} weeks)\nStudy Budget (@ ${b}h/d): ${studyHrs.roundToInt()} hrs"
                }
                "calc_area_paint_tiles" -> {
                    val floorSqft = max(0.0, a * b)
                    val wallSqft = 2.0 * (a + b) * max(1.0, c)
                    val liters2Coats = (wallSqft * 2.0) / 120.0
                    val tiles2x2 = kotlin.math.ceil((floorSqft * 1.10) / 4.0).toInt()
                    fmt("Floor Area: %.1f sq.ft\nWall Area: %.1f sq.ft\nPaint (2 Coats): %.1f Liters\n2×2 ft Tiles (+10%% waste): %d tiles", floorSqft, wallSqft, liters2Coats, tiles2x2)
                }
                "calc_ohms_law_power" -> {
                    val r = max(0.001, b)
                    val cur = a / r
                    val watts = a * cur
                    fmt("Voltage (V): %.2f V\nResistance (R): %.2f Ω\nCurrent (I): %.4f A (%.1f mA)\nPower (P): %.3f W", a, r, cur, cur * 1000.0, watts)
                }
                "calc_resistor_color_bands" -> {
                    val digits = Regex("\\d").findAll(v1).map { it.value.toInt().coerceIn(0, 9) }.toList()
                    val d1 = digits.getOrElse(0) { 1 }
                    val d2 = digits.getOrElse(1) { 0 }
                    val multPow = b.roundToInt().coerceIn(0, 7)
                    val ohms = ((d1 * 10 + d2) * 10.0.pow(multPow))
                    val human = when {
                        ohms >= 1_000_000 -> fmt("%.2f MΩ", ohms / 1_000_000.0)
                        ohms >= 1_000 -> fmt("%.2f kΩ", ohms / 1_000.0)
                        else -> fmt("%.0f Ω", ohms)
                    }
                    "Resistance: $human (±${c.roundToInt()}%)\nRaw Value: ${ohms.toLong()} Ohms"
                }
                "calc_quadratic_roots_solver" -> {
                    require(a != 0.0) { "Coefficient 'a' must be non-zero" }
                    val disc = b * b - 4.0 * a * c
                    val vx = -b / (2.0 * a)
                    val vy = a * vx * vx + b * vx + c
                    val roots = when {
                        disc > 0 -> fmt("x₁ = %.4f\nx₂ = %.4f", (-b + sqrt(disc)) / (2 * a), (-b - sqrt(disc)) / (2 * a))
                        disc == 0.0 -> fmt("Double Root: x = %.4f", vx)
                        else -> fmt("x = %.3f ± %.3fi", vx, sqrt(-disc) / (2 * a))
                    }
                    fmt("Discriminant Δ = %.2f\n%s\nVertex: (%.2f, %.2f)", disc, roots, vx, vy)
                }
                "calc_prime_factors_gcd_lcm" -> {
                    val x = max(1L, abs(a.roundToLong()))
                    val y = max(1L, abs(b.roundToLong()))
                    fun factor(nIn: Long): String {
                        var n = nIn; var d = 2L; val out = mutableListOf<Long>()
                        while (d * d <= n) { while (n % d == 0L) { out.add(d); n /= d }; d++ }
                        if (n > 1L) out.add(n)
                        return out.joinToString(" × ").ifEmpty { "1" }
                    }
                    fun gcd(p: Long, q: Long): Long = if (q == 0L) p else gcd(q, p % q)
                    val g = gcd(x, y)
                    val lcm = (x / g) * y
                    "GCD($x, $y) = $g\nLCM($x, $y) = $lcm\nFactors($x) = ${factor(x)}\nFactors($y) = ${factor(y)}"
                }
                "calc_triangle_area_hyp" -> {
                    if (v3.trim().isBlank() || c <= 0.0) {
                        val hyp = sqrt(a * a + b * b)
                        fmt("Right Triangle:\nHypotenuse: %.3f\nArea: %.3f\nPerimeter: %.3f", hyp, 0.5 * a * b, a + b + hyp)
                    } else {
                        val s = (a + b + c) / 2.0
                        val inside = s * (s - a) * (s - b) * (s - c)
                        require(inside > 0) { "Sides do not form a valid triangle" }
                        fmt("Heron's Area: %.3f\nPerimeter: %.3f\nSemi-perimeter: %.3f", sqrt(inside), a + b + c, s)
                    }
                }
                "calc_circle_sphere_geom" -> {
                    val r = max(0.0, a)
                    val circ = 2 * PI * r
                    val area = PI * r * r
                    val sphereVol = (4.0 / 3.0) * PI * r * r * r
                    val cylVol = area * max(0.0, b)
                    fmt("Circle Circumference: %.3f\nCircle Area: %.3f\nSphere Volume: %.3f\nCylinder Vol (h=%.1f): %.3f", circ, area, sphereVol, b, cylVol)
                }
                "calc_temp_c_f_k_conv" -> {
                    val unit = v2.trim().uppercase(Locale.US)
                    val celsius = when (unit) {
                        "F" -> (a - 32.0) * 5.0 / 9.0
                        "K" -> a - 273.15
                        else -> a
                    }
                    fmt("%.2f °C\n%.2f °F\n%.2f K", celsius, celsius * 9.0 / 5.0 + 32.0, celsius + 273.15)
                }
                "calc_length_metric_imp" -> {
                    val m = a * (if (b > 0) b else 1.0)
                    fmt("%.2f m  =  %.1f cm\n=  %.4f km\n=  %.2f inches\n=  %.3f feet\n=  %.4f miles", m, m * 100.0, m / 1000.0, m * 39.3701, m * 3.28084, m / 1609.344)
                }
                "calc_weight_mass_conv" -> {
                    val kg = a * (if (b > 0) b else 1.0)
                    fmt("%.3f kg  =  %,.0f grams\n=  %.3f lbs (pounds)\n=  %.2f oz (ounces)", kg, kg * 1000.0, kg * 2.20462, kg * 35.274)
                }
                "calc_data_storage_tb_gb" -> {
                    val mb = a * 1024.0
                    val sec = (a * 8000.0) / max(0.1, b)
                    fmt("%.2f GB = %.0f MB = %.4f TB\nTransfer @ %.0f Mbps: %dm %02ds", a, mb, a / 1024.0, b, (sec / 60).toInt(), (sec % 60).roundToInt())
                }
                "calc_speed_knots_mach" -> {
                    val kmh = a
                    val etaHr = if (kmh > 0) b / kmh else 0.0
                    fmt("%.1f km/h  =  %.2f mph\n=  %.2f m/s\n=  %.2f knots  (Mach %.3f)\nETA for %.0f km: %.2f hrs", kmh, kmh * 0.621371, kmh / 3.6, kmh / 1.852, kmh / 1234.8, b, etaHr)
                }
                "calc_pressure_bar_psi" -> {
                    val psi = if (v2.trim().equals("BAR", true)) a * 14.5038 else a
                    fmt("%.2f PSI\n%.3f bar\n%.2f kPa\n%.3f atm", psi, psi / 14.5038, psi * 6.89476, psi / 14.6959)
                }
                "calc_cooking_cup_ml_grams" -> {
                    val cups = a * (if (b > 0) b else 1.0)
                    val ml = cups * 240.0
                    fmt("%.2f US Cups\n= %.0f ml\n= %.1f Tablespoons\n≈ %.0f g (Water/Milk) · %.0f g (Flour)", cups, ml, ml / 15.0, ml, ml * 0.53)
                }
                "calc_probability_npr_ncr" -> {
                    val n = a.roundToInt().coerceIn(0, 20)
                    val r = b.roundToInt().coerceIn(0, n)
                    fun fact(k: Int): Long { var p = 1L; for (i in 2..k) p *= i; return p }
                    val npr = fact(n) / fact(n - r)
                    val ncr = npr / fact(r)
                    "n = $n, r = $r\n$n! = ${fact(n)}\nnPr = $npr\nnCr = $ncr"
                }
                else -> "Ready"
            }
        }.getOrElse { e -> "Input error: ${e.message ?: "Check values"}" }
    }

    private fun Double.roundToLong(): Long = kotlin.math.round(this).toLong()
    private fun fmt(pattern: String, vararg args: Any?): String = String.format(Locale.US, pattern, *args)
}
