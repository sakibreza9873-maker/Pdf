package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class AudioMetadataInfo(
    val fileName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val mimeType: String,
    val codecMime: String,
    val bitrateBps: Long,
    val sampleRateHz: Int,
    val channelCount: Int,
    val title: String,
    val artist: String,
)

data class VideoMetadataInfo(
    val fileName: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val rotationDeg: Int,
    val durationMs: Long,
    val bitrateBps: Long,
    val frameRate: String,
    val aspectRatioLabel: String,
    val resolutionTier: String,
    val orientationLabel: String,
    val mimeType: String,
)

data class ZipEntrySummary(
    val name: String,
    val sizeBytes: Long,
    val compressedBytes: Long,
    val isDirectory: Boolean,
)

object AudioVideoMediaEngine {

    fun inspectAudio(context: Context, uri: Uri): Result<AudioMetadataInfo> = runCatching {
        val name = FileExportHelper.getDisplayName(context, uri)
        val size = FileExportHelper.getFileSizeBytes(context, uri)
        var durationMs = 0L
        var bitrateBps = 0L
        var mime = "audio/*"
        var title = ""
        var artist = ""

        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            bitrateBps = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: mime
            title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
            artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
        } finally {
            runCatching { mmr.release() }
        }

        var codecMime = mime
        var sampleRate = 0
        var channels = 0
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val trackMime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (trackMime.startsWith("audio/")) {
                    codecMime = trackMime
                    if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    if (durationMs == 0L && fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                    }
                    break
                }
            }
        } finally {
            runCatching { extractor.release() }
        }

        AudioMetadataInfo(
            fileName = name,
            sizeBytes = size,
            durationMs = durationMs,
            mimeType = mime,
            codecMime = codecMime,
            bitrateBps = bitrateBps,
            sampleRateHz = sampleRate,
            channelCount = channels,
            title = title,
            artist = artist,
        )
    }

    fun trimAudio(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        outputFile: File,
    ): Result<File> = runCatching {
        require(endMs > startMs) { "End time must be greater than start time." }
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            require(audioTrackIndex >= 0 && trackFormat != null) {
                "No audio track found in selected file."
            }
            val trackMime = trackFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            if (trackMime.equals("audio/raw", ignoreCase = true)) {
                throw IllegalArgumentException("Raw uncompressed WAV tracks cannot be remuxed directly into MP4; pick an M4A, AAC, or MP3 audio file.")
            }
            extractor.selectTrack(audioTrackIndex)
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(trackFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var basePtsUs = -1L

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val ptsUs = extractor.sampleTime
                if (ptsUs < startUs) {
                    extractor.advance()
                    continue
                }
                if (ptsUs > endUs) break
                if (basePtsUs < 0L) basePtsUs = ptsUs
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = (ptsUs - basePtsUs).coerceAtLeast(0L)
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(dstTrack, buffer, info)
                extractor.advance()
            }
            outputFile
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    fun inspectVideo(context: Context, uri: Uri): Result<VideoMetadataInfo> = runCatching {
        val name = FileExportHelper.getDisplayName(context, uri)
        val size = FileExportHelper.getFileSizeBytes(context, uri)
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            val rawW = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val rawH = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            val fpsRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
            } else null
            val mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "video/mp4"

            val effectiveW = if (rotation == 90 || rotation == 270) rawH else rawW
            val effectiveH = if (rotation == 90 || rotation == 270) rawW else rawH
            val gcdVal = gcd(effectiveW, effectiveH).coerceAtLeast(1)
            val ratioW = effectiveW / gcdVal
            val ratioH = effectiveH / gcdVal
            val ratioLabel = when {
                effectiveW <= 0 || effectiveH <= 0 -> "Unknown"
                ratioW == 16 && ratioH == 9 -> "16:9 (Widescreen HD)"
                ratioW == 9 && ratioH == 16 -> "9:16 (Reels / Shorts)"
                ratioW == 4 && ratioH == 3 -> "4:3 (Classic)"
                ratioW == 1 && ratioH == 1 -> "1:1 (Square)"
                ratioW == 4 && ratioH == 5 -> "4:5 (Instagram Portrait)"
                else -> "$ratioW:$ratioH"
            }
            val minDim = minOf(effectiveW, effectiveH)
            val tier = when {
                minDim >= 2160 -> "4K Ultra HD"
                minDim >= 1440 -> "2K QHD"
                minDim >= 1080 -> "1080p Full HD"
                minDim >= 720 -> "720p HD"
                minDim >= 480 -> "480p SD"
                minDim > 0 -> "${minDim}p"
                else -> "Unknown"
            }
            val orientation = when {
                effectiveW > effectiveH -> "Landscape"
                effectiveH > effectiveW -> "Portrait"
                effectiveW > 0 -> "Square"
                else -> "Unknown"
            }

            VideoMetadataInfo(
                fileName = name,
                sizeBytes = size,
                width = effectiveW,
                height = effectiveH,
                rotationDeg = rotation,
                durationMs = durationMs,
                bitrateBps = bitrate,
                frameRate = fpsRaw?.toFloatOrNull()?.let { String.format(Locale.US, "%.1f fps", it) } ?: "Standard",
                aspectRatioLabel = ratioLabel,
                resolutionTier = tier,
                orientationLabel = orientation,
                mimeType = mime,
            )
        } finally {
            runCatching { mmr.release() }
        }
    }

    fun extractVideoFrame(context: Context, uri: Uri, timeMs: Long): Result<Bitmap> = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            val frame = mmr.getFrameAtTime(timeMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: throw IllegalStateException("Could not decode video frame at ${timeMs}ms.")
            frame
        } finally {
            runCatching { mmr.release() }
        }
    }

    fun createZipArchive(context: Context, sourceUris: List<Uri>, outputZip: File): Result<Int> = runCatching {
        require(sourceUris.isNotEmpty()) { "Select at least one file to compress into a ZIP archive." }
        var addedCount = 0
        val usedNames = HashSet<String>()
        val buffer = ByteArray(32 * 1024)
        ZipOutputStream(FileOutputStream(outputZip)).use { zos ->
            sourceUris.forEachIndexed { idx, uri ->
                val rawName = FileExportHelper.getDisplayName(context, uri)
                    .substringAfterLast('/')
                    .ifBlank { "file_${idx + 1}" }
                var entryName = rawName
                var suffix = 1
                while (!usedNames.add(entryName)) {
                    val dot = rawName.lastIndexOf('.')
                    entryName = if (dot > 0) {
                        "${rawName.substring(0, dot)}_${suffix}${rawName.substring(dot)}"
                    } else {
                        "${rawName}_$suffix"
                    }
                    suffix++
                }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    zos.putNextEntry(ZipEntry(entryName))
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        zos.write(buffer, 0, read)
                    }
                    zos.closeEntry()
                    addedCount++
                }
            }
        }
        require(addedCount > 0) { "Unable to read selected files." }
        addedCount
    }

    fun inspectZipArchive(context: Context, zipUri: Uri): Result<List<ZipEntrySummary>> = runCatching {
        val entries = mutableListOf<ZipEntrySummary>()
        context.contentResolver.openInputStream(zipUri)?.use { rawIn ->
            ZipInputStream(rawIn).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entries.add(
                        ZipEntrySummary(
                            name = entry.name,
                            sizeBytes = entry.size.coerceAtLeast(0L),
                            compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory,
                        ),
                    )
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: throw IllegalStateException("Could not open ZIP file.")
        entries
    }

    fun extractZipArchive(context: Context, zipUri: Uri, destDir: File): Result<List<File>> = runCatching {
        if (!destDir.exists()) destDir.mkdirs()
        val destCanonical = destDir.canonicalPath + File.separator
        val extracted = mutableListOf<File>()
        val buffer = ByteArray(32 * 1024)
        context.contentResolver.openInputStream(zipUri)?.use { rawIn ->
            ZipInputStream(rawIn).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val safeFile = File(destDir, entry.name)
                    if (!safeFile.canonicalPath.startsWith(destCanonical)) {
                        throw SecurityException("Blocked unsafe ZIP path: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        safeFile.mkdirs()
                    } else {
                        safeFile.parentFile?.mkdirs()
                        FileOutputStream(safeFile).use { fos ->
                            var read: Int
                            while (zis.read(buffer).also { read = it } != -1) {
                                fos.write(buffer, 0, read)
                            }
                        }
                        extracted.add(safeFile)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: throw IllegalStateException("Could not open ZIP file.")
        extracted
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = kotlin.math.abs(a)
        var y = kotlin.math.abs(b)
        while (y != 0) {
            val t = y
            y = x % y
            x = t
        }
        return x
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
