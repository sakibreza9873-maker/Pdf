package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.FileExportHelper
import com.example.engine.ProSuite50Engine
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.ToolIcons
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch

/**
 * Adobe / iLoveVideo inspired premium interactive studio screen for all 50 Pro Suite tools.
 * Every tool runs 100% locally on-device with live previews, quick presets, copy, share & file export.
 */
@Composable
fun ProSuite50ToolsScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    val spec = remember(tool.id) { ProSuite50Engine.specFor(tool.id) }
    val accent = remember(spec.accentHex) { Color(spec.accentHex) }
    val toolIcon = remember(tool.id) { ToolIcons.forTool(tool) }

    var inputText by rememberSaveable(tool.id) { mutableStateOf(spec.defaultInput) }
    var paramText by rememberSaveable(tool.id) { mutableStateOf(spec.defaultParam) }

    val outputText = remember(tool.id, inputText, paramText) {
        ProSuite50Engine.compute(tool.id, inputText, paramText)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.surface,
    ) {
        Box(modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize())) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GlassmorphicTopBar(
                    title = tool.name,
                    subtitle = "${spec.categoryLabel} · On-Device",
                    onBack = onBack,
                    highlighted = true,
                    actions = {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Save Tool",
                                tint = if (isFavorite) accent else palette.onSurfaceVariant,
                            )
                        }
                    },
                )

                // Adobe / iLoveVideo-style colorful transformation visual banner
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pro_suite_hero_banner"),
                    shape = RoundedCornerShape(22.dp),
                    color = accent.copy(alpha = if (isDark) 0.16f else 0.08f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accent.copy(alpha = if (isDark) 0.32f else 0.16f),
                                        accent.copy(alpha = if (isDark) 0.08f else 0.03f),
                                    ),
                                ),
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accent,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(54.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = toolIcon,
                                    contentDescription = tool.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accent.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = spec.transformBefore,
                                        style = AccountType.LabelSm.copy(fontSize = 10.sp),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = accent,
                                ) {
                                    Text(
                                        text = spec.transformAfter,
                                        style = AccountType.LabelSm.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = tool.description,
                                style = AccountType.BodySm,
                                color = palette.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

                // Input & Live Preset Controls Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = StudioGrid.ShapeBentoHero,
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "INPUT & OPTIONS",
                                style = AccountType.LabelSm,
                                color = accent,
                            )
                            OutlinedButton(
                                onClick = {
                                    haptics.performLightTick()
                                    inputText = spec.defaultInput
                                    paramText = spec.defaultParam
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.onSurface)
                                Spacer(Modifier.width(4.dp))
                                Text("Sample", style = AccountType.LabelMd, color = palette.onSurface)
                            }
                        }

                        if (spec.quickPresets.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                spec.quickPresets.forEach { (label, presetValue) ->
                                    val selected = paramText.equals(presetValue, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            haptics.performLightTick()
                                            paramText = presetValue
                                        },
                                        shape = CircleShape,
                                        label = { Text(label, style = AccountType.LabelMd, maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = palette.surfaceContainerLow,
                                            labelColor = palette.onSurface,
                                            selectedContainerColor = accent,
                                            selectedLabelColor = Color.White,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = palette.outlineVariant,
                                            selectedBorderColor = accent,
                                        ),
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            label = { Text(spec.inputLabel) },
                            minLines = 2,
                            maxLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                cursorColor = accent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_suite_input_field"),
                        )

                        OutlinedTextField(
                            value = paramText,
                            onValueChange = { paramText = it },
                            label = { Text(spec.paramLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                cursorColor = accent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_suite_param_field"),
                        )
                    }
                }

                // Live Computed Result Output Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pro_suite_output_card"),
                    shape = StudioGrid.ShapeBentoHero,
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    shadowElevation = if (isDark) 0.dp else 3.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "LIVE RESULT",
                                style = AccountType.LabelSm,
                                color = accent,
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = outputText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = palette.onSurface,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.performButtonPress()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(tool.name, outputText))
                                    Toast.makeText(context, "Copied result!", Toast.LENGTH_SHORT).show()
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.95f),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    val ext = spec.exportExtension
                                    val fileName = "${tool.id}_${System.currentTimeMillis()}.$ext"
                                    val mime = when (ext) {
                                        "html" -> "text/html"
                                        "svg" -> "image/svg+xml"
                                        "csv" -> "text/csv"
                                        "md" -> "text/markdown"
                                        "vtt" -> "text/vtt"
                                        else -> "text/plain"
                                    }
                                    runCatching {
                                        val tmp = FileExportHelper.createTempFile(context, "fasynq_${tool.id}", ext)
                                        tmp.writeText(outputText, Charsets.UTF_8)
                                        FileExportHelper.saveFileToDevice(context, tmp, mime, fileName).getOrThrow()
                                    }.onSuccess {
                                        Toast.makeText(context, "Saved $fileName", Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, "Save failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save", color = accent, maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = {
                                    haptics.performLightTick()
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, tool.name)
                                        putExtra(Intent.EXTRA_TEXT, outputText)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(send, "Share ${tool.name}"))
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share Result", tint = accent)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
