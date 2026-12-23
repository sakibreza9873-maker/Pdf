package com.example.engine

import java.util.Locale
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

data class MediaToolSpec(
    val inputLabel: String,
    val defaultInput: String,
    val paramLabel: String = "",
    val defaultParam: String = "",
    val isMultilineText: Boolean = false,
)

/**
 * Real offline studio computation engine for the 14 expanded Media, Subtitles, Optics & Music tools (`media_*`).
 */
object ExpandedMediaToolsEngine {

    val expandedMediaToolIds: Set<String> = setOf(
        "media_video_bitrate_budget",
        "media_aspect_crop_scaler",
        "media_fps_shutter_angle",
        "media_dof_hyperfocal_calc",
        "media_print_megapixel_fit",
        "media_srt_timestamp_shifter",
        "media_srt_to_clean_script",
        "media_yt_chapter_formatter",
        "media_podcast_wpm_duration",
        "media_audio_bpm_ms_delay",
        "media_guitar_tuner_freqs",
        "media_frequency_note_hz",
        "media_wav_filesize_planner",
        "media_color_temp_kelvin_rgb",
    )

    fun isExpandedMediaTool(toolId: String): Boolean = toolId in expandedMediaToolIds

    fun specFor(toolId: String): MediaToolSpec = when (toolId) {
        "media_video_bitrate_budget" -> MediaToolSpec("Target Size (MB)", "25", "Duration (Seconds)", "90")
        "media_aspect_crop_scaler" -> MediaToolSpec("Source WxH", "1920x1080", "Target Aspect (9:16, 4:5, 1:1)", "9:16")
        "media_fps_shutter_angle" -> MediaToolSpec("Frame Rate (FPS)", "24", "Shutter Angle (°)", "180")
        "media_dof_hyperfocal_calc" -> MediaToolSpec("Focal Length (mm)", "50", "Aperture f/stop (e.g. 1.8)", "1.8")
        "media_print_megapixel_fit" -> MediaToolSpec("Image WxH or MP", "4000x3000", "Print DPI", "300")
        "media_srt_timestamp_shifter" -> MediaToolSpec(
            "Paste .SRT Subtitle Block",
            "1\n00:00:02,500 --> 00:00:05,000\nWelcome to Fasynq Studio.\n\n2\n00:00:06,000 --> 00:00:09,200\nFast offline PDF & Image tools.",
            "Shift Offset (ms, e.g. +1500 or -500)",
            "+1500",
            isMultilineText = true,
        )
        "media_srt_to_clean_script" -> MediaToolSpec(
            "Paste .SRT or .VTT Subtitles",
            "1\n00:00:01,000 --> 00:00:04,000\nFirst extract clean text.\n\n2\n00:00:04,500 --> 00:00:07,500\nThen export or share directly.",
            isMultilineText = true,
        )
        "media_yt_chapter_formatter" -> MediaToolSpec(
            "Chapters (mm:ss Title)",
            "00:00 Intro\n01:25 BG Remover Demo\n03:40 PDF Compression\n05:10 Export & Share",
            isMultilineText = true,
        )
        "media_podcast_wpm_duration" -> MediaToolSpec(
            "Paste Voiceover Script",
            "Welcome back to our studio workflow walkthrough. Today we convert scans into clean searchable PDFs in seconds directly on device.",
            "Speed (WPM: 120 Slow / 145 Normal / 170 Fast)",
            "145",
            isMultilineText = true,
        )
        "media_audio_bpm_ms_delay" -> MediaToolSpec("Tempo (BPM)", "128", "Time Signature Bars", "4")
        "media_guitar_tuner_freqs" -> MediaToolSpec("Tuning Preset (STANDARD / DROP_D / UKULELE)", "STANDARD", "A4 Reference (Hz)", "440")
        "media_frequency_note_hz" -> MediaToolSpec("MIDI Note (0-127, A4=69)", "69", "Reference A4 (Hz)", "440")
        "media_wav_filesize_planner" -> MediaToolSpec("Sample Rate Hz (44100/48000/96000)", "48000", "Duration Minutes | 24-bit Stereo", "10")
        "media_color_temp_kelvin_rgb" -> MediaToolSpec("Kelvin Temperature (1800–12000)", "5600", "Preset Hint", "Daylight")
        else -> MediaToolSpec("Input", "")
    }

    fun compute(toolId: String, input: String, param: String): String {
        val raw = input.trim()
        val p = param.trim()
        return runCatching {
            when (toolId) {
                "media_video_bitrate_budget" -> {
                    val mb = max(1.0, raw.toDoubleOrNull() ?: 25.0)
                    val sec = max(1.0, p.toDoubleOrNull() ?: 60.0)
                    val totalKbps = (mb * 8192.0) / sec
                    val audioKbps = 128.0
                    val videoKbps = max(64.0, totalKbps - audioKbps)
                    String.format(
                        Locale.US,
                        "Total Bitrate Budget: %.0f kbps\nRecommended Video: %.0f kbps (%.2f Mbps)\nAAC Audio Track: 128 kbps\nTarget: %.1f MB in %.0fs",
                        totalKbps, videoKbps, videoKbps / 1000.0, mb, sec,
                    )
                }
                "media_aspect_crop_scaler" -> {
                    val dims = Regex("\\d+").findAll(raw).map { it.value.toInt() }.toList()
                    val sw = dims.getOrElse(0) { 1920 }.coerceAtLeast(16)
                    val sh = dims.getOrElse(1) { 1080 }.coerceAtLeast(16)
                    val ratioNums = Regex("\\d+").findAll(p).map { it.value.toInt() }.toList()
                    val rw = ratioNums.getOrElse(0) { 9 }.coerceAtLeast(1)
                    val rh = ratioNums.getOrElse(1) { 16 }.coerceAtLeast(1)
                    val targetAsp = rw.toDouble() / rh.toDouble()
                    val outW = if (sw.toDouble() / sh > targetAsp) (sh * targetAsp).roundToInt() else sw
                    val outH = if (sw.toDouble() / sh > targetAsp) sh else (sw / targetAsp).roundToInt()
                    val madeEvenW = outW - (outW % 2)
                    val madeEvenH = outH - (outH % 2)
                    "Source: ${sw}×${sh} px\nTarget Aspect ($rw:$rh):\nSafe Crop Box (mod-2 H.264): ${madeEvenW}×${madeEvenH} px\nOffset X=${(sw - madeEvenW) / 2}, Y=${(sh - madeEvenH) / 2}"
                }
                "media_fps_shutter_angle" -> {
                    val fps = max(1.0, raw.toDoubleOrNull() ?: 24.0)
                    val angle = (p.toDoubleOrNull() ?: 180.0).coerceIn(1.0, 360.0)
                    val denom = fps * (360.0 / angle)
                    String.format(Locale.US, "Frame Rate: %.2f fps\nShutter Angle: %.0f°\nIdeal Shutter Speed: 1 / %.0f s (%.2f ms exposure)", fps, angle, denom, 1000.0 / denom)
                }
                "media_dof_hyperfocal_calc" -> {
                    val fMm = max(8.0, raw.toDoubleOrNull() ?: 50.0)
                    val n = max(0.7, p.toDoubleOrNull() ?: 1.8)
                    val coc = 0.03 // 35mm Full-Frame Circle of Confusion (mm)
                    val hMm = (fMm * fMm) / (n * coc) + fMm
                    val hMeters = hMm / 1000.0
                    String.format(Locale.US, "Full-Frame Lens: %.0fmm @ f/%.1f\nHyperfocal Distance: %.2f meters\nSharp Zone when focused at Hyperfocal: %.2f m → Infinity", fMm, n, hMeters, hMeters / 2.0)
                }
                "media_print_megapixel_fit" -> {
                    val dims = Regex("\\d+").findAll(raw).map { it.value.toInt() }.toList()
                    val dpi = max(36, p.toIntOrNull() ?: 300)
                    val (w, h) = if (dims.size >= 2) dims[0] to dims[1] else {
                        val mp = max(1.0, raw.toDoubleOrNull() ?: 12.0)
                        val pw = kotlin.math.sqrt(mp * 1_000_000.0 * (4.0 / 3.0)).roundToInt()
                        pw to (pw * 3 / 4)
                    }
                    String.format(Locale.US, "Resolution: %d × %d px (%.2f MP)\nMax Print @ %d DPI: %.1f\" × %.1f\" (%.1f × %.1f cm)", w, h, (w.toLong() * h) / 1e6, dpi, w.toDouble() / dpi, h.toDouble() / dpi, (w.toDouble() / dpi) * 2.54, (h.toDouble() / dpi) * 2.54)
                }
                "media_srt_timestamp_shifter" -> shiftSrt(raw, p.replace("+", "").toLongOrNull() ?: 0L)
                "media_srt_to_clean_script" -> {
                    val lines = raw.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.all(Char::isDigit) && "-->" !in it && it != "WEBVTT" }
                    lines.joinToString(" ")
                }
                "media_yt_chapter_formatter" -> {
                    val entries = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.sortedBy { line ->
                        val t = Regex("(\\d+):(\\d+)").find(line)
                        if (t != null) t.groupValues[1].toInt() * 60 + t.groupValues[2].toInt() else 99999
                    }
                    val hasZero = entries.firstOrNull()?.startsWith("00:00") == true || entries.firstOrNull()?.startsWith("0:00") == true
                    val header = if (hasZero) "Valid YouTube Chapter List:" else "Note: Add 00:00 as first line for YouTube compatibility!"
                    header + "\n\n" + entries.joinToString("\n")
                }
                "media_podcast_wpm_duration" -> {
                    val words = raw.split(Regex("\\s+")).count { it.isNotBlank() }
                    val wpm = max(40.0, p.toDoubleOrNull() ?: 145.0)
                    val sec = ((words / wpm) * 60.0).roundToInt()
                    "Word Count: $words words\nSpeaking Pace: ${wpm.toInt()} WPM\nEstimated Duration: ${sec / 60}m ${sec % 60}s"
                }
                "media_audio_bpm_ms_delay" -> {
                    val bpm = max(20.0, raw.toDoubleOrNull() ?: 128.0)
                    val q = 60_000.0 / bpm
                    String.format(Locale.US, "Tempo: %.1f BPM\n• 1/4 Note:        %.1f ms\n• 1/8 Note:        %.1f ms\n• Dotted 1/8 Note: %.1f ms\n• 1/16 Note:       %.1f ms\n• 1/8 Triplet:     %.1f ms", bpm, q, q / 2.0, (q / 2.0) * 1.5, q / 4.0, q / 3.0)
                }
                "media_guitar_tuner_freqs" -> {
                    val a4 = p.toDoubleOrNull() ?: 440.0
                    val scale = a4 / 440.0
                    val strings = when {
                        "DROP" in raw.uppercase(Locale.US) -> listOf("D2" to 73.42, "A2" to 110.00, "D3" to 146.83, "G3" to 196.00, "B3" to 246.94, "E4" to 329.63)
                        "UKU" in raw.uppercase(Locale.US) -> listOf("G4" to 392.00, "C4" to 261.63, "E4" to 329.63, "A4" to 440.00)
                        else -> listOf("E2" to 82.41, "A2" to 110.00, "D3" to 146.83, "G3" to 196.00, "B3" to 246.94, "E4" to 329.63)
                    }
                    strings.joinToString("\n") { (n, hz) -> String.format(Locale.US, "String %-3s →  %.2f Hz", n, hz * scale) }
                }
                "media_frequency_note_hz" -> {
                    val midi = (raw.toIntOrNull() ?: 69).coerceIn(0, 127)
                    val a4 = p.toDoubleOrNull() ?: 440.0
                    val hz = a4 * 2.0.pow((midi - 69) / 12.0)
                    val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
                    val noteName = "${names[midi % 12]}${(midi / 12) - 1}"
                    String.format(Locale.US, "MIDI %d → Note %s\nPitch Frequency: %.3f Hz", midi, noteName, hz)
                }
                "media_wav_filesize_planner" -> {
                    val sr = max(8000L, raw.toLongOrNull() ?: 48000L)
                    val mins = max(1.0, p.toDoubleOrNull() ?: 10.0)
                    val bytesPerSec = sr * 2L * 3L // 24-bit (3 bytes) Stereo (2 ch)
                    val mbMin = (bytesPerSec * 60.0) / (1024.0 * 1024.0)
                    String.format(Locale.US, "24-bit Stereo @ %d Hz\nBitrate: %.0f kbps\nSize / Min: %.2f MB\nTotal (%.0f min): %.2f MB", sr, (bytesPerSec * 8) / 1000.0, mbMin, mins, mbMin * mins)
                }
                "media_color_temp_kelvin_rgb" -> {
                    val temp = (raw.toDoubleOrNull() ?: 5600.0).coerceIn(1000.0, 40000.0) / 100.0
                    val r = (if (temp <= 66) 255.0 else 329.698727446 * (temp - 60.0).pow(-0.1332047592)).roundToInt().coerceIn(0, 255)
                    val g = (if (temp <= 66) 99.4708025861 * ln(temp) - 161.1195681661 else 288.1221695283 * (temp - 60.0).pow(-0.0755148492)).roundToInt().coerceIn(0, 255)
                    val b = (when { temp >= 66 -> 255.0; temp <= 19 -> 0.0; else -> 138.5177312231 * ln(temp - 10.0) - 305.0447927307 }).roundToInt().coerceIn(0, 255)
                    val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
                    "Kelvin: ${(temp * 100).roundToInt()}K\nHEX Approximation: $hex\nRGB: rgb($r, $g, $b)"
                }
                else -> raw
            }
        }.getOrElse { e -> "Input error: ${e.message}" }
    }

    private fun shiftSrt(srt: String, offsetMs: Long): String {
        val tsRegex = Regex("(\\d{2}):(\\d{2}):(\\d{2}),(\\d{3})")
        return tsRegex.replace(srt) { m ->
            val h = m.groupValues[1].toLong()
            val min = m.groupValues[2].toLong()
            val s = m.groupValues[3].toLong()
            val ms = m.groupValues[4].toLong()
            val total = max(0L, ((h * 3600 + min * 60 + s) * 1000L + ms) + offsetMs)
            val nh = total / 3_600_000L
            val nm = (total % 3_600_000L) / 60_000L
            val ns = (total % 60_000L) / 1000L
            val nms = total % 1000L
            String.format(Locale.US, "%02d:%02d:%02d,%03d", nh, nm, ns, nms)
        }
    }
}
