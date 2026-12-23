package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.ui.components.PrivacyProcessingBadge

/**
 * Displays the completed cutout (or simulated placeholder dummy cutout) over a transparency
 * checkerboard with Cutout/Original comparison and a primary CTA to enter the full PG Remover editor.
 */
@Composable
fun PgRemoverResultPreviewScreen(
    originalBitmap: Bitmap,
    cutoutBitmap: Bitmap,
    widthPx: Int,
    heightPx: Int,
    processingTimeMs: Long,
    isPlaceholderDemo: Boolean,
    onOpenFullEditor: () -> Unit,
    onRerun: () -> Unit,
    onPickAnother: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showOriginal by remember { mutableStateOf(false) }
    var showFullPreview by remember { mutableStateOf(false) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant

    if (showFullPreview) {
        com.example.ui.components.FullScreenImagePreviewModal(
            title = stringResource(R.string.pg_result_preview_title),
            primaryBitmap = cutoutBitmap,
            originalBitmap = originalBitmap,
            primaryLabel = "Transparent Cutout",
            originalLabel = "Original Photo",
            subtitleMeta = "${widthPx} × ${heightPx} px · ${String.format("%.1fs", processingTimeMs / 1000f)}",
            onDismiss = { showFullPreview = false },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pg_result_preview_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pg_result_preview_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(R.string.pg_result_preview_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                com.example.ui.components.FullPreviewActionPill(
                    onClick = { showFullPreview = true },
                    testTag = "pg_result_full_preview_btn",
                )
            }

            // Status / Privacy badges row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                if (isPlaceholderDemo) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("pg_result_placeholder_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.pg_result_placeholder_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }

            // Cutout vs Original Interactive Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .border(1.dp, primaryColor.copy(alpha = 0.45f), MaterialTheme.shapes.extraLarge)
                    .testTag("pg_result_preview_stage"),
                contentAlignment = Alignment.Center,
            ) {
                // Transparency checkerboard background
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = 24f
                    val cols = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            drawRect(
                                color = if ((r + c) % 2 == 0) surfaceColor else surfaceVariantColor,
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell, cell),
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = showOriginal,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
                    label = "pg_result_compare",
                ) { showingOriginal ->
                    Image(
                        bitmap = (if (showingOriginal) originalBitmap else cutoutBitmap).asImageBitmap(),
                        contentDescription = if (showingOriginal) "Original source image" else "Processed cutout preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                    )
                }

                // Floating Cutout / Original indicator pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (showOriginal) Icons.Rounded.Compare else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (showOriginal) "Original" else "Transparent Cutout",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Floating Full Preview trigger at bottom-end of canvas
                com.example.ui.components.FullPreviewActionPill(
                    onClick = { showFullPreview = true },
                    label = "Full Preview · Zoom",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                    testTag = "pg_result_stage_full_preview_btn",
                )
            }

            // Cutout / Original Toggle + Telemetry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showOriginal,
                        onClick = { showOriginal = false },
                        label = { Text(stringResource(R.string.pg_result_tab_cutout)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = primaryColor,
                        ),
                        modifier = Modifier.testTag("pg_result_toggle_cutout"),
                    )
                    FilterChip(
                        selected = showOriginal,
                        onClick = { showOriginal = true },
                        label = { Text(stringResource(R.string.pg_result_tab_original)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = primaryColor,
                        ),
                        modifier = Modifier.testTag("pg_result_toggle_original"),
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = surfaceColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    val secs = String.format("%.1fs", processingTimeMs / 1000f)
                    Text(
                        text = "${widthPx}×${heightPx} · $secs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Primary CTA: Open Full Editor
            Button(
                onClick = onOpenFullEditor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("pg_open_full_editor_btn"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.pg_result_open_editor),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Secondary actions: Re-run & Pick Another
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRerun,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pg_result_rerun_btn"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pg_result_rerun))
                }
                OutlinedButton(
                    onClick = onPickAnother,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pg_result_pick_another_btn"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pg_result_choose_another))
                }
            }
        }
    }
}
