package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SafePickerLaunchers
import com.example.engine.FileExportHelper
import com.example.engine.VideoBackgroundStudioEngine
import com.example.engine.VideoBgKeyMode
import com.example.engine.VideoBgReplaceMode
import com.example.engine.VideoBgMetadataInfo
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.fasynqBouncyLaunch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val STUDIO_BG_COLORS = listOf(
    0xFFFFFFFF.toInt() to "White",
    0xFF0F172A.toInt() to "Obsidian",
    0xFF7C3AED.toInt() to "Violet",
    0xFF2563EB.toInt() to "Royal Blue",
    0xFF059669.toInt() to "Emerald",
    0xFFE53935.toInt() to "Crimson",
    0xFF00C853.toInt() to "Green",
    0xFFF59E0B.toInt() to "Amber",
)

private val STUDIO_GRADIENTS = listOf(
    Triple(0xFF7C3AED.toInt(), 0xFFDB2777.toInt(), "Neon"),
    Triple(0xFF0F172A.toInt(), 0xFF1E3A8A.toInt(), "Midnight"),
    Triple(0xFF059669.toInt(), 0xFF0891B2.toInt(), "Mint"),
    Triple(0xFFEA580C.toInt(), 0xFFE53935.toInt(), "Sunset"),
)

@Composable
fun VideoBackgroundStudioPanel(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = SplashAuthColors.current
    val isDark = StudioGlass.isDarkThemeSurface()
    val accent = Color(0xFF7C3AED)

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoMeta by remember { mutableStateOf<VideoBgMetadataInfo?>(null) }
    var frameMs by remember { mutableLongStateOf(0L) }
    var sourceFrame by remember { mutableStateOf<Bitmap?>(null) }
    var processedFrame by remember { mutableStateOf<Bitmap?>(null) }
    var backdropPhoto by remember { mutableStateOf<Bitmap?>(null) }

    var keyMode by remember { mutableStateOf(VideoBgKeyMode.AUTO) }
    var customKeyColor by remember { mutableIntStateOf(AndroidColor.rgb(0, 196, 56)) }
    var replaceMode by remember { mutableStateOf(VideoBgReplaceMode.GRADIENT) }
    var bgColor by remember { mutableIntStateOf(0xFF7C3AED.toInt()) }
    var gradientEndColor by remember { mutableIntStateOf(0xFFDB2777.toInt()) }
    var sensitivity by remember { mutableFloatStateOf(0.42f) }
    var softness by remember { mutableFloatStateOf(0.30f) }
    var showOriginal by remember { mutableStateOf(false) }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            frameMs = 0L
            statusText = null
        }
    }
    val fallbackVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            frameMs = 0L
            statusText = null
        }
    }
    val backdropPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = VideoBackgroundStudioEngine.loadBackdropPhoto(context, uri)
                if (bmp != null) {
                    backdropPhoto = bmp
                    replaceMode = VideoBgReplaceMode.PHOTO
                }
            }
        }
    }

    LaunchedEffect(videoUri) {
        val uri = videoUri ?: return@LaunchedEffect
        videoMeta = VideoBackgroundStudioEngine.inspectVideo(context, uri)
        sourceFrame = VideoBackgroundStudioEngine.extractFrame(context, uri, 0L)
    }

    LaunchedEffect(videoUri, frameMs) {
        val uri = videoUri ?: return@LaunchedEffect
        sourceFrame = VideoBackgroundStudioEngine.extractFrame(context, uri, frameMs)
    }

    LaunchedEffect(sourceFrame, keyMode, customKeyColor, sensitivity, softness, replaceMode, bgColor, gradientEndColor, backdropPhoto) {
        val src = sourceFrame ?: run {
            processedFrame = null
            return@LaunchedEffect
        }
        processedFrame = withContext(Dispatchers.Default) {
            runCatching {
                VideoBackgroundStudioEngine.applyBackgroundRemoval(
                    source = src,
                    keyMode = keyMode,
                    customKeyColor = customKeyColor,
                    sensitivity = sensitivity,
                    softness = softness,
                    replaceMode = replaceMode,
                    bgColor = bgColor,
                    gradientEndColor = gradientEndColor,
                    backdropPhoto = backdropPhoto,
                )
            }.getOrNull()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("video_bg_studio_panel"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Pick Video Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = accent.copy(alpha = if (isDark) 0.16f else 0.08f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = if (isDark) 0.30f else 0.14f),
                                Color(0xFFDB2777).copy(alpha = if (isDark) 0.16f else 0.06f),
                            ),
                        ),
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Video Background Studio",
                            style = AccountType.TitleLg,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Remove or replace video background with colors, gradients, or photos.",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = {
                        SafePickerLaunchers.launch(
                            launcher = videoPicker,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                            context = context,
                            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                            onFallback = { fallbackVideoPicker.launch(arrayOf("video/*")) },
                        )
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .fasynqBouncyLaunch(targetScale = 0.96f),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (videoUri == null) "Select Video" else "Change Video",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Live Preview Canvas
        val activePreview = if (showOriginal) sourceFrame else (processedFrame ?: sourceFrame)
        if (activePreview != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0),
                border = BorderStroke(1.dp, palette.outlineVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            (activePreview.width.toFloat() / activePreview.height.coerceAtLeast(1).toFloat())
                                .coerceIn(0.6f, 1.85f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = activePreview.asImageBitmap(),
                        contentDescription = "Video preview frame",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clickable { showOriginal = !showOriginal },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Compare, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (showOriginal) "Original" else "Edited",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Timeline scrubber
            val duration = videoMeta?.durationMs ?: 0L
            if (duration > 500L) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Preview Frame", style = AccountType.LabelMd, color = palette.onSurface)
                        Text("${frameMs / 1000}s / ${duration / 1000}s", style = AccountType.LabelSm, color = accent)
                    }
                    Slider(
                        value = frameMs.toFloat(),
                        onValueChange = { frameMs = it.toLong() },
                        valueRange = 0f..duration.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    )
                }
            }
        }

        // Removal Mode Chips
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Removal Mode", style = AccountType.TitleMd, color = palette.onSurface)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoBgKeyMode.entries.forEach { mode ->
                        FilterChip(
                            selected = keyMode == mode,
                            onClick = { keyMode = mode },
                            label = { Text(mode.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.18f),
                                selectedLabelColor = accent,
                            ),
                        )
                    }
                }
                if (keyMode == VideoBgKeyMode.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0xFF00C853.toInt(), 0xFF2563EB.toInt(), 0xFFFFFFFF.toInt(), 0xFF111827.toInt()).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(
                                        width = if (customKeyColor == col) 2.5.dp else 1.dp,
                                        color = if (customKeyColor == col) accent else palette.outlineVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable { customKeyColor = col },
                            )
                        }
                    }
                }
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Strength", style = AccountType.LabelMd, color = palette.onSurface)
                        Text("${(sensitivity * 100).toInt()}%", style = AccountType.LabelSm, color = accent)
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { sensitivity = it },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    )
                }
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Edge Softness", style = AccountType.LabelMd, color = palette.onSurface)
                        Text("${(softness * 100).toInt()}%", style = AccountType.LabelSm, color = accent)
                    }
                    Slider(
                        value = softness,
                        onValueChange = { softness = it },
                        valueRange = 0.05f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    )
                }
            }
        }

        // Background Replacement Picker
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("New Background", style = AccountType.TitleMd, color = palette.onSurface)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoBgReplaceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = replaceMode == mode,
                            onClick = {
                                if (mode == VideoBgReplaceMode.PHOTO && backdropPhoto == null) {
                                    SafePickerLaunchers.launch(
                                        launcher = backdropPicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                                    )
                                }
                                replaceMode = mode
                            },
                            label = { Text(mode.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0891B2).copy(alpha = 0.18f),
                                selectedLabelColor = Color(0xFF0891B2),
                            ),
                        )
                    }
                }
                when (replaceMode) {
                    VideoBgReplaceMode.COLOR -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            STUDIO_BG_COLORS.forEach { (colorInt, label) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorInt))
                                            .border(
                                                width = if (bgColor == colorInt) 2.5.dp else 1.dp,
                                                color = if (bgColor == colorInt) accent else palette.outlineVariant,
                                                shape = CircleShape,
                                            )
                                            .clickable { bgColor = colorInt },
                                    )
                                    Text(label, fontSize = 10.sp, color = palette.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    VideoBgReplaceMode.GRADIENT -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            STUDIO_GRADIENTS.forEach { (start, end, label) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Color(start), Color(end))))
                                            .border(
                                                width = if (bgColor == start && gradientEndColor == end) 2.5.dp else 1.dp,
                                                color = if (bgColor == start && gradientEndColor == end) accent else palette.outlineVariant,
                                                shape = CircleShape,
                                            )
                                            .clickable {
                                                bgColor = start
                                                gradientEndColor = end
                                            },
                                    )
                                    Text(label, fontSize = 10.sp, color = palette.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    VideoBgReplaceMode.PHOTO -> {
                        OutlinedButton(
                            onClick = {
                                SafePickerLaunchers.launch(
                                    launcher = backdropPicker,
                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    context = context,
                                    onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (backdropPhoto == null) "Choose Background Photo" else "Change Background Photo")
                        }
                    }
                    VideoBgReplaceMode.TRANSPARENT -> {
                        Text(
                            text = "Saves the current frame with a clear transparent background (PNG).",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Export Actions
        if (videoUri != null) {
            if (isExporting) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.12f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Saving video (${(exportProgress * 100).toInt()}%)...", style = AccountType.LabelMd, color = accent)
                        LinearProgressIndicator(
                            progress = { exportProgress },
                            color = accent,
                            trackColor = palette.progressTrack,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        )
                    }
                }
            }

            if (!statusText.isNullOrBlank()) {
                Text(statusText!!, style = AccountType.BodySm, color = Color(0xFF059669), fontWeight = FontWeight.Medium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val uri = videoUri ?: return@Button
                        isExporting = true
                        exportProgress = 0f
                        statusText = null
                        scope.launch {
                            val res = VideoBackgroundStudioEngine.exportCompositedMp4(
                                context = context,
                                sourceUri = uri,
                                durationMs = videoMeta?.durationMs ?: 5000L,
                                keyMode = keyMode,
                                customKeyColor = customKeyColor,
                                sensitivity = sensitivity,
                                softness = softness,
                                replaceMode = replaceMode,
                                bgColor = bgColor,
                                gradientEndColor = gradientEndColor,
                                backdropPhoto = backdropPhoto,
                                onProgress = { p -> exportProgress = p },
                            )
                            isExporting = false
                            res.onSuccess { mp4File ->
                                val fileName = "Fasynq_VideoBG_${System.currentTimeMillis()}.mp4"
                                val saveRes = FileExportHelper.saveFileToDevice(context, mp4File, "video/mp4", fileName)
                                if (saveRes.isSuccess) {
                                    statusText = "Video saved to device: $fileName"
                                    Toast.makeText(context, "Video saved!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Could not save video.", Toast.LENGTH_SHORT).show()
                                }
                            }.onFailure {
                                Toast.makeText(context, "Video export failed on this clip. Try saving HD Frame PNG.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !isExporting,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).fasynqBouncyLaunch(targetScale = 0.96f),
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Video", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val bmp = processedFrame ?: return@OutlinedButton
                        scope.launch {
                            runCatching {
                                val file: File = FileExportHelper.createTempFile(context, "fasynq_vframe", "png")
                                withContext(Dispatchers.IO) {
                                    FileOutputStream(file).use { out ->
                                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                                    }
                                }
                                val name = "Fasynq_Frame_${System.currentTimeMillis()}.png"
                                FileExportHelper.saveFileToDevice(context, file, "image/png", name).getOrThrow()
                                name
                            }.onSuccess { name ->
                                statusText = "HD Frame saved: $name"
                                Toast.makeText(context, "Frame saved!", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "Could not save frame.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = processedFrame != null && !isExporting,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Frame", color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
