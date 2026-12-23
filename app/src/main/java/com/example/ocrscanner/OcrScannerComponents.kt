package com.example.ocrscanner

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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun OcrScannerEmptyCard(
    isBusy: Boolean,
    statusMessage: String,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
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
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.ocr_scanner_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (isBusy && statusMessage.isNotBlank()) statusMessage else stringResource(R.string.ocr_scanner_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onCaptureCamera,
                enabled = !isBusy,
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("ocr_scanner_camera_btn"),
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(
                    text = stringResource(R.string.ocr_scanner_capture_cta),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                OutlinedButton(
                    onClick = onPickGallery,
                    enabled = !isBusy,
                    shape = StudioGrid.ShapeMd,
                    modifier = Modifier
                        .weight(1f)
                        .height(StudioGrid.TouchTarget)
                        .testTag("ocr_scanner_gallery_btn"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(StudioGrid.Space4))
                    Text("Photos", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onLoadSample,
                    enabled = !isBusy,
                    shape = StudioGrid.ShapeMd,
                    modifier = Modifier
                        .weight(1f)
                        .height(StudioGrid.TouchTarget)
                        .testTag("ocr_scanner_sample_btn"),
                ) {
                    Text("Sample Scan", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun OcrScannedPagesCard(
    pages: List<ScannedOcrPage>,
    activePageIndex: Int,
    totalWordCount: Int,
    onSelectPage: (Int) -> Unit,
    onRemovePage: (String) -> Unit,
    onUpdateActiveText: (String) -> Unit,
    onCopyText: () -> Unit,
    onClearAll: () -> Unit,
) {
    val activePage = pages.getOrNull(activePageIndex) ?: return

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
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            var previewPageIdx by remember { mutableStateOf<Int?>(null) }
            val inspectedPageIdx = previewPageIdx
            val inspectedThumb = inspectedPageIdx?.let { pages.getOrNull(it)?.thumbnail }
            if (inspectedPageIdx != null && inspectedThumb != null && !inspectedThumb.isRecycled) {
                FullScreenImagePreviewModal(
                    title = "OCR Scan · Page ${inspectedPageIdx + 1}",
                    primaryBitmap = inspectedThumb,
                    subtitleMeta = "${pages[inspectedPageIdx].wordCount} words · ${inspectedThumb.width} × ${inspectedThumb.height} px",
                    onDismiss = { previewPageIdx = null },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scanned Pages (${pages.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$totalWordCount recognized words · Offline ML Kit OCR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val activeThumb = activePage.thumbnail
                if (activeThumb != null && !activeThumb.isRecycled) {
                    FullPreviewActionPill(
                        onClick = { previewPageIdx = activePageIndex },
                        testTag = "ocr_scanned_full_preview_btn",
                    )
                    Spacer(Modifier.width(StudioGrid.Space4))
                }
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("ocr_scanner_clear_btn"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(StudioGrid.Space4))
                    Text("Clear")
                }
            }

            // Page Thumbnail Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                    val selected = idx == activePageIndex
                    Surface(
                        modifier = Modifier
                            .width(86.dp)
                            .clip(StudioGrid.ShapeSm)
                            .clickable { onSelectPage(idx) }
                            .testTag("ocr_page_thumb_$idx"),
                        shape = StudioGrid.ShapeSm,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(
                            if (selected) StudioGrid.HighlightBorder else StudioGrid.HairlineBorder,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(StudioGrid.Space4),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .clip(StudioGrid.ShapeXs)
                                    .background(MaterialTheme.colorScheme.surface),
                            ) {
                                val thumb = page.thumbnail
                                if (thumb != null && !thumb.isRecycled) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = "Page ${idx + 1} scan",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                IconButton(
                                    onClick = { onRemovePage(page.id) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(28.dp)
                                        .testTag("ocr_page_remove_$idx"),
                                ) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove page ${idx + 1}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier
                                                .padding(2.dp)
                                                .size(14.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "P${idx + 1} · ${page.wordCount}w",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Editable OCR Text Box for Active Page
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TextSnippet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Page ${activePageIndex + 1} Editable OCR Text",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                TextButton(
                    onClick = onCopyText,
                    modifier = Modifier.testTag("ocr_copy_text_btn"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(StudioGrid.Space4))
                    Text("Copy")
                }
            }

            OutlinedTextField(
                value = activePage.editedText,
                onValueChange = onUpdateActiveText,
                minLines = 5,
                maxLines = 10,
                placeholder = { Text("Recognized text appears here — tap to edit before exporting PDF") },
                shape = StudioGrid.ShapeSm,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ocr_page_text_editor"),
            )
        }
    }
}

@Composable
fun OcrExportOptionsCard(
    scanFilter: OcrScanFilter,
    outputMode: OcrPdfOutputMode,
    onSelectFilter: (OcrScanFilter) -> Unit,
    onSelectOutputMode: (OcrPdfOutputMode) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Text(
                text = "PDF Output Format",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                OcrPdfOutputMode.entries.forEach { mode ->
                    val selected = outputMode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(StudioGrid.ShapeSm)
                            .clickable { onSelectOutputMode(mode) }
                            .testTag("ocr_output_mode_${mode.name.lowercase()}"),
                        shape = StudioGrid.ShapeSm,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            if (selected) StudioGrid.HighlightBorder else StudioGrid.HairlineBorder,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(StudioGrid.Space12),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (outputMode == OcrPdfOutputMode.SEARCHABLE_SCAN) {
                Text(
                    text = "Scan Image Cleanup",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    OcrScanFilter.entries.forEach { filter ->
                        val selected = scanFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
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
                                .testTag("ocr_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OcrExportResultCard(
    result: OcrPdfExportResult,
    isSaving: Boolean,
    saveSuccessMessage: String?,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ocr_scanner_result_card"),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (result.outputMode == OcrPdfOutputMode.SEARCHABLE_SCAN) {
                            "Searchable Scan PDF Ready"
                        } else {
                            "Editable Text PDF Ready"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${result.pageCount} pages · ${result.embeddedCharCount} searchable chars · ${FileExportHelper.formatFileSize(result.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (result.previewBitmaps.isNotEmpty()) {
                var fullPreviewPageIdx by remember { mutableStateOf<Int?>(null) }
                val activeIdx = fullPreviewPageIdx
                val activeBmp = activeIdx?.let { result.previewBitmaps.getOrNull(it) }
                if (activeIdx != null && activeBmp != null && !activeBmp.isRecycled) {
                    FullScreenImagePreviewModal(
                        title = "OCR PDF · Page ${activeIdx + 1}",
                        primaryBitmap = activeBmp,
                        subtitleMeta = "${result.pageCount} pages · ${activeBmp.width} × ${activeBmp.height} px",
                        onDismiss = { fullPreviewPageIdx = null },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Page Previews (${result.previewBitmaps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FullPreviewActionPill(
                        onClick = { fullPreviewPageIdx = 0 },
                        testTag = "ocr_export_full_preview_btn",
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    itemsIndexed(result.previewBitmaps) { idx, bmp ->
                        if (!bmp.isRecycled) {
                            Surface(
                                shape = StudioGrid.ShapeSm,
                                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .height(148.dp)
                                    .clickable { fullPreviewPageIdx = idx }
                                    .testTag("ocr_export_page_preview_$idx"),
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Exported searchable PDF page ${idx + 1}",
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
                        .testTag("ocr_scanner_save_success_banner"),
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
                        .weight(1.2f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("ocr_scanner_save_btn"),
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(if (isSaving) "Saving…" else stringResource(R.string.pdf_merge_save_cta))
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("ocr_scanner_share_btn"),
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(stringResource(R.string.pdf_merge_share_cta))
                }
            }

            OutlinedButton(
                onClick = onPrint,
                shape = StudioGrid.ShapeSm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("ocr_scanner_print_btn"),
            ) {
                Icon(Icons.Rounded.Print, null, Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(stringResource(R.string.pdf_merge_print_cta))
            }
        }
    }
}
