package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.engine.AudioMetadataInfo
import com.example.engine.AudioVideoMediaEngine
import com.example.engine.FileExportHelper
import com.example.engine.VideoMetadataInfo
import com.example.engine.ZipEntrySummary
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.log10
import kotlin.math.sqrt

@Composable
fun AudioVideoMediaToolsScreen(
    tool: ToolDefinition,
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBack: () -> Unit,
) {
    if (tool.id in setOf(
            "pomodoro_timer",
            "habit_tracker",
            "expense_budget_logger",
            "flashcard_deck_player",
            "world_clock_planner",
            "quick_scratchpad",
        )
    ) {
        DailyProductivityToolsScreen(
            tool = tool,
            hapticEnabled = hapticEnabled,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack,
        )
        return
    }
    if (tool.id in com.example.engine.DailyUtilityMathEngine.allNewDailyToolIds) {
        DailyExtendedToolsScreen(
            tool = tool,
            hapticEnabled = hapticEnabled,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack,
        )
        return
    }
    if (com.example.engine.ExpandedCalcDailyEngine.isExpandedCalcTool(tool.id)) {
        ExpandedCalcDailyScreen(
            tool = tool,
            hapticEnabled = hapticEnabled,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack,
        )
        return
    }
    if (com.example.engine.ExpandedMediaToolsEngine.isExpandedMediaTool(tool.id)) {
        ExpandedMediaToolsUi(
            tool = tool,
            hapticEnabled = hapticEnabled,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack,
        )
        return
    }

    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)

    var showFullTextPreview by rememberSaveable { mutableStateOf(false) }
    var showFullFramePreview by rememberSaveable { mutableStateOf(false) }

    // Audio states
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioInfo by remember { mutableStateOf<AudioMetadataInfo?>(null) }
    var trimStartSec by remember { mutableFloatStateOf(0f) }
    var trimEndSec by remember { mutableFloatStateOf(15f) }
    var trimmedAudioFile by remember { mutableStateOf<File?>(null) }
    var audioStatusMsg by remember { mutableStateOf("") }

    // Voice recorder states
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var recordElapsedSec by remember { mutableLongStateOf(0L) }
    var recordAmplitude by remember { mutableFloatStateOf(0f) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlayingPreview by remember { mutableStateOf(false) }

    // Video states
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoInfo by remember { mutableStateOf<VideoMetadataInfo?>(null) }
    var seekMs by remember { mutableFloatStateOf(0f) }
    var extractedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Screen & Mic test states
    var screenTestColorIndex by remember { mutableIntStateOf(-1) }
    var micDbLevel by remember { mutableFloatStateOf(-60f) }
    var isMicMeterRunning by remember { mutableStateOf(false) }

    // ZIP Archive states
    var zipMode by rememberSaveable(tool.id) { mutableIntStateOf(0) } // 0 = Create, 1 = Inspect & Extract
    var zipOutputFile by remember { mutableStateOf<File?>(null) }
    var zipEntries by remember { mutableStateOf<List<ZipEntrySummary>>(emptyList()) }
    var extractedZipFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var zipStatusMsg by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
        if (!granted) {
            Toast.makeText(context, "Microphone permission is required for audio capture.", Toast.LENGTH_SHORT).show()
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioUri = uri
            trimmedAudioFile = null
            scope.launch {
                val info = withContext(Dispatchers.IO) { AudioVideoMediaEngine.inspectAudio(context, uri) }
                info.onSuccess {
                    audioInfo = it
                    val durSec = (it.durationMs / 1000f).coerceAtLeast(1f)
                    trimStartSec = 0f
                    trimEndSec = durSec
                    audioStatusMsg = "Loaded ${it.fileName}"
                }.onFailure { err ->
                    audioStatusMsg = err.message ?: "Failed to read audio"
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            videoUri = uri
            scope.launch {
                val info = withContext(Dispatchers.IO) { AudioVideoMediaEngine.inspectVideo(context, uri) }
                info.onSuccess { v ->
                    videoInfo = v
                    seekMs = (v.durationMs / 3f).coerceAtLeast(0f)
                    if (tool.id == "video_frame_grabber") {
                        withContext(Dispatchers.IO) {
                            AudioVideoMediaEngine.extractVideoFrame(context, uri, seekMs.toLong())
                        }.onSuccess { bmp -> extractedBitmap = bmp }
                    }
                }
            }
        }
    }

    val multiFileZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val outZip = FileExportHelper.createTempFile(context, "fasynq_bundle", "zip")
                val res = withContext(Dispatchers.IO) { AudioVideoMediaEngine.createZipArchive(context, uris, outZip) }
                res.onSuccess { count ->
                    zipOutputFile = outZip
                    zipStatusMsg = "Created ${outZip.name} ($count files, ${FileExportHelper.formatFileSize(outZip.length())})"
                }.onFailure { err ->
                    zipStatusMsg = err.message ?: "ZIP creation failed"
                }
            }
        }
    }

    val openZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val entriesRes = withContext(Dispatchers.IO) { AudioVideoMediaEngine.inspectZipArchive(context, uri) }
                entriesRes.onSuccess { list ->
                    zipEntries = list
                    val destDir = File(FileExportHelper.getTempDir(context), "unzip_${System.currentTimeMillis()}")
                    withContext(Dispatchers.IO) { AudioVideoMediaEngine.extractZipArchive(context, uri, destDir) }
                        .onSuccess { files ->
                            extractedZipFiles = files
                            zipStatusMsg = "Inspected ${list.size} entries · Extracted ${files.size} files"
                        }
                        .onFailure { err -> zipStatusMsg = err.message ?: "Extraction failed" }
                }.onFailure { err ->
                    zipStatusMsg = err.message ?: "Unable to read ZIP"
                }
            }
        }
    }

    // Recording elapsed ticker
    LaunchedEffect(isRecording) {
        if (isRecording) {
            val start = System.currentTimeMillis()
            while (isActive && isRecording) {
                recordElapsedSec = (System.currentTimeMillis() - start) / 1000L
                val amp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                recordAmplitude = (amp / 32767f).coerceIn(0f, 1f)
                delay(150L)
            }
        }
    }

    // Live Mic dB Meter loop
    @SuppressLint("MissingPermission")
    LaunchedEffect(isMicMeterRunning, hasMicPermission) {
        if (isMicMeterRunning && hasMicPermission) {
            withContext(Dispatchers.IO) {
                val sampleRate = 44100
                val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                    .coerceAtLeast(2048)
                val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
                val buf = ShortArray(minBuf / 2)
                try {
                    if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                        recorder.startRecording()
                        while (isActive && isMicMeterRunning) {
                            val read = recorder.read(buf, 0, buf.size)
                            if (read > 0) {
                                var sumSq = 0.0
                                for (i in 0 until read) {
                                    sumSq += buf[i].toDouble() * buf[i].toDouble()
                                }
                                val rms = sqrt(sumSq / read).coerceAtLeast(1.0)
                                val db = (20.0 * log10(rms / 32767.0)).toFloat().coerceIn(-60f, 0f)
                                micDbLevel = db
                            }
                            delay(80L)
                        }
                    }
                } finally {
                    runCatching { recorder.stop() }
                    runCatching { recorder.release() }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { mediaRecorder?.stop() }
            runCatching { mediaRecorder?.release() }
            runCatching { mediaPlayer?.release() }
            isMicMeterRunning = false
        }
    }

    // Fullscreen Display Dead-Pixel Test Overlay
    if (screenTestColorIndex >= 0) {
        val palettes = listOf(Color.Red, Color(0xFF00E676), Color.Blue, Color.White, Color.Black)
        val activeColor = palettes.getOrElse(screenTestColorIndex) { Color.Black }
        Dialog(
            onDismissRequest = { screenTestColorIndex = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            BackHandler { screenTestColorIndex = -1 }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(activeColor)
                    .clickable {
                        screenTestColorIndex = if (screenTestColorIndex >= palettes.lastIndex) -1 else screenTestColorIndex + 1
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(
                        text = "Tap anywhere for next color · Back to exit",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    val fullTextReport = buildString {
        audioInfo?.let { a ->
            appendLine("Audio File: ${a.fileName}")
            appendLine("Format: ${a.mimeType} (${a.codecMime})")
            appendLine("Duration: ${AudioVideoMediaEngine.formatDurationMs(a.durationMs)}")
            appendLine("Bitrate: ${if (a.bitrateBps > 0) "${a.bitrateBps / 1000} kbps" else "Variable"}")
            appendLine("Sample Rate: ${if (a.sampleRateHz > 0) "${a.sampleRateHz} Hz" else "N/A"}")
            appendLine("Channels: ${if (a.channelCount == 1) "Mono" else if (a.channelCount == 2) "Stereo" else "${a.channelCount}"}")
            appendLine("Size: ${FileExportHelper.formatFileSize(a.sizeBytes)}")
        }
        videoInfo?.let { v ->
            appendLine("Video File: ${v.fileName}")
            appendLine("Resolution: ${v.width} × ${v.height} px (${v.resolutionTier})")
            appendLine("Aspect Ratio: ${v.aspectRatioLabel} (${v.orientationLabel})")
            appendLine("Rotation Tag: ${v.rotationDeg}°")
            appendLine("Duration: ${AudioVideoMediaEngine.formatDurationMs(v.durationMs)}")
            appendLine("Frame Rate: ${v.frameRate} · Bitrate: ${v.bitrateBps / 1000} kbps")
        }
        if (zipEntries.isNotEmpty()) {
            appendLine("ZIP Entries (${zipEntries.size}):")
            zipEntries.forEach { e -> appendLine("• ${e.name} (${FileExportHelper.formatFileSize(e.sizeBytes)})") }
        }
        if (recordedFile != null) {
            appendLine("Recorded Audio: ${recordedFile?.name} (${FileExportHelper.formatFileSize(recordedFile?.length() ?: 0L)})")
        }
    }.ifBlank { "${tool.name} — Ready. Select or capture media to inspect full details." }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        GlassmorphicTopBar(
            title = tool.name,
            subtitle = tool.description,
            onBack = {
                haptics.performLightTick()
                onBack()
            },
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            bottomContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE, isHindi = false)
                    FullPreviewActionPill(
                        onClick = {
                            if (extractedBitmap != null) showFullFramePreview = true else showFullTextPreview = true
                        },
                        testTag = "media_tool_full_preview_btn",
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tool.id) {
                "audio_trimmer", "audio_info_inspector" -> {
                    Button(
                        onClick = {
                            com.example.core.SafePickerLaunchers.launch(
                                launcher = audioPicker,
                                input = arrayOf("audio/*"),
                                context = context,
                                fallbackErrorMessage = "No audio file picker available on this device.",
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_audio_btn"),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (audioInfo == null) "Select Audio File (M4A / MP3 / AAC)" else "Change Audio File")
                    }

                    audioInfo?.let { info ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = StudioGlass.cardBorder(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(info.fileName, fontWeight = FontWeight.Bold)
                                Text(
                                    "Duration: ${AudioVideoMediaEngine.formatDurationMs(info.durationMs)} · ${info.codecMime} · ${if (info.bitrateBps > 0) "${info.bitrateBps / 1000} kbps" else "VBR"} · ${info.sampleRateHz} Hz",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (tool.id == "audio_trimmer") {
                                    val maxSec = (info.durationMs / 1000f).coerceAtLeast(2f)
                                    Text(
                                        "Trim Window: ${trimStartSec.toInt()}s → ${trimEndSec.toInt()}s",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    RangeSlider(
                                        value = trimStartSec..trimEndSec,
                                        onValueChange = { r ->
                                            trimStartSec = r.start
                                            trimEndSec = r.endInclusive.coerceAtLeast(r.start + 1f)
                                        },
                                        valueRange = 0f..maxSec,
                                    )
                                    Button(
                                        onClick = {
                                            val src = audioUri ?: return@Button
                                            val outFile = FileExportHelper.createTempFile(context, "trimmed_audio", "m4a")
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) {
                                                    AudioVideoMediaEngine.trimAudio(
                                                        context, src, (trimStartSec * 1000).toLong(), (trimEndSec * 1000).toLong(), outFile,
                                                    )
                                                }
                                                res.onSuccess {
                                                    trimmedAudioFile = it
                                                    audioStatusMsg = "Trimmed ${it.name} (${FileExportHelper.formatFileSize(it.length())})"
                                                }.onFailure { err ->
                                                    audioStatusMsg = err.message ?: "Trim failed"
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("trim_audio_run_btn"),
                                    ) {
                                        Text("Trim & Prepare M4A Audio")
                                    }
                                }
                            }
                        }
                    }

                    trimmedAudioFile?.let { out ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    playOrStopAudio(out, mediaPlayer, isPlayingPreview) { mp, playing ->
                                        mediaPlayer = mp
                                        isPlayingPreview = playing
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(if (isPlayingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isPlayingPreview) "Stop" else "Preview")
                            }
                            Button(
                                onClick = {
                                    FileExportHelper.saveFileToDevice(context, out, "audio/mp4", out.name)
                                        .onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Save")
                            }
                            OutlinedButton(
                                onClick = { FileExportHelper.shareFile(context, out, "audio/mp4") },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Share")
                            }
                        }
                    }
                    if (audioStatusMsg.isNotBlank()) {
                        Text(audioStatusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                "voice_recorder" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", recordElapsedSec / 60, recordElapsedSec % 60),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            LinearProgressIndicator(
                                progress = { recordAmplitude },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                            )
                            Button(
                                onClick = {
                                    if (!hasMicPermission) {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = micPermLauncher,
                                            input = Manifest.permission.RECORD_AUDIO,
                                            context = context,
                                        )
                                        return@Button
                                    }
                                    if (!isRecording) {
                                        val dest = FileExportHelper.createTempFile(context, "voice_memo", "m4a")
                                        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                                        runCatching {
                                            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                                            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                            mr.setAudioEncodingBitRate(128000)
                                            mr.setAudioSamplingRate(44100)
                                            mr.setOutputFile(dest.absolutePath)
                                            mr.prepare()
                                            mr.start()
                                            mediaRecorder = mr
                                            recordedFile = dest
                                            isRecording = true
                                        }.onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Recorder start failed", Toast.LENGTH_SHORT).show()
                                            runCatching { mr.release() }
                                        }
                                    } else {
                                        runCatching { mediaRecorder?.stop() }
                                        runCatching { mediaRecorder?.release() }
                                        mediaRecorder = null
                                        isRecording = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) Color(0xFFDC2626) else MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("voice_record_toggle_btn"),
                            ) {
                                Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isRecording) "Stop Recording" else if (hasMicPermission) "Start Voice Recording" else "Grant Mic & Record")
                            }
                        }
                    }

                    recordedFile?.takeIf { !isRecording && it.exists() && it.length() > 0L }?.let { memo ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    playOrStopAudio(memo, mediaPlayer, isPlayingPreview) { mp, playing ->
                                        mediaPlayer = mp
                                        isPlayingPreview = playing
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(if (isPlayingPreview) "Stop" else "Play") }
                            Button(
                                onClick = {
                                    FileExportHelper.saveFileToDevice(context, memo, "audio/mp4", memo.name)
                                        .onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Save") }
                            OutlinedButton(
                                onClick = { FileExportHelper.shareFile(context, memo, "audio/mp4") },
                                modifier = Modifier.weight(1f),
                            ) { Text("Share") }
                        }
                    }
                }

                "video_frame_grabber", "video_resolution_checker" -> {
                    Button(
                        onClick = {
                            com.example.core.SafePickerLaunchers.launch(
                                launcher = videoPicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                context = context,
                                fallbackErrorMessage = "No video picker available on this device.",
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_video_btn"),
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (videoInfo == null) "Select Video (MP4 / MKV / MOV)" else "Choose Another Video")
                    }

                    videoInfo?.let { v ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = StudioGlass.cardBorder(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(v.fileName, fontWeight = FontWeight.Bold)
                                Text("${v.width} × ${v.height} · ${v.resolutionTier} · Aspect ${v.aspectRatioLabel}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Text("Orientation: ${v.orientationLabel} · Duration: ${AudioVideoMediaEngine.formatDurationMs(v.durationMs)} · ${v.frameRate}")
                            }
                        }

                        if (tool.id == "video_frame_grabber") {
                            val maxDur = v.durationMs.toFloat().coerceAtLeast(1000f)
                            Text("Frame Position: ${AudioVideoMediaEngine.formatDurationMs(seekMs.toLong())}")
                            Slider(
                                value = seekMs,
                                onValueChange = { seekMs = it },
                                onValueChangeFinished = {
                                    val src = videoUri ?: return@Slider
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            AudioVideoMediaEngine.extractVideoFrame(context, src, seekMs.toLong())
                                        }.onSuccess { extractedBitmap = it }
                                    }
                                },
                                valueRange = 0f..maxDur,
                            )
                            extractedBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Extracted Video Frame",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showFullFramePreview = true },
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val msg = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val f = FileExportHelper.createTempFile(context, "video_frame", "png")
                                                        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                                        FileExportHelper.saveFileToDevice(context, f, "image/png", f.name).getOrThrow()
                                                    }
                                                }
                                                Toast.makeText(
                                                    context,
                                                    msg.getOrElse { it.localizedMessage ?: "Could not save frame." },
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Save PNG") }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val fileRes = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val f = FileExportHelper.createTempFile(context, "video_frame", "png")
                                                        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                                        f
                                                    }
                                                }
                                                fileRes.onSuccess { f -> FileExportHelper.shareFile(context, f, "image/png") }
                                                    .onFailure { Toast.makeText(context, it.localizedMessage ?: "Share failed.", Toast.LENGTH_SHORT).show() }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Share") }
                                }
                            }
                        }
                    }
                }

                "screen_mic_test" -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("1. Screen Dead-Pixel & Color Sweep", fontWeight = FontWeight.Bold)
                            Button(
                                onClick = { screenTestColorIndex = 0 },
                                modifier = Modifier.fillMaxWidth().testTag("start_screen_test_btn"),
                            ) { Text("Launch Full-Screen RGBWB Color Test") }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("2. Live Microphone dB Level Meter", fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isMicMeterRunning) "${String.format(Locale.US, "%.1f", micDbLevel)} dBFS" else "Meter idle",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            val normalized = ((micDbLevel + 60f) / 60f).coerceIn(0f, 1f)
                            LinearProgressIndicator(progress = { normalized }, modifier = Modifier.fillMaxWidth().height(10.dp))
                            Button(
                                onClick = {
                                    if (!hasMicPermission) {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = micPermLauncher,
                                            input = Manifest.permission.RECORD_AUDIO,
                                            context = context,
                                        )
                                    } else {
                                        isMicMeterRunning = !isMicMeterRunning
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("toggle_mic_meter_btn"),
                            ) {
                                Text(if (isMicMeterRunning) "Stop Mic Test" else if (hasMicPermission) "Start Live Mic Test" else "Grant Mic Permission")
                            }
                        }
                    }
                }

                "zip_archive_tool" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = zipMode == 0, onClick = { zipMode = 0 }, label = { Text("Create ZIP") })
                        FilterChip(selected = zipMode == 1, onClick = { zipMode = 1 }, label = { Text("Inspect & Extract") })
                    }
                    if (zipMode == 0) {
                        Button(
                            onClick = {
                                com.example.core.SafePickerLaunchers.launch(
                                    launcher = multiFileZipPicker,
                                    input = arrayOf("*/*"),
                                    context = context,
                                    fallbackErrorMessage = "No file picker available on this device.",
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("create_zip_pick_files_btn"),
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Select Files to Create ZIP")
                        }
                        zipOutputFile?.let { zf ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        FileExportHelper.saveFileToDevice(context, zf, "application/zip", zf.name)
                                            .onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Save ZIP") }
                                OutlinedButton(
                                    onClick = { FileExportHelper.shareFile(context, zf, "application/zip") },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Share ZIP") }
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                com.example.core.SafePickerLaunchers.launch(
                                    launcher = openZipPicker,
                                    input = arrayOf("application/zip", "application/x-zip-compressed", "*/*"),
                                    context = context,
                                    fallbackErrorMessage = "No ZIP file picker available on this device.",
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("open_zip_archive_btn"),
                        ) { Text("Open & Extract ZIP File") }
                        extractedZipFiles.forEach { f ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = StudioGlass.cardBorder(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${f.name} (${FileExportHelper.formatFileSize(f.length())})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(onClick = { FileExportHelper.shareFile(context, f, "*/*") }) { Text("Share") }
                                }
                            }
                        }
                    }
                    if (zipStatusMsg.isNotBlank()) {
                        Text(zipStatusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (tool.id in setOf("audio_info_inspector", "video_resolution_checker")) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = fullTextReport,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Button(
                    onClick = { copyTextToClipboard(context, tool.name, fullTextReport) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Report")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showFullTextPreview) {
        FullScreenDevTextPreviewDialog(
            title = tool.name,
            content = fullTextReport,
            onCopy = { copyTextToClipboard(context, tool.name, fullTextReport) },
            onDismiss = { showFullTextPreview = false },
        )
    }
    if (showFullFramePreview && extractedBitmap != null) {
        FullScreenImagePreviewModal(
            title = tool.name,
            primaryBitmap = extractedBitmap!!,
            onDismiss = { showFullFramePreview = false },
        )
    }
}

private fun playOrStopAudio(
    file: File,
    currentPlayer: MediaPlayer?,
    isPlaying: Boolean,
    onStateChange: (MediaPlayer?, Boolean) -> Unit,
) {
    if (isPlaying && currentPlayer != null) {
        runCatching { currentPlayer.stop() }
        runCatching { currentPlayer.release() }
        onStateChange(null, false)
        return
    }
    runCatching { currentPlayer?.release() }
    val mp = MediaPlayer()
    val started = runCatching {
        mp.setDataSource(file.absolutePath)
        mp.setOnCompletionListener {
            runCatching { mp.release() }
            onStateChange(null, false)
        }
        mp.prepare()
        mp.start()
        true
    }.getOrElse {
        runCatching { mp.release() }
        onStateChange(null, false)
        false
    }
    if (started) {
        onStateChange(mp, true)
    }
}
