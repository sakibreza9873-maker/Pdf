package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.PgBackgroundMode
import com.example.ui.components.AdvancedOptionsPanel
import com.example.ui.components.EasyShareActionButton
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.NextActionChainSection
import com.example.ui.components.NextChainAction
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.PgPointerTool
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun PgBrushControlPanel(
    pointerTool: PgPointerTool,
    onSelectPointerTool: (PgPointerTool) -> Unit,
    brushSize: Float,
    onBrushSizeChange: (Float) -> Unit,
    brushHardness: Float,
    onBrushHardnessChange: (Float) -> Unit,
    fingerOffsetDp: Float,
    onFingerOffsetChange: (Float) -> Unit,
    onResetMaskToAuto: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            FilterChip(
                selected = pointerTool == PgPointerTool.ERASE,
                onClick = { onSelectPointerTool(PgPointerTool.ERASE) },
                label = { Text("Erase", maxLines = 1) },
                leadingIcon = {
                    LuminousVectorIcon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        size = 16.dp,
                        active = pointerTool == PgPointerTool.ERASE,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pg_tool_erase"),
            )
            FilterChip(
                selected = pointerTool == PgPointerTool.RESTORE,
                onClick = { onSelectPointerTool(PgPointerTool.RESTORE) },
                label = { Text("Restore", maxLines = 1) },
                leadingIcon = {
                    LuminousVectorIcon(
                        imageVector = Icons.Rounded.Healing,
                        contentDescription = null,
                        size = 16.dp,
                        active = pointerTool == PgPointerTool.RESTORE,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pg_tool_restore"),
            )
            FilterChip(
                selected = pointerTool == PgPointerTool.ZOOM_PAN,
                onClick = { onSelectPointerTool(PgPointerTool.ZOOM_PAN) },
                label = { Text("Zoom", maxLines = 1) },
                leadingIcon = {
                    LuminousVectorIcon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        size = 16.dp,
                        active = pointerTool == PgPointerTool.ZOOM_PAN,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pg_tool_zoom"),
            )
        }

        PgSliderRow(
            label = "Brush Size",
            valueText = "${brushSize.toInt()} px",
            value = brushSize,
            range = 10f..76f,
            onChange = onBrushSizeChange,
            testTag = "pg_brush_size_slider",
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            listOf(16f to "Fine (16)", 28f to "Medium (28)", 48f to "Broad (48)").forEach { (preset, label) ->
                val isSelected = kotlin.math.abs(brushSize - preset) <= 2f
                FilterChip(
                    selected = isSelected,
                    onClick = { onBrushSizeChange(preset) },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pg_brush_preset_${preset.toInt()}"),
                )
            }
        }

        AdvancedOptionsPanel(
            title = "Advanced Brush",
            summary = "Hardness ${(brushHardness * 100).toInt()}% · Offset ${fingerOffsetDp.toInt()} dp",
            testTag = "pg_advanced_brush_panel",
        ) {
            PgSliderRow(
                label = "Hardness",
                valueText = "${(brushHardness * 100).toInt()}%",
                value = brushHardness,
                range = 0.15f..0.98f,
                onChange = onBrushHardnessChange,
                testTag = "pg_brush_hardness_slider",
            )
            PgSliderRow(
                label = "Finger Offset",
                valueText = "${fingerOffsetDp.toInt()} dp",
                value = fingerOffsetDp,
                range = 0f..80f,
                onChange = onFingerOffsetChange,
                testTag = "pg_finger_offset_slider",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pinch with 2 fingers anytime to zoom & pan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onResetMaskToAuto,
                    modifier = Modifier.testTag("pg_reset_brush_btn"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(StudioGrid.Space4))
                    Text("Reset Auto")
                }
            }
        }
    }
}

private enum class PgBgCategory(val label: String) {
    ALL("All"),
    BLUR("Blur"),
    TEMPLATES("Templates"),
    GRADIENTS("Gradients"),
    SOLIDS("Solids"),
}

private data class PgTemplateOption(
    val mode: PgBackgroundMode,
    val label: String,
    val category: PgBgCategory,
    val drawableRes: Int? = null,
    val gradientColors: List<Color> = emptyList(),
)

@Composable
internal fun PgBackgroundControlPanel(
    bgMode: PgBackgroundMode,
    onBgModeChange: (PgBackgroundMode) -> Unit,
    solidColor: Color,
    onSolidColorChange: (Color) -> Unit,
    bgBlurRadius: Float,
    onBgBlurRadiusChange: (Float) -> Unit,
    subjectShadowEnabled: Boolean,
    onToggleSubjectShadow: (Boolean) -> Unit,
    hasCustomBg: Boolean,
    onPickCustomBg: () -> Unit,
) {
    val teal = MaterialTheme.colorScheme.primary
    var selectedCategory by remember { mutableStateOf(PgBgCategory.ALL) }

    val allTemplates = listOf(
        PgTemplateOption(
            mode = PgBackgroundMode.TRANSPARENT,
            label = "Transparent",
            category = PgBgCategory.TEMPLATES,
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.BLUR_ORIGINAL,
            label = "Blur BG",
            category = PgBgCategory.BLUR,
            gradientColors = listOf(Color(0xFF0F172A), Color(0xFF334155), Color(0xFF0EA5E9)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_PASSPORT_WHITE,
            label = "Passport",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFE2E8F0)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_VISA_BLUE,
            label = "Visa Blue",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFFE0F2FE), Color(0xFFBFDBFE), Color(0xFF93C5FD)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_ECOM_PODIUM,
            label = "Podium",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0), Color(0xFF94A3B8)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_LINKEDIN_EXEC,
            label = "Executive",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFF0F172A), Color(0xFF1E3A5F), Color(0xFF0284C7)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_EDITORIAL_CREAM,
            label = "Cream",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFFFFFBF2), Color(0xFFFEF3C7), Color(0xFFFDE68A)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_BOTANICAL_MINT,
            label = "Botanical",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFFECFDF5), Color(0xFFA7F3D0), Color(0xFF6EE7B7)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_NEON_RIM,
            label = "Cyber Rim",
            category = PgBgCategory.GRADIENTS,
            gradientColors = listOf(Color(0xFF090D16), Color(0xFF4C1D95), Color(0xFF06B6D4)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_STUDIO,
            label = "Studio Warm",
            category = PgBgCategory.TEMPLATES,
            drawableRes = R.drawable.img_bg_studio_minimal_1795492297797,
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_GRADIENT,
            label = "Teal Mesh",
            category = PgBgCategory.GRADIENTS,
            drawableRes = R.drawable.img_bg_gradient_mesh_1795492263431,
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_SLATE_GRADIENT,
            label = "Midnight",
            category = PgBgCategory.GRADIENTS,
            gradientColors = listOf(Color(0xFF0B0F17), Color(0xFF132A38), Color(0xFF14B8A6)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_SUNSET_GLOW,
            label = "Sunset",
            category = PgBgCategory.GRADIENTS,
            gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF9D174D), Color(0xFFF59E0B)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_SOFT_DAYLIGHT,
            label = "Daylight",
            category = PgBgCategory.GRADIENTS,
            gradientColors = listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE), Color(0xFFCBD5E1)),
        ),
        PgTemplateOption(
            mode = PgBackgroundMode.TEMPLATE_ARCHITECTURAL,
            label = "Studio Floor",
            category = PgBgCategory.TEMPLATES,
            gradientColors = listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFF94A3B8)),
        ),
    )

    val filteredTemplates = remember(selectedCategory) {
        when (selectedCategory) {
            PgBgCategory.ALL -> allTemplates
            PgBgCategory.BLUR -> allTemplates.filter { it.category == PgBgCategory.BLUR || it.mode == PgBackgroundMode.TRANSPARENT }
            PgBgCategory.TEMPLATES -> allTemplates.filter { it.category == PgBgCategory.TEMPLATES }
            PgBgCategory.GRADIENTS -> allTemplates.filter { it.category == PgBgCategory.GRADIENTS }
            PgBgCategory.SOLIDS -> emptyList()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
        // Category filter pills + Subject Drop Shadow quick toggle
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(PgBgCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label, maxLines = 1) },
                    modifier = Modifier.testTag("pg_bg_cat_${cat.name.lowercase()}"),
                )
            }
            if (bgMode != PgBackgroundMode.TRANSPARENT) {
                item(key = "subject_shadow_toggle") {
                    FilterChip(
                        selected = subjectShadowEnabled,
                        onClick = { onToggleSubjectShadow(!subjectShadowEnabled) },
                        label = { Text("Drop Shadow", maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        modifier = Modifier.testTag("pg_subject_shadow_toggle"),
                    )
                }
            }
        }

        if (bgMode == PgBackgroundMode.BLUR_ORIGINAL) {
            PgSliderRow(
                label = "Blur Strength",
                valueText = "${bgBlurRadius.roundToInt()} px",
                value = bgBlurRadius,
                range = 4f..32f,
                onChange = onBgBlurRadiusChange,
                testTag = "pg_bg_blur_radius_slider",
            )
        }

        if (selectedCategory != PgBgCategory.SOLIDS) {
            Text(
                text = "Studio Backdrops, Blur & Templates",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                items(filteredTemplates, key = { it.mode.name }) { tpl ->
                    val selected = bgMode == tpl.mode
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                        modifier = Modifier
                            .width(70.dp)
                            .clip(StudioGrid.ShapeSm)
                            .clickable { onBgModeChange(tpl.mode) }
                            .padding(vertical = 2.dp)
                            .testTag("pg_bg_${tpl.mode.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(StudioGrid.ShapeSm)
                                .border(
                                    width = if (selected) 2.5.dp else StudioGrid.HairlineBorder,
                                    color = if (selected) teal else MaterialTheme.colorScheme.outlineVariant,
                                    shape = StudioGrid.ShapeSm,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                tpl.mode == PgBackgroundMode.TRANSPARENT -> {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val cell = 12f
                                        val cols = (size.width / cell).toInt() + 1
                                        val rows = (size.height / cell).toInt() + 1
                                        for (r in 0 until rows) {
                                            for (c in 0 until cols) {
                                                drawRect(
                                                    color = if ((r + c) % 2 == 0) Color(0xFF1F2937) else Color(0xFF334155),
                                                    topLeft = Offset(c * cell, r * cell),
                                                    size = Size(cell, cell),
                                                )
                                            }
                                        }
                                    }
                                }
                                tpl.mode == PgBackgroundMode.BLUR_ORIGINAL -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(tpl.gradientColors)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BlurOn,
                                            contentDescription = "Blur background",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                tpl.drawableRes != null -> {
                                    Image(
                                        painter = painterResource(tpl.drawableRes),
                                        contentDescription = tpl.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(tpl.gradientColors)),
                                    )
                                }
                            }
                        }
                        Text(
                            text = tpl.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) teal else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                item(key = "custom_image") {
                    val selected = bgMode == PgBackgroundMode.CUSTOM_IMAGE
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                        modifier = Modifier
                            .width(70.dp)
                            .clip(StudioGrid.ShapeSm)
                            .clickable(onClick = onPickCustomBg)
                            .padding(vertical = 2.dp)
                            .testTag("pg_bg_custom_image"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(StudioGrid.ShapeSm)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                .border(
                                    width = if (selected) 2.5.dp else StudioGrid.HairlineBorder,
                                    color = if (selected) teal else MaterialTheme.colorScheme.outlineVariant,
                                    shape = StudioGrid.ShapeSm,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            LuminousVectorIcon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Choose custom background image",
                                size = 24.dp,
                                active = true,
                            )
                        }
                        Text(
                            text = if (hasCustomBg) "Change" else "Custom",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) teal else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (selectedCategory == PgBgCategory.ALL || selectedCategory == PgBgCategory.SOLIDS) {
            Text(
                text = "Solid Colors",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
                val palette = listOf(
                    Color.White,
                    Color(0xFF0B0F17),
                    Color(0xFF1E293B),
                    Color(0xFF14B8A6),
                    Color(0xFF0284C7),
                    Color(0xFF3B82F6),
                    Color(0xFF1E3A8A),
                    Color(0xFFF43F5E),
                    Color(0xFFF59E0B),
                    Color(0xFF10B981),
                    Color(0xFF8B5CF6),
                    Color(0xFFFEF3C7),
                    Color(0xFFFCA5A5),
                    Color(0xFFA7F3D0),
                    Color(0xFFDDD6FE),
                    Color(0xFFE2E8F0),
                )
                items(palette) { color ->
                    val isSel = bgMode == PgBackgroundMode.SOLID_COLOR && solidColor == color
                    Box(
                        modifier = Modifier
                            .size(StudioGrid.TouchTarget)
                            .clip(CircleShape)
                            .clickable { onSolidColorChange(color) }
                            .testTag("pg_solid_color_${color.hashCode()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSel) 3.dp else StudioGrid.HairlineBorder,
                                    color = if (isSel) teal else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PgAdjustControlPanel(
    aspectRatio: String,
    onAspectRatioChange: (String) -> Unit,
    scalePercent: Int,
    onScalePercentChange: (Int) -> Unit,
    cropZoom: Float,
    onCropZoomChange: (Float) -> Unit,
    cropOffsetX: Float,
    onCropOffsetXChange: (Float) -> Unit,
    cropOffsetY: Float,
    onCropOffsetYChange: (Float) -> Unit,
    edgeSmooth: Int,
    onEdgeSmoothChange: (Int) -> Unit,
    featherLevel: Int,
    onFeatherLevelChange: (Int) -> Unit,
    autoSensitivity: Float,
    onAutoSensitivityChange: (Float) -> Unit,
    targetOutputWidth: Int,
    targetOutputHeight: Int,
    hasEdits: Boolean,
    onResetAdjustments: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            ) {
                Text(
                    text = if (targetOutputWidth > 0 && targetOutputHeight > 0) {
                        "HD Output: $targetOutputWidth × $targetOutputHeight px"
                    } else {
                        "Aspect Ratio & Framing"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
                )
            }
            if (hasEdits) {
                TextButton(
                    onClick = onResetAdjustments,
                    modifier = Modifier.testTag("pg_reset_adjustments_btn"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(StudioGrid.Space4))
                    Text("Reset")
                }
            }
        }

        // Aspect Ratio Presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
            items(listOf("ORIGINAL", "1:1", "4:3", "16:9", "3:4", "9:16")) { ratio ->
                FilterChip(
                    selected = aspectRatio == ratio,
                    onClick = { onAspectRatioChange(ratio) },
                    label = { Text(ratio) },
                    modifier = Modifier.testTag("pg_ratio_${ratio.lowercase()}"),
                )
            }
        }

        PgSliderRow(
            label = "Auto Cutout",
            valueText = "${(autoSensitivity * 100).roundToInt()}%",
            value = autoSensitivity,
            range = 0.12f..0.82f,
            onChange = onAutoSensitivityChange,
            testTag = "pg_auto_sensitivity_slider",
        )

        // Progressive Disclosure: Crop & Resize Controls
        AdvancedOptionsPanel(
            title = "Crop & Resize",
            summary = "Crop ${String.format(Locale.US, "%.1fx", cropZoom)} · Resize $scalePercent%",
            testTag = "pg_crop_resize_panel",
        ) {
            PgSliderRow(
                label = "Crop Zoom",
                valueText = String.format(Locale.US, "%.1fx", cropZoom),
                value = cropZoom,
                range = 1f..2.5f,
                onChange = onCropZoomChange,
                testTag = "pg_crop_zoom_slider",
            )
            if (cropZoom > 1.02f || aspectRatio != "ORIGINAL") {
                PgSliderRow(
                    label = "Crop Shift X",
                    valueText = "${(cropOffsetX * 100).roundToInt()}%",
                    value = cropOffsetX,
                    range = -1f..1f,
                    onChange = onCropOffsetXChange,
                    testTag = "pg_crop_offset_x_slider",
                )
                PgSliderRow(
                    label = "Crop Shift Y",
                    valueText = "${(cropOffsetY * 100).roundToInt()}%",
                    value = cropOffsetY,
                    range = -1f..1f,
                    onChange = onCropOffsetYChange,
                    testTag = "pg_crop_offset_y_slider",
                )
            }
            PgSliderRow(
                label = "Resize Scale",
                valueText = "$scalePercent%",
                value = scalePercent.toFloat(),
                range = 25f..100f,
                onChange = { onScalePercentChange(it.roundToInt()) },
                testTag = "pg_resize_scale_slider",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                listOf(100 to "100% HD", 75 to "75%", 50 to "50%").forEach { (pct, label) ->
                    FilterChip(
                        selected = scalePercent == pct,
                        onClick = { onScalePercentChange(pct) },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Progressive Disclosure: Edge Smoothing & Feathering
        AdvancedOptionsPanel(
            title = "Edge Smooth & Feather",
            summary = "Smooth $edgeSmooth · Feather $featherLevel",
            testTag = "pg_edge_refinement_panel",
        ) {
            PgSliderRow(
                label = "Edge Smooth",
                valueText = "$edgeSmooth",
                value = edgeSmooth.toFloat(),
                range = 0f..4f,
                onChange = { onEdgeSmoothChange(it.roundToInt()) },
                testTag = "pg_edge_smooth_slider",
            )
            PgSliderRow(
                label = "Edge Feather",
                valueText = "$featherLevel",
                value = featherLevel.toFloat(),
                range = 0f..6f,
                onChange = { onFeatherLevelChange(it.roundToInt()) },
                testTag = "pg_edge_feather_slider",
            )
        }
    }
}

@Composable
internal fun PgExportOptionsPanel(
    hdExportEnabled: Boolean,
    onToggleHdExport: (Boolean) -> Unit,
    jpgQuality: Int,
    onJpgQualityChange: (Int) -> Unit,
    targetWidthPx: Int,
    targetHeightPx: Int,
    isExporting: Boolean,
    onExport: (asPng: Boolean, whiteBg: Boolean, forceTransparent: Boolean) -> Unit,
    onEasyShare: () -> Unit,
    onShare: () -> Unit,
    onChainToTool: (String) -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
        // Resolution Quality Selector (HD vs Standard) + JPG Quality
        Surface(
            shape = StudioGrid.ShapeMd,
            color = StudioGlass.glassContainerColor(),
            border = StudioGlass.cardBorder(highlighted = false),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioGlass.cardBrush(accentHighlight = false))
                    .padding(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        LuminousVectorIcon(
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = null,
                            size = 20.dp,
                            active = true,
                        )
                        Text(
                            text = "Export Resolution",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (targetWidthPx > 0 && targetHeightPx > 0) {
                        Text(
                            text = "$targetWidthPx × $targetHeightPx px",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    FilterChip(
                        selected = hdExportEnabled,
                        onClick = { onToggleHdExport(true) },
                        label = { Text("HD Resolution", maxLines = 1) },
                        leadingIcon = if (hdExportEnabled) {
                            { Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pg_export_mode_hd"),
                    )
                    FilterChip(
                        selected = !hdExportEnabled,
                        onClick = { onToggleHdExport(false) },
                        label = { Text("Standard Fast", maxLines = 1) },
                        leadingIcon = if (!hdExportEnabled) {
                            { Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pg_export_mode_standard"),
                    )
                }
                PgSliderRow(
                    label = "JPG Quality",
                    valueText = "$jpgQuality%",
                    value = jpgQuality.toFloat(),
                    range = 75f..100f,
                    onChange = { onJpgQualityChange(it.roundToInt()) },
                    testTag = "pg_jpg_quality_slider",
                )
            }
        }

        // Primary HD PNG Save to Gallery
        Button(
            onClick = { onExport(true, false, false) },
            enabled = !isExporting,
            modifier = Modifier
                .fillMaxWidth()
                .height(StudioGrid.PrimaryButtonHeight)
                .testTag("pg_export_hd_png"),
            shape = StudioGrid.ShapeMd,
        ) {
            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
            Spacer(Modifier.width(StudioGrid.Space8))
            Text(if (hdExportEnabled) "Save HD PNG to Gallery" else "Save PNG to Gallery")
        }

        // Transparent PNG + HD JPG pair
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            OutlinedButton(
                onClick = { onExport(true, false, true) },
                enabled = !isExporting,
                modifier = Modifier
                    .weight(1f)
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pg_export_transparent_png"),
                shape = StudioGrid.ShapeMd,
            ) {
                Text("Transparent PNG", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onExport(false, false, false) },
                enabled = !isExporting,
                modifier = Modifier
                    .weight(1f)
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pg_export_jpg"),
                shape = StudioGrid.ShapeMd,
            ) {
                Text(if (hdExportEnabled) "HD JPG ($jpgQuality%)" else "JPG ($jpgQuality%)", maxLines = 1)
            }
        }

        OutlinedButton(
            onClick = { onExport(false, true, false) },
            enabled = !isExporting,
            modifier = Modifier
                .fillMaxWidth()
                .height(StudioGrid.PrimaryButtonHeight)
                .testTag("pg_export_white_jpg"),
            shape = StudioGrid.ShapeMd,
        ) {
            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
            Spacer(Modifier.width(StudioGrid.Space8))
            Text("White Studio Background JPG")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            EasyShareActionButton(
                onClick = onEasyShare,
                enabled = !isExporting,
                modifier = Modifier.weight(1.1f),
                testTag = "pg_export_easy_share",
            )
            OutlinedButton(
                onClick = onShare,
                enabled = !isExporting,
                modifier = Modifier
                    .weight(0.9f)
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pg_export_share"),
                shape = StudioGrid.ShapeSm,
            ) {
                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text("Quick Send", maxLines = 1)
            }
        }

        NextActionChainSection(
            actions = listOf(
                NextChainAction("jpg_to_pdf", "Image to PDF", "Build A4 PDF", Icons.Rounded.PictureAsPdf),
                NextChainAction("exam_photo_resizer", "Exam Resizer", "Exact KB & px", Icons.Rounded.PhotoSizeSelectLarge),
                NextChainAction("image_compressor", "Compress", "Reduce size", Icons.Rounded.Compress),
                NextChainAction("in_image_text_editor", "Edit Text", "Replace words", Icons.Rounded.TextFields),
            ),
            onSelectTool = onChainToTool,
        )

        // On-Device Privacy & Auto Temp Cleanup note
        Surface(
            shape = StudioGrid.ShapeSm,
            color = StudioGlass.glassContainerColor(),
            border = StudioGlass.cardBorder(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                LuminousVectorIcon(
                    imageVector = Icons.Rounded.CleaningServices,
                    contentDescription = null,
                    size = 16.dp,
                    active = true,
                )
                Text(
                    text = "100% on-device processing · Zero image uploads · Temporary files auto-cleaned",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun PgSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(88.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(48.dp),
            textAlign = TextAlign.End,
            maxLines = 1,
        )
    }
}
