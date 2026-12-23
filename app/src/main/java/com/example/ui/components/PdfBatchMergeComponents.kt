package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.PdfMergeUiState
import com.example.viewmodel.SelectedPdfItem

@Composable
fun PdfMergeEmptyCard(
    isLoading: Boolean,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onSelectPdfs: () -> Unit,
    onLoadSamples: () -> Unit,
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
                        imageVector = Icons.Rounded.MergeType,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = "Batch Merge Multiple PDFs",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Pick two or more PDF documents, drag-and-drop to set their exact sequence, preview thumbnails, and export one clean PDF completely offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onSelectPdfs,
                enabled = !isLoading,
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pdf_merge_select_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(
                    text = stringResource(R.string.pdf_merge_select_pdfs),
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
                onClick = onLoadSamples,
                enabled = !isLoading,
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("pdf_merge_sample_btn"),
            ) {
                Text(
                    text = stringResource(R.string.pdf_merge_try_samples),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun PdfMergeQueueCard(
    uiState: PdfMergeUiState,
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragStartHaptic: () -> Unit,
    onSortByName: () -> Unit,
    onReverseOrder: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val density = LocalDensity.current
    val itemSpacingDp = StudioGrid.Space12
    val itemSpacingPx = with(density) { itemSpacingDp.toPx() }
    val defaultRowHeightPx = with(density) { 84.dp.toPx() }

    val latestItems by rememberUpdatedState(uiState.selectedPdfs)
    val latestOnMoveItem by rememberUpdatedState(onMoveItem)
    val latestOnDragStart by rememberUpdatedState(onDragStartHaptic)

    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightsPx = remember { mutableStateMapOf<String, Float>() }

    fun handleDragDelta(itemId: String, deltaY: Float) {
        if (draggedItemId != itemId) return
        val items = latestItems
        var currentIndex = items.indexOfFirst { it.id == itemId }
        if (currentIndex == -1) return

        dragOffsetY += deltaY

        while (currentIndex < items.lastIndex) {
            val nextId = items[currentIndex + 1].id
            val stepPx = (itemHeightsPx[nextId] ?: defaultRowHeightPx) + itemSpacingPx
            if (dragOffsetY > stepPx * 0.5f) {
                latestOnMoveItem(currentIndex, currentIndex + 1)
                dragOffsetY -= stepPx
                currentIndex++
            } else {
                break
            }
        }

        while (currentIndex > 0) {
            val prevId = items[currentIndex - 1].id
            val stepPx = (itemHeightsPx[prevId] ?: defaultRowHeightPx) + itemSpacingPx
            if (dragOffsetY < -stepPx * 0.5f) {
                latestOnMoveItem(currentIndex, currentIndex - 1)
                dragOffsetY += stepPx
                currentIndex--
            } else {
                break
            }
        }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Batch Merge Order (${uiState.selectedPdfs.size} files)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${uiState.totalInputPages} total pages · ${FileExportHelper.formatFileSize(uiState.totalInputBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("pdf_merge_clear_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(StudioGrid.Space4))
                    Text("Clear")
                }
            }

            if (uiState.selectedPdfs.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.pdf_merge_drag_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        AssistChip(
                            onClick = onSortByName,
                            label = {
                                Text(
                                    text = stringResource(R.string.pdf_merge_sort_az),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.SortByAlpha,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("pdf_merge_sort_az_btn"),
                        )
                        AssistChip(
                            onClick = onReverseOrder,
                            label = {
                                Text(
                                    text = stringResource(R.string.pdf_merge_reverse_order),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("pdf_merge_reverse_btn"),
                        )
                    }
                }
            }

            if (uiState.selectedPdfs.size < 2) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Tap \"Add More PDFs\" to include at least one more PDF file before merging.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space12),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_merge_drag_list"),
                verticalArrangement = Arrangement.spacedBy(itemSpacingDp),
            ) {
                uiState.selectedPdfs.forEachIndexed { idx, item ->
                    key(item.id) {
                        val isDragging = draggedItemId == item.id
                        PdfMergeQueueRow(
                            index = idx,
                            totalCount = uiState.selectedPdfs.size,
                            item = item,
                            isDragging = isDragging,
                            dragOffsetY = if (isDragging) dragOffsetY else 0f,
                            onHeightMeasured = { h -> itemHeightsPx[item.id] = h },
                            onDragStart = {
                                draggedItemId = item.id
                                dragOffsetY = 0f
                                latestOnDragStart()
                            },
                            onDragDelta = { deltaY -> handleDragDelta(item.id, deltaY) },
                            onDragEnd = {
                                if (draggedItemId == item.id) {
                                    draggedItemId = null
                                    dragOffsetY = 0f
                                }
                            },
                            onMoveUp = { onMoveUp(idx) },
                            onMoveDown = { onMoveDown(idx) },
                            onRemove = { onRemove(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfMergeQueueRow(
    index: Int,
    totalCount: Int,
    item: SelectedPdfItem,
    isDragging: Boolean,
    dragOffsetY: Float,
    onHeightMeasured: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "drag_row_scale",
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 0.dp,
        label = "drag_row_elevation",
    )
    val dragHandleDesc = stringResource(R.string.pdf_merge_drag_handle_desc)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 0f)
            .onGloballyPositioned { coords ->
                if (coords.size.height > 0) {
                    onHeightMeasured(coords.size.height.toFloat())
                }
            }
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(item.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { latestOnDragStart() },
                    onDragEnd = { latestOnDragEnd() },
                    onDragCancel = { latestOnDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        latestOnDragDelta(dragAmount.y)
                    },
                )
            }
            .testTag("pdf_merge_item_$index"),
        shape = StudioGrid.ShapeMd,
        shadowElevation = shadowElevation,
        color = if (isDragging) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = if (isDragging) {
            BorderStroke(StudioGrid.HighlightBorder, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant)
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            Box(
                modifier = Modifier
                    .size(StudioGrid.TouchTarget)
                    .clip(StudioGrid.ShapeXs)
                    .background(
                        if (isDragging) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                        },
                    )
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = { latestOnDragStart() },
                            onDragEnd = { latestOnDragEnd() },
                            onDragCancel = { latestOnDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                latestOnDragDelta(dragAmount.y)
                            },
                        )
                    }
                    .semantics { contentDescription = dragHandleDesc }
                    .testTag("pdf_merge_drag_handle_$index"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = null,
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Surface(
                shape = CircleShape,
                color = if (isDragging) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                },
                modifier = Modifier.size(26.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDragging) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }

            DocumentThumbnail(
                pdfUri = item.uri,
                showTypeBadge = false,
                contentDescription = "Preview of ${item.displayName}",
                modifier = Modifier
                    .width(44.dp)
                    .height(58.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.pageCount} ${if (item.pageCount == 1) "page" else "pages"} · ${FileExportHelper.formatFileSize(item.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier
                        .size(StudioGrid.TouchTarget)
                        .testTag("pdf_merge_up_$index"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.pdf_merge_move_up_desc),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = index < totalCount - 1,
                    modifier = Modifier
                        .size(StudioGrid.TouchTarget)
                        .testTag("pdf_merge_down_$index"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.pdf_merge_move_down_desc),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(StudioGrid.TouchTarget)
                    .testTag("pdf_merge_remove_$index"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.pdf_merge_remove_desc),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun PdfMergeResultCard(
    uiState: PdfMergeUiState,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_merge_result_card"),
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
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Merged PDF Ready",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${uiState.mergedFile?.name ?: "Merged.pdf"} · ${uiState.mergedPageCount} pages · ${FileExportHelper.formatFileSize(uiState.mergedSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (uiState.mergedPreviews.isNotEmpty()) {
                var fullPreviewPageIndex by remember { mutableStateOf<Int?>(null) }
                val activePreviewIdx = fullPreviewPageIndex
                if (activePreviewIdx != null && activePreviewIdx in uiState.mergedPreviews.indices) {
                    val bmp = uiState.mergedPreviews[activePreviewIdx]
                    FullScreenImagePreviewModal(
                        title = "Merged PDF · Page ${activePreviewIdx + 1}",
                        primaryBitmap = bmp,
                        subtitleMeta = "${uiState.mergedPageCount} pages total · ${bmp.width} × ${bmp.height} px",
                        onDismiss = { fullPreviewPageIndex = null },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Page Previews (${uiState.mergedPreviews.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FullPreviewActionPill(
                        onClick = { fullPreviewPageIndex = 0 },
                        testTag = "pdf_merge_full_preview_btn",
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    itemsIndexed(uiState.mergedPreviews) { idx, bmp ->
                        Surface(
                            shape = StudioGrid.ShapeSm,
                            border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .height(148.dp)
                                .clickable { fullPreviewPageIndex = idx }
                                .testTag("pdf_merge_page_preview_$idx"),
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Merged PDF page ${idx + 1} preview",
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                }
            }

            if (uiState.saveSuccessMessage != null) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_merge_save_success_banner"),
                ) {
                    Text(
                        text = uiState.saveSuccessMessage,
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
                    enabled = !uiState.isSaving,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("pdf_merge_save_btn"),
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(if (uiState.isSaving) "Saving…" else stringResource(R.string.pdf_merge_save_cta))
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("pdf_merge_share_btn"),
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
                    .testTag("pdf_merge_print_btn"),
            ) {
                Icon(Icons.Rounded.Print, null, Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(stringResource(R.string.pdf_merge_print_cta))
            }
        }
    }
}
