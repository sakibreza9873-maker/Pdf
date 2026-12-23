package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val PREFS_DAILY_UTILS = "fasynq_daily_utilities"

private data class HabitItem(val id: Long, val title: String, val doneToday: Boolean, val streak: Int)
private data class BudgetItem(val id: Long, val title: String, val amountInr: Double, val isIncome: Boolean, val category: String)
private data class FlashcardItem(val id: Long, val front: String, val back: String)

@Composable
fun DailyProductivityToolsScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_DAILY_UTILS, Context.MODE_PRIVATE) }
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    var showFullPreview by rememberSaveable { mutableStateOf(false) }

    // 1. Pomodoro state
    var pomoModeMin by rememberSaveable(tool.id) { mutableIntStateOf(25) }
    var pomoRemainingSec by rememberSaveable(tool.id) { mutableIntStateOf(25 * 60) }
    var pomoRunning by rememberSaveable(tool.id) { mutableStateOf(false) }
    var pomoSessionsDone by rememberSaveable(tool.id) { mutableIntStateOf(prefs.getInt("pomo_done", 0)) }
    var pomoTaskTitle by rememberSaveable(tool.id) { mutableStateOf("Deep Work Sprint") }

    LaunchedEffect(pomoRunning) {
        while (isActive && pomoRunning) {
            delay(1000L)
            if (pomoRemainingSec > 0) {
                pomoRemainingSec -= 1
            } else {
                pomoRunning = false
                if (pomoModeMin >= 20) {
                    pomoSessionsDone += 1
                    prefs.edit().putInt("pomo_done", pomoSessionsDone).apply()
                }
                Toast.makeText(context, "Session complete!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 2. Habit Tracker state
    val habits = remember { mutableStateListOf<HabitItem>().apply { addAll(loadHabits(prefs)) } }
    var newHabitTitle by remember { mutableStateOf("") }

    // 3. Expense & Budget Logger state
    val expenses = remember { mutableStateListOf<BudgetItem>().apply { addAll(loadExpenses(prefs)) } }
    var budgetTitle by remember { mutableStateOf("") }
    var budgetAmount by remember { mutableStateOf("") }
    var budgetIsIncome by remember { mutableStateOf(false) }

    // 4. Flashcards state
    val cards = remember { mutableStateListOf<FlashcardItem>().apply { addAll(loadFlashcards(prefs)) } }
    var cardIndex by remember { mutableIntStateOf(0) }
    var isCardFlipped by remember { mutableStateOf(false) }
    var newCardFront by remember { mutableStateOf("") }
    var newCardBack by remember { mutableStateOf("") }

    // 5. World Clock state
    var meetingOffsetHours by remember { mutableFloatStateOf(0f) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tool.id) {
        if (tool.id == "world_clock_planner") {
            while (isActive) {
                nowMillis = System.currentTimeMillis()
                delay(10_000L)
            }
        }
    }

    // 6. Scratchpad state
    var scratchText by remember(tool.id) { mutableStateOf(prefs.getString("scratchpad_text", "") ?: "") }

    val fullPreviewSummary = remember(
        tool.id, pomoRemainingSec, pomoSessionsDone, habits.toList(), expenses.toList(),
        cards.toList(), cardIndex, scratchText, nowMillis, meetingOffsetHours,
    ) {
        when (tool.id) {
            "pomodoro_timer" -> "Task: $pomoTaskTitle\nTime Left: ${pomoRemainingSec / 60}m ${pomoRemainingSec % 60}s\nCompleted Focus Sessions: $pomoSessionsDone"
            "habit_tracker" -> habits.joinToString("\n") { "${if (it.doneToday) "[x]" else "[ ]"} ${it.title} (Streak ${it.streak}d)" }
            "expense_budget_logger" -> {
                val inc = expenses.filter { it.isIncome }.sumOf { it.amountInr }
                val exp = expenses.filter { !it.isIncome }.sumOf { it.amountInr }
                "Income: INR ${inc.roundToInt()} | Expense: INR ${exp.roundToInt()} | Balance: INR ${(inc - exp).roundToInt()}\n\n" +
                    expenses.joinToString("\n") { "${if (it.isIncome) "+" else "-"} INR ${it.amountInr.roundToInt()} · ${it.title}" }
            }
            "flashcard_deck_player" -> cards.getOrNull(cardIndex)?.let { "Q: ${it.front}\n\nA: ${it.back}" } ?: "No flashcards"
            "world_clock_planner" -> buildWorldClockReport(nowMillis, meetingOffsetHours.toLong())
            "quick_scratchpad" -> scratchText
            else -> ""
        }
    }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        GlassmorphicTopBar(
            title = tool.name,
            subtitle = tool.description,
            onBack = {
                haptics.performLightTick()
                onBack()
            },
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            bottomContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE, isHindi = false)
                    FullPreviewActionPill(onClick = { showFullPreview = true }, testTag = "daily_tool_full_preview_btn")
                }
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
                "pomodoro_timer" -> {
                    OutlinedTextField(
                        value = pomoTaskTitle,
                        onValueChange = { pomoTaskTitle = it },
                        label = { Text("Active Focus Task") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25 to "25m Focus", 5 to "5m Break", 15 to "15m Rest").forEach { (mins, lbl) ->
                            FilterChip(
                                selected = pomoModeMin == mins,
                                onClick = {
                                    pomoRunning = false
                                    pomoModeMin = mins
                                    pomoRemainingSec = mins * 60
                                },
                                label = { Text(lbl) },
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", pomoRemainingSec / 60, pomoRemainingSec % 60),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            LinearProgressIndicator(
                                progress = { (pomoRemainingSec.toFloat() / (pomoModeMin * 60f)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                            )
                            Text("Completed Focus Sessions: $pomoSessionsDone", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { pomoRunning = !pomoRunning },
                                    modifier = Modifier.weight(1f).testTag("pomodoro_start_pause_btn"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (pomoRunning) "Pause" else "Start")
                                }
                                OutlinedButton(
                                    onClick = {
                                        pomoRunning = false
                                        pomoRemainingSec = pomoModeMin * 60
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }

                "habit_tracker" -> {
                    val doneCount = habits.count { it.doneToday }
                    val ratio = if (habits.isEmpty()) 0f else doneCount.toFloat() / habits.size
                    Text("Today's Completion: $doneCount / ${habits.size} (${(ratio * 100).roundToInt()}%)", fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newHabitTitle,
                            onValueChange = { newHabitTitle = it },
                            label = { Text("New Daily Habit") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        Button(
                            onClick = {
                                if (newHabitTitle.isNotBlank()) {
                                    habits.add(HabitItem(System.currentTimeMillis(), newHabitTitle.trim(), false, 0))
                                    newHabitTitle = ""
                                    saveHabits(prefs, habits)
                                }
                            },
                            modifier = Modifier.testTag("add_habit_btn"),
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Add") }
                    }
                    habits.forEachIndexed { idx, h ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = StudioGlass.cardBorder(),
                            modifier = Modifier.fillMaxWidth().clickable {
                                val nextDone = !h.doneToday
                                val nextStreak = if (nextDone) h.streak + 1 else (h.streak - 1).coerceAtLeast(0)
                                habits[idx] = h.copy(doneToday = nextDone, streak = nextStreak)
                                saveHabits(prefs, habits)
                            },
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (h.doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (h.doneToday) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.title, fontWeight = FontWeight.SemiBold)
                                    Text("Streak: ${h.streak} days", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = {
                                    habits.removeAt(idx)
                                    saveHabits(prefs, habits)
                                }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete Habit") }
                            }
                        }
                    }
                }

                "expense_budget_logger" -> {
                    val incomeTotal = expenses.filter { it.isIncome }.sumOf { it.amountInr }
                    val expenseTotal = expenses.filter { !it.isIncome }.sumOf { it.amountInr }
                    val balance = incomeTotal - expenseTotal
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = StudioGlass.cardBorder(highlighted = true),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column { Text("Income", style = MaterialTheme.typography.labelSmall); Text("₹${incomeTotal.roundToInt()}", fontWeight = FontWeight.Bold, color = Color(0xFF16A34A)) }
                            Column { Text("Expense", style = MaterialTheme.typography.labelSmall); Text("₹${expenseTotal.roundToInt()}", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) }
                            Column { Text("Net Balance", style = MaterialTheme.typography.labelSmall); Text("₹${balance.roundToInt()}", fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !budgetIsIncome, onClick = { budgetIsIncome = false }, label = { Text("Expense (-)") })
                        FilterChip(selected = budgetIsIncome, onClick = { budgetIsIncome = true }, label = { Text("Income (+)") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = budgetTitle, onValueChange = { budgetTitle = it }, label = { Text("Note") }, modifier = Modifier.weight(1.3f), singleLine = true)
                        OutlinedTextField(value = budgetAmount, onValueChange = { budgetAmount = it }, label = { Text("₹ Amount") }, modifier = Modifier.weight(0.9f), singleLine = true)
                    }
                    Button(
                        onClick = {
                            val amt = budgetAmount.toDoubleOrNull()
                            if (budgetTitle.isNotBlank() && amt != null && amt > 0.0) {
                                expenses.add(0, BudgetItem(System.currentTimeMillis(), budgetTitle.trim(), amt, budgetIsIncome, if (budgetIsIncome) "Income" else "General"))
                                budgetTitle = ""
                                budgetAmount = ""
                                saveExpenses(prefs, expenses)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("log_budget_entry_btn"),
                    ) { Text("Log Transaction") }
                    expenses.forEachIndexed { idx, item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = StudioGlass.cardBorder(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold)
                                    Text(item.category, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    text = "${if (item.isIncome) "+" else "-"}₹${item.amountInr.roundToInt()}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isIncome) Color(0xFF16A34A) else Color(0xFFDC2626),
                                )
                                IconButton(onClick = {
                                    expenses.removeAt(idx)
                                    saveExpenses(prefs, expenses)
                                }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete Transaction") }
                            }
                        }
                    }
                }

                "flashcard_deck_player" -> {
                    val activeCard = cards.getOrNull(cardIndex)
                    if (activeCard != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isCardFlipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = StudioGlass.cardBorder(highlighted = true),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 170.dp)
                                .clickable { isCardFlipped = !isCardFlipped }
                                .testTag("flashcard_flip_surface"),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "CARD ${cardIndex + 1} OF ${cards.size} · ${if (isCardFlipped) "ANSWER" else "QUESTION (TAP TO FLIP)"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (isCardFlipped) activeCard.back else activeCard.front,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    isCardFlipped = false
                                    cardIndex = if (cardIndex <= 0) cards.lastIndex else cardIndex - 1
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Prev") }
                            OutlinedButton(
                                onClick = {
                                    cards.shuffle()
                                    cardIndex = 0
                                    isCardFlipped = false
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Shuffle")
                            }
                            Button(
                                onClick = {
                                    isCardFlipped = false
                                    cardIndex = (cardIndex + 1) % cards.size
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Next") }
                        }
                    }
                    OutlinedTextField(value = newCardFront, onValueChange = { newCardFront = it }, label = { Text("Add Question (Front)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = newCardBack, onValueChange = { newCardBack = it }, label = { Text("Add Answer (Back)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            if (newCardFront.isNotBlank() && newCardBack.isNotBlank()) {
                                cards.add(FlashcardItem(System.currentTimeMillis(), newCardFront.trim(), newCardBack.trim()))
                                newCardFront = ""
                                newCardBack = ""
                                saveFlashcards(prefs, cards)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_flashcard_btn"),
                    ) { Text("Add Card to Deck") }
                }

                "world_clock_planner" -> {
                    Text(
                        text = "Meeting Offset: ${if (meetingOffsetHours >= 0) "+" else ""}${meetingOffsetHours.roundToInt()} hours from now",
                        fontWeight = FontWeight.Bold,
                    )
                    Slider(value = meetingOffsetHours, onValueChange = { meetingOffsetHours = it }, valueRange = -12f..12f, steps = 23)
                    val zones = listOf(
                        "India (IST)" to "Asia/Kolkata",
                        "UTC" to "UTC",
                        "London (GMT/BST)" to "Europe/London",
                        "Dubai (GST)" to "Asia/Dubai",
                        "Singapore (SGT)" to "Asia/Singapore",
                        "Tokyo (JST)" to "Asia/Tokyo",
                        "New York (ET)" to "America/New_York",
                        "San Francisco (PT)" to "America/Los_Angeles",
                    )
                    val targetInstant = Instant.ofEpochMilli(nowMillis + meetingOffsetHours.roundToInt() * 3_600_000L)
                    zones.forEach { (label, zoneId) ->
                        val zdt = targetInstant.atZone(ZoneId.of(zoneId))
                        val timeText = DateTimeFormatter.ofPattern("hh:mm a · EEE, dd MMM").format(zdt)
                        val hour = zdt.hour
                        val inWorkHours = hour in 9..19
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (inWorkHours) Color(0xFF16A34A).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(label, fontWeight = FontWeight.Bold)
                                    Text(if (inWorkHours) "Work hours" else "Off-hours", style = MaterialTheme.typography.labelSmall, color = if (inWorkHours) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(timeText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                "quick_scratchpad" -> {
                    val words = remember(scratchText) {
                        scratchText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    }
                    Text("Auto-saved locally · ${scratchText.length} chars · $words words", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = scratchText,
                        onValueChange = {
                            scratchText = it
                            prefs.edit().putString("scratchpad_text", it).apply()
                        },
                        label = { Text("Scratchpad Notes (auto-saves instantly)") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).testTag("scratchpad_input"),
                        maxLines = 16,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(Instant.now().atZone(ZoneId.systemDefault()))
                                scratchText = if (scratchText.isBlank()) "[$stamp] " else "$scratchText\n[$stamp] "
                                prefs.edit().putString("scratchpad_text", scratchText).apply()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("+ Timestamp") }
                        OutlinedButton(
                            onClick = {
                                scratchText = ""
                                prefs.edit().remove("scratchpad_text").apply()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Clear") }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { copyTextToClipboard(context, tool.name, fullPreviewSummary) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        val f = FileExportHelper.createTempFile(context, "fasynq_${tool.id}", "txt")
                        f.writeText(fullPreviewSummary)
                        FileExportHelper.saveFileToDevice(context, f, "text/plain", f.name)
                            .onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
                OutlinedButton(
                    onClick = {
                        val f = FileExportHelper.createTempFile(context, "fasynq_${tool.id}", "txt")
                        f.writeText(fullPreviewSummary)
                        FileExportHelper.shareFile(context, f, "text/plain")
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showFullPreview) {
        FullScreenDevTextPreviewDialog(
            title = tool.name,
            content = fullPreviewSummary,
            onCopy = { copyTextToClipboard(context, tool.name, fullPreviewSummary) },
            onDismiss = { showFullPreview = false },
        )
    }
}

private fun buildWorldClockReport(nowMs: Long, offsetHours: Long): String {
    val instant = Instant.ofEpochMilli(nowMs + offsetHours * 3_600_000L)
    val zones = listOf("IST" to "Asia/Kolkata", "UTC" to "UTC", "London" to "Europe/London", "New York" to "America/New_York", "Tokyo" to "Asia/Tokyo")
    return zones.joinToString("\n") { (lbl, zid) ->
        val fmt = DateTimeFormatter.ofPattern("hh:mm a · EEE dd MMM").format(instant.atZone(ZoneId.of(zid)))
        "$lbl ($zid): $fmt"
    }
}

private fun loadHabits(prefs: android.content.SharedPreferences): List<HabitItem> {
    val raw = prefs.getString("habits_json", null)
    if (raw.isNullOrBlank()) {
        return listOf(
            HabitItem(1L, "Drink 3L Water", false, 2),
            HabitItem(2L, "30m Focused Reading", false, 4),
            HabitItem(3L, "20m Evening Walk", false, 1),
        )
    }
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            HabitItem(o.getLong("id"), o.getString("title"), o.getBoolean("done"), o.getInt("streak"))
        }
    }.getOrDefault(emptyList())
}

private fun saveHabits(prefs: android.content.SharedPreferences, items: List<HabitItem>) {
    val arr = JSONArray()
    items.forEach { h ->
        arr.put(JSONObject().put("id", h.id).put("title", h.title).put("done", h.doneToday).put("streak", h.streak))
    }
    prefs.edit().putString("habits_json", arr.toString()).apply()
}

private fun loadExpenses(prefs: android.content.SharedPreferences): List<BudgetItem> {
    val raw = prefs.getString("expenses_json", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            BudgetItem(o.getLong("id"), o.getString("title"), o.getDouble("amount"), o.getBoolean("inc"), o.optString("cat", "General"))
        }
    }.getOrDefault(emptyList())
}

private fun saveExpenses(prefs: android.content.SharedPreferences, items: List<BudgetItem>) {
    val arr = JSONArray()
    items.forEach { e ->
        arr.put(JSONObject().put("id", e.id).put("title", e.title).put("amount", e.amountInr).put("inc", e.isIncome).put("cat", e.category))
    }
    prefs.edit().putString("expenses_json", arr.toString()).apply()
}

private fun loadFlashcards(prefs: android.content.SharedPreferences): List<FlashcardItem> {
    val raw = prefs.getString("flashcards_json", null)
    if (raw.isNullOrBlank()) {
        return listOf(
            FlashcardItem(1L, "What HTTP status means Too Many Requests?", "429 Too Many Requests"),
            FlashcardItem(2L, "How many usable host IPs are in a /24 IPv4 subnet?", "254 usable host addresses (256 total minus network & broadcast)."),
            FlashcardItem(3L, "What does JWT stand for?", "JSON Web Token (Header.Payload.Signature)"),
        )
    }
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            FlashcardItem(o.getLong("id"), o.getString("front"), o.getString("back"))
        }
    }.getOrDefault(emptyList())
}

private fun saveFlashcards(prefs: android.content.SharedPreferences, items: List<FlashcardItem>) {
    val arr = JSONArray()
    items.forEach { c ->
        arr.put(JSONObject().put("id", c.id).put("front", c.front).put("back", c.back))
    }
    prefs.edit().putString("flashcards_json", arr.toString()).apply()
}
