package com.example.pdfcompressor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.FileExportHelper
import com.example.ui.components.AdvancedOptionsPanel
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.NextActionChainSection
import com.example.ui.components.NextChainAction
import com.example.ui.theme.StudioGlass
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.theme.StudioGrid
import kotlin.math.roundToInt

@Composable
fun PdfCompressorEmptyCard(
    isLoading: Boolean,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onSelectPdf: () -> Unit,
    onLoadSample: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = StudioGrid.ShapeXl,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(horizontal = StudioGrid.Space24, vertical = StudioGrid.Space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Compress,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.pdf_compressor_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.pdf_compressor_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onSelectPdf,
                enabled = !isLoading,
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pdf_compressor_select_btn"),
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(
                    text = stringResource(R.string.pdf_compressor_select_cta),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (requiresAd) {
                    Spacer(Modifier.width(StudioGrid.Space8))
                    RewardedWatchAdPill(
                        visible = true,
                        isLoading = isLoadingAd,
                        onPrimaryContainer = true,
                    )
                }
            }

            OutlinedButton(
                onClick = onLoadSample,
                enabled = !isLoading,
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("pdf_compressor_sample_btn"),
            ) {
                Text(
                    text = stringResource(R.string.pdf_compressor_sample_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun PdfCompressorDocumentCard(
    doc: PdfDocumentInfo,
    onChangePdf: () -> Unit,
    onClear: () -> Unit,
) {
    var showCoverFullPreview by remember { mutableStateOf(false) }
    val cover = doc.coverPreview
    if (showCoverFullPreview && cover != null && !cover.isRecycled) {
        FullScreenImagePreviewModal(
            title = "${doc.displayName} · Page 1",
            primaryBitmap = cover,
            subtitleMeta = "${doc.pageCount} pages · ${FileExportHelper.formatFileSize(doc.sizeBytes)}",
            onDismiss = { showCoverFullPreview = false },
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_compressor_doc_card"),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(StudioGrid.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Surface(
                shape = StudioGrid.ShapeSm,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .width(52.dp)
                    .height(68.dp)
                    .then(
                        if (cover != null && !cover.isRecycled) {
                            Modifier.clickable { showCoverFullPreview = true }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (cover != null && !cover.isRecycled) {
                    Image(
                        bitmap = cover.asImageBitmap(),
                        contentDescription = "Preview of ${doc.displayName}",
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                Text(
                    text = doc.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${doc.pageCount} ${if (doc.pageCount == 1) "page" else "pages"} · ${FileExportHelper.formatFileSize(doc.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (cover != null && !cover.isRecycled) {
                    FullPreviewActionPill(
                        onClick = { showCoverFullPreview = true },
                        testTag = "pdf_compressor_cover_full_preview_btn",
                    )
                } else {
                    Text(
                        text = "Tap Change to pick another local PDF",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onChangePdf),
                    )
                }
            }

            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(StudioGrid.TouchTarget)
                    .testTag("pdf_compressor_clear_doc_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove selected PDF",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun PdfCompressorSettingsCard(
    config: PdfCompressionConfig,
    onSelectPreset: (PdfCompressionPreset) -> Unit,
    onSelectColorMode: (PdfColorMode) -> Unit,
    onUpdateDpi: (Int) -> Unit,
    onUpdateQuality: (Int) -> Unit,
    onToggleStripMetadata: (Boolean) -> Unit,
    onToggleTargetSize: (Boolean) -> Unit,
    onUpdateTargetSizeKb: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
        ) {
            Text(
                text = "Compression Level",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // 2x2 strict mathematical grid for Presets
            val presetRows = PdfCompressionPreset.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                presetRows.forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = config.preset == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(StudioGrid.ShapeSm)
                                    .clickable { onSelectPreset(preset) }
                                    .testTag("pdf_compressor_preset_${preset.name.lowercase()}"),
                                shape = StudioGrid.ShapeSm,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (selected) StudioGrid.HighlightBorder else StudioGrid.HairlineBorder,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(StudioGrid.Space12),
                                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                                ) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Readability & Color Optimization Mode
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Readability Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    PdfColorMode.entries.forEach { mode ->
                        val selected = config.colorMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectColorMode(mode) },
                            label = {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_compressor_color_${mode.name.lowercase()}"),
                        )
                    }
                }
                Text(
                    text = config.colorMode.shortDescription,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Progressive Disclosure: Advanced Compression Quality, DPI, Target Size & Metadata Strip
            val advancedSummary = buildString {
                if (config.preset == PdfCompressionPreset.CUSTOM) {
                    append("${config.customDpi} DPI · ${config.customQuality}% quality")
                } else {
                    append("Quality, target size & metadata")
                }
                if (config.useTargetSize) append(" · Cap ${config.targetSizeKb} KB")
                if (config.stripMetadata) append(" · Strip metadata")
            }

            AdvancedOptionsPanel(
                title = "Advanced Compression",
                summary = advancedSummary,
                initiallyExpanded = config.preset == PdfCompressionPreset.CUSTOM,
                testTag = "pdf_compressor_advanced_panel",
            ) {
                if (config.preset == PdfCompressionPreset.CUSTOM) {
                    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Resolution (DPI)", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${config.customDpi} DPI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = config.customDpi.toFloat(),
                            onValueChange = { onUpdateDpi(it.roundToInt()) },
                            valueRange = 96f..220f,
                            modifier = Modifier.testTag("pdf_compressor_dpi_slider"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Stream Quality", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${config.customQuality}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = config.customQuality.toFloat(),
                            onValueChange = { onUpdateQuality(it.roundToInt()) },
                            valueRange = 38f..92f,
                            modifier = Modifier.testTag("pdf_compressor_quality_slider"),
                        )
                    }
                }

                // Optional Target Size Cap
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adaptive Target Size",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Auto-tune quality to aim near a KB limit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = config.useTargetSize,
                        onCheckedChange = onToggleTargetSize,
                        modifier = Modifier.testTag("pdf_compressor_target_switch"),
                    )
                }

                if (config.useTargetSize) {
                    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Target Limit", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = if (config.targetSizeKb >= 1024) {
                                    String.format("%.1f MB", config.targetSizeKb / 1024f)
                                } else {
                                    "${config.targetSizeKb} KB"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = config.targetSizeKb.toFloat(),
                            onValueChange = { onUpdateTargetSizeKb((it / 20f).roundToInt() * 20) },
                            valueRange = 100f..3000f,
                            modifier = Modifier.testTag("pdf_compressor_target_slider"),
                        )
                    }
                }

                // Strip Metadata toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Strip Document Metadata",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Remove author & producer tags for extra privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = config.stripMetadata,
                        onCheckedChange = onToggleStripMetadata,
                        modifier = Modifier.testTag("pdf_compressor_strip_meta_switch"),
                    )
                }
            }
        }
    }
}

@Composable
fun PdfCompressorResultCard(
    report: PdfCompressionReport,
    isSaving: Boolean,
    saveSuccessMessage: String?,
    onSave: () -> Unit,
    onEasyShare: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onChainToTool: (String) -> Unit = {},
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_compressor_result_card"),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(highlighted = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush(accentHighlight = true))
                .padding(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (report.keptCompactOriginal) "Already Optimal PDF" else "Compressed PDF Ready",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${report.pageCount} pages · ${report.effectiveDpi} DPI · ${report.readabilityLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (report.savedPercent > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = "-${report.savedPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
                        )
                    }
                }
            }

            // Before / After Metrics Row (strictly symmetric 2-column grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                MetricBox(
                    label = "Original",
                    value = FileExportHelper.formatFileSize(report.originalBytes),
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                )
                MetricBox(
                    label = "Compressed",
                    value = FileExportHelper.formatFileSize(report.compressedBytes),
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (report.keptCompactOriginal) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Your PDF is already ultra-compact vector text. We preserved the smaller original to protect crispness.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (report.previewBitmaps.isNotEmpty()) {
                var resultPreviewIdx by remember { mutableStateOf<Int?>(null) }
                val activeIdx = resultPreviewIdx
                val activeBmp = activeIdx?.let { report.previewBitmaps.getOrNull(it) }
                if (activeIdx != null && activeBmp != null && !activeBmp.isRecycled) {
                    FullScreenImagePreviewModal(
                        title = "Compressed PDF · Page ${activeIdx + 1}",
                        primaryBitmap = activeBmp,
                        subtitleMeta = "${report.pageCount} pages · ${report.effectiveDpi} DPI",
                        onDismiss = { resultPreviewIdx = null },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Page Previews (${report.previewBitmaps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FullPreviewActionPill(
                        onClick = { resultPreviewIdx = 0 },
                        testTag = "pdf_compressor_result_full_preview_btn",
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    itemsIndexed(report.previewBitmaps) { idx, bmp ->
                        if (!bmp.isRecycled) {
                            Surface(
                                shape = StudioGrid.ShapeSm,
                                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .height(148.dp)
                                    .clickable { resultPreviewIdx = idx }
                                    .testTag("pdf_compressor_result_preview_$idx"),
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Compressed page ${idx + 1} preview",
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                    }
                }
            }

            if (saveSuccessMessage != null) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_compressor_save_success_banner"),
                ) {
                    Text(
                        text = saveSuccessMessage,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(StudioGrid.Space12),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("pdf_compressor_save_btn"),
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(if (isSaving) "Saving…" else stringResource(R.string.pdf_merge_save_cta))
                }
                EasyShareActionButton(
                    onClick = onEasyShare,
                    modifier = Modifier.weight(1f),
                    testTag = "pdf_compressor_easy_share_btn",
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                OutlinedButton(
                    onClick = onShare,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(1f)
                        .height(StudioGrid.TouchTarget)
                        .testTag("pdf_compressor_share_btn"),
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(stringResource(R.string.pdf_merge_share_cta))
                }
                OutlinedButton(
                    onClick = onPrint,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(1f)
                        .height(StudioGrid.TouchTarget)
                        .testTag("pdf_compressor_print_btn"),
                ) {
                    Icon(Icons.Rounded.Print, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(stringResource(R.string.pdf_merge_print_cta))
                }
            }

            NextActionChainSection(
                actions = listOf(
                    NextChainAction("password_protect_pdf", "Protect PDF", "Add password", Icons.Rounded.Lock),
                    NextChainAction("add_watermark", "Watermark", "Stamp pages", Icons.Rounded.WaterDrop),
                    NextChainAction("split_pdf", "Split PDF", "Extract pages", Icons.Rounded.Layers),
                    NextChainAction("merge_pdf", "Merge PDF", "Combine files", Icons.Rounded.MergeType),
                ),
                onSelectTool = onChainToTool,
            )
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = StudioGrid.ShapeSm,
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = StudioGrid.HairlineBorder,
            color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
