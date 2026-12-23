package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.CropAspectPreset
import com.example.engine.ImageTransformEngine
import com.example.engine.NormalizedCropRect
import kotlin.math.hypot
import kotlin.math.min

/**
 * Interactive crop frame overlay drawn directly over a [ContentScale.Fit] preview stage.
 * Supports dragging all 4 corner brackets (free or aspect-locked) and panning inside the crop box.
 */
@Composable
fun CompressorCropOverlay(
    imageWidth: Int,
    imageHeight: Int,
    cropRect: NormalizedCropRect,
    lockedRatio: Float?,
    stagePadding: Dp = 10.dp,
    onCropRectChange: (NormalizedCropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val currentRect by rememberUpdatedState(cropRect)
    val currentOnChange by rememberUpdatedState(onCropRectChange)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("compressor_crop_overlay"),
    ) {
        val padPx = with(density) { stagePadding.toPx() }
        val handleHitRadiusPx = with(density) { 36.dp.toPx() }
        val containerW = (constraints.maxWidth.toFloat() - padPx * 2f).coerceAtLeast(1f)
        val containerH = (constraints.maxHeight.toFloat() - padPx * 2f).coerceAtLeast(1f)

        val safeImgW = imageWidth.coerceAtLeast(1).toFloat()
        val safeImgH = imageHeight.coerceAtLeast(1).toFloat()
        val scale = min(containerW / safeImgW, containerH / safeImgH)
        val fittedW = safeImgW * scale
        val fittedH = safeImgH * scale
        val imgLeft = padPx + (containerW - fittedW) / 2f
        val imgTop = padPx + (containerH - fittedH) / 2f
        val imgAspect = safeImgW / safeImgH

        var activeHandle by remember { mutableIntStateOf(-1) }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(imageWidth, imageHeight, lockedRatio, fittedW, fittedH, imgLeft, imgTop) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val r = currentRect
                            val cLeft = imgLeft + r.left * fittedW
                            val cTop = imgTop + r.top * fittedH
                            val cRight = imgLeft + r.right * fittedW
                            val cBottom = imgTop + r.bottom * fittedH
                            val corners = listOf(
                                Offset(cLeft, cTop),
                                Offset(cRight, cTop),
                                Offset(cLeft, cBottom),
                                Offset(cRight, cBottom),
                            )
                            var bestCorner = -1
                            var bestDist = handleHitRadiusPx
                            corners.forEachIndexed { idx, pt ->
                                val d = hypot(start.x - pt.x, start.y - pt.y)
                                if (d < bestDist) {
                                    bestDist = d
                                    bestCorner = idx
                                }
                            }
                            activeHandle = when {
                                bestCorner >= 0 -> bestCorner
                                start.x in cLeft..cRight && start.y in cTop..cBottom -> 4
                                else -> -1
                            }
                        },
                        onDragEnd = { activeHandle = -1 },
                        onDragCancel = { activeHandle = -1 },
                        onDrag = { change, dragAmount ->
                            if (activeHandle < 0) return@detectDragGestures
                            change.consume()
                            val dx = dragAmount.x / fittedW.coerceAtLeast(1f)
                            val dy = dragAmount.y / fittedH.coerceAtLeast(1f)
                            val updated = if (activeHandle == 4) {
                                ImageTransformEngine.moveCropRect(currentRect, dx, dy)
                            } else {
                                ImageTransformEngine.resizeCropRectByCorner(
                                    rect = currentRect,
                                    cornerIndex = activeHandle,
                                    dx = dx,
                                    dy = dy,
                                    lockedRatio = lockedRatio,
                                    imageAspect = imgAspect,
                                )
                            }
                            currentOnChange(updated)
                        },
                    )
                },
        ) {
            val cLeft = imgLeft + cropRect.left * fittedW
            val cTop = imgTop + cropRect.top * fittedH
            val cRight = imgLeft + cropRect.right * fittedW
            val cBottom = imgTop + cropRect.bottom * fittedH
            val cWidth = (cRight - cLeft).coerceAtLeast(1f)
            val cHeight = (cBottom - cTop).coerceAtLeast(1f)

            val scrimColor = Color.Black.copy(alpha = 0.56f)
            val imgRight = imgLeft + fittedW
            val imgBottom = imgTop + fittedH

            // Scrim bands outside crop area within image bounds
            if (cTop > imgTop) {
                drawRect(scrimColor, Offset(imgLeft, imgTop), Size(fittedW, cTop - imgTop))
            }
            if (cBottom < imgBottom) {
                drawRect(scrimColor, Offset(imgLeft, cBottom), Size(fittedW, imgBottom - cBottom))
            }
            if (cLeft > imgLeft) {
                drawRect(scrimColor, Offset(imgLeft, cTop), Size(cLeft - imgLeft, cHeight))
            }
            if (cRight < imgRight) {
                drawRect(scrimColor, Offset(cRight, cTop), Size(imgRight - cRight, cHeight))
            }

            // Rule-of-thirds gridlines
            val gridColor = Color.White.copy(alpha = 0.42f)
            val thirdW = cWidth / 3f
            val thirdH = cHeight / 3f
            drawLine(gridColor, Offset(cLeft + thirdW, cTop), Offset(cLeft + thirdW, cBottom), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(cLeft + thirdW * 2f, cTop), Offset(cLeft + thirdW * 2f, cBottom), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(cLeft, cTop + thirdH), Offset(cRight, cTop + thirdH), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(cLeft, cTop + thirdH * 2f), Offset(cRight, cTop + thirdH * 2f), strokeWidth = 1.dp.toPx())

            // Crisp frame outline
            drawRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(cLeft, cTop),
                size = Size(cWidth, cHeight),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Corner L-brackets
            val arm = min(20.dp.toPx(), min(cWidth, cHeight) * 0.32f)
            val bracketStroke = 3.5.dp.toPx()
            val glowStroke = 5.5.dp.toPx()

            fun drawCornerBracket(x: Float, y: Float, dirX: Float, dirY: Float) {
                val pH = Offset(x + dirX * arm, y)
                val pV = Offset(x, y + dirY * arm)
                val corner = Offset(x, y)
                drawLine(Color.Black.copy(alpha = 0.45f), corner, pH, strokeWidth = glowStroke, cap = StrokeCap.Round)
                drawLine(Color.Black.copy(alpha = 0.45f), corner, pV, strokeWidth = glowStroke, cap = StrokeCap.Round)
                drawLine(accentColor, corner, pH, strokeWidth = bracketStroke, cap = StrokeCap.Round)
                drawLine(accentColor, corner, pV, strokeWidth = bracketStroke, cap = StrokeCap.Round)
            }

            drawCornerBracket(cLeft, cTop, 1f, 1f)
            drawCornerBracket(cRight, cTop, -1f, 1f)
            drawCornerBracket(cLeft, cBottom, 1f, -1f)
            drawCornerBracket(cRight, cBottom, -1f, -1f)
        }
    }
}

/**
 * Compact Crop & Rotate control card for the Image Compressor screen.
 */
@Composable
fun CompressorTransformCard(
    rotationDegrees: Int,
    flipHorizontal: Boolean,
    cropAspectPreset: CropAspectPreset,
    isCropModeActive: Boolean,
    hasTransformAdjustments: Boolean,
    enabled: Boolean,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onToggleFlipHorizontal: () -> Unit,
    onToggleCropMode: () -> Unit,
    onSelectCropPreset: (CropAspectPreset) -> Unit,
    onResetTransform: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("compressor_transform_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CropRotate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.compressor_transform_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (rotationDegrees != 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${rotationDegrees}°",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (hasTransformAdjustments) {
                    TextButton(
                        onClick = onResetTransform,
                        enabled = enabled,
                        modifier = Modifier.testTag("compressor_reset_transform_btn"),
                    ) {
                        Text(stringResource(R.string.compressor_reset_effects))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TransformActionButton(
                    icon = Icons.AutoMirrored.Rounded.RotateLeft,
                    label = stringResource(R.string.compressor_rotate_left),
                    selected = false,
                    enabled = enabled,
                    onClick = onRotateLeft,
                    testTag = "compressor_rotate_left_btn",
                    modifier = Modifier.weight(1f),
                )
                TransformActionButton(
                    icon = Icons.AutoMirrored.Rounded.RotateRight,
                    label = stringResource(R.string.compressor_rotate_right),
                    selected = false,
                    enabled = enabled,
                    onClick = onRotateRight,
                    testTag = "compressor_rotate_right_btn",
                    modifier = Modifier.weight(1f),
                )
                TransformActionButton(
                    icon = Icons.Rounded.Flip,
                    label = stringResource(R.string.compressor_flip_horizontal),
                    selected = flipHorizontal,
                    enabled = enabled,
                    onClick = onToggleFlipHorizontal,
                    testTag = "compressor_flip_h_btn",
                    modifier = Modifier.weight(1f),
                )
                TransformActionButton(
                    icon = if (isCropModeActive) Icons.Rounded.Check else Icons.Rounded.Crop,
                    label = if (isCropModeActive) "Done" else stringResource(R.string.compressor_crop_adjust),
                    selected = isCropModeActive || cropAspectPreset != CropAspectPreset.ORIGINAL,
                    enabled = enabled,
                    onClick = onToggleCropMode,
                    testTag = "compressor_crop_mode_btn",
                    modifier = Modifier.weight(1f),
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(CropAspectPreset.entries, key = { it.name }) { preset ->
                    FilterChip(
                        selected = cropAspectPreset == preset,
                        onClick = { onSelectCropPreset(preset) },
                        enabled = enabled,
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("compressor_crop_${preset.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun TransformActionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
