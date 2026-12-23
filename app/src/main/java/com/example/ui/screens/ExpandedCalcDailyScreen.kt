package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.ExpandedCalcDailyEngine
import com.example.engine.FileExportHelper
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun ExpandedCalcDailyScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val spec = remember(tool.id) { ExpandedCalcDailyEngine.specFor(tool.id) }

    var field1 by rememberSaveable(tool.id) { mutableStateOf(spec.default1) }
    var field2 by rememberSaveable(tool.id) { mutableStateOf(spec.default2) }
    var field3 by rememberSaveable(tool.id) { mutableStateOf(spec.default3) }
    var altMode by rememberSaveable(tool.id) { mutableStateOf(false) }

    val resultText = remember(tool.id, field1, field2, field3, altMode) {
        ExpandedCalcDailyEngine.compute(tool.id, field1, field2, field3, altMode)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        GlassmorphicTopBar(
            title = tool.name,
            subtitle = tool.subGroup,
            onBack = onBack,
            actions = {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Save Tool",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )

        PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

        Surface(
            shape = StudioGrid.ShapeBentoTile,
            color = MaterialTheme.colorScheme.surface,
            border = StudioGlass.cardBorder(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(StudioGrid.Space16),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space10),
            ) {
                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (spec.hasModeToggle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !altMode,
                            onClick = { altMode = false; haptics.performLightTick() },
                            label = { Text(spec.modeALabel) },
                        )
                        FilterChip(
                            selected = altMode,
                            onClick = { altMode = true; haptics.performLightTick() },
                            label = { Text(spec.modeBLabel) },
                        )
                    }
                }

                OutlinedTextField(
                    value = field1,
                    onValueChange = { field1 = it },
                    label = { Text(spec.label1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expanded_calc_field1"),
                )
                if (spec.label2.isNotBlank()) {
                    OutlinedTextField(
                        value = field2,
                        onValueChange = { field2 = it },
                        label = { Text(spec.label2) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expanded_calc_field2"),
                    )
                }
                if (spec.label3.isNotBlank()) {
                    OutlinedTextField(
                        value = field3,
                        onValueChange = { field3 = it },
                        label = { Text(spec.label3) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expanded_calc_field3"),
                    )
                }

                OutlinedButton(
                    onClick = {
                        field1 = spec.default1
                        field2 = spec.default2
                        field3 = spec.default3
                        altMode = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset Sample Values")
                }
            }
        }

        Surface(
            shape = StudioGrid.ShapeBentoTile,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("expanded_calc_result_card"),
        ) {
            Column(
                modifier = Modifier.padding(StudioGrid.Space16),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "CALCULATED RESULT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                SelectionContainer {
                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("expanded_calc_result_text"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText(tool.shortName, resultText))
                            haptics.performProcessingComplete()
                            Toast.makeText(context, "Copied calculation", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = {
                            val f = FileExportHelper.createTempFile(context, "fasynq_${tool.id}", "txt")
                            f.writeText("${tool.name}\n\n$resultText")
                            FileExportHelper.shareFile(context, f, "text/plain")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
