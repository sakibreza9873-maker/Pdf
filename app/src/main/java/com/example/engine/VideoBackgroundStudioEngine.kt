package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class VideoBgKeyMode(val label: String) {
    AUTO("Auto Smart"),
    GREEN("Green Screen"),
    BLUE("Blue Screen"),
    CUSTOM("Custom Color"),
}

enum class VideoBgReplaceMode(val label: String) {
    COLOR("Studio Color"),
    GRADIENT("Gradient"),
    PHOTO("Custom Photo"),
    TRANSPARENT("Clear PNG"),
}

data class VideoBgMetadataInfo(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val displayName: String,
)

/**
 * 100% on-device Video Background Remover & Replacer Engine.
 * Supports smart edge-sampled auto cutout, chroma-key (green/blue/custom), feather softness,
 * studio color / gradient / custom photo backgrounds, HD PNG frame save, and real MP4 export
 * using Android MediaCodec (Surface Canvas) + MediaMuxer with zero native C++ dependency.
 */
object VideoBackgroundStudioEngine {

    suspend fun inspectVideo(context: Context, uri: Uri): VideoBgMetadataInfo? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val label = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Selected Video" } ?: "Selected Video"
            VideoBgMetadataInfo(
                width = width.coerceAtLeast(16),
                height = height.coerceAtLeast(16),
                durationMs = durationMs.coerceAtLeast(0L),
                displayName = label,
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractFrame(
        context: Context,
        uri: Uri,
        timeMs: Long,
        maxEdge: Int = 720,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(timeMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.frameAtTime
                ?: return@withContext null
            scaleDownKeepingAspect(frame, maxEdge)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun loadBackdropPhoto(context: Context, uri: Uri, maxEdge: Int = 960): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            scaleDownKeepingAspect(raw, maxEdge)
        }.getOrNull()
    }

    fun applyBackgroundRemoval(
        source: Bitmap,
        keyMode: VideoBgKeyMode,
        customKeyColor: Int,
        sensitivity: Float,
        softness: Float,
        replaceMode: VideoBgReplaceMode,
        bgColor: Int,
        gradientEndColor: Int,
        backdropPhoto: Bitmap?,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val targetKey = when (keyMode) {
            VideoBgKeyMode.GREEN -> Color.rgb(0, 196, 56)
            VideoBgKeyMode.BLUE -> Color.rgb(24, 92, 224)
            VideoBgKeyMode.CUSTOM -> customKeyColor
            VideoBgKeyMode.AUTO -> estimateBorderColor(srcPixels, w, h)
        }
        val keyR = Color.red(targetKey)
        val keyG = Color.green(targetKey)
        val keyB = Color.blue(targetKey)

        val threshold = (22f + sensitivity.coerceIn(0.05f, 1f) * 145f)
        val feather = max(8f, softness.coerceIn(0f, 1f) * 90f)
        val outPixels = IntArray(w * h)

        for (i in srcPixels.indices) {
            val p = srcPixels[i]
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            val dist = if (keyMode == VideoBgKeyMode.GREEN && g > r && g > b) {
                // Enhanced green-screen weighting for cleaner hair & shoulder edges
                val spill = (g - max(r, b)).toFloat()
                val euclid = colorDistance(r, g, b, keyR, keyG, keyB)
                min(euclid, max(0f, 160f - spill * 2.1f))
            } else if (keyMode == VideoBgKeyMode.BLUE && b > r && b > g) {
                val spill = (b - max(r, g)).toFloat()
                val euclid = colorDistance(r, g, b, keyR, keyG, keyB)
                min(euclid, max(0f, 160f - spill * 2.1f))
            } else {
                colorDistance(r, g, b, keyR, keyG, keyB)
            }

            val alpha = when {
                dist <= threshold -> 0
                dist >= threshold + feather -> 255
                else -> (((dist - threshold) / feather) * 255f).roundToInt().coerceIn(0, 255)
            }
            outPixels[i] = Color.argb(alpha, r, g, b)
        }

        val cutout = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cutout.setPixels(outPixels, 0, w, 0, 0, w, h)

        if (replaceMode == VideoBgReplaceMode.TRANSPARENT) {
            return cutout
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        when (replaceMode) {
            VideoBgReplaceMode.COLOR -> {
                canvas.drawColor(bgColor)
            }
            VideoBgReplaceMode.GRADIENT -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        bgColor, gradientEndColor,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            VideoBgReplaceMode.PHOTO -> {
                if (backdropPhoto != null) {
                    val dst = Rect(0, 0, w, h)
                    canvas.drawBitmap(backdropPhoto, centerCropRect(backdropPhoto.width, backdropPhoto.height, w, h), dst, Paint(Paint.FILTER_BITMAP_FLAG))
                } else {
                    canvas.drawColor(bgColor)
                }
            }
            VideoBgReplaceMode.TRANSPARENT -> Unit
        }
        canvas.drawBitmap(cutout, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        cutout.recycle()
        return result
    }

    /**
     * Exports a real playable H.264 MP4 video with the replaced background using Android
     * MediaCodec (Surface Canvas) + MediaMuxer. Caps duration cleanly to keep phone memory fast.
     */
    suspend fun exportCompositedMp4(
        context: Context,
        sourceUri: Uri,
        durationMs: Long,
        keyMode: VideoBgKeyMode,
        customKeyColor: Int,
        sensitivity: Float,
        softness: Float,
        replaceMode: VideoBgReplaceMode,
        bgColor: Int,
        gradientEndColor: Int,
        backdropPhoto: Bitmap?,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val outputFile = FileExportHelper.createTempFile(context, "fasynq_videobg", "mp4")
        val retriever = MediaMetadataRetriever()
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            retriever.setDataSource(context, sourceUri)
            val srcW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val srcH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
            val scale = min(1f, 720f / max(srcW, srcH).toFloat())
            val outW = ((srcW * scale).roundToInt() / 16 * 16).coerceAtLeast(320)
            val outH = ((srcH * scale).roundToInt() / 16 * 16).coerceAtLeast(320)

            val effectiveReplace = if (replaceMode == VideoBgReplaceMode.TRANSPARENT) VideoBgReplaceMode.COLOR else replaceMode
            val fps = 12
            val maxDurationMs = min(durationMs.coerceAtLeast(1000L), 15_000L)
            val totalFrames = ((maxDurationMs / 1000f) * fps).roundToInt().coerceIn(8, 180)
            val frameStepUs = 1_000_000L / fps

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_200_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                var loops = 0
                while (loops < 200) {
                    loops++
                    val status = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        status == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) return
                        status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        status >= 0 -> {
                            val outBuf = encoder.getOutputBuffer(status)
                            if (outBuf != null && bufferInfo.size > 0 && muxerStarted && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(status, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                        }
                    }
                }
            }

            val dstRect = Rect(0, 0, outW, outH)
            for (i in 0 until totalFrames) {
                val timeUs = i * frameStepUs
                val rawFrame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (rawFrame != null) {
                    val resized = Bitmap.createScaledBitmap(rawFrame, outW, outH, true)
                    if (resized !== rawFrame) rawFrame.recycle()
                    val processed = applyBackgroundRemoval(
                        source = resized,
                        keyMode = keyMode,
                        customKeyColor = customKeyColor,
                        sensitivity = sensitivity,
                        softness = softness,
                        replaceMode = effectiveReplace,
                        bgColor = bgColor,
                        gradientEndColor = gradientEndColor,
                        backdropPhoto = backdropPhoto,
                    )
                    resized.recycle()

                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawBitmap(processed, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    processed.recycle()
                    drainEncoder(false)
                }
                onProgress(((i + 1).toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f))
            }

            drainEncoder(true)
            Result.success(outputFile)
        } catch (err: Throwable) {
            runCatching { outputFile.delete() }
            Result.failure(err)
        } finally {
            runCatching { retriever.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private fun estimateBorderColor(pixels: IntArray, w: Int, h: Int): Int {
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0L
        val step = max(1, min(w, h) / 28)
        for (x in 0 until w step step) {
            val top = pixels[x]
            val bottom = pixels[(h - 1) * w + x]
            sumR += Color.red(top) + Color.red(bottom)
            sumG += Color.green(top) + Color.green(bottom)
            sumB += Color.blue(top) + Color.blue(bottom)
            count += 2
        }
        val sideLimit = (h * 0.65f).roundToInt()
        for (y in 0 until sideLimit step step) {
            val left = pixels[y * w]
            val right = pixels[y * w + (w - 1)]
            sumR += Color.red(left) + Color.red(right)
            sumG += Color.green(left) + Color.green(right)
            sumB += Color.blue(left) + Color.blue(right)
            count += 2
        }
        if (count == 0L) return Color.WHITE
        return Color.rgb((sumR / count).toInt(), (sumG / count).toInt(), (sumB / count).toInt())
    }

    private fun colorDistance(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int): Float {
        val dr = (r1 - r2).toFloat()
        val dg = (g1 - g2).toFloat()
        val db = (b1 - b2).toFloat()
        return sqrt((dr * dr * 0.30f + dg * dg * 0.59f + db * db * 0.11f) * 3f)
    }

    private fun scaleDownKeepingAspect(src: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val nw = (src.width * ratio).roundToInt().coerceAtLeast(16)
        val nh = (src.height * ratio).roundToInt().coerceAtLeast(16)
        val scaled = Bitmap.createScaledBitmap(src, nw, nh, true)
        if (scaled !== src) src.recycle()
        return scaled
    }

    private fun centerCropRect(srcW: Int, srcH: Int, dstW: Int, dstH: Int): Rect {
        val srcRatio = srcW.toFloat() / max(1, srcH).toFloat()
        val dstRatio = dstW.toFloat() / max(1, dstH).toFloat()
        return if (srcRatio > dstRatio) {
            val cropW = (srcH * dstRatio).roundToInt()
            val left = (srcW - cropW) / 2
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / dstRatio).roundToInt()
            val top = (srcH - cropH) / 2
            Rect(0, top, srcW, top + cropH)
        }
    }
}
