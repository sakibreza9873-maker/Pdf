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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.ExpandedDevToolsEngine
import com.example.engine.FileExportHelper
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun ExpandedDevToolsUi(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    var inputText by rememberSaveable(tool.id) { mutableStateOf(ExpandedDevToolsEngine.defaultSample(tool.id)) }
    var decodeMode by rememberSaveable(tool.id) { mutableStateOf(false) }
    var shiftAmt by rememberSaveable(tool.id) { mutableIntStateOf(13) }
    var nonceTick by rememberSaveable(tool.id) { mutableIntStateOf(0) }

    val outputText = remember(tool.id, inputText, decodeMode, shiftAmt, nonceTick) {
        ExpandedDevToolsEngine.execute(tool.id, inputText, toggleDecode = decodeMode, shiftAmt = shiftAmt)
    }

    val hasEncodeDecodeToggle = tool.id in setOf("dev_base32_codec", "dev_rot13_caesar_cipher", "dev_unicode_escape_unescape")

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
                IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("expanded_dev_fav_btn")) {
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
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (hasEncodeDecodeToggle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !decodeMode,
                            onClick = { decodeMode = false; haptics.performLightTick() },
                            label = { Text(if (tool.id == "dev_rot13_caesar_cipher") "Encrypt (+Shift)" else "Encode / Escape") },
                        )
                        FilterChip(
                            selected = decodeMode,
                            onClick = { decodeMode = true; haptics.performLightTick() },
                            label = { Text(if (tool.id == "dev_rot13_caesar_cipher") "Decrypt (-Shift)" else "Decode / Unescape") },
                        )
                    }
                }

                if (tool.id == "dev_rot13_caesar_cipher") {
                    Text("Caesar Shift: $shiftAmt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = shiftAmt.toFloat(),
                        onValueChange = { shiftAmt = it.toInt() },
                        valueRange = 1f..25f,
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Input") },
                    minLines = 3,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().testTag("expanded_dev_input"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            inputText = ExpandedDevToolsEngine.defaultSample(tool.id)
                            nonceTick++
                            haptics.performLightTick()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (tool.id == "dev_nanoid_batch_gen") "Regenerate" else "Sample")
                    }
                    OutlinedButton(
                        onClick = { inputText = "" },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Clear")
                    }
                }
            }
        }

        Surface(
            shape = StudioGrid.ShapeBentoTile,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("expanded_dev_output_card"),
        ) {
            Column(
                modifier = Modifier.padding(StudioGrid.Space16),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "LIVE OUTPUT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                SelectionContainer {
                    Text(
                        text = outputText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().testTag("expanded_dev_output_text"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText(tool.shortName, outputText))
                            haptics.performProcessingComplete()
                            Toast.makeText(context, "Copied output", Toast.LENGTH_SHORT).show()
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
                            f.writeText(outputText)
                            FileExportHelper.saveFileToDevice(context, f, "text/plain", "${tool.id}.txt")
                            haptics.performProcessingComplete()
                            Toast.makeText(context, "Saved .txt to Downloads", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save .TXT")
                    }
                    IconButton(
                        onClick = {
                            val f = FileExportHelper.createTempFile(context, "fasynq_${tool.id}", "txt")
                            f.writeText(outputText)
                            FileExportHelper.shareFile(context, f, "text/plain")
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share Result")
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
