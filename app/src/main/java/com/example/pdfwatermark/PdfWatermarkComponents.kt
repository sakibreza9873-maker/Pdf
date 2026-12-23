package com.example.pdfwatermark

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.roundToInt

@Composable
fun PdfWatermarkEmptyCard(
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
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.pdf_watermark_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.pdf_watermark_empty_body),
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
                    .testTag("pdf_watermark_select_btn"),
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(
                    text = stringResource(R.string.pdf_watermark_select_cta),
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
                    .testTag("pdf_watermark_sample_btn"),
            ) {
                Text(
                    text = stringResource(R.string.pdf_watermark_sample_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * Real-time WYSIWYG preview card displaying Page 1 of the selected PDF with the exact live
 * watermark canvas rendered over it as controls change.
 */
@Composable
fun PdfWatermarkLivePreviewCard(
    doc: PdfWatermarkSourceInfo,
    config: PdfWatermarkConfig,
    overlayBitmap: Bitmap?,
    onClear: () -> Unit,
) {
    val cover = doc.coverPreview
    val aspectRatio = if (cover != null && !cover.isRecycled && cover.height > 0) {
        (cover.width.toFloat() / cover.height.toFloat()).coerceIn(0.55f, 1.6f)
    } else {
        0.707f
    }

    var showLiveFullPreview by remember { mutableStateOf(false) }
    if (showLiveFullPreview) {
        val compositedPreview = remember(cover, config, overlayBitmap) {
            val outW = (cover?.takeIf { !it.isRecycled }?.width ?: 900).coerceAtLeast(1)
            val outH = (cover?.takeIf { !it.isRecycled }?.height ?: 1272).coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val androidCanvas = android.graphics.Canvas(bmp)
            if (cover != null && !cover.isRecycled) {
                androidCanvas.drawBitmap(cover, 0f, 0f, null)
            } else {
                androidCanvas.drawColor(android.graphics.Color.WHITE)
            }
            PdfWatermarkEngine.drawWatermarkOnCanvas(
                canvas = androidCanvas,
                pageWidth = outW.toFloat(),
                pageHeight = outH.toFloat(),
                config = config,
                overlayBitmap = overlayBitmap,
            )
            bmp
        }
        FullScreenImagePreviewModal(
            title = "Live Watermark Preview · Page 1",
            primaryBitmap = compositedPreview,
            originalBitmap = cover?.takeIf { !it.isRecycled },
            primaryLabel = "With Watermark",
            originalLabel = "Original Page",
            subtitleMeta = "${doc.pageCount} pages · ${compositedPreview.width} × ${compositedPreview.height} px",
            onDismiss = { showLiveFullPreview = false },
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_watermark_preview_card"),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = doc.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Live Page 1 Preview · ${doc.pageCount} ${if (doc.pageCount == 1) "page" else "pages"} · ${FileExportHelper.formatFileSize(doc.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                FullPreviewActionPill(
                    onClick = { showLiveFullPreview = true },
                    testTag = "pdf_watermark_live_full_preview_btn",
                )
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(StudioGrid.TouchTarget)
                        .testTag("pdf_watermark_clear_doc_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove selected PDF",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    shadowElevation = 2.dp,
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(aspectRatio),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (cover != null && !cover.isRecycled) {
                            Image(
                                bitmap = cover.asImageBitmap(),
                                contentDescription = "Live PDF watermark preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White),
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { canvas ->
                                PdfWatermarkEngine.drawWatermarkOnCanvas(
                                    canvas = canvas.nativeCanvas,
                                    pageWidth = size.width,
                                    pageHeight = size.height,
                                    config = config,
                                    overlayBitmap = overlayBitmap,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfWatermarkControlsCard(
    config: PdfWatermarkConfig,
    overlayBitmap: Bitmap?,
    onSelectType: (WatermarkOverlayType) -> Unit,
    onUpdateText: (String) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onToggleBold: (Boolean) -> Unit,
    onSelectColor: (Int) -> Unit,
    onPickImage: () -> Unit,
    onUpdateImageScale: (Float) -> Unit,
    onUpdateOpacity: (Float) -> Unit,
    onUpdateRotation: (Float) -> Unit,
    onSelectPosition: (WatermarkPosition) -> Unit,
    onSelectPageScope: (WatermarkPageScope) -> Unit,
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
            // Overlay Type Selector (Text vs Image)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                WatermarkOverlayType.entries.forEach { type ->
                    val selected = config.overlayType == type
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectType(type) },
                        label = { Text(type.label, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (type == WatermarkOverlayType.TEXT) Icons.Rounded.TextFields else Icons.Rounded.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pdf_watermark_type_${type.name.lowercase()}"),
                    )
                }
            }

            if (config.overlayType == WatermarkOverlayType.TEXT) {
                OutlinedTextField(
                    value = config.text,
                    onValueChange = onUpdateText,
                    singleLine = true,
                    label = { Text("Watermark Text") },
                    placeholder = { Text("e.g. CONFIDENTIAL, DRAFT, © Brand") },
                    shape = StudioGrid.ShapeSm,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_watermark_text_input"),
                )

                // Color Swatches + Bold Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        WatermarkColorPreset.entries.forEach { preset ->
                            val isSelected = config.colorArgb == preset.argb
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    )
                                    .clickable { onSelectColor(preset.argb) }
                                    .semantics { contentDescription = "${preset.label} watermark color" }
                                    .testTag("pdf_watermark_color_${preset.name.lowercase()}"),
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                    ) {
                        Text("Bold", style = MaterialTheme.typography.labelMedium)
                        Switch(
                            checked = config.isBold,
                            onCheckedChange = onToggleBold,
                            modifier = Modifier.testTag("pdf_watermark_bold_switch"),
                        )
                    }
                }

                // Text Size Slider
                LabeledSliderRow(
                    label = "Text Size",
                    valueText = "${config.fontSizePt.roundToInt()} pt",
                    value = config.fontSizePt,
                    range = 18f..92f,
                    onValueChange = onUpdateFontSize,
                    testTagName = "pdf_watermark_fontsize_slider",
                )
            } else {
                // Image Overlay Picker & Scale
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                ) {
                    Surface(
                        shape = StudioGrid.ShapeSm,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(56.dp),
                    ) {
                        if (overlayBitmap != null && !overlayBitmap.isRecycled) {
                            Image(
                                bitmap = overlayBitmap.asImageBitmap(),
                                contentDescription = "Selected watermark image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(StudioGrid.Space4),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = config.imageDisplayName ?: "No image selected",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Transparent PNG logos look crispest",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedButton(
                        onClick = onPickImage,
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier.testTag("pdf_watermark_pick_image_btn"),
                    ) {
                        Text(if (overlayBitmap == null) "Choose" else "Replace")
                    }
                }

                LabeledSliderRow(
                    label = "Image Size",
                    valueText = "${(config.imageScaleFraction * 100f).roundToInt()}%",
                    value = config.imageScaleFraction,
                    range = 0.14f..0.80f,
                    onValueChange = onUpdateImageScale,
                    testTagName = "pdf_watermark_imgscale_slider",
                )
            }

            // Transparency (Opacity) Control
            LabeledSliderRow(
                label = "Opacity",
                valueText = "${(config.opacity * 100f).roundToInt()}%",
                value = config.opacity,
                range = 0.05f..1.0f,
                onValueChange = onUpdateOpacity,
                testTagName = "pdf_watermark_opacity_slider",
            )

            // Rotation Control + Quick Snap Chips
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                LabeledSliderRow(
                    label = "Rotation",
                    valueText = "${config.rotationDegrees.roundToInt()}°",
                    value = config.rotationDegrees,
                    range = -180f..180f,
                    onValueChange = onUpdateRotation,
                    testTagName = "pdf_watermark_rotation_slider",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    listOf(-45f, -35f, 0f, 45f, 90f).forEach { angle ->
                        val active = config.rotationDegrees.roundToInt() == angle.roundToInt()
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(StudioGrid.ShapeXs)
                                .clickable { onUpdateRotation(angle) }
                                .testTag("pdf_watermark_angle_${angle.roundToInt()}"),
                            shape = StudioGrid.ShapeXs,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                StudioGrid.HairlineBorder,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Text(
                                text = "${angle.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = StudioGrid.Space8),
                            )
                        }
                    }
                }
            }

            // Position Selector (Strict 3x3 Visual Anchor Matrix + Tiled Repeat)
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                Text(
                    text = "Position",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val gridRows = listOf(
                    listOf(WatermarkPosition.TOP_LEFT, WatermarkPosition.TOP_CENTER, WatermarkPosition.TOP_RIGHT),
                    listOf(WatermarkPosition.CENTER_LEFT, WatermarkPosition.CENTER, WatermarkPosition.CENTER_RIGHT),
                    listOf(WatermarkPosition.BOTTOM_LEFT, WatermarkPosition.BOTTOM_CENTER, WatermarkPosition.BOTTOM_RIGHT),
                )
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                    gridRows.forEach { rowPositions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            rowPositions.forEach { pos ->
                                val selected = config.position == pos
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(StudioGrid.TouchTarget)
                                        .clip(StudioGrid.ShapeSm)
                                        .clickable { onSelectPosition(pos) }
                                        .semantics { contentDescription = pos.contentDesc }
                                        .testTag("pdf_watermark_pos_${pos.name.lowercase()}"),
                                    shape = StudioGrid.ShapeSm,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        if (selected) StudioGrid.HighlightBorder else StudioGrid.HairlineBorder,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = pos.shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val tiledSelected = config.position == WatermarkPosition.TILED
                FilterChip(
                    selected = tiledSelected,
                    onClick = { onSelectPosition(WatermarkPosition.TILED) },
                    label = { Text("Tiled Repeat Across Entire Page", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_watermark_pos_tiled"),
                )
            }

            // Page Scope Selector
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                Text(
                    text = "Apply To",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    WatermarkPageScope.entries.forEach { scope ->
                        val selected = config.pageScope == scope
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPageScope(scope) },
                            label = {
                                Text(
                                    text = scope.label,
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
                                .testTag("pdf_watermark_scope_${scope.name.lowercase()}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTagName: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(testTagName),
        )
    }
}

@Composable
fun PdfWatermarkResultCard(
    result: PdfWatermarkResult,
    isSaving: Boolean,
    saveSuccessMessage: String?,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_watermark_result_card"),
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
                        text = "Watermarked PDF Ready",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${result.watermarkedPages}/${result.pageCount} pages stamped · ${FileExportHelper.formatFileSize(result.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (result.previewBitmaps.isNotEmpty()) {
                var resultPreviewIdx by remember { mutableStateOf<Int?>(null) }
                val activeIdx = resultPreviewIdx
                val activeBmp = activeIdx?.let { result.previewBitmaps.getOrNull(it) }
                if (activeIdx != null && activeBmp != null && !activeBmp.isRecycled) {
                    FullScreenImagePreviewModal(
                        title = "Watermarked PDF · Page ${activeIdx + 1}",
                        primaryBitmap = activeBmp,
                        subtitleMeta = "${result.watermarkedPages}/${result.pageCount} pages stamped",
                        onDismiss = { resultPreviewIdx = null },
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
                        onClick = { resultPreviewIdx = 0 },
                        testTag = "pdf_watermark_result_full_preview_btn",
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
                                    .clickable { resultPreviewIdx = idx }
                                    .testTag("pdf_watermark_result_preview_$idx"),
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Watermarked PDF page ${idx + 1} preview",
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
                        .testTag("pdf_watermark_save_success_banner"),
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
                        .testTag("pdf_watermark_save_btn"),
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
                        .testTag("pdf_watermark_share_btn"),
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
                    .testTag("pdf_watermark_print_btn"),
            ) {
                Icon(Icons.Rounded.Print, null, Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(stringResource(R.string.pdf_merge_print_cta))
            }
        }
    }
}
