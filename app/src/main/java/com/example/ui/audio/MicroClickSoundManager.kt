package com.example.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% copyright-free, royalty-free procedural micro-click sound synthesizer for Fasynq.
 * Generates short (~10–18 ms) damped acoustic impulses in memory via pure sine/cosine math —
 * zero copyrighted music, zero external audio assets, and zero runtime permissions.
 */
@Stable
class MicroClickSoundManager(
    private val isEnabledProvider: () -> Boolean,
) {
    private val sampleRate = 44_100
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "fasynq-micro-click").apply { isDaemon = true }
    }

    // Pre-synthesized 16-bit PCM micro-click waveforms (tiny: ~1 KB each)
    private val clickPcm: ShortArray by lazy { synthesizeMicroClick(durationMs = 13, startHz = 1180.0, endHz = 560.0, gain = 0.18) }
    private val softTickPcm: ShortArray by lazy { synthesizeMicroClick(durationMs = 9, startHz = 960.0, endHz = 640.0, gain = 0.13) }
    private val savedChimePcm: ShortArray by lazy { synthesizeSavedTick(durationMs = 20, gain = 0.16) }

    /**
     * Crisp, subtle mechanical micro-click for key actions (tabs, primary buttons, launching tools).
     */
    fun playClick() {
        if (!isEnabledProvider()) return
        playBufferAsync(clickPcm)
    }

    /**
     * Ultra-light micro-tap for filter chips, switches, and secondary controls.
     */
    fun playSoftTick() {
        if (!isEnabledProvider()) return
        playBufferAsync(softTickPcm)
    }

    /**
     * Gentle double-harmonic confirmation tick when saving/favoriting a tool or completing an export.
     */
    fun playSavedTick() {
        if (!isEnabledProvider()) return
        playBufferAsync(savedChimePcm)
    }

    private fun playBufferAsync(samples: ShortArray) {
        if (executor.isShutdown) return
        executor.execute {
            runCatching {
                val byteSize = samples.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(byteSize)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(maxOf(byteSize, minBuf))
                    .build()

                try {
                    track.write(samples, 0, samples.size)
                    track.play()
                    val sleepMs = ((samples.size * 1000L) / sampleRate) + 12L
                    Thread.sleep(sleepMs)
                    track.stop()
                } finally {
                    track.release()
                }
            }
        }
    }

    private fun synthesizeMicroClick(
        durationMs: Int,
        startHz: Double,
        endHz: Double,
        gain: Double,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val tNorm = i.toDouble() / count.toDouble()
            val freq = startHz + (endHz - startHz) * tNorm
            phase += 2.0 * PI * freq / sampleRate
            // Smooth raised-cosine attack (first 15%) + fast exponential decay for zero harsh pop
            val attack = if (tNorm < 0.15) 0.5 * (1.0 - cos(PI * tNorm / 0.15)) else 1.0
            val decay = exp(-6.5 * tNorm)
            val sample = (sin(phase) * 0.78 + sin(phase * 2.02) * 0.22) * attack * decay * gain
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSavedTick(durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        for (i in 0 until count) {
            val tNorm = i.toDouble() / count.toDouble()
            phase1 += 2.0 * PI * 1320.0 / sampleRate
            phase2 += 2.0 * PI * 1760.0 / sampleRate
            val attack = if (tNorm < 0.12) 0.5 * (1.0 - cos(PI * tNorm / 0.12)) else 1.0
            val decay = exp(-5.2 * tNorm)
            val blend = if (tNorm < 0.45) sin(phase1) else (0.4 * sin(phase1) + 0.6 * sin(phase2))
            val sample = blend * attack * decay * gain
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun release() {
        runCatching { executor.shutdownNow() }
    }
}

val LocalSoundEffectManager = compositionLocalOf {
    MicroClickSoundManager(isEnabledProvider = { false })
}

@Composable
fun rememberMicroClickSoundManager(enabled: Boolean = true): MicroClickSoundManager {
    val enabledState by rememberUpdatedState(enabled)
    val manager = remember {
        MicroClickSoundManager(isEnabledProvider = { enabledState })
    }
    DisposableEffect(manager) {
        onDispose { manager.release() }
    }
    return manager
}
