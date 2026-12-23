package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.rememberReducedMotion
import java.util.Locale

/**
 * Compact, high-visibility pill button that launches the full-screen zoomable studio preview.
 */
@Composable
fun FullPreviewActionPill(
    onClick: () -> Unit,
    label: String = "Full Preview",
    modifier: Modifier = Modifier,
    testTag: String = "full_preview_btn",
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
        modifier = modifier
            .wrapContentWidth(unbounded = false)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Fullscreen,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

/**
 * Edge-to-Edge Full-Screen Interactive Studio Preview Modal.
 * Supports:
 * - Pinch-to-zoom (1.0x to 5.0x) + Pan + Double-tap quick zoom/reset
 * - Quick +/- Zoom step buttons and 1x Reset button
 * - Original vs Processed 1-tap comparison toggle (when originalBitmap is supplied)
 * - Studio Backdrop switcher (Checkerboard Transparency, Studio Dark, Pure White)
 * - Live dimensions & metadata HUD
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenImagePreviewModal(
    title: String,
    primaryBitmap: Bitmap,
    originalBitmap: Bitmap? = null,
    primaryLabel: String = "Processed Result",
    originalLabel: String = "Original",
    subtitleMeta: String = "${primaryBitmap.width} × ${primaryBitmap.height} px",
    onDismiss: () -> Unit,
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showOriginal by remember { mutableStateOf(false) }
    // 0 = Checkerboard, 1 = Dark Studio, 2 = Pure White
    var backdropMode by remember { mutableIntStateOf(0) }
    val reducedMotion = rememberReducedMotion()
    val isDark = StudioGlass.isDarkThemeSurface()
    val modalBg = MaterialTheme.colorScheme.background
    val chromeBg = StudioGlass.modalContainerColor().copy(alpha = 0.96f)
    val chromeTitleColor = MaterialTheme.colorScheme.onSurface
    val chromeSubColor = MaterialTheme.colorScheme.onSurfaceVariant
    val chromeIconBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    val chromeBorder = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant)
    val entranceScale = remember { Animatable(if (reducedMotion) 1f else 0.93f) }
    val entranceAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            entranceAlpha.animateTo(1f)
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val activeBitmap = if (showOriginal && originalBitmap != null) originalBitmap else primaryBitmap
    val activeBitmapInfo = remember(activeBitmap, showOriginal, subtitleMeta) {
        if (showOriginal && originalBitmap != null) {
            "$originalLabel · ${originalBitmap.width} × ${originalBitmap.height} px"
        } else {
            subtitleMeta.ifBlank { "${primaryBitmap.width} × ${primaryBitmap.height} px" }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                    alpha = entranceAlpha.value
                }
                .testTag("full_screen_preview_modal"),
            color = modalBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Glass Header Bar
                Surface(
                    shape = StudioGrid.ShapeLg,
                    color = chromeBg,
                    border = chromeBorder,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = chromeTitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = activeBitmapInfo,
                                style = MaterialTheme.typography.labelSmall,
                                color = chromeSubColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1fx", zoomScale),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("full_preview_close_btn"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(chromeIconBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close Full Preview",
                                        tint = chromeTitleColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive Zoom & Pan Canvas Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 10.dp)
                        .clip(StudioGrid.ShapeXl)
                        .border(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant, StudioGrid.ShapeXl)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.05f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.5f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (zoomScale * zoom).coerceIn(1f, 5f)
                                zoomScale = newScale
                                if (newScale <= 1.02f) {
                                    panOffset = Offset.Zero
                                } else {
                                    val maxOffset = 750f * (newScale - 1f)
                                    panOffset = Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                                        y = (panOffset.y + pan.y).coerceIn(-maxOffset, maxOffset),
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Studio Backdrop Layer
                    when (backdropMode) {
                        0 -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cell = 18.dp.toPx()
                                val cols = (size.width / cell).toInt() + 1
                                val rows = (size.height / cell).toInt() + 1
                                val light = if (isDark) Color(0xFF283142) else Color(0xFFF1F5F9)
                                val dark = if (isDark) Color(0xFF1A212E) else Color(0xFFE2E8F0)
                                for (r in 0..rows) {
                                    for (c in 0..cols) {
                                        drawRect(
                                            color = if ((r + c) % 2 == 0) light else dark,
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell, cell),
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF0A0D12)),
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White),
                            )
                        }
                    }

                    Image(
                        bitmap = remember(activeBitmap) { activeBitmap.asImageBitmap() },
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            },
                    )

                    // Top-left status badge inside stage
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = if (showOriginal && originalBitmap != null) {
                                "VIEWING: ${originalLabel.uppercase(Locale.US)}"
                            } else {
                                "VIEWING: ${primaryLabel.uppercase(Locale.US)} · PINCH OR DOUBLE-TAP TO ZOOM"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                // Bottom Studio Control Dock
                Surface(
                    shape = StudioGrid.ShapeLg,
                    color = chromeBg,
                    border = chromeBorder,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Zoom controls
                            Row(
                                modifier = Modifier.align(Alignment.CenterVertically),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = (zoomScale - 0.5f).coerceAtLeast(1f)
                                        zoomScale = next
                                        if (next <= 1.02f) panOffset = Offset.Zero
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(chromeIconBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom Out", tint = chromeTitleColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(chromeIconBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset Zoom 1x", tint = chromeTitleColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        zoomScale = (zoomScale + 0.5f).coerceAtMost(5f)
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(chromeIconBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom In", tint = chromeTitleColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            // Backdrop switcher & Before/After comparison toggle
                            FlowRow(
                                modifier = Modifier.align(Alignment.CenterVertically),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = true,
                                    onClick = { backdropMode = (backdropMode + 1) % 3 },
                                    label = {
                                        Text(
                                            text = when (backdropMode) {
                                                0 -> "Grid BG"
                                                1 -> "Dark BG"
                                                else -> "White BG"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = chromeIconBg,
                                        selectedLabelColor = chromeTitleColor,
                                        selectedLeadingIconColor = chromeTitleColor,
                                    ),
                                )

                                if (originalBitmap != null) {
                                    FilterChip(
                                        selected = showOriginal,
                                        onClick = { showOriginal = !showOriginal },
                                        label = {
                                            Text(
                                                text = if (showOriginal) "Original" else "Compare",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                            containerColor = chromeIconBg,
                                            labelColor = chromeTitleColor,
                                            iconColor = chromeTitleColor,
                                        ),
                                        modifier = Modifier.testTag("full_preview_compare_toggle"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
