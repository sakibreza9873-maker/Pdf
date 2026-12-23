package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.DailyUtilityMathEngine
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

@Composable
fun DailyExtendedToolsScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        GlassmorphicTopBar(
            title = tool.name,
            subtitle = tool.description,
            onBack = {
                haptics.performLightTick()
                onBack()
            },
            isFavorite = isFavorite,
            onToggleFavorite = {
                haptics.performLightTick()
                onToggleFavorite()
            },
            favoriteButtonTestTag = "daily_ext_favorite_btn",
            bottomContent = {
                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE, isHindi = false)
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tool.id) {
                "sip_compound_calculator" -> SipAndEmiPane(onCopy = { copyTextToClipboard(context, tool.name, it) })
                "age_date_diff_calculator" -> AgeDateDiffPane(onCopy = { copyTextToClipboard(context, tool.name, it) })
                "bmi_health_calculator" -> BmiHealthPane()
                "percentage_split_tip_calc" -> GstAndBillSplitPane(onCopy = { copyTextToClipboard(context, tool.name, it) })
                "stopwatch_lap_timer" -> StopwatchLapPane(onCopy = { copyTextToClipboard(context, tool.name, it) })
                "random_picker_dice_spinner" -> RandomPickerDicePane()
                "breathing_box_timer" -> BoxBreathingPane()
                "unit_price_value_comparator" -> UnitPriceComparePane()
                "scientific_constants_ref" -> ScientificConstantsPane(onCopy = { copyTextToClipboard(context, tool.name, it) })
                "morse_code_translator" -> MorseCodePane(onCopy = { copyTextToClipboard(context, tool.name, it) })
                else -> Text("Tool ready locally.", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SipAndEmiPane(onCopy: (String) -> Unit) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = SIP, 1 = Loan EMI
    var amountText by rememberSaveable { mutableStateOf("5000") }
    var ratePct by rememberSaveable { mutableFloatStateOf(12f) }
    var years by rememberSaveable { mutableIntStateOf(10) }

    val amountVal = amountText.toDoubleOrNull() ?: 0.0
    val result = remember(mode, amountVal, ratePct, years) {
        if (mode == 0) {
            DailyUtilityMathEngine.calculateSip(amountVal, ratePct.toDouble(), years)
        } else {
            DailyUtilityMathEngine.calculateLoanEmi(amountVal.coerceAtLeast(1000.0), ratePct.toDouble(), years)
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = mode == 0,
            onClick = {
                mode = 0
                if ((amountText.toDoubleOrNull() ?: 0.0) > 200_000) amountText = "5000"
            },
            label = { Text("Mutual Fund SIP") },
            modifier = Modifier.testTag("sip_mode_chip"),
        )
        FilterChip(
            selected = mode == 1,
            onClick = {
                mode = 1
                if ((amountText.toDoubleOrNull() ?: 0.0) < 50_000) amountText = "500000"
            },
            label = { Text("Loan EMI") },
            modifier = Modifier.testTag("emi_mode_chip"),
        )
    }

    OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
        label = { Text(if (mode == 0) "Monthly SIP Investment (₹)" else "Loan Principal Amount (₹)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("sip_amount_input"),
    )

    Text("Annual Rate: ${String.format(Locale.US, "%.1f", ratePct)}%", style = MaterialTheme.typography.titleSmall)
    Slider(value = ratePct, onValueChange = { ratePct = it }, valueRange = 1f..24f)

    Text("Tenure: $years Year(s) (${years * 12} Months)", style = MaterialTheme.typography.titleSmall)
    Slider(value = years.toFloat(), onValueChange = { years = it.toInt().coerceIn(1, 35) }, valueRange = 1f..35f)

    val summary = buildString {
        if (mode == 1) appendLine("Monthly EMI: ₹${String.format(Locale.US, "%,.2f", result.monthlyEmi)}")
        appendLine("${if (mode == 0) "Invested Principal" else "Principal Amount"}: ₹${String.format(Locale.US, "%,.2f", result.investedAmount)}")
        appendLine("${if (mode == 0) "Estimated Wealth Gain" else "Total Interest Payable"}: ₹${String.format(Locale.US, "%,.2f", result.totalReturnsOrInterest)}")
        append("${if (mode == 0) "Total Maturity Value" else "Total Repayment"}: ₹${String.format(Locale.US, "%,.2f", result.finalOrTotalPayable)}")
    }
    ResultHighlightCard(title = if (mode == 0) "SIP WEALTH PROJECTION" else "LOAN EMI BREAKDOWN", body = summary, onCopy = { onCopy(summary) })
}

@Composable
private fun AgeDateDiffPane(onCopy: (String) -> Unit) {
    var yearStr by rememberSaveable { mutableStateOf("2000") }
    var monthStr by rememberSaveable { mutableStateOf("8") }
    var dayStr by rememberSaveable { mutableStateOf("15") }
    var useCustomEnd by rememberSaveable { mutableStateOf(false) }
    var endYearStr by rememberSaveable { mutableStateOf(LocalDate.now().year.toString()) }
    var endMonthStr by rememberSaveable { mutableStateOf(LocalDate.now().monthValue.toString()) }
    var endDayStr by rememberSaveable { mutableStateOf(LocalDate.now().dayOfMonth.toString()) }

    val startDate = remember(yearStr, monthStr, dayStr) {
        runCatching {
            LocalDate.of(yearStr.toInt().coerceIn(1900, 2100), monthStr.toInt().coerceIn(1, 12), dayStr.toInt().coerceIn(1, 28))
        }.getOrNull() ?: LocalDate.of(2000, 8, 15)
    }
    val endDate = remember(useCustomEnd, endYearStr, endMonthStr, endDayStr) {
        if (!useCustomEnd) LocalDate.now() else runCatching {
            LocalDate.of(endYearStr.toInt().coerceIn(1900, 2100), endMonthStr.toInt().coerceIn(1, 12), endDayStr.toInt().coerceIn(1, 28))
        }.getOrNull() ?: LocalDate.now()
    }
    val report = remember(startDate, endDate) { DailyUtilityMathEngine.computeAgeAndDateDiff(startDate, endDate) }

    Text("Birth / Start Date", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = dayStr, onValueChange = { dayStr = it.filter(Char::isDigit).take(2) }, label = { Text("DD") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = monthStr, onValueChange = { monthStr = it.filter(Char::isDigit).take(2) }, label = { Text("MM") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = yearStr, onValueChange = { yearStr = it.filter(Char::isDigit).take(4) }, label = { Text("YYYY") }, modifier = Modifier.weight(1.4f), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !useCustomEnd, onClick = { useCustomEnd = false }, label = { Text("Compare to Today") })
        FilterChip(selected = useCustomEnd, onClick = { useCustomEnd = true }, label = { Text("Custom End Date") })
    }
    if (useCustomEnd) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = endDayStr, onValueChange = { endDayStr = it.filter(Char::isDigit).take(2) }, label = { Text("DD") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = endMonthStr, onValueChange = { endMonthStr = it.filter(Char::isDigit).take(2) }, label = { Text("MM") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = endYearStr, onValueChange = { endYearStr = it.filter(Char::isDigit).take(4) }, label = { Text("YYYY") }, modifier = Modifier.weight(1.4f), singleLine = true)
        }
    }
    val txt = buildString {
        appendLine("${report.years} Years, ${report.months} Months, ${report.days} Days")
        appendLine("Total Days: ${report.totalDays} days (${report.totalWeeks} weeks)")
        append("Next Birthday / Anniversary: in ${report.nextBirthdayDays} day(s)")
    }
    ResultHighlightCard(title = "EXACT AGE & DIFFERENCE", body = txt, onCopy = { onCopy(txt) })
}

@Composable
private fun BmiHealthPane() {
    var weightKg by rememberSaveable { mutableFloatStateOf(68f) }
    var heightCm by rememberSaveable { mutableFloatStateOf(172f) }
    var ageYears by rememberSaveable { mutableIntStateOf(26) }

    val report = remember(weightKg, heightCm, ageYears) {
        DailyUtilityMathEngine.calculateBmiAndHealth(weightKg.toDouble(), heightCm.toDouble(), ageYears)
    }

    Text("Weight: ${weightKg.toInt()} kg", style = MaterialTheme.typography.titleSmall)
    Slider(value = weightKg, onValueChange = { weightKg = it }, valueRange = 30f..160f)

    Text("Height: ${heightCm.toInt()} cm", style = MaterialTheme.typography.titleSmall)
    Slider(value = heightCm, onValueChange = { heightCm = it }, valueRange = 120f..220f)

    Text("Age: $ageYears years", style = MaterialTheme.typography.titleSmall)
    Slider(value = ageYears.toFloat(), onValueChange = { ageYears = it.toInt().coerceIn(10, 90) }, valueRange = 10f..90f)

    val normFraction = ((report.bmi - 12.0) / 26.0).toFloat().coerceIn(0.05f, 1f)
    LinearProgressIndicator(progress = { normFraction }, modifier = Modifier.fillMaxWidth().height(10.dp))

    val txt = buildString {
        appendLine("BMI Score: ${String.format(Locale.US, "%.1f", report.bmi)} (${report.category})")
        appendLine("Ideal Healthy Weight: ${String.format(Locale.US, "%.1f", report.healthyWeightMinKg)} – ${String.format(Locale.US, "%.1f", report.healthyWeightMaxKg)} kg")
        appendLine("Est. Maintenance Calories: ~${report.dailyCaloriesEstimate} kcal/day")
        append("Recommended Daily Water: ${String.format(Locale.US, "%.1f", report.waterLiters)} L")
    }
    ResultHighlightCard(title = "BMI & HEALTH METRICS", body = txt, onCopy = null)
}

@Composable
private fun GstAndBillSplitPane(onCopy: (String) -> Unit) {
    var baseAmt by rememberSaveable { mutableStateOf("1000") }
    var gstPct by rememberSaveable { mutableFloatStateOf(18f) }
    var tipPct by rememberSaveable { mutableFloatStateOf(0f) }
    var splitCount by rememberSaveable { mutableIntStateOf(1) }
    var gstInclusive by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(
        value = baseAmt,
        onValueChange = { baseAmt = it.filter { ch -> ch.isDigit() || ch == '.' } },
        label = { Text("Bill / Product Amount (₹)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !gstInclusive, onClick = { gstInclusive = false }, label = { Text("+ Add GST") })
        FilterChip(selected = gstInclusive, onClick = { gstInclusive = true }, label = { Text("GST Inclusive") })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0f, 5f, 12f, 18f, 28f).forEach { slab ->
            FilterChip(selected = gstPct == slab, onClick = { gstPct = slab }, label = { Text("${slab.toInt()}%") })
        }
    }
    Text("Tip / Discount Adjustment: ${tipPct.toInt()}% • Split People: $splitCount", style = MaterialTheme.typography.labelMedium)
    Slider(value = tipPct, onValueChange = { tipPct = it }, valueRange = 0f..30f)
    Slider(value = splitCount.toFloat(), onValueChange = { splitCount = it.toInt().coerceIn(1, 15) }, valueRange = 1f..15f)

    val report = remember(baseAmt, gstPct, tipPct, splitCount, gstInclusive) {
        DailyUtilityMathEngine.calculateGstAndTip(
            baseAmount = baseAmt.toDoubleOrNull() ?: 0.0,
            gstPercent = gstPct.toDouble(),
            tipPercent = tipPct.toDouble(),
            splitPeople = splitCount,
            gstInclusive = gstInclusive,
        )
    }
    ResultHighlightCard(title = "INVOICE & SPLIT SUMMARY", body = report, onCopy = { onCopy(report) })
}

@Composable
private fun StopwatchLapPane(onCopy: (String) -> Unit) {
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var anchorTimeMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }

    LaunchedEffect(running) {
        if (running) {
            anchorTimeMs = System.currentTimeMillis() - elapsedMs
            while (isActive && running) {
                elapsedMs = System.currentTimeMillis() - anchorTimeMs
                delay(32L)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = StudioGlass.cardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = DailyUtilityMathEngine.formatStopwatchMs(elapsedMs),
            fontSize = 44.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { running = !running },
            modifier = Modifier.weight(1f).testTag("stopwatch_toggle_btn"),
        ) {
            Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (running) "Pause" else "Start")
        }
        OutlinedButton(
            onClick = {
                val lapTime = DailyUtilityMathEngine.formatStopwatchMs(elapsedMs)
                laps.add(0, "Lap ${laps.size + 1} · $lapTime")
            },
            enabled = elapsedMs > 0L,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.Flag, null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Lap")
        }
        OutlinedButton(
            onClick = {
                running = false
                elapsedMs = 0L
                laps.clear()
            },
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
        }
    }

    if (laps.isNotEmpty()) {
        val summary = laps.joinToString("\n")
        ResultHighlightCard(title = "RECORDED LAPS (${laps.size})", body = summary, onCopy = { onCopy(summary) })
    }
}

@Composable
private fun RandomPickerDicePane() {
    var optionsText by rememberSaveable { mutableStateOf("Tea, Coffee, Fresh Juice, Green Tea, Matcha") }
    var outcome by rememberSaveable { mutableStateOf("Tap an action below to roll or pick!") }

    OutlinedTextField(
        value = optionsText,
        onValueChange = { optionsText = it },
        label = { Text("Custom Choices (comma or newline separated)") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { outcome = "Selected Choice: ${DailyUtilityMathEngine.pickRandomItem(optionsText)}" },
            modifier = Modifier.weight(1f).testTag("random_pick_btn"),
        ) {
            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pick Item")
        }
        OutlinedButton(
            onClick = {
                val d1 = Random.nextInt(1, 7)
                val d2 = Random.nextInt(1, 7)
                outcome = "Dice Roll: [$d1] + [$d2] = ${d1 + d2}"
            },
            modifier = Modifier.weight(1f),
        ) {
            Text("Roll 2 Dice")
        }
        OutlinedButton(
            onClick = {
                outcome = if (Random.nextBoolean()) "Coin Flip: HEADS" else "Coin Flip: TAILS"
            },
        ) {
            Text("Coin")
        }
    }

    ResultHighlightCard(title = "RANDOM RESULT", body = outcome, onCopy = null)
}

@Composable
private fun BoxBreathingPane() {
    var running by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secLeft by remember { mutableIntStateOf(4) }
    var completedCycles by remember { mutableIntStateOf(0) }

    val phases = listOf("Inhale Slowly", "Hold Breath", "Exhale Calmly", "Hold Empty")

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (isActive && running) {
            delay(1000L)
            if (secLeft > 1) {
                secLeft--
            } else {
                secLeft = 4
                val next = (phaseIndex + 1) % 4
                if (next == 0) completedCycles++
                phaseIndex = next
            }
        }
    }

    val targetScale = when (phaseIndex) {
        0 -> 1.18f
        1 -> 1.18f
        2 -> 0.72f
        else -> 0.72f
    }
    val circleScale by animateFloatAsState(targetValue = if (running) targetScale else 0.9f, animationSpec = tween(900), label = "breath_scale")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = StudioGlass.cardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(150.dp)
                    .scale(circleScale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Text(
                    text = if (running) "$secLeft" else "Ready",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = if (running) "${phases[phaseIndex]} (${secLeft}s)" else "4-4-4-4 Calm Focus Pattern",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text("Completed Cycles: $completedCycles", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    Button(
        onClick = {
            if (running) {
                running = false
            } else {
                phaseIndex = 0
                secLeft = 4
                running = true
            }
        },
        modifier = Modifier.fillMaxWidth().testTag("box_breathing_toggle_btn"),
    ) {
        Text(if (running) "Pause Breathing Session" else "Start Guided 4-4-4-4 Session")
    }
}

@Composable
private fun UnitPriceComparePane() {
    var priceA by rememberSaveable { mutableStateOf("180") }
    var qtyA by rememberSaveable { mutableStateOf("500") }
    var priceB by rememberSaveable { mutableStateOf("320") }
    var qtyB by rememberSaveable { mutableStateOf("1000") }

    Text("Pack A (e.g., Price ₹ & Grams/Units)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = priceA, onValueChange = { priceA = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Price A (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = qtyA, onValueChange = { qtyA = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Qty / Grams A") }, modifier = Modifier.weight(1f), singleLine = true)
    }

    Text("Pack B (e.g., Price ₹ & Grams/Units)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = priceB, onValueChange = { priceB = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Price B (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = qtyB, onValueChange = { qtyB = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Qty / Grams B") }, modifier = Modifier.weight(1f), singleLine = true)
    }

    val cmp = remember(priceA, qtyA, priceB, qtyB) {
        DailyUtilityMathEngine.compareUnitPrices(
            priceA = priceA.toDoubleOrNull() ?: 0.0,
            qtyA = qtyA.toDoubleOrNull() ?: 1.0,
            priceB = priceB.toDoubleOrNull() ?: 0.0,
            qtyB = qtyB.toDoubleOrNull() ?: 1.0,
        )
    }
    val txt = buildString {
        appendLine("Verdict: ${cmp.betterChoice} (${String.format(Locale.US, "%.1f", cmp.savingsPercent)}% cheaper/unit)")
        appendLine("Pack A Cost / Unit: ₹${String.format(Locale.US, "%.3f", cmp.unitPriceA)}")
        append("Pack B Cost / Unit: ₹${String.format(Locale.US, "%.3f", cmp.unitPriceB)}")
    }
    ResultHighlightCard(title = "BEST VALUE COMPARISON", body = txt, onCopy = null)
}

@Composable
private fun ScientificConstantsPane(onCopy: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text("Filter Constants (e.g. Gravity, Planck, Pi)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        DailyUtilityMathEngine.scientificConstants.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.symbol.lowercase().contains(q) || it.unit.lowercase().contains(q)
        }
    }
    filtered.forEach { entry ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = StudioGlass.cardBorder(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${entry.symbol} · ${entry.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${entry.value} ${entry.unit}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
                OutlinedButton(onClick = { onCopy("${entry.symbol} = ${entry.value} ${entry.unit}") }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy constant", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MorseCodePane(onCopy: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Text -> Morse, 1 = Morse -> Text
    var input by rememberSaveable { mutableStateOf("SOS FASYNQ PRO") }
    var isPlaying by remember { mutableStateOf(false) }

    val output = remember(mode, input) {
        if (mode == 0) DailyUtilityMathEngine.textToMorse(input) else DailyUtilityMathEngine.morseToText(input)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Text → Morse") })
        FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Morse → Text") })
    }

    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        label = { Text(if (mode == 0) "Plain Text (A-Z, 0-9)" else "Morse Code (. - separated by space / slash)") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
    )

    val morseToPlay = if (mode == 0) output else input
    Button(
        onClick = {
            if (isPlaying || morseToPlay.isBlank()) return@Button
            isPlaying = true
            scope.launch {
                val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull()
                try {
                    for (ch in morseToPlay.take(64)) {
                        when (ch) {
                            '.' -> {
                                tone?.startTone(ToneGenerator.TONE_DTMF_1, 90)
                                delay(140L)
                            }
                            '-' -> {
                                tone?.startTone(ToneGenerator.TONE_DTMF_1, 240)
                                delay(290L)
                            }
                            '/' -> delay(260L)
                            ' ' -> delay(140L)
                        }
                    }
                } catch (_: Throwable) {
                    Toast.makeText(context, "Audio playback unavailable", Toast.LENGTH_SHORT).show()
                } finally {
                    tone?.release()
                    isPlaying = false
                }
            }
        },
        enabled = !isPlaying,
        modifier = Modifier.fillMaxWidth().testTag("morse_play_tone_btn"),
    ) {
        Icon(Icons.Rounded.VolumeUp, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (isPlaying) "Playing Morse Tone…" else "Play Audible Morse Beeps")
    }

    ResultHighlightCard(title = "MORSE OUTPUT", body = output.ifBlank { "Type text above..." }, onCopy = { onCopy(output) })
}

@Composable
private fun ResultHighlightCard(title: String, body: String, onCopy: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("daily_ext_result_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                if (onCopy != null) {
                    OutlinedButton(onClick = onCopy) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                }
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}
