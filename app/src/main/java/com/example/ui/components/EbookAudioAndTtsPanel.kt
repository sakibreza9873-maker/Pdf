package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.store.StoreItem
import com.example.data.store.StoreUrlSanitizer
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class EbookVoiceOption(
    val voiceName: String,
    val displayName: String,
    val languageLabel: String,
    val languageCode: String,
    val qualityLabel: String,
    val isOfflineReady: Boolean,
    val voice: Voice,
)

/**
 * Extracts readable text from a rendered PDF page bitmap on-device via ML Kit OCR
 * so Automatic Read & Listen works on every PDF (digital or scanned) without requiring manual audio.
 */
suspend fun extractPageTextFromBitmap(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
    runCatching {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            result.text
                .replace(Regex("[\\t ]+"), " ")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        } finally {
            recognizer.close()
        }
    }.getOrDefault("")
}

private fun splitIntoSpeakableSentences(raw: String): List<String> {
    val clean = raw
        .replace("\r\n", "\n")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (clean.isEmpty()) return emptyList()
    val rough = clean.split(Regex("(?<=[.!?।])\\s+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val out = mutableListOf<String>()
    for (part in rough) {
        if (part.length <= 260) {
            out += part
        } else {
            // Chunk very long sentences cleanly on word boundaries
            var start = 0
            while (start < part.length) {
                val hardEnd = (start + 240).coerceAtMost(part.length)
                val splitAt = if (hardEnd < part.length) {
                    part.lastIndexOf(' ', hardEnd).takeIf { it > start + 80 } ?: hardEnd
                } else {
                    hardEnd
                }
                val slice = part.substring(start, splitAt).trim()
                if (slice.isNotEmpty()) out += slice
                start = splitAt
            }
        }
    }
    return out
}

private fun buildRankedVoiceOptions(tts: TextToSpeech): List<EbookVoiceOption> {
    val rawVoices = runCatching { tts.voices?.toList().orEmpty() }.getOrDefault(emptyList())
    if (rawVoices.isEmpty()) return emptyList()

    val preferredLocales = listOf("en-in", "hi-in", "en-us", "en-gb", "bn-in", "ta-in", "te-in", "mr-in", "gu-in", "kn-in", "ml-in", "pa-in")

    val groupedCount = mutableMapOf<String, Int>()
    return rawVoices
        .filter { v ->
            val loc = v.locale
            loc != null && loc.language.isNotBlank() && !v.name.contains("test", ignoreCase = true)
        }
        .sortedWith(
            compareBy<Voice>(
                { v ->
                    val tag = v.locale.toLanguageTag().lowercase(Locale.ROOT)
                    val idx = preferredLocales.indexOf(tag)
                    if (idx >= 0) idx else 100
                },
                { it.isNetworkConnectionRequired },
                { -it.quality },
                { it.name },
            ),
        )
        .take(60)
        .map { v ->
            val loc = v.locale
            val langDisplay = loc.getDisplayLanguage(Locale.ENGLISH).ifBlank { loc.language.uppercase(Locale.ROOT) }
            val countryDisplay = loc.getDisplayCountry(Locale.ENGLISH)
            val langHeader = if (countryDisplay.isNotBlank()) "$langDisplay ($countryDisplay)" else langDisplay
            val idx = (groupedCount[langHeader] ?: 0) + 1
            groupedCount[langHeader] = idx

            val lowerName = v.name.lowercase(Locale.ROOT)
            val styleHint = when {
                lowerName.contains("neural") || lowerName.contains("wavenet") -> "Natural"
                v.quality >= Voice.QUALITY_HIGH -> "Studio"
                v.quality >= Voice.QUALITY_NORMAL -> "Clear"
                else -> "Standard"
            }
            val qualityBadge = when {
                v.quality >= Voice.QUALITY_VERY_HIGH -> "HD Voice"
                v.quality >= Voice.QUALITY_HIGH -> "High Quality"
                !v.isNetworkConnectionRequired -> "Offline Ready"
                else -> "Standard"
            }
            EbookVoiceOption(
                voiceName = v.name,
                displayName = "$langHeader · $styleHint $idx",
                languageLabel = langDisplay,
                languageCode = loc.language.lowercase(Locale.ROOT),
                qualityLabel = qualityBadge,
                isOfflineReady = !v.isNetworkConnectionRequired,
                voice = v,
            )
        }
}

private suspend fun resolveAudioFileForPlayer(
    context: Context,
    item: StoreItem,
    onLoadChunkedAudio: (suspend (StoreItem, (Float) -> Unit) -> Result<File>)?,
    onProgress: (Float) -> Unit,
): Result<File> {
    if (item.audioChunkCount > 0 && onLoadChunkedAudio != null) {
        return onLoadChunkedAudio(item, onProgress)
    }
    val raw = item.audioUrl.trim()
    if (raw.startsWith("data:", ignoreCase = true) && raw.contains(",")) {
        return withContext(Dispatchers.IO) {
            runCatching {
                onProgress(0.45f)
                val bytes = Base64.decode(raw.substringAfter(","), Base64.DEFAULT)
                val dir = File(context.cacheDir, "store_audio").apply { mkdirs() }
                val ext = when {
                    raw.contains("audio/wav", true) -> "wav"
                    raw.contains("audio/ogg", true) -> "ogg"
                    raw.contains("audio/mp4", true) || raw.contains("audio/m4a", true) -> "m4a"
                    else -> "mp3"
                }
                val out = File(dir, "${item.itemId}_inline.$ext")
                FileOutputStream(out).use { it.write(bytes) }
                onProgress(1f)
                out
            }
        }
    }
    val safeUrl = StoreUrlSanitizer.safeHttpUrl(raw)
        ?: return Result.failure(IllegalStateException("No audio track attached to this E-book."))
    return withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "store_audio").apply { mkdirs() }
            val out = File(dir, "${item.itemId}_${safeUrl.hashCode()}.audio")
            if (out.exists() && out.length() > 100L) {
                onProgress(1f)
                return@runCatching out
            }
            val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                val total = conn.contentLengthLong.coerceAtLeast(0L)
                conn.inputStream.use { input ->
                    FileOutputStream(out).use { output ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            copied += read
                            if (total > 0L) {
                                onProgress((copied.toFloat() / total.toFloat()).coerceIn(0.08f, 0.98f))
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
            onProgress(1f)
            out
        }
    }
}

private fun formatDurationMmSs(ms: Int): String {
    val totalSec = (ms.coerceAtLeast(0) / 1000)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

/**
 * Full-featured Read & Listen Dock inside the E-book Reader:
 * - Automatic Read Aloud (Text-to-Speech) with Voice Selector (Hindi / English / Regional / Studio voices),
 *   Play/Pause/Resume, Stop, Speed (0.75x..2.0x), sentence progress, and auto-next page.
 * - Optional Uploaded Audio Track mode (when Admin uploaded an MP3/M4A/WAV or attached an Audio URL)
 *   with MediaPlayer play/pause, seek bar, duration, and speed.
 */
@Composable
fun EbookReadAndListenDock(
    item: StoreItem,
    currentPage: Int,
    totalPages: Int,
    currentPageText: String,
    isExtractingPageText: Boolean,
    chromeColor: Color,
    fgColor: Color,
    onLoadChunkedAudio: (suspend (StoreItem, (Float) -> Unit) -> Result<File>)?,
    onRequestNextPage: () -> Boolean,
    onCloseDock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hasCustomAudio = item.hasAttachedAudio
    // "TTS" (Automatic Read Aloud) or "AUDIO" (Optional Uploaded Audio Track)
    var listenMode by remember(item.itemId, hasCustomAudio) {
        mutableStateOf("TTS")
    }

    // Shared playback speed
    val speedOptions = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    // --- TTS State ---
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var availableVoices by remember { mutableStateOf<List<EbookVoiceOption>>(emptyList()) }
    var selectedVoice by remember { mutableStateOf<EbookVoiceOption?>(null) }
    var showVoicePickerDialog by remember { mutableStateOf(false) }

    var isTtsPlaying by remember { mutableStateOf(false) }
    var isTtsPaused by remember { mutableStateOf(false) }
    var autoAdvancePage by remember { mutableStateOf(true) }
    var pendingAutoPlayAfterPageTurn by remember { mutableStateOf(false) }
    var currentSentenceIndex by remember(currentPage, currentPageText) { mutableIntStateOf(0) }
    val sentences = remember(currentPage, currentPageText) {
        splitIntoSpeakableSentences(currentPageText)
    }

    // --- Optional Uploaded Audio Track (MediaPlayer) State ---
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var audioFile by remember(item.itemId) { mutableStateOf<File?>(null) }
    var audioLoading by remember(item.itemId) { mutableStateOf(false) }
    var audioLoadProgress by remember(item.itemId) { mutableFloatStateOf(0f) }
    var audioError by remember(item.itemId) { mutableStateOf<String?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var audioPositionMs by remember { mutableIntStateOf(0) }
    var audioDurationMs by remember { mutableIntStateOf(0) }

    // Helper to speak from a specific sentence index cleanly
    fun speakFromIndex(index: Int) {
        val engine = ttsEngine ?: return
        if (!ttsReady) return
        if (sentences.isEmpty()) {
            isTtsPlaying = false
            return
        }
        val safeIdx = index.coerceIn(0, sentences.lastIndex)
        currentSentenceIndex = safeIdx
        selectedVoice?.let { opt ->
            runCatching { engine.voice = opt.voice }
        }
        runCatching { engine.setSpeechRate(playbackSpeed) }
        isTtsPlaying = true
        isTtsPaused = false
        val uttId = "fsq_p${currentPage}_s${safeIdx}_${System.currentTimeMillis()}"
        engine.speak(sentences[safeIdx], TextToSpeech.QUEUE_FLUSH, null, uttId)
    }

    // Initialize Android TextToSpeech cleanly
    DisposableEffect(context) {
        var engineRef: TextToSpeech? = null
        val tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engineRef?.let { engine ->
                    val voices = buildRankedVoiceOptions(engine)
                    availableVoices = voices
                    val defaultOpt = voices.firstOrNull {
                        it.voice.locale.toLanguageTag().equals("en-IN", ignoreCase = true) && it.isOfflineReady
                    } ?: voices.firstOrNull { it.isOfflineReady } ?: voices.firstOrNull()
                    if (defaultOpt != null) {
                        selectedVoice = defaultOpt
                        runCatching { engine.voice = defaultOpt.voice }
                    } else {
                        runCatching { engine.language = Locale.getDefault() }
                    }
                    ttsReady = true
                }
            }
        }
        engineRef = tts
        ttsEngine = tts
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
            ttsEngine = null
            ttsReady = false
        }
    }

    // Attach utterance listener synced with latest sentence list and auto-advance state
    DisposableEffect(ttsEngine, sentences, currentPage, autoAdvancePage, totalPages, playbackSpeed, selectedVoice) {
        val engine = ttsEngine
        engine?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    val id = utteranceId ?: return
                    if (!id.startsWith("fsq_p${currentPage}_s")) return
                    scope.launch(Dispatchers.Main) {
                        if (!isTtsPlaying || isTtsPaused) return@launch
                        val nextIdx = currentSentenceIndex + 1
                        if (nextIdx < sentences.size) {
                            speakFromIndex(nextIdx)
                        } else if (autoAdvancePage && currentPage < totalPages - 1) {
                            pendingAutoPlayAfterPageTurn = true
                            val moved = onRequestNextPage()
                            if (!moved) {
                                pendingAutoPlayAfterPageTurn = false
                                isTtsPlaying = false
                                currentSentenceIndex = 0
                            }
                        } else {
                            isTtsPlaying = false
                            isTtsPaused = false
                            currentSentenceIndex = 0
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    scope.launch(Dispatchers.Main) {
                        isTtsPlaying = false
                    }
                }
            },
        )
        onDispose { }
    }

    // Stop speaking on manual page change unless auto-advancing
    LaunchedEffect(currentPage) {
        if (!pendingAutoPlayAfterPageTurn) {
            runCatching { ttsEngine?.stop() }
            isTtsPlaying = false
            isTtsPaused = false
            currentSentenceIndex = 0
        }
    }

    // Resume automatically once new page text finishes extracting after auto-advance
    LaunchedEffect(currentPage, currentPageText, isExtractingPageText, pendingAutoPlayAfterPageTurn, ttsReady) {
        if (pendingAutoPlayAfterPageTurn && !isExtractingPageText && ttsReady) {
            if (sentences.isNotEmpty()) {
                pendingAutoPlayAfterPageTurn = false
                speakFromIndex(0)
            } else {
                // Blank/image-only page -> stop cleanly
                pendingAutoPlayAfterPageTurn = false
                isTtsPlaying = false
            }
        }
    }

    // Pause TTS if user switches to Custom Audio Track tab
    LaunchedEffect(listenMode) {
        if (listenMode == "AUDIO") {
            runCatching { ttsEngine?.stop() }
            isTtsPlaying = false
            isTtsPaused = false
        } else {
            runCatching {
                if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
            }
            isAudioPlaying = false
        }
    }

    // Load optional uploaded Audio Track when switching to AUDIO mode
    LaunchedEffect(listenMode, item.itemId) {
        if (listenMode != "AUDIO" || !hasCustomAudio || audioFile != null) return@LaunchedEffect
        audioLoading = true
        audioError = null
        audioLoadProgress = 0.08f
        val res = resolveAudioFileForPlayer(
            context = context,
            item = item,
            onLoadChunkedAudio = onLoadChunkedAudio,
            onProgress = { p -> audioLoadProgress = p },
        )
        res.onSuccess { file ->
            audioFile = file
            runCatching {
                mediaPlayer?.release()
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    setDataSource(file.absolutePath)
                    prepare()
                    setOnCompletionListener {
                        isAudioPlaying = false
                        audioPositionMs = duration
                    }
                }
                mediaPlayer = mp
                audioDurationMs = mp.duration.coerceAtLeast(0)
                audioPositionMs = 0
            }.onFailure { err ->
                audioError = err.message ?: "Could not open audio file."
            }
        }.onFailure { err ->
            audioError = err.message ?: "Could not download audio track."
        }
        audioLoading = false
    }

    // Poll MediaPlayer position while playing
    LaunchedEffect(isAudioPlaying, mediaPlayer) {
        while (isAudioPlaying) {
            val mp = mediaPlayer ?: break
            runCatching {
                if (mp.isPlaying) {
                    audioPositionMs = mp.currentPosition
                } else {
                    isAudioPlaying = false
                }
            }
            delay(350L)
        }
    }

    // Release MediaPlayer cleanly on dispose
    DisposableEffect(item.itemId) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    // Apply live playback speed to MediaPlayer & active TTS
    LaunchedEffect(playbackSpeed) {
        runCatching { ttsEngine?.setSpeechRate(playbackSpeed) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                    }
                }
            }
        }
    }

    Surface(
        color = chromeColor,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ebook_read_listen_dock"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header row: Read & Listen badge + optional Audio Track switch + Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (listenMode == "AUDIO") Icons.Rounded.Headphones else Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (listenMode == "AUDIO") "Audio Track" else "Read & Listen",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = fgColor,
                    )
                    if (hasCustomAudio) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            onClick = { listenMode = if (listenMode == "TTS") "AUDIO" else "TTS" },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("ebook_switch_listen_source"),
                        ) {
                            Text(
                                text = if (listenMode == "TTS") "Switch to Audio File" else "Switch to Voice TTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        runCatching { ttsEngine?.stop() }
                        isTtsPlaying = false
                        isTtsPaused = false
                        runCatching { if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() }
                        isAudioPlaying = false
                        onCloseDock()
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("ebook_close_listen_dock"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Read & Listen",
                        tint = fgColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (listenMode == "TTS") {
                // Status + Sentence Progress
                val statusLine = when {
                    !ttsReady -> "Initializing speech engine..."
                    isExtractingPageText -> "Reading page ${currentPage + 1} text..."
                    sentences.isEmpty() -> "No readable text found on Page ${currentPage + 1}."
                    isTtsPlaying -> "Reading sentence ${currentSentenceIndex + 1} of ${sentences.size} · Page ${currentPage + 1}"
                    isTtsPaused -> "Paused at sentence ${currentSentenceIndex + 1} of ${sentences.size}"
                    else -> "Ready to read Page ${currentPage + 1} (${sentences.size} lines)"
                }
                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (sentences.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = {
                            if (isTtsPlaying || isTtsPaused) {
                                ((currentSentenceIndex + 1).toFloat() / sentences.size.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                    )
                }

                // Controls Row: Play/Pause, Stop, Voice Selector, Speed, Auto-Next
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledIconButton(
                        onClick = {
                            if (isTtsPlaying) {
                                runCatching { ttsEngine?.stop() }
                                isTtsPlaying = false
                                isTtsPaused = true
                            } else if (sentences.isNotEmpty() && ttsReady) {
                                val startFrom = if (isTtsPaused && currentSentenceIndex in sentences.indices) {
                                    currentSentenceIndex
                                } else {
                                    0
                                }
                                speakFromIndex(startFrom)
                            }
                        },
                        enabled = ttsReady && !isExtractingPageText && sentences.isNotEmpty(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("ebook_tts_play_pause_btn"),
                    ) {
                        if (isExtractingPageText) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = if (isTtsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isTtsPlaying) "Pause Reading" else "Play Read Aloud",
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            runCatching { ttsEngine?.stop() }
                            isTtsPlaying = false
                            isTtsPaused = false
                            currentSentenceIndex = 0
                        },
                        enabled = isTtsPlaying || isTtsPaused,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("ebook_tts_stop_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Read Aloud",
                            tint = fgColor,
                        )
                    }

                    // Voice Selector Pill
                    Surface(
                        onClick = { showVoicePickerDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("ebook_tts_voice_selector_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Select Voice",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = selectedVoice?.displayName ?: "Select Voice (${availableVoices.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Speed Cycle Pill
                    Surface(
                        onClick = {
                            val nextIdx = (speedOptions.indexOf(playbackSpeed) + 1) % speedOptions.size
                            playbackSpeed = speedOptions[nextIdx]
                            if (isTtsPlaying) {
                                // Restart current sentence smoothly at new rate
                                speakFromIndex(currentSentenceIndex)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("ebook_tts_speed_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Speed",
                                tint = fgColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${playbackSpeed}x",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = fgColor,
                            )
                        }
                    }
                }

                // Auto-next page compact row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        onClick = { autoAdvancePage = !autoAdvancePage },
                        shape = RoundedCornerShape(8.dp),
                        color = if (autoAdvancePage) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            Color.Transparent
                        },
                        border = BorderStroke(
                            1.dp,
                            if (autoAdvancePage) MaterialTheme.colorScheme.primary else fgColor.copy(alpha = 0.2f),
                        ),
                        modifier = Modifier.testTag("ebook_tts_auto_next_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = if (autoAdvancePage) MaterialTheme.colorScheme.primary else fgColor.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (autoAdvancePage) "Auto-Turn Page: ON" else "Auto-Turn Page: OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (autoAdvancePage) MaterialTheme.colorScheme.primary else fgColor.copy(alpha = 0.72f),
                            )
                        }
                    }
                    Text(
                        text = "${availableVoices.size} voices available",
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor.copy(alpha = 0.6f),
                    )
                }
            } else {
                // --- OPTIONAL UPLOADED AUDIO TRACK PLAYER ---
                when {
                    audioLoading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Loading audio track (${(audioLoadProgress * 100).toInt()}%)...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fgColor,
                                )
                                LinearProgressIndicator(
                                    progress = { audioLoadProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    audioError != null -> {
                        Text(
                            text = audioError ?: "Unable to play audio track.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    else -> {
                        val safeDuration = audioDurationMs.coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (item.audioFileName.isNotBlank()) {
                                Text(
                                    text = item.audioFileName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fgColor.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Slider(
                                value = audioPositionMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                                onValueChange = { nextPos ->
                                    audioPositionMs = nextPos.toInt()
                                    runCatching { mediaPlayer?.seekTo(nextPos.toInt()) }
                                },
                                valueRange = 0f..safeDuration.toFloat(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .testTag("ebook_audio_seekbar"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilledIconButton(
                                        onClick = {
                                            val mp = mediaPlayer ?: return@FilledIconButton
                                            runCatching {
                                                if (mp.isPlaying) {
                                                    mp.pause()
                                                    isAudioPlaying = false
                                                } else {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                        runCatching {
                                                            mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                                                        }
                                                    }
                                                    mp.start()
                                                    isAudioPlaying = true
                                                }
                                            }
                                        },
                                        enabled = mediaPlayer != null,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .testTag("ebook_audio_play_pause_btn"),
                                    ) {
                                        Icon(
                                            imageVector = if (isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isAudioPlaying) "Pause Audio" else "Play Audio",
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                mediaPlayer?.pause()
                                                mediaPlayer?.seekTo(0)
                                            }
                                            isAudioPlaying = false
                                            audioPositionMs = 0
                                        },
                                        enabled = mediaPlayer != null,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Stop Audio", tint = fgColor)
                                    }
                                    Text(
                                        text = "${formatDurationMmSs(audioPositionMs)} / ${formatDurationMmSs(audioDurationMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fgColor,
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val nextIdx = (speedOptions.indexOf(playbackSpeed) + 1) % speedOptions.size
                                        playbackSpeed = speedOptions[nextIdx]
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = fgColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Voice Selection Modal Dialog with Language Filter + Live Voice Preview
    if (showVoicePickerDialog) {
        EbookVoiceSelectorDialog(
            voices = availableVoices,
            selectedVoiceName = selectedVoice?.voiceName,
            onPreviewVoice = { opt ->
                val engine = ttsEngine ?: return@EbookVoiceSelectorDialog
                runCatching {
                    engine.stop()
                    engine.voice = opt.voice
                    engine.setSpeechRate(playbackSpeed)
                    val sample = if (opt.languageCode == "hi") {
                        "नमस्ते, यह आपकी ई-बुक पढ़ने की आवाज़ का नमूना है।"
                    } else {
                        "Hello, this is a preview of your Fasynq Read and Listen voice."
                    }
                    engine.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "preview_${opt.voiceName}")
                }
            },
            onSelectVoice = { opt ->
                selectedVoice = opt
                runCatching { ttsEngine?.voice = opt.voice }
                showVoicePickerDialog = false
                if (isTtsPlaying) {
                    speakFromIndex(currentSentenceIndex)
                }
            },
            onDismiss = { showVoicePickerDialog = false },
        )
    }
}

@Composable
private fun EbookVoiceSelectorDialog(
    voices: List<EbookVoiceOption>,
    selectedVoiceName: String?,
    onPreviewVoice: (EbookVoiceOption) -> Unit,
    onSelectVoice: (EbookVoiceOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var langFilter by remember { mutableStateOf("ALL") } // ALL, EN, HI, REGIONAL
    var search by remember { mutableStateOf("") }

    val filtered = remember(voices, langFilter, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        voices.filter { v ->
            val langOk = when (langFilter) {
                "EN" -> v.languageCode == "en"
                "HI" -> v.languageCode == "hi"
                "REGIONAL" -> v.languageCode in setOf("bn", "ta", "te", "mr", "gu", "kn", "ml", "pa", "ur", "or")
                else -> true
            }
            val qOk = q.isEmpty() ||
                v.displayName.lowercase(Locale.ROOT).contains(q) ||
                v.languageLabel.lowercase(Locale.ROOT).contains(q)
            langOk && qOk
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "Choose Reading Voice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Tap Preview to test any voice before selecting",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search Hindi, English, Tamil...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_picker_search"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("ALL" to "All", "EN" to "English", "HI" to "Hindi", "REGIONAL" to "Regional").forEach { (key, label) ->
                        FilterChip(
                            selected = langFilter == key,
                            onClick = { langFilter = key },
                            label = { Text(label) },
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching speech voices found on this device. Install additional voices in Android Settings > Accessibility > Text-to-speech.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(filtered, key = { it.voiceName }) { opt ->
                            val isSelected = opt.voiceName == selectedVoiceName
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVoice(opt) }
                                    .testTag("voice_option_${opt.voiceName}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = opt.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${opt.qualityLabel}${if (opt.isOfflineReady) " · Works Offline" else " · Online"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onPreviewVoice(opt) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 34.dp),
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Preview Voice", modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Test", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}
