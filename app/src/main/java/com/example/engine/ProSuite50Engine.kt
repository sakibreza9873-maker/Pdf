package com.example.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class ProSuiteToolSpec(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val inputLabel: String,
    val paramLabel: String,
    val defaultInput: String,
    val defaultParam: String,
    val exportExtension: String = "txt",
    val quickPresets: List<Pair<String, String>> = emptyList(),
    val transformBefore: String = "Input",
    val transformAfter: String = "Output",
    val accentHex: Long = 0xFF7C3AED,
)

/**
 * Deterministic, pure-Kotlin, 100% on-device working engine powering all 50 new
 * Adobe / iLoveVideo / iLovePDF inspired Pro Suite tools in Fasynq.
 */
object ProSuite50Engine {

    val allIds: Set<String> = setOf(
        // Suite 1: Video & Reels Studio (10)
        "pro_video_bitrate_calc",
        "pro_video_aspect_crop",
        "pro_video_fps_timecode",
        "pro_srt_to_vtt",
        "pro_subtitle_shifter",
        "pro_youtube_chapters",
        "pro_video_export_preset",
        "pro_video_script_teleprompter",
        "pro_video_hook_title_lab",
        "pro_video_ffmpeg_builder",
        // Suite 2: Audio & Podcast Studio (10)
        "pro_audio_size_calc",
        "pro_bpm_tap_tempo_delay",
        "pro_audio_eq_guide",
        "pro_podcast_show_notes",
        "pro_loudness_lufs_calc",
        "pro_audio_fade_curve_calc",
        "pro_pitch_semitone_calc",
        "pro_voiceover_pacing",
        "pro_sample_rate_conv",
        "pro_audio_cue_sheet",
        // Suite 3: Document, PDF & Office Pro (10)
        "pro_pdf_print_layout",
        "pro_pdf_dpi_check",
        "pro_pdf_page_range_parser",
        "pro_resume_ats_checker",
        "pro_invoice_number_gen",
        "pro_email_template_pro",
        "pro_meeting_minutes_fmt",
        "pro_contract_clause_gen",
        "pro_markdown_to_html",
        "pro_citation_generator",
        // Suite 4: Image, Design & Color Lab (10)
        "pro_color_contrast_wcag",
        "pro_hex_rgb_hsl_conv",
        "pro_palette_harmony_gen",
        "pro_css_gradient_studio",
        "pro_print_bleed_calc",
        "pro_svg_badge_maker",
        "pro_typography_scale_gen",
        "pro_golden_ratio_layout",
        "pro_shadow_elevation_gen",
        "pro_image_aspect_scaler",
        // Suite 5: Creator, SEO & Everyday Smart Tools (10)
        "pro_utm_link_builder",
        "pro_seo_meta_generator",
        "pro_hashtag_organizer",
        "pro_json_to_csv",
        "pro_csv_to_markdown",
        "pro_password_entropy",
        "pro_cron_explainer",
        "pro_regex_cheat_tester",
        "pro_unit_price_compare",
        "pro_study_pomodoro_plan",
    )

    fun handles(toolId: String): Boolean = toolId in allIds

    fun specFor(toolId: String): ProSuiteToolSpec = when (toolId) {
        // ---- Suite 1: Video & Reels Studio ----
        "pro_video_bitrate_calc" -> ProSuiteToolSpec(
            id = toolId,
            title = "Video Bitrate & Size Calculator",
            categoryLabel = "Video Studio",
            inputLabel = "Duration (seconds)",
            paramLabel = "Target size MB (or 'bitrate:8' for Mbps)",
            defaultInput = "180",
            defaultParam = "100",
            quickPresets = listOf("60s Reel" to "25", "180s Short" to "100", "600s YT" to "bitrate:12"),
            transformBefore = "Time",
            transformAfter = "MB / Mbps",
            accentHex = 0xFF7C3AED,
        )
        "pro_video_aspect_crop" -> ProSuiteToolSpec(
            id = toolId,
            title = "Video Aspect & Safe-Zone Guide",
            categoryLabel = "Video Studio",
            inputLabel = "Source resolution (WxH)",
            paramLabel = "Target ratio (9:16, 16:9, 1:1, 4:5, 21:9)",
            defaultInput = "1920x1080",
            defaultParam = "9:16",
            quickPresets = listOf("9:16" to "9:16", "4:5" to "4:5", "1:1" to "1:1", "21:9" to "21:9"),
            transformBefore = "16:9",
            transformAfter = "9:16",
            accentHex = 0xFF8B5CF6,
        )
        "pro_video_fps_timecode" -> ProSuiteToolSpec(
            id = toolId,
            title = "FPS & Timecode Converter",
            categoryLabel = "Video Studio",
            inputLabel = "Timecode (HH:MM:SS:FF) or total frames",
            paramLabel = "Frame rate (24, 25, 30, 50, 60)",
            defaultInput = "00:02:15:18",
            defaultParam = "30",
            quickPresets = listOf("24 fps" to "24", "30 fps" to "30", "60 fps" to "60"),
            transformBefore = "Frames",
            transformAfter = "Timecode",
            accentHex = 0xFF7C3AED,
        )
        "pro_srt_to_vtt" -> ProSuiteToolSpec(
            id = toolId,
            title = "Subtitle Converter (SRT ↔ VTT)",
            categoryLabel = "Video Studio",
            inputLabel = "Paste SRT or WebVTT subtitles",
            paramLabel = "Output format (vtt, srt, txt)",
            defaultInput = "1\n00:00:01,000 --> 00:00:04,500\nWelcome to Fasynq Video Studio!\n\n2\n00:00:05,000 --> 00:00:08,200\nEdit captions cleanly on your phone.",
            defaultParam = "vtt",
            exportExtension = "vtt",
            quickPresets = listOf("WebVTT" to "vtt", "SRT" to "srt", "Plain Text" to "txt"),
            transformBefore = "SRT",
            transformAfter = "VTT",
            accentHex = 0xFFEC4899,
        )
        "pro_subtitle_shifter" -> ProSuiteToolSpec(
            id = toolId,
            title = "Subtitle Timestamp Shifter",
            categoryLabel = "Video Studio",
            inputLabel = "Paste SRT subtitle block",
            paramLabel = "Shift seconds (e.g. +2.5 or -1.2)",
            defaultInput = "1\n00:00:02,000 --> 00:00:05,500\nHello creators!\n\n2\n00:00:06,200 --> 00:00:09,800\nAudio synced perfectly.",
            defaultParam = "+2.5",
            exportExtension = "srt",
            quickPresets = listOf("+1.0s" to "+1.0", "+2.5s" to "+2.5", "-1.5s" to "-1.5"),
            transformBefore = "Off-sync",
            transformAfter = "Synced",
            accentHex = 0xFFDB2777,
        )
        "pro_youtube_chapters" -> ProSuiteToolSpec(
            id = toolId,
            title = "YouTube Chapters Builder",
            categoryLabel = "Video Studio",
            inputLabel = "Lines as: timestamp | chapter title",
            paramLabel = "Prefix style (plain, numbered, bullet)",
            defaultInput = "0:00 | Intro & Hook\n0:45 | Tools Overview\n2:15 | Live Demo\n4:30 | Pro Tips\n6:10 | Final Export",
            defaultParam = "plain",
            quickPresets = listOf("Plain" to "plain", "Numbered" to "numbered", "Bullet" to "bullet"),
            transformBefore = "Notes",
            transformAfter = "Chapters",
            accentHex = 0xFFE53935,
        )
        "pro_video_export_preset" -> ProSuiteToolSpec(
            id = toolId,
            title = "Social Export Preset Studio",
            categoryLabel = "Video Studio",
            inputLabel = "Platform (reels, shorts, youtube, linkedin, whatsapp)",
            paramLabel = "Quality (standard, high, 4k)",
            defaultInput = "reels",
            defaultParam = "high",
            quickPresets = listOf("Reels" to "high", "YouTube 4K" to "4k", "WhatsApp" to "standard"),
            transformBefore = "Raw Clip",
            transformAfter = "Preset",
            accentHex = 0xFF7C3AED,
        )
        "pro_video_script_teleprompter" -> ProSuiteToolSpec(
            id = toolId,
            title = "Video Script Duration Estimator",
            categoryLabel = "Video Studio",
            inputLabel = "Paste your video or reel script",
            paramLabel = "Speaking speed WPM (110 slow, 145 normal, 175 fast)",
            defaultInput = "Hey everyone! Today I will show you how to compress PDF files, edit photos, and prepare crisp reels directly on your phone without uploading a single document.",
            defaultParam = "145",
            quickPresets = listOf("Slow 115" to "115", "Normal 145" to "145", "Fast 175" to "175"),
            transformBefore = "Script",
            transformAfter = "Run Time",
            accentHex = 0xFF8B5CF6,
        )
        "pro_video_hook_title_lab" -> ProSuiteToolSpec(
            id = toolId,
            title = "Video Title CTR Analyzer",
            categoryLabel = "Video Studio",
            inputLabel = "Enter your video title",
            paramLabel = "Niche (tech, education, vlog, finance)",
            defaultInput = "5 Secret PDF & Video Tricks That Save 2 Hours Every Day",
            defaultParam = "tech",
            quickPresets = listOf("Tech" to "tech", "Education" to "education", "Finance" to "finance"),
            transformBefore = "Draft",
            transformAfter = "CTR Score",
            accentHex = 0xFFEC4899,
        )
        "pro_video_ffmpeg_builder" -> ProSuiteToolSpec(
            id = toolId,
            title = "FFmpeg Command Builder",
            categoryLabel = "Video Studio",
            inputLabel = "Action (compress, trim, gif, extract_mp3, mute, vertical)",
            paramLabel = "input.mp4 | extra (e.g. 00:00:05-00:00:20 or crf=26)",
            defaultInput = "compress",
            defaultParam = "input.mp4 | crf=26",
            quickPresets = listOf("Compress" to "input.mp4 | crf=26", "Trim" to "input.mp4 | 00:00:05-00:00:20", "MP3" to "input.mp4 | 192k"),
            transformBefore = "Options",
            transformAfter = "Command",
            accentHex = 0xFF6366F1,
        )

        // ---- Suite 2: Audio & Podcast Studio ----
        "pro_audio_size_calc" -> ProSuiteToolSpec(
            id = toolId,
            title = "Audio Bitrate & Size Calculator",
            categoryLabel = "Audio Studio",
            inputLabel = "Duration (minutes)",
            paramLabel = "Format/kbps (mp3:192, mp3:320, wav:1411, flac:900, aac:128)",
            defaultInput = "12",
            defaultParam = "mp3:320",
            quickPresets = listOf("MP3 192" to "mp3:192", "MP3 320" to "mp3:320", "WAV" to "wav:1411", "FLAC" to "flac:900"),
            transformBefore = "Minutes",
            transformAfter = "MB Size",
            accentHex = 0xFF9333EA,
        )
        "pro_bpm_tap_tempo_delay" -> ProSuiteToolSpec(
            id = toolId,
            title = "BPM Delay & Reverb Calculator",
            categoryLabel = "Audio Studio",
            inputLabel = "Track BPM",
            paramLabel = "Notes filter (all, delay, reverb)",
            defaultInput = "120",
            defaultParam = "all",
            quickPresets = listOf("90 BPM" to "all", "128 BPM" to "delay", "140 BPM" to "reverb"),
            transformBefore = "BPM",
            transformAfter = "Delay ms",
            accentHex = 0xFFA855F7,
        )
        "pro_audio_eq_guide" -> ProSuiteToolSpec(
            id = toolId,
            title = "EQ Voice & Mix Cheatsheet",
            categoryLabel = "Audio Studio",
            inputLabel = "Source (voice, podcast, guitar, bass, drums, master)",
            paramLabel = "Goal (clarity, warmth, clean)",
            defaultInput = "voice",
            defaultParam = "clarity",
            quickPresets = listOf("Clarity" to "clarity", "Warmth" to "warmth", "Clean" to "clean"),
            transformBefore = "Track",
            transformAfter = "EQ Bands",
            accentHex = 0xFF7C3AED,
        )
        "pro_podcast_show_notes" -> ProSuiteToolSpec(
            id = toolId,
            title = "Podcast Show Notes Formatter",
            categoryLabel = "Audio Studio",
            inputLabel = "Episode title | guest | summary | timestamp lines",
            paramLabel = "Style (markdown, youtube, plain)",
            defaultInput = "Ep 24: Creator Toolkit | Aarav Mehta | Smart privacy-first mobile workflows.\n00:00 Intro\n03:40 PDF tips\n08:15 Video workflow",
            defaultParam = "markdown",
            exportExtension = "md",
            quickPresets = listOf("Markdown" to "markdown", "YouTube" to "youtube", "Plain" to "plain"),
            transformBefore = "Notes",
            transformAfter = "Show Notes",
            accentHex = 0xFF9333EA,
        )
        "pro_loudness_lufs_calc" -> ProSuiteToolSpec(
            id = toolId,
            title = "Loudness (LUFS) Target Calc",
            categoryLabel = "Audio Studio",
            inputLabel = "Current measured LUFS (e.g. -19.5)",
            paramLabel = "Platform (youtube, spotify, apple, podcast, reels)",
            defaultInput = "-19.5",
            defaultParam = "youtube",
            quickPresets = listOf("YouTube" to "youtube", "Spotify" to "spotify", "Podcast" to "podcast"),
            transformBefore = "LUFS",
            transformAfter = "Gain dB",
            accentHex = 0xFFDB2777,
        )
        "pro_audio_fade_curve_calc" -> ProSuiteToolSpec(
            id = toolId,
            title = "Audio Fade & Crossfade Planner",
            categoryLabel = "Audio Studio",
            inputLabel = "Track duration (seconds)",
            paramLabel = "Fade in / out sec (e.g. 2.5, 4.0)",
            defaultInput = "185",
            defaultParam = "2.5, 4.0",
            quickPresets = listOf("Quick" to "1.0, 1.5", "Smooth" to "2.5, 4.0", "Podcast" to "3.0, 5.0"),
            transformBefore = "Length",
            transformAfter = "Fade Cues",
            accentHex = 0xFF7C3AED,
        )
        "pro_pitch_semitone_calc" -> ProSuiteToolSpec(
            id = toolId,
            title = "Pitch & Tempo Ratio Calc",
            categoryLabel = "Audio Studio",
            inputLabel = "Base frequency Hz (default 440) or BPM",
            paramLabel = "Semitones shift (e.g. +3 or -2)",
            defaultInput = "440",
            defaultParam = "+3",
            quickPresets = listOf("+2 st" to "+2", "+5 st" to "+5", "-3 st" to "-3"),
            transformBefore = "Pitch",
            transformAfter = "Ratio / Hz",
            accentHex = 0xFF8B5CF6,
        )
        "pro_voiceover_pacing" -> ProSuiteToolSpec(
            id = toolId,
            title = "Voiceover Pacing Planner",
            categoryLabel = "Audio Studio",
            inputLabel = "Target slot seconds (e.g. 30, 60, 90)",
            paramLabel = "Tone (calm, conversational, energetic)",
            defaultInput = "60",
            defaultParam = "conversational",
            quickPresets = listOf("Calm" to "calm", "Normal" to "conversational", "Energetic" to "energetic"),
            transformBefore = "Seconds",
            transformAfter = "Word Budget",
            accentHex = 0xFFA855F7,
        )
        "pro_sample_rate_conv" -> ProSuiteToolSpec(
            id = toolId,
            title = "Sample Rate & Latency Calc",
            categoryLabel = "Audio Studio",
            inputLabel = "Buffer size samples (64, 128, 256, 512, 1024)",
            paramLabel = "Sample rate Hz (44100, 48000, 96000)",
            defaultInput = "256",
            defaultParam = "48000",
            quickPresets = listOf("44.1 kHz" to "44100", "48 kHz" to "48000", "96 kHz" to "96000"),
            transformBefore = "Buffer",
            transformAfter = "Latency ms",
            accentHex = 0xFF6366F1,
        )
        "pro_audio_cue_sheet" -> ProSuiteToolSpec(
            id = toolId,
            title = "Audio Track Cue Sheet Builder",
            categoryLabel = "Audio Studio",
            inputLabel = "Lines as: mm:ss | Artist | Track Title",
            paramLabel = "Album / Mix Title",
            defaultInput = "00:00 | Intro | Morning Lo-Fi\n02:15 | Studio | Focus Pulse\n05:42 | Synth | Sunset Drive",
            defaultParam = "Fasynq Focus Mix",
            exportExtension = "txt",
            quickPresets = listOf("Mix" to "Studio Session Mix", "Podcast" to "Podcast Episode 01"),
            transformBefore = "Tracks",
            transformAfter = "CUE Sheet",
            accentHex = 0xFF9333EA,
        )

        // ---- Suite 3: Document, PDF & Office Pro ----
        "pro_pdf_print_layout" -> ProSuiteToolSpec(
            id = toolId,
            title = "PDF Booklet & N-Up Planner",
            categoryLabel = "PDF Pro",
            inputLabel = "Total PDF pages",
            paramLabel = "Layout (booklet, 2up, 4up)",
            defaultInput = "16",
            defaultParam = "booklet",
            quickPresets = listOf("Booklet" to "booklet", "2-Up" to "2up", "4-Up" to "4up"),
            transformBefore = "Pages",
            transformAfter = "Print Order",
            accentHex = 0xFFE53935,
        )
        "pro_pdf_dpi_check" -> ProSuiteToolSpec(
            id = toolId,
            title = "PDF Image DPI & Quality Check",
            categoryLabel = "PDF Pro",
            inputLabel = "Image pixels (WxH)",
            paramLabel = "Print size inches (e.g. 8.27x11.69 for A4)",
            defaultInput = "2480x3508",
            defaultParam = "8.27x11.69",
            quickPresets = listOf("A4" to "8.27x11.69", "4×6" to "4x6", "Passport" to "1.38x1.77"),
            transformBefore = "Pixels",
            transformAfter = "DPI Check",
            accentHex = 0xFFDC2626,
        )
        "pro_pdf_page_range_parser" -> ProSuiteToolSpec(
            id = toolId,
            title = "Smart PDF Page Range Parser",
            categoryLabel = "PDF Pro",
            inputLabel = "Page expression (e.g. 1-3, 5, 8-12, odd)",
            paramLabel = "Total document pages",
            defaultInput = "1-3, 5, 8-12",
            defaultParam = "20",
            quickPresets = listOf("Odd" to "20", "1-5,10" to "15"),
            transformBefore = "Range",
            transformAfter = "Page List",
            accentHex = 0xFFE53935,
        )
        "pro_resume_ats_checker" -> ProSuiteToolSpec(
            id = toolId,
            title = "Resume ATS Score Auditor",
            categoryLabel = "PDF Pro",
            inputLabel = "Paste resume text summary",
            paramLabel = "Target job keywords (comma separated)",
            defaultInput = "Experienced Android Developer with Kotlin, Jetpack Compose, Firebase, REST APIs, and Git. Delivered 3 apps with 100K+ downloads and reduced crash rate by 42%.",
            defaultParam = "kotlin, compose, firebase, testing, ci/cd, android",
            quickPresets = listOf("Android" to "kotlin, compose, firebase, git, testing", "Web" to "react, typescript, node, css, sql"),
            transformBefore = "Resume",
            transformAfter = "ATS Score",
            accentHex = 0xFF2563EB,
        )
        "pro_invoice_number_gen" -> ProSuiteToolSpec(
            id = toolId,
            title = "Invoice & Tax Summary Builder",
            categoryLabel = "PDF Pro",
            inputLabel = "Items as: Name | Qty | Price",
            paramLabel = "GST % (e.g. 18 or 0)",
            defaultInput = "UI/UX Redesign | 1 | 15000\nAndroid Build Fix | 2 | 3500\nIcon Pack | 1 | 2000",
            defaultParam = "18",
            exportExtension = "txt",
            quickPresets = listOf("No Tax" to "0", "12% GST" to "12", "18% GST" to "18"),
            transformBefore = "Items",
            transformAfter = "Invoice",
            accentHex = 0xFF059669,
        )
        "pro_email_template_pro" -> ProSuiteToolSpec(
            id = toolId,
            title = "Business Email Template Studio",
            categoryLabel = "PDF Pro",
            inputLabel = "Recipient | Project/Topic | Key Point",
            paramLabel = "Type (followup, invoice, proposal, apology, leave)",
            defaultInput = "Rahul Sharma | Fasynq App Redesign | New build is ready for review",
            defaultParam = "proposal",
            quickPresets = listOf("Proposal" to "proposal", "Follow-up" to "followup", "Invoice" to "invoice", "Leave" to "leave"),
            transformBefore = "Details",
            transformAfter = "Email",
            accentHex = 0xFF2563EB,
        )
        "pro_meeting_minutes_fmt" -> ProSuiteToolSpec(
            id = toolId,
            title = "Meeting Minutes (MoM) Builder",
            categoryLabel = "PDF Pro",
            inputLabel = "Title | Attendees | Bullet notes (one per line)",
            paramLabel = "Date (YYYY-MM-DD)",
            defaultInput = "UI Sprint Sync | Team: Sakib, Neha, Aman\nFinalize Adobe-style tool colors\nAdd 50 Pro Suite utilities\nPublish Release APK & AAB",
            defaultParam = "2026-12-28",
            exportExtension = "md",
            quickPresets = listOf("Today" to "2026-12-28"),
            transformBefore = "Raw Notes",
            transformAfter = "MoM Doc",
            accentHex = 0xFF0D9488,
        )
        "pro_contract_clause_gen" -> ProSuiteToolSpec(
            id = toolId,
            title = "Freelance Proposal Builder",
            categoryLabel = "PDF Pro",
            inputLabel = "Client | Deliverable | Timeline | Budget INR",
            paramLabel = "Payment split (50-50, 40-30-30, 100)",
            defaultInput = "Acme Studio | Mobile UI & APK Delivery | 10 Days | 25000",
            defaultParam = "50-50",
            exportExtension = "md",
            quickPresets = listOf("50/50" to "50-50", "40/30/30" to "40-30-30"),
            transformBefore = "Terms",
            transformAfter = "Proposal",
            accentHex = 0xFF1D4ED8,
        )
        "pro_markdown_to_html" -> ProSuiteToolSpec(
            id = toolId,
            title = "Markdown to Clean HTML",
            categoryLabel = "PDF Pro",
            inputLabel = "Write Markdown text",
            paramLabel = "Wrap full HTML doc? (yes, snippet)",
            defaultInput = "# Fasynq Pro Studio\n\nFast **on-device** PDF & *Video* toolkit.\n\n- Zero uploads\n- 100% private\n- Instant export",
            defaultParam = "yes",
            exportExtension = "html",
            quickPresets = listOf("Full HTML" to "yes", "Snippet" to "snippet"),
            transformBefore = "Markdown",
            transformAfter = "HTML",
            accentHex = 0xFFEA580C,
        )
        "pro_citation_generator" -> ProSuiteToolSpec(
            id = toolId,
            title = "Academic Citation Builder",
            categoryLabel = "PDF Pro",
            inputLabel = "Author | Year | Title | Source/URL",
            paramLabel = "Format (apa, mla, ieee, all)",
            defaultInput = "Sharma, R. | 2026 | Privacy-First Mobile Document Engineering | https://minesaf.in/research",
            defaultParam = "all",
            quickPresets = listOf("All" to "all", "APA" to "apa", "MLA" to "mla", "IEEE" to "ieee"),
            transformBefore = "Source",
            transformAfter = "Citation",
            accentHex = 0xFF0F766E,
        )

        // ---- Suite 4: Image, Design & Color Lab ----
        "pro_color_contrast_wcag" -> ProSuiteToolSpec(
            id = toolId,
            title = "WCAG Color Contrast Checker",
            categoryLabel = "Design Lab",
            inputLabel = "Foreground HEX (e.g. #005F55)",
            paramLabel = "Background HEX (e.g. #F6FAF8)",
            defaultInput = "#005F55",
            defaultParam = "#F6FAF8",
            quickPresets = listOf("Light UI" to "#FFFFFF", "Dark UI" to "#0B0F17", "Mint" to "#E4FAF4"),
            transformBefore = "2 Colors",
            transformAfter = "AA / AAA",
            accentHex = 0xFF0891B2,
        )
        "pro_hex_rgb_hsl_conv" -> ProSuiteToolSpec(
            id = toolId,
            title = "HEX ↔ RGB ↔ HSL ↔ CMYK",
            categoryLabel = "Design Lab",
            inputLabel = "HEX color code (e.g. #14B8A6)",
            paramLabel = "Label (optional)",
            defaultInput = "#14B8A6",
            defaultParam = "Brand Teal",
            quickPresets = listOf("Teal" to "Brand Teal", "Crimson" to "PDF Accent"),
            transformBefore = "HEX",
            transformAfter = "RGB/CMYK",
            accentHex = 0xFF06B6D4,
        )
        "pro_palette_harmony_gen" -> ProSuiteToolSpec(
            id = toolId,
            title = "Color Harmony Palette Gen",
            categoryLabel = "Design Lab",
            inputLabel = "Base HEX color",
            paramLabel = "Harmony (complementary, analogous, triadic, split)",
            defaultInput = "#005F55",
            defaultParam = "triadic",
            quickPresets = listOf("Analogous" to "analogous", "Triadic" to "triadic", "Complement" to "complementary"),
            transformBefore = "1 Color",
            transformAfter = "Palette",
            accentHex = 0xFF0891B2,
        )
        "pro_css_gradient_studio" -> ProSuiteToolSpec(
            id = toolId,
            title = "CSS & Compose Gradient Gen",
            categoryLabel = "Design Lab",
            inputLabel = "Colors comma separated (#0B0F17, #005F55, #14B8A6)",
            paramLabel = "Angle degrees (0–360)",
            defaultInput = "#0B0F17, #005F55, #14B8A6",
            defaultParam = "135",
            exportExtension = "txt",
            quickPresets = listOf("90°" to "90", "135°" to "135", "180°" to "180"),
            transformBefore = "Swatches",
            transformAfter = "CSS/Kt",
            accentHex = 0xFF7C3AED,
        )
        "pro_print_bleed_calc" -> ProSuiteToolSpec(
            id = toolId,
            title = "Print Bleed & Safe Margin Calc",
            categoryLabel = "Design Lab",
            inputLabel = "Trim size mm (WxH, e.g. 210x297 A4)",
            paramLabel = "Bleed mm (standard 3mm)",
            defaultInput = "210x297",
            defaultParam = "3",
            quickPresets = listOf("3mm" to "3", "5mm" to "5"),
            transformBefore = "Trim mm",
            transformAfter = "Bleed Px",
            accentHex = 0xFFEA580C,
        )
        "pro_svg_badge_maker" -> ProSuiteToolSpec(
            id = toolId,
            title = "Custom SVG Badge Generator",
            categoryLabel = "Design Lab",
            inputLabel = "Left label | Right value",
            paramLabel = "Color HEX (e.g. #14B8A6)",
            defaultInput = "Fasynq | v5.0 Studio",
            defaultParam = "#14B8A6",
            exportExtension = "svg",
            quickPresets = listOf("Teal" to "#14B8A6", "Red" to "#E53935", "Violet" to "#7C3AED"),
            transformBefore = "Text",
            transformAfter = "SVG",
            accentHex = 0xFF0891B2,
        )
        "pro_typography_scale_gen" -> ProSuiteToolSpec(
            id = toolId,
            title = "Modular Type Scale Builder",
            categoryLabel = "Design Lab",
            inputLabel = "Base font size (px/sp)",
            paramLabel = "Ratio (1.125, 1.2, 1.25, 1.333, 1.5)",
            defaultInput = "16",
            defaultParam = "1.25",
            quickPresets = listOf("Minor 3rd" to "1.2", "Major 3rd" to "1.25", "Perfect 4th" to "1.333"),
            transformBefore = "Base px",
            transformAfter = "Type Scale",
            accentHex = 0xFF0284C7,
        )
        "pro_golden_ratio_layout" -> ProSuiteToolSpec(
            id = toolId,
            title = "Golden Ratio Layout Calc",
            categoryLabel = "Design Lab",
            inputLabel = "Total container width or height (px/dp)",
            paramLabel = "Splits count (1–4)",
            defaultInput = "1080",
            defaultParam = "3",
            quickPresets = listOf("1 Split" to "1", "2 Splits" to "2", "3 Splits" to "3"),
            transformBefore = "Canvas",
            transformAfter = "φ Splits",
            accentHex = 0xFFD97706,
        )
        "pro_shadow_elevation_gen" -> ProSuiteToolSpec(
            id = toolId,
            title = "Glass & Shadow CSS Builder",
            categoryLabel = "Design Lab",
            inputLabel = "Elevation level (1 to 5)",
            paramLabel = "Tint color HEX",
            defaultInput = "3",
            defaultParam = "#0B0F17",
            quickPresets = listOf("Soft" to "#005F55", "Dark" to "#0B0F17", "Glow" to "#14B8A6"),
            transformBefore = "Level",
            transformAfter = "CSS Shadow",
            accentHex = 0xFF4F46E5,
        )
        "pro_image_aspect_scaler" -> ProSuiteToolSpec(
            id = toolId,
            title = "Batch Image Aspect Scaler",
            categoryLabel = "Design Lab",
            inputLabel = "Original size (WxH)",
            paramLabel = "Target width px (e.g. 1080 or 1920)",
            defaultInput = "4000x3000",
            defaultParam = "1080",
            quickPresets = listOf("IG 1080" to "1080", "HD 1280" to "1280", "FHD 1920" to "1920"),
            transformBefore = "4000px",
            transformAfter = "Scaled Px",
            accentHex = 0xFF06B6D4,
        )

        // ---- Suite 5: Creator, SEO & Everyday Smart Tools ----
        "pro_utm_link_builder" -> ProSuiteToolSpec(
            id = toolId,
            title = "Campaign UTM Link Builder",
            categoryLabel = "Creator & SEO",
            inputLabel = "Website URL",
            paramLabel = "source | medium | campaign",
            defaultInput = "https://minesaf.in/fasynq",
            defaultParam = "instagram | social | ui_launch_50",
            quickPresets = listOf("Instagram" to "instagram | social | launch", "YouTube" to "youtube | video | desc"),
            transformBefore = "URL",
            transformAfter = "UTM Link",
            accentHex = 0xFF0284C7,
        )
        "pro_seo_meta_generator" -> ProSuiteToolSpec(
            id = toolId,
            title = "SEO Meta & OpenGraph Tags",
            categoryLabel = "Creator & SEO",
            inputLabel = "Title | Description | URL",
            paramLabel = "Keywords (comma separated)",
            defaultInput = "Fasynq PDF & Video Studio | Privacy-first PDF, Image & Video toolkit | https://minesaf.in",
            defaultParam = "pdf tools, video studio, image compressor, offline app",
            exportExtension = "html",
            quickPresets = listOf("App SEO" to "pdf tools, compressor, bg remover"),
            transformBefore = "Info",
            transformAfter = "Meta HTML",
            accentHex = 0xFF059669,
        )
        "pro_hashtag_organizer" -> ProSuiteToolSpec(
            id = toolId,
            title = "Hashtag Deduplicator & Formatter",
            categoryLabel = "Creator & SEO",
            inputLabel = "Paste hashtags or keywords",
            paramLabel = "Max count (e.g. 15 or 30)",
            defaultInput = "#pdf #video #design #pdf #creator #android #reels #design #editing #fasynq #productivity #ai",
            defaultParam = "15",
            quickPresets = listOf("Top 5" to "5", "Top 15" to "15", "Max 30" to "30"),
            transformBefore = "Messy",
            transformAfter = "Clean Tags",
            accentHex = 0xFFEC4899,
        )
        "pro_json_to_csv" -> ProSuiteToolSpec(
            id = toolId,
            title = "JSON Array to CSV Converter",
            categoryLabel = "Creator & SEO",
            inputLabel = "Paste simple JSON array of objects",
            paramLabel = "Delimiter (, or ;)",
            defaultInput = """[{"name":"Merge PDF","category":"PDF","offline":true},{"name":"Bitrate Calc","category":"Video","offline":true},{"name":"WCAG Check","category":"Design","offline":true}]""",
            defaultParam = ",",
            exportExtension = "csv",
            quickPresets = listOf("Comma" to ",", "Semicolon" to ";"),
            transformBefore = "JSON",
            transformAfter = "CSV",
            accentHex = 0xFF0284C7,
        )
        "pro_csv_to_markdown" -> ProSuiteToolSpec(
            id = toolId,
            title = "CSV to Markdown Table",
            categoryLabel = "Creator & SEO",
            inputLabel = "Paste CSV lines",
            paramLabel = "Align (left, center, right)",
            defaultInput = "Tool,Category,Status\nMerge PDF,PDF,Live\nBitrate Calc,Video,Live\nWCAG Checker,Design,Live",
            defaultParam = "left",
            exportExtension = "md",
            quickPresets = listOf("Left" to "left", "Center" to "center", "Right" to "right"),
            transformBefore = "CSV",
            transformAfter = "Table",
            accentHex = 0xFF0D9488,
        )
        "pro_password_entropy" -> ProSuiteToolSpec(
            id = toolId,
            title = "Password Strength & Entropy",
            categoryLabel = "Creator & SEO",
            inputLabel = "Enter password to test locally (never uploaded)",
            paramLabel = "Mode (audit)",
            defaultInput = "F@synq#2026!Pro",
            defaultParam = "audit",
            quickPresets = listOf("Sample" to "audit"),
            transformBefore = "Pass",
            transformAfter = "Bits Score",
            accentHex = 0xFF4F46E5,
        )
        "pro_cron_explainer" -> ProSuiteToolSpec(
            id = toolId,
            title = "Cron Expression Explainer",
            categoryLabel = "Creator & SEO",
            inputLabel = "5-field cron (min hour dom mon dow)",
            paramLabel = "Timezone label",
            defaultInput = "0 9 * * 1-5",
            defaultParam = "IST",
            quickPresets = listOf("IST" to "IST", "UTC" to "UTC"),
            transformBefore = "Cron",
            transformAfter = "Plain Text",
            accentHex = 0xFF0284C7,
        )
        "pro_regex_cheat_tester" -> ProSuiteToolSpec(
            id = toolId,
            title = "Smart Regex Match Extractor",
            categoryLabel = "Creator & SEO",
            inputLabel = "Sample text to scan",
            paramLabel = "Regex pattern",
            defaultInput = "Contact team@minesaf.in or support@fasynq.app! Call #1024 or #2048.",
            defaultParam = """[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""",
            quickPresets = listOf("Emails" to """[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""", "Numbers" to """\d+""", "Hashtags" to """#\w+"""),
            transformBefore = "Text",
            transformAfter = "Matches",
            accentHex = 0xFF4F46E5,
        )
        "pro_unit_price_compare" -> ProSuiteToolSpec(
            id = toolId,
            title = "Unit Price Value Comparator",
            categoryLabel = "Creator & SEO",
            inputLabel = "Lines as: Pack | Price | Quantity",
            paramLabel = "Unit label (g, ml, pcs)",
            defaultInput = "Small Pack | 120 | 250\nFamily Pack | 399 | 1000\nMega Pack | 540 | 1500",
            defaultParam = "g",
            quickPresets = listOf("Grams" to "g", "ml" to "ml", "Pieces" to "pcs"),
            transformBefore = "Packs",
            transformAfter = "Best Deal",
            accentHex = 0xFF16A34A,
        )
        "pro_study_pomodoro_plan" -> ProSuiteToolSpec(
            id = toolId,
            title = "Study & Focus Block Planner",
            categoryLabel = "Creator & SEO",
            inputLabel = "Total hours available (e.g. 3.5)",
            paramLabel = "Focus / Break mins (e.g. 50/10 or 25/5)",
            defaultInput = "3",
            defaultParam = "50/10",
            quickPresets = listOf("25/5" to "25/5", "50/10" to "50/10", "90/20" to "90/20"),
            transformBefore = "Hours",
            transformAfter = "Schedule",
            accentHex = 0xFF059669,
        )
        else -> ProSuiteToolSpec(
            id = toolId,
            title = "Pro Utility Tool",
            categoryLabel = "Pro Suite",
            inputLabel = "Input",
            paramLabel = "Options",
            defaultInput = "",
            defaultParam = "",
        )
    }

    fun compute(toolId: String, input: String, param: String): String {
        return try {
            when (toolId) {
                "pro_video_bitrate_calc" -> computeVideoBitrate(input, param)
                "pro_video_aspect_crop" -> computeVideoAspect(input, param)
                "pro_video_fps_timecode" -> computeFpsTimecode(input, param)
                "pro_srt_to_vtt" -> computeSubtitleConvert(input, param)
                "pro_subtitle_shifter" -> computeSubtitleShift(input, param)
                "pro_youtube_chapters" -> computeYoutubeChapters(input, param)
                "pro_video_export_preset" -> computeExportPreset(input, param)
                "pro_video_script_teleprompter" -> computeScriptDuration(input, param)
                "pro_video_hook_title_lab" -> computeTitleCtr(input, param)
                "pro_video_ffmpeg_builder" -> computeFfmpegCommand(input, param)

                "pro_audio_size_calc" -> computeAudioSize(input, param)
                "pro_bpm_tap_tempo_delay" -> computeBpmDelay(input, param)
                "pro_audio_eq_guide" -> computeEqGuide(input, param)
                "pro_podcast_show_notes" -> computePodcastNotes(input, param)
                "pro_loudness_lufs_calc" -> computeLoudness(input, param)
                "pro_audio_fade_curve_calc" -> computeFadeCurve(input, param)
                "pro_pitch_semitone_calc" -> computePitchShift(input, param)
                "pro_voiceover_pacing" -> computeVoiceoverPacing(input, param)
                "pro_sample_rate_conv" -> computeSampleRate(input, param)
                "pro_audio_cue_sheet" -> computeCueSheet(input, param)

                "pro_pdf_print_layout" -> computePdfPrintLayout(input, param)
                "pro_pdf_dpi_check" -> computePdfDpi(input, param)
                "pro_pdf_page_range_parser" -> computePageRange(input, param)
                "pro_resume_ats_checker" -> computeAtsScore(input, param)
                "pro_invoice_number_gen" -> computeInvoice(input, param)
                "pro_email_template_pro" -> computeEmailTemplate(input, param)
                "pro_meeting_minutes_fmt" -> computeMeetingMinutes(input, param)
                "pro_contract_clause_gen" -> computeProposal(input, param)
                "pro_markdown_to_html" -> computeMarkdownToHtml(input, param)
                "pro_citation_generator" -> computeCitation(input, param)

                "pro_color_contrast_wcag" -> computeWcagContrast(input, param)
                "pro_hex_rgb_hsl_conv" -> computeColorConvert(input, param)
                "pro_palette_harmony_gen" -> computePaletteHarmony(input, param)
                "pro_css_gradient_studio" -> computeGradientCode(input, param)
                "pro_print_bleed_calc" -> computePrintBleed(input, param)
                "pro_svg_badge_maker" -> computeSvgBadge(input, param)
                "pro_typography_scale_gen" -> computeTypeScale(input, param)
                "pro_golden_ratio_layout" -> computeGoldenRatio(input, param)
                "pro_shadow_elevation_gen" -> computeShadowCss(input, param)
                "pro_image_aspect_scaler" -> computeAspectScaler(input, param)

                "pro_utm_link_builder" -> computeUtmLink(input, param)
                "pro_seo_meta_generator" -> computeSeoMeta(input, param)
                "pro_hashtag_organizer" -> computeHashtags(input, param)
                "pro_json_to_csv" -> computeJsonToCsv(input, param)
                "pro_csv_to_markdown" -> computeCsvToMarkdown(input, param)
                "pro_password_entropy" -> computePasswordEntropy(input)
                "pro_cron_explainer" -> computeCronExplain(input, param)
                "pro_regex_cheat_tester" -> computeRegexTest(input, param)
                "pro_unit_price_compare" -> computeUnitPrice(input, param)
                "pro_study_pomodoro_plan" -> computeStudyPlan(input, param)
                else -> "Ready — enter values above."
            }
        } catch (e: Exception) {
            "Check input format: ${e.message ?: "invalid input"}"
        }
    }

    private fun fmt(v: Double, d: Int = 2): String = String.format(Locale.US, "%.${d}f", v)

    private fun parsePairWH(raw: String, defW: Double = 1920.0, defH: Double = 1080.0): Pair<Double, Double> {
        val parts = raw.lowercase().replace("×", "x").split("x", ":", ",", " ").mapNotNull { it.trim().toDoubleOrNull() }
        return if (parts.size >= 2) parts[0].coerceAtLeast(1.0) to parts[1].coerceAtLeast(1.0) else defW to defH
    }

    private fun computeVideoBitrate(input: String, param: String): String {
        val sec = input.trim().toDoubleOrNull()?.coerceAtLeast(1.0) ?: 180.0
        val p = param.trim().lowercase()
        return if (p.startsWith("bitrate:")) {
            val mbps = p.removePrefix("bitrate:").trim().toDoubleOrNull()?.coerceAtLeast(0.2) ?: 8.0
            val sizeMb = (mbps * sec) / 8.0
            buildString {
                appendLine("Duration: ${sec.toInt()} sec (${fmt(sec / 60.0)} min)")
                appendLine("Video Bitrate: ${fmt(mbps)} Mbps")
                appendLine("Estimated File Size (Video): ${fmt(sizeMb)} MB")
                appendLine("With 192 kbps Audio: ${fmt(sizeMb + (0.192 * sec) / 8.0)} MB")
                appendLine("Suggested H.264 Audio: AAC 192 kbps Stereo")
            }
        } else {
            val targetMb = p.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0
            val totalMbps = (targetMb * 8.0) / sec
            val audioMbps = if (totalMbps > 1.2) 0.192 else 0.096
            val videoMbps = (totalMbps - audioMbps).coerceAtLeast(0.15)
            buildString {
                appendLine("Target Size: ${fmt(targetMb, 1)} MB | Duration: ${sec.toInt()}s")
                appendLine("Total Bitrate Budget: ${fmt(totalMbps)} Mbps")
                appendLine("Recommended Video Bitrate: ${fmt(videoMbps)} Mbps (${(videoMbps * 1000).roundToInt()} kbps)")
                appendLine("Recommended Audio Bitrate: ${(audioMbps * 1000).roundToInt()} kbps AAC")
                appendLine("Tip: Use 2-pass H.264 or H.265 (HEVC) at ~${fmt(videoMbps * 0.72)} Mbps for identical sharpness.")
            }
        }
    }

    private fun computeVideoAspect(input: String, param: String): String {
        val (w, h) = parsePairWH(input, 1920.0, 1080.0)
        val (rw, rh) = parsePairWH(param, 9.0, 16.0)
        val targetRatio = rw / rh
        val srcRatio = w / h
        val (cropW, cropH) = if (srcRatio > targetRatio) {
            (h * targetRatio) to h
        } else {
            w to (w / targetRatio)
        }
        val offsetX = ((w - cropW) / 2.0).roundToInt()
        val offsetY = ((h - cropH) / 2.0).roundToInt()
        return buildString {
            appendLine("Source: ${w.roundToInt()} × ${h.roundToInt()} (${fmt(srcRatio)}:1)")
            appendLine("Target Ratio: ${rw.roundToInt()}:${rh.roundToInt()}")
            appendLine("Center Crop Box: ${cropW.roundToInt()} × ${cropH.roundToInt()} px")
            appendLine("Crop Offset: X=$offsetX px, Y=$offsetY px")
            appendLine("Export Safe Margin (10%): ${(cropW * 0.1).roundToInt()}px sides / ${(cropH * 0.12).roundToInt()}px top-bottom")
            appendLine("FFmpeg Filter: crop=${cropW.roundToInt()}:${cropH.roundToInt()}:$offsetX:$offsetY")
        }
    }

    private fun computeFpsTimecode(input: String, param: String): String {
        val fps = param.trim().toDoubleOrNull()?.coerceIn(1.0, 240.0) ?: 30.0
        val raw = input.trim()
        return if (raw.contains(":")) {
            val parts = raw.split(":").mapNotNull { it.toIntOrNull() }
            val hh = parts.getOrElse(0) { 0 }
            val mm = parts.getOrElse(1) { 0 }
            val ss = parts.getOrElse(2) { 0 }
            val ff = parts.getOrElse(3) { 0 }
            val totalSec = hh * 3600 + mm * 60 + ss + (ff / fps)
            val totalFrames = (totalSec * fps).roundToLong()
            buildString {
                appendLine("Input Timecode: $raw @ ${fmt(fps, 0)} fps")
                appendLine("Total Frames: $totalFrames frames")
                appendLine("Exact Seconds: ${fmt(totalSec, 3)} s")
                appendLine("Frame Duration: ${fmt(1000.0 / fps, 2)} ms")
            }
        } else {
            val frames = raw.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val totalSec = frames / fps
            val hh = (totalSec / 3600).toInt()
            val mm = ((totalSec % 3600) / 60).toInt()
            val ss = (totalSec % 60).toInt()
            val ff = (frames % fps.roundToInt().coerceAtLeast(1)).toInt()
            buildString {
                appendLine("Input Frames: $frames @ ${fmt(fps, 0)} fps")
                appendLine("Timecode: ${String.format(Locale.US, "%02d:%02d:%02d:%02d", hh, mm, ss, ff)}")
                appendLine("Total Seconds: ${fmt(totalSec, 3)} s")
            }
        }
    }

    private fun computeSubtitleConvert(input: String, param: String): String {
        val mode = param.trim().lowercase()
        val cleaned = input.replace("\r\n", "\n").trim()
        return when (mode) {
            "srt" -> cleaned.replace(Regex("^WEBVTT.*\\n+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("(\\d{2}:\\d{2}:\\d{2})\\.(\\d{3})"), "$1,$2")
            "txt" -> cleaned.lines()
                .filterNot { it.isBlank() || it.startsWith("WEBVTT", true) || it.matches(Regex("^\\d+$")) || it.contains("-->") }
                .joinToString("\n")
            else -> buildString {
                appendLine("WEBVTT")
                appendLine()
                append(cleaned.replace(Regex("(\\d{2}:\\d{2}:\\d{2}),(\\d{3})"), "$1.$2"))
            }
        }
    }

    private fun computeSubtitleShift(input: String, param: String): String {
        val deltaMs = ((param.trim().toDoubleOrNull() ?: 0.0) * 1000.0).roundToLong()
        val tsRegex = Regex("(\\d{2}):(\\d{2}):(\\d{2})([,.])(\\d{3})")
        return tsRegex.replace(input) { m ->
            val h = m.groupValues[1].toLong()
            val min = m.groupValues[2].toLong()
            val s = m.groupValues[3].toLong()
            val sep = m.groupValues[4]
            val ms = m.groupValues[5].toLong()
            val total = (h * 3600000 + min * 60000 + s * 1000 + ms + deltaMs).coerceAtLeast(0L)
            val nh = total / 3600000
            val nmin = (total % 3600000) / 60000
            val ns = (total % 60000) / 1000
            val nms = total % 1000
            String.format(Locale.US, "%02d:%02d:%02d%s%03d", nh, nmin, ns, sep, nms)
        }
    }

    private fun computeYoutubeChapters(input: String, param: String): String {
        val style = param.trim().lowercase()
        val rows = input.lines().map { it.trim() }.filter { it.isNotBlank() }
        val formatted = rows.mapIndexed { idx, line ->
            val parts = line.split("|", "-", limit = 2).map { it.trim() }
            val ts = parts.getOrElse(0) { "0:00" }
            val label = parts.getOrElse(1) { line }
            when (style) {
                "numbered" -> "${idx + 1}. $ts $label"
                "bullet" -> "• $ts — $label"
                else -> "$ts $label"
            }
        }
        val startsAtZero = formatted.firstOrNull()?.contains("0:00") == true || formatted.firstOrNull()?.contains("00:00") == true
        return buildString {
            appendLine(formatted.joinToString("\n"))
            appendLine()
            appendLine(if (startsAtZero && formatted.size >= 3) "✓ Valid YouTube Chapters (starts at 0:00, ≥3 chapters)" else "⚠ Tip: Start first chapter at 0:00 and include at least 3 chapters.")
        }
    }

    private fun computeExportPreset(input: String, param: String): String {
        val p = input.trim().lowercase()
        val q = param.trim().lowercase()
        val res = when {
            p.contains("reel") || p.contains("short") || p.contains("tiktok") -> if (q == "4k") "2160×3840 (9:16)" else "1080×1920 (9:16)"
            p.contains("whatsapp") -> "720×1280 (under 16 MB)"
            p.contains("linkedin") -> "1080×1350 (4:5) or 1920×1080"
            else -> if (q == "4k") "3840×2160 (16:9)" else "1920×1080 (16:9)"
        }
        val br = when (q) {
            "4k" -> "35–45 Mbps (H.265 / HEVC)"
            "standard" -> "4–6 Mbps (H.264)"
            else -> "10–14 Mbps (H.264 High Profile)"
        }
        return buildString {
            appendLine("Platform Preset: ${input.uppercase(Locale.US)} · ${q.uppercase(Locale.US)}")
            appendLine("Resolution: $res")
            appendLine("Video Codec: $br")
            appendLine("Frame Rate: 30 fps (or 60 fps for action/gaming)")
            appendLine("Audio: AAC 192 kbps · 48 kHz Stereo · -14 LUFS")
            appendLine("Color Space: Rec.709 (SDR) · Keyframe Interval: 2s")
        }
    }

    private fun computeScriptDuration(input: String, param: String): String {
        val wpm = param.trim().toDoubleOrNull()?.coerceIn(60.0, 260.0) ?: 145.0
        val words = input.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val chars = input.length
        val sec = (words / wpm) * 60.0
        val mm = (sec / 60).toInt()
        val ss = (sec % 60).roundToInt()
        return buildString {
            appendLine("Total Words: $words words | Characters: $chars")
            appendLine("Speaking Speed: ${wpm.roundToInt()} WPM")
            appendLine("Estimated Duration: ${mm}m ${ss}s (${fmt(sec, 1)} sec)")
            appendLine("Reel Fit: ${if (sec <= 60) "✓ Fits inside 60s Reel / Short" else if (sec <= 90) "Fits 90s Reel (tighten ${((sec - 60) * wpm / 60).roundToInt()} words for 60s)" else "Long-form YouTube segment (${fmt(sec / 60.0)} min)"}")
        }
    }

    private fun computeTitleCtr(input: String, param: String): String {
        val t = input.trim()
        val len = t.length
        var score = 50
        val notes = mutableListOf<String>()
        if (len in 38..68) { score += 18; notes += "✓ Ideal length ($len chars — zero mobile truncation)" }
        else notes += "⚠ Title length is $len chars (aim for 38–68)"
        if (t.contains(Regex("\\d+"))) { score += 12; notes += "✓ Contains numbers (boosts scannability)" }
        val powerWords = listOf("secret", "free", "pro", "fast", "best", "guide", "new", "save", "trick", "easy", "how", "fix", "2026", "2027")
        val hits = powerWords.count { t.lowercase().contains(it) }
        score += (hits * 6).coerceAtMost(18)
        if (hits > 0) notes += "✓ Found $hits high-CTR power keyword(s)"
        val finalScore = score.coerceIn(20, 99)
        return buildString {
            appendLine("Title CTR Score: $finalScore / 100 (${param.uppercase(Locale.US)})")
            appendLine("Preview: \"$t\"")
            appendLine()
            notes.forEach { appendLine(it) }
        }
    }

    private fun computeFfmpegCommand(input: String, param: String): String {
        val action = input.trim().lowercase()
        val parts = param.split("|").map { it.trim() }
        val file = parts.getOrElse(0) { "input.mp4" }.ifBlank { "input.mp4" }
        val extra = parts.getOrElse(1) { "" }
        val cmd = when {
            action.contains("trim") -> {
                val range = extra.split("-").map { it.trim() }
                val st = range.getOrElse(0) { "00:00:05" }
                val end = range.getOrElse(1) { "00:00:20" }
                "ffmpeg -ss $st -to $end -i \"$file\" -c copy \"trimmed_$file\""
            }
            action.contains("gif") -> "ffmpeg -i \"$file\" -vf \"fps=12,scale=640:-1:flags=lanczos\" -loop 0 \"output.gif\""
            action.contains("mp3") || action.contains("extract") -> {
                val br = extra.ifBlank { "192k" }
                "ffmpeg -i \"$file\" -vn -acodec libmp3lame -b:a $br \"audio.mp3\""
            }
            action.contains("mute") -> "ffmpeg -i \"$file\" -c copy -an \"muted_$file\""
            action.contains("vertical") -> "ffmpeg -i \"$file\" -vf \"crop=ih*9/16:ih,scale=1080:1920\" -c:a copy \"reel_$file\""
            else -> {
                val crf = extra.substringAfter("=", "26").ifBlank { "26" }
                "ffmpeg -i \"$file\" -vcodec libx264 -crf $crf -preset medium -acodec aac -b:a 160k \"compressed_$file\""
            }
        }
        return "Generated FFmpeg Command:\n\n$cmd\n\nCopy and run cleanly with FFmpeg on desktop or Termux."
    }

    private fun computeAudioSize(input: String, param: String): String {
        val min = input.trim().toDoubleOrNull()?.coerceAtLeast(0.1) ?: 10.0
        val kbps = param.substringAfter(":", param).trim().toDoubleOrNull()?.coerceAtLeast(16.0) ?: 320.0
        val sec = min * 60.0
        val sizeMb = (kbps * sec) / 8000.0
        return buildString {
            appendLine("Format / Bitrate: ${param.uppercase(Locale.US)} (${kbps.roundToInt()} kbps)")
            appendLine("Duration: ${fmt(min)} min (${sec.roundToInt()} sec)")
            appendLine("Estimated Size: ${fmt(sizeMb)} MB (${fmt(sizeMb / 1024.0, 3)} GB)")
            appendLine("Storage per Hour: ${fmt((kbps * 3600.0) / 8000.0)} MB/hr")
        }
    }

    private fun computeBpmDelay(input: String, param: String): String {
        val bpm = input.trim().toDoubleOrNull()?.coerceIn(40.0, 260.0) ?: 120.0
        val q = 60000.0 / bpm
        val filter = param.trim().lowercase()
        return buildString {
            appendLine("Tempo: ${fmt(bpm, 1)} BPM  |  1/4 Beat = ${fmt(q, 2)} ms")
            if (filter != "reverb") {
                appendLine("1/2 Note Delay: ${fmt(q * 2, 1)} ms")
                appendLine("1/4 Note Delay: ${fmt(q, 1)} ms")
                appendLine("1/8 Note Delay: ${fmt(q / 2, 1)} ms")
                appendLine("1/8 Dotted Delay: ${fmt(q * 0.75, 1)} ms")
                appendLine("1/16 Note Delay: ${fmt(q / 4, 1)} ms")
            }
            if (filter != "delay") {
                appendLine("Pre-Delay (1/64): ${fmt(q / 16, 1)} ms")
                appendLine("Reverb Decay (1 Bar): ${fmt(q * 4, 0)} ms")
            }
        }
    }

    private fun computeEqGuide(input: String, param: String): String {
        val src = input.trim().lowercase()
        return buildString {
            appendLine("EQ Preset: ${src.uppercase(Locale.US)} · Goal: ${param.uppercase(Locale.US)}")
            when {
                src.contains("voice") || src.contains("podcast") -> {
                    appendLine("• High-Pass Filter: 80–100 Hz (cut rumble & pops)")
                    appendLine("• Warmth / Body: +2 dB @ 160–220 Hz")
                    appendLine("• Mud Cut: -3 dB @ 350–450 Hz")
                    appendLine("• Vocal Clarity: +2.5 dB @ 3.2–4.5 kHz")
                    appendLine("• Air / Presence: +1.5 dB Shelf @ 10 kHz")
                }
                src.contains("bass") -> {
                    appendLine("• Sub Focus: 50–80 Hz")
                    appendLine("• Punch: +2 dB @ 120 Hz")
                    appendLine("• Cut Mud: -3 dB @ 250–350 Hz")
                    appendLine("• Fret Attack: +2 dB @ 1.5–2 kHz")
                }
                else -> {
                    appendLine("• Clean Low Cut: 30–40 Hz (full mix) / 100 Hz (instruments)")
                    appendLine("• Balance Boxiness: -2 dB @ 300–500 Hz")
                    appendLine("• Definition Boost: +1.5 dB @ 2.5–5 kHz")
                    appendLine("• Smooth Top Air: +1 dB Shelf @ 12 kHz")
                }
            }
        }
    }

    private fun computePodcastNotes(input: String, param: String): String {
        val lines = input.lines().filter { it.isNotBlank() }
        val head = lines.firstOrNull().orEmpty().split("|").map { it.trim() }
        val epTitle = head.getOrElse(0) { "Episode" }
        val guest = head.getOrElse(1) { "" }
        val summary = head.getOrElse(2) { "" }
        val chapters = lines.drop(1)
        return buildString {
            appendLine("# $epTitle")
            if (guest.isNotBlank()) appendLine("**Guest:** $guest")
            if (summary.isNotBlank()) appendLine("\n$summary")
            if (chapters.isNotEmpty()) {
                appendLine("\n## Chapters")
                chapters.forEach { appendLine(if (param == "markdown") "- $it" else it) }
            }
        }
    }

    private fun computeLoudness(input: String, param: String): String {
        val cur = input.trim().toDoubleOrNull() ?: -19.5
        val target = when (param.trim().lowercase()) {
            "podcast" -> -16.0
            "apple" -> -16.0
            "reels" -> -14.0
            "spotify" -> -14.0
            else -> -14.0
        }
        val diff = target - cur
        return buildString {
            appendLine("Measured Loudness: ${fmt(cur, 1)} LUFS")
            appendLine("${param.uppercase(Locale.US)} Target: ${fmt(target, 1)} LUFS (True Peak ≤ -1.0 dBTP)")
            appendLine("Recommended Gain Adjustment: ${if (diff >= 0) "+" else ""}${fmt(diff, 1)} dB")
        }
    }

    private fun computeFadeCurve(input: String, param: String): String {
        val total = input.trim().toDoubleOrNull()?.coerceAtLeast(5.0) ?: 180.0
        val parts = param.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        val fadeIn = parts.getOrElse(0) { 2.5 }
        val fadeOut = parts.getOrElse(1) { 4.0 }
        val outStart = (total - fadeOut).coerceAtLeast(0.0)
        return buildString {
            appendLine("Track Length: ${fmt(total, 1)} s")
            appendLine("Fade In: 0.0 s → ${fmt(fadeIn, 1)} s (Exponential / Ease-In)")
            appendLine("Fade Out Start: ${fmt(outStart, 1)} s → ${fmt(total, 1)} s (Smooth Cosine)")
            appendLine("FFmpeg: afade=t=in:st=0:d=$fadeIn,afade=t=out:st=${fmt(outStart, 1)}:d=$fadeOut")
        }
    }

    private fun computePitchShift(input: String, param: String): String {
        val base = input.trim().toDoubleOrNull()?.coerceAtLeast(1.0) ?: 440.0
        val semi = param.trim().toDoubleOrNull() ?: 0.0
        val ratio = 2.0.pow(semi / 12.0)
        return buildString {
            appendLine("Shift: ${if (semi >= 0) "+" else ""}${fmt(semi, 1)} semitones")
            appendLine("Speed/Pitch Ratio: ${fmt(ratio, 4)}×")
            appendLine("Original: ${fmt(base, 2)} → Shifted: ${fmt(base * ratio, 2)}")
            appendLine("Cents: ${(semi * 100).roundToInt()} cents")
        }
    }

    private fun computeVoiceoverPacing(input: String, param: String): String {
        val sec = input.trim().toDoubleOrNull()?.coerceAtLeast(5.0) ?: 60.0
        val wpm = when (param.trim().lowercase()) {
            "calm" -> 120
            "energetic" -> 170
            else -> 145
        }
        val words = ((sec / 60.0) * wpm).roundToInt()
        return buildString {
            appendLine("Target Slot: ${sec.roundToInt()} sec · Tone: ${param.uppercase(Locale.US)} ($wpm WPM)")
            appendLine("Ideal Script Budget: ~$words words")
            appendLine("Safe Range: ${(words * 0.9).roundToInt()} – ${(words * 1.08).roundToInt()} words")
        }
    }

    private fun computeSampleRate(input: String, param: String): String {
        val buf = input.trim().toDoubleOrNull()?.coerceAtLeast(16.0) ?: 256.0
        val sr = param.trim().toDoubleOrNull()?.coerceAtLeast(8000.0) ?: 48000.0
        val oneWay = (buf / sr) * 1000.0
        return buildString {
            appendLine("Buffer: ${buf.roundToInt()} samples @ ${sr.roundToInt()} Hz")
            appendLine("One-Way Latency: ${fmt(oneWay, 2)} ms")
            appendLine("Round-Trip Est.: ${fmt(oneWay * 2, 2)} ms")
            appendLine(if (oneWay * 2 <= 12) "✓ Great for live monitoring" else "Suitable for mixing & editing")
        }
    }

    private fun computeCueSheet(input: String, param: String): String {
        val title = param.ifBlank { "Fasynq Audio Mix" }
        val lines = input.lines().map { it.trim() }.filter { it.isNotBlank() }
        return buildString {
            appendLine("TITLE \"$title\"")
            appendLine("FILE \"mix.wav\" WAVE")
            lines.forEachIndexed { idx, line ->
                val p = line.split("|").map { it.trim() }
                val ts = p.getOrElse(0) { "00:00" }
                val artist = p.getOrElse(1) { "Artist" }
                val track = p.getOrElse(2) { "Track ${idx + 1}" }
                appendLine("  TRACK ${String.format(Locale.US, "%02d", idx + 1)} AUDIO")
                appendLine("    TITLE \"$track\"")
                appendLine("    PERFORMER \"$artist\"")
                appendLine("    INDEX 01 $ts:00")
            }
        }
    }

    private fun computePdfPrintLayout(input: String, param: String): String {
        val pages = input.trim().toIntOrNull()?.coerceIn(1, 500) ?: 16
        val mode = param.trim().lowercase()
        val padded = when (mode) {
            "booklet" -> ((pages + 3) / 4) * 4
            "4up" -> ((pages + 3) / 4) * 4
            else -> ((pages + 1) / 2) * 2
        }
        val sheets = if (mode == "4up") padded / 4 else if (mode == "booklet") padded / 4 else (padded + 1) / 2
        return buildString {
            appendLine("Pages: $pages (padded to $padded) · Mode: ${mode.uppercase(Locale.US)}")
            appendLine("Physical Sheets Needed: $sheets ${if (mode == "booklet") "duplex sheets (folded)" else "sheets"}")
            if (mode == "booklet") {
                appendLine("\nSheet Imposition Order (Front | Back):")
                for (i in 0 until sheets) {
                    val f1 = padded - (i * 2)
                    val f2 = 1 + (i * 2)
                    val b1 = 2 + (i * 2)
                    val b2 = padded - 1 - (i * 2)
                    appendLine("Sheet ${i + 1}: Front [$f1, $f2] | Back [$b1, $b2]")
                }
            }
        }
    }

    private fun computePdfDpi(input: String, param: String): String {
        val (pw, ph) = parsePairWH(input, 2480.0, 3508.0)
        val (iw, ih) = parsePairWH(param, 8.27, 11.69)
        val dpiX = pw / iw
        val dpiY = ph / ih
        val avg = min(dpiX, dpiY)
        val verdict = when {
            avg >= 280 -> "✓ Excellent (Print-ready 300 DPI)"
            avg >= 180 -> "Good (Standard office print)"
            else -> "⚠ Low resolution (Best for screen/web only)"
        }
        return buildString {
            appendLine("Image: ${pw.roundToInt()}×${ph.roundToInt()} px  |  Print: ${fmt(iw)}×${fmt(ih)} in")
            appendLine("Effective DPI: ${dpiX.roundToInt()} × ${dpiY.roundToInt()} DPI")
            appendLine("Status: $verdict")
        }
    }

    private fun computePageRange(input: String, param: String): String {
        val total = param.trim().toIntOrNull()?.coerceIn(1, 5000) ?: 20
        val out = linkedSetOf<Int>()
        input.lowercase().split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { token ->
            when {
                token == "odd" -> (1..total step 2).forEach { out += it }
                token == "even" -> (2..total step 2).forEach { out += it }
                token.contains("-") -> {
                    val r = token.split("-").mapNotNull { it.trim().toIntOrNull() }
                    if (r.size == 2) {
                        val s = r[0].coerceIn(1, total)
                        val e = r[1].coerceIn(1, total)
                        (min(s, e)..max(s, e)).forEach { out += it }
                    }
                }
                else -> token.toIntOrNull()?.takeIf { it in 1..total }?.let { out += it }
            }
        }
        val list = out.toList().sorted()
        return "Matched ${list.size} page(s) out of $total:\n\n${list.joinToString(", ")}"
    }

    private fun computeAtsScore(input: String, param: String): String {
        val text = input.lowercase()
        val kws = param.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
        val matched = kws.filter { text.contains(it) }
        val missing = kws.filterNot { text.contains(it) }
        val pct = if (kws.isEmpty()) 0 else ((matched.size.toDouble() / kws.size) * 100).roundToInt()
        val hasMetrics = text.contains(Regex("""\d+%|\$|₹|\d+\+"""))
        return buildString {
            appendLine("ATS Keyword Match: $pct% (${matched.size}/${kws.size})")
            appendLine("✓ Matched: ${matched.joinToString(", ").ifBlank { "None" }}")
            appendLine("✗ Missing: ${missing.joinToString(", ").ifBlank { "None — Great!" }}")
            appendLine("Quantified Impact Metrics: ${if (hasMetrics) "✓ Detected" else "⚠ Add numbers like 'reduced time by 30%'"}")
        }
    }

    private fun computeInvoice(input: String, param: String): String {
        val gstPct = param.trim().toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 18.0
        var subtotal = 0.0
        val rows = input.lines().map { it.trim() }.filter { it.isNotBlank() }.map { line ->
            val p = line.split("|").map { it.trim() }
            val name = p.getOrElse(0) { "Item" }
            val qty = p.getOrElse(1) { "1" }.toDoubleOrNull() ?: 1.0
            val price = p.getOrElse(2) { "0" }.toDoubleOrNull() ?: 0.0
            val amt = qty * price
            subtotal += amt
            "$name  (${fmt(qty, 0)} × ₹${fmt(price)})  =  ₹${fmt(amt)}"
        }
        val gst = subtotal * gstPct / 100.0
        return buildString {
            appendLine("INVOICE SUMMARY (Fasynq Studio)")
            appendLine("--------------------------------")
            rows.forEach { appendLine(it) }
            appendLine("--------------------------------")
            appendLine("Subtotal: ₹${fmt(subtotal)}")
            appendLine("GST (${fmt(gstPct, 0)}%): ₹${fmt(gst)}  (CGST ₹${fmt(gst / 2)} + SGST ₹${fmt(gst / 2)})")
            appendLine("TOTAL DUE: ₹${fmt(subtotal + gst)}")
        }
    }

    private fun computeEmailTemplate(input: String, param: String): String {
        val p = input.split("|").map { it.trim() }
        val to = p.getOrElse(0) { "Team" }
        val topic = p.getOrElse(1) { "Project Update" }
        val note = p.getOrElse(2) { "Sharing the latest progress." }
        return when (param.trim().lowercase()) {
            "followup" -> "Subject: Quick follow-up: $topic\n\nHi $to,\n\nI wanted to briefly follow up on $topic. $note\n\nLet me know if you have any questions or would like to finalize next steps.\n\nBest regards,"
            "invoice" -> "Subject: Invoice for $topic\n\nHi $to,\n\nPlease find the invoice details for $topic. $note\n\nThank you for working together!\n\nWarm regards,"
            "leave" -> "Subject: Leave Request — $topic\n\nHi $to,\n\nI am writing to request leave regarding $topic. $note\n\nThank you for your understanding.\n\nRegards,"
            else -> "Subject: Proposal: $topic\n\nHi $to,\n\nThank you for reaching out regarding $topic. $note\n\nI would be glad to share the complete timeline and deliverables.\n\nBest regards,"
        }
    }

    private fun computeMeetingMinutes(input: String, param: String): String {
        val lines = input.lines().map { it.trim() }.filter { it.isNotBlank() }
        val head = lines.firstOrNull().orEmpty().split("|").map { it.trim() }
        return buildString {
            appendLine("# Meeting Minutes: ${head.getOrElse(0) { "Sync" }}")
            appendLine("**Date:** ${param.ifBlank { "Today" }}")
            head.getOrNull(1)?.let { appendLine("**$it**") }
            appendLine("\n## Key Decisions & Action Items")
            lines.drop(1).forEachIndexed { i, item -> appendLine("${i + 1}. [ ] $item") }
        }
    }

    private fun computeProposal(input: String, param: String): String {
        val p = input.split("|").map { it.trim() }
        val client = p.getOrElse(0) { "Client" }
        val scope = p.getOrElse(1) { "Deliverable" }
        val timeline = p.getOrElse(2) { "7 Days" }
        val budget = p.getOrElse(3) { "10000" }.toDoubleOrNull() ?: 10000.0
        val split = if (param.contains("40")) "40% Start / 30% Milestone / 30% Delivery" else "50% Advance / 50% On Delivery"
        return buildString {
            appendLine("# Project Proposal — $client")
            appendLine("- **Scope:** $scope")
            appendLine("- **Timeline:** $timeline")
            appendLine("- **Total Fee:** ₹${fmt(budget, 0)}")
            appendLine("- **Payment Schedule:** $split")
            appendLine("- **Revisions:** 2 included rounds before final handover")
        }
    }

    private fun computeMarkdownToHtml(input: String, param: String): String {
        val body = input.lines().joinToString("\n") { raw ->
            val l = raw.trimEnd()
            when {
                l.startsWith("### ") -> "<h3>${l.drop(4)}</h3>"
                l.startsWith("## ") -> "<h2>${l.drop(3)}</h2>"
                l.startsWith("# ") -> "<h1>${l.drop(2)}</h1>"
                l.startsWith("- ") || l.startsWith("* ") -> "<li>${formatInlineMd(l.drop(2))}</li>"
                l.isBlank() -> ""
                else -> "<p>${formatInlineMd(l)}</p>"
            }
        }
        return if (param.trim().equals("snippet", true)) body
        else "<!DOCTYPE html>\n<html><head><meta charset=\"UTF-8\"><title>Export</title></head>\n<body>\n$body\n</body></html>"
    }

    private fun formatInlineMd(s: String): String = s
        .replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")
        .replace(Regex("\\*(.+?)\\*"), "<em>$1</em>")
        .replace(Regex("`(.+?)`"), "<code>$1</code>")

    private fun computeCitation(input: String, param: String): String {
        val p = input.split("|").map { it.trim() }
        val author = p.getOrElse(0) { "Author, A." }
        val year = p.getOrElse(1) { "2026" }
        val title = p.getOrElse(2) { "Document Title" }
        val url = p.getOrElse(3) { "" }
        val apa = "$author ($year). $title. $url".trim()
        val mla = "$author \"$title.\" $year, $url.".trim()
        val ieee = "$author, \"$title,\" $year. [Online]. Available: $url".trim()
        return when (param.trim().lowercase()) {
            "apa" -> "APA:\n$apa"
            "mla" -> "MLA:\n$mla"
            "ieee" -> "IEEE:\n$ieee"
            else -> "APA:\n$apa\n\nMLA:\n$mla\n\nIEEE:\n$ieee"
        }
    }

    private fun parseHex(raw: String, fallback: Int = 0x005F55): Int {
        val clean = raw.trim().removePrefix("#").take(6)
        return clean.toIntOrNull(16) ?: fallback
    }

    private fun luminance(rgb: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch((rgb shr 16) and 0xFF) + 0.7152 * ch((rgb shr 8) and 0xFF) + 0.0722 * ch(rgb and 0xFF)
    }

    private fun computeWcagContrast(input: String, param: String): String {
        val c1 = parseHex(input, 0x005F55)
        val c2 = parseHex(param, 0xF6FAF8)
        val l1 = luminance(c1)
        val l2 = luminance(c2)
        val ratio = (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        return buildString {
            appendLine("Contrast Ratio: ${fmt(ratio, 2)} : 1")
            appendLine("Normal Text AA (4.5:1): ${if (ratio >= 4.5) "✓ PASS" else "✗ FAIL"}")
            appendLine("Normal Text AAA (7.0:1): ${if (ratio >= 7.0) "✓ PASS" else "✗ FAIL"}")
            appendLine("Large Text AA (3.0:1): ${if (ratio >= 3.0) "✓ PASS" else "✗ FAIL"}")
        }
    }

    private fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        val rf = r / 255.0; val gf = g / 255.0; val bf = b / 255.0
        val mx = max(rf, max(gf, bf)); val mn = min(rf, min(gf, bf))
        val l = (mx + mn) / 2.0
        if (mx == mn) return Triple(0.0, 0.0, l)
        val d = mx - mn
        val s = if (l > 0.5) d / (2.0 - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            rf -> ((gf - bf) / d + if (gf < bf) 6 else 0)
            gf -> ((bf - rf) / d + 2)
            else -> ((rf - gf) / d + 4)
        } * 60.0
        return Triple(h, s, l)
    }

    private fun computeColorConvert(input: String, param: String): String {
        val rgb = parseHex(input, 0x14B8A6)
        val r = (rgb shr 16) and 0xFF; val g = (rgb shr 8) and 0xFF; val b = rgb and 0xFF
        val (h, s, l) = rgbToHsl(r, g, b)
        val k = 1.0 - max(r, max(g, b)) / 255.0
        val c = if (k >= 1.0) 0.0 else (1.0 - r / 255.0 - k) / (1.0 - k)
        val m = if (k >= 1.0) 0.0 else (1.0 - g / 255.0 - k) / (1.0 - k)
        val y = if (k >= 1.0) 0.0 else (1.0 - b / 255.0 - k) / (1.0 - k)
        return buildString {
            appendLine("${param.ifBlank { "Color" }}: #${String.format(Locale.US, "%06X", rgb)}")
            appendLine("RGB: rgb($r, $g, $b)")
            appendLine("HSL: hsl(${h.roundToInt()}°, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)")
            appendLine("CMYK: ${(c * 100).roundToInt()}%, ${(m * 100).roundToInt()}%, ${(y * 100).roundToInt()}%, ${(k * 100).roundToInt()}%")
            appendLine("Compose: Color(0xFF${String.format(Locale.US, "%06X", rgb)})")
        }
    }

    private fun hslToHex(hIn: Double, s: Double, l: Double): String {
        val h = ((hIn % 360.0) + 360.0) % 360.0
        val c = (1.0 - abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - abs((h / 60.0) % 2.0 - 1.0))
        val m = l - c / 2.0
        val (rf, gf, bf) = when {
            h < 60 -> Triple(c, x, 0.0)
            h < 120 -> Triple(x, c, 0.0)
            h < 180 -> Triple(0.0, c, x)
            h < 240 -> Triple(0.0, x, c)
            h < 300 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        val r = ((rf + m) * 255).roundToInt().coerceIn(0, 255)
        val g = ((gf + m) * 255).roundToInt().coerceIn(0, 255)
        val b = ((bf + m) * 255).roundToInt().coerceIn(0, 255)
        return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    }

    private fun computePaletteHarmony(input: String, param: String): String {
        val rgb = parseHex(input, 0x005F55)
        val (h, s, l) = rgbToHsl((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF)
        val angles = when (param.trim().lowercase()) {
            "complementary" -> listOf(0.0, 180.0)
            "analogous" -> listOf(-30.0, 0.0, 30.0)
            "split" -> listOf(0.0, 150.0, 210.0)
            else -> listOf(0.0, 120.0, 240.0)
        }
        return buildString {
            appendLine("Harmony: ${param.uppercase(Locale.US)} from #${String.format(Locale.US, "%06X", rgb)}")
            angles.forEachIndexed { idx, deg -> appendLine("Swatch ${idx + 1}: ${hslToHex(h + deg, s, l)}") }
        }
    }

    private fun computeGradientCode(input: String, param: String): String {
        val colors = input.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val angle = param.trim().toIntOrNull() ?: 135
        val css = "background: linear-gradient(${angle}deg, ${colors.joinToString(", ")});"
        val kt = "Brush.linearGradient(listOf(${colors.joinToString(", ") { "Color(0xFF${it.removePrefix("#").uppercase(Locale.US)})" }}))"
        return "CSS:\n$css\n\nJetpack Compose:\n$kt"
    }

    private fun computePrintBleed(input: String, param: String): String {
        val (tw, th) = parsePairWH(input, 210.0, 297.0)
        val bleed = param.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 3.0
        val fw = tw + bleed * 2; val fh = th + bleed * 2
        return buildString {
            appendLine("Trim Size: ${fmt(tw, 1)} × ${fmt(th, 1)} mm")
            appendLine("Full Bleed Canvas: ${fmt(fw, 1)} × ${fmt(fh, 1)} mm (+${fmt(bleed, 1)} mm each side)")
            appendLine("300 DPI Canvas: ${(fw / 25.4 * 300).roundToInt()} × ${(fh / 25.4 * 300).roundToInt()} px")
        }
    }

    private fun computeSvgBadge(input: String, param: String): String {
        val p = input.split("|").map { it.trim() }
        val left = p.getOrElse(0) { "Fasynq" }
        val right = p.getOrElse(1) { "v5.0" }
        val color = param.trim().ifBlank { "#14B8A6" }
        val lw = max(56, left.length * 8 + 20)
        val rw = max(56, right.length * 8 + 20)
        val tot = lw + rw
        return """<svg xmlns="http://www.w3.org/2000/svg" width="$tot" height="26" role="img"><rect width="$lw" height="26" rx="6" fill="#0B0F17"/><rect x="$lw" width="$rw" height="26" rx="6" fill="$color"/><text x="${lw / 2}" y="17" fill="#fff" font-family="sans-serif" font-size="12" text-anchor="middle">$left</text><text x="${lw + rw / 2}" y="17" fill="#fff" font-family="sans-serif" font-size="12" font-weight="bold" text-anchor="middle">$right</text></svg>"""
    }

    private fun computeTypeScale(input: String, param: String): String {
        val base = input.trim().toDoubleOrNull()?.coerceIn(10.0, 28.0) ?: 16.0
        val ratio = param.trim().toDoubleOrNull()?.coerceIn(1.05, 2.0) ?: 1.25
        val names = listOf("Caption", "Body", "Title Sm", "Title Lg", "Headline", "Display")
        return buildString {
            appendLine("Base: ${fmt(base, 1)}px  |  Ratio: $ratio")
            names.forEachIndexed { idx, name ->
                val sz = base * ratio.pow((idx - 1).toDouble())
                appendLine("$name: ${fmt(sz, 1)} sp/px")
            }
        }
    }

    private fun computeGoldenRatio(input: String, param: String): String {
        val total = input.trim().toDoubleOrNull()?.coerceAtLeast(10.0) ?: 1080.0
        val phi = 1.61803398875
        val n = param.trim().toIntOrNull()?.coerceIn(1, 5) ?: 3
        return buildString {
            appendLine("Total: ${fmt(total, 0)}  |  φ = 1.618")
            var cur = total
            for (i in 1..n) {
                val major = cur / phi
                val minor = cur - major
                appendLine("Split $i: Major = ${fmt(major, 1)}  |  Minor = ${fmt(minor, 1)}")
                cur = major
            }
        }
    }

    private fun computeShadowCss(input: String, param: String): String {
        val lvl = input.trim().toIntOrNull()?.coerceIn(1, 5) ?: 3
        val y = lvl * 4; val blur = lvl * 10; val alpha = 0.08 + lvl * 0.03
        val hex = param.ifBlank { "#0B0F17" }
        return "CSS Elevation L$lvl:\nbox-shadow: 0 ${y}px ${blur}px rgba(11, 15, 23, ${fmt(alpha, 2)});\nbackdrop-filter: blur(${lvl * 6}px);\nborder: 1px solid ${hex}1A;"
    }

    private fun computeAspectScaler(input: String, param: String): String {
        val (w, h) = parsePairWH(input, 4000.0, 3000.0)
        val tw = param.trim().toDoubleOrNull()?.coerceAtLeast(32.0) ?: 1080.0
        val th = (tw * (h / w)).roundToInt()
        return buildString {
            appendLine("Original: ${w.roundToInt()} × ${h.roundToInt()} px")
            appendLine("Scaled: ${tw.roundToInt()} × $th px (locked aspect ratio)")
            appendLine("Pixel Reduction: ${fmt((1.0 - (tw * th) / (w * h)) * 100.0, 1)}%")
        }
    }

    private fun computeUtmLink(input: String, param: String): String {
        val base = input.trim().ifBlank { "https://minesaf.in" }
        val p = param.split("|").map { it.trim().replace(" ", "_") }
        val src = p.getOrElse(0) { "social" }
        val med = p.getOrElse(1) { "post" }
        val cmp = p.getOrElse(2) { "launch" }
        val sep = if (base.contains("?")) "&" else "?"
        return "${base}${sep}utm_source=$src&utm_medium=$med&utm_campaign=$cmp"
    }

    private fun computeSeoMeta(input: String, param: String): String {
        val p = input.split("|").map { it.trim() }
        val title = p.getOrElse(0) { "Fasynq" }
        val desc = p.getOrElse(1) { "Privacy-first PDF & Video toolkit." }
        val url = p.getOrElse(2) { "https://minesaf.in" }
        return """<title>$title</title>
<meta name="description" content="$desc" />
<meta name="keywords" content="$param" />
<meta property="og:title" content="$title" />
<meta property="og:description" content="$desc" />
<meta property="og:url" content="$url" />"""
    }

    private fun computeHashtags(input: String, param: String): String {
        val maxN = param.trim().toIntOrNull()?.coerceIn(1, 50) ?: 15
        val tags = input.split(Regex("[\\s,]+"))
            .map { it.trim().lowercase(Locale.US).replace(Regex("[^#a-z0-9_]"), "") }
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
            .take(maxN)
        return "Unique tags (${tags.size}):\n\n${tags.joinToString(" ")}"
    }

    private fun computeJsonToCsv(input: String, param: String): String {
        val delim = param.trim().ifBlank { "," }
        val objRegex = Regex("\\{([^{}]*)\\}")
        val kvRegex = Regex("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([^,}]+))")
        val objects = objRegex.findAll(input).map { m ->
            kvRegex.findAll(m.groupValues[1]).associate { kv ->
                kv.groupValues[1] to (kv.groupValues[2].ifEmpty { kv.groupValues[3].trim() })
            }
        }.toList()
        if (objects.isEmpty()) return "Provide a JSON array of objects, e.g. [{\"a\":1}]"
        val headers = objects.flatMap { it.keys }.distinct()
        return buildString {
            appendLine(headers.joinToString(delim))
            objects.forEach { row -> appendLine(headers.joinToString(delim) { row[it].orEmpty() }) }
        }
    }

    private fun computeCsvToMarkdown(input: String, param: String): String {
        val rows = input.lines().map { it.trim() }.filter { it.isNotBlank() }.map { it.split(",").map { c -> c.trim() } }
        if (rows.isEmpty()) return "Paste CSV lines."
        val cols = rows.maxOf { it.size }
        val sep = when (param.trim().lowercase()) {
            "center" -> ":---:"
            "right" -> "---:"
            else -> "---"
        }
        return buildString {
            appendLine("| " + (0 until cols).joinToString(" | ") { rows[0].getOrElse(it) { "" } } + " |")
            appendLine("| " + (0 until cols).joinToString(" | ") { sep } + " |")
            rows.drop(1).forEach { r ->
                appendLine("| " + (0 until cols).joinToString(" | ") { r.getOrElse(it) { "" } } + " |")
            }
        }
    }

    private fun computePasswordEntropy(input: String): String {
        val p = input
        var pool = 0
        if (p.any { it.isLowerCase() }) pool += 26
        if (p.any { it.isUpperCase() }) pool += 26
        if (p.any { it.isDigit() }) pool += 10
        if (p.any { !it.isLetterOrDigit() }) pool += 32
        val entropy = if (pool == 0 || p.isEmpty()) 0.0 else p.length * (ln(pool.toDouble()) / ln(2.0))
        val rating = when {
            entropy >= 80 -> "Strong (Excellent)"
            entropy >= 60 -> "Good"
            entropy >= 40 -> "Moderate"
            else -> "Weak — add length & symbols"
        }
        return "Length: ${p.length} chars\nCharacter Pool: $pool\nEntropy: ${fmt(entropy, 1)} bits\nStrength: $rating"
    }

    private fun computeCronExplain(input: String, param: String): String {
        val f = input.trim().split(Regex("\\s+"))
        if (f.size != 5) return "Enter 5 cron fields: minute hour day-of-month month day-of-week"
        return buildString {
            appendLine("Schedule (${param.ifBlank { "Local" }}): $input")
            appendLine("• Minute: ${if (f[0] == "*") "Every minute" else f[0]}")
            appendLine("• Hour: ${if (f[1] == "*") "Every hour" else f[1]}")
            appendLine("• Day of Month: ${if (f[2] == "*") "Every day" else f[2]}")
            appendLine("• Month: ${if (f[3] == "*") "Every month" else f[3]}")
            appendLine("• Day of Week: ${if (f[4] == "*") "Every weekday/weekend" else f[4]}")
        }
    }

    private fun computeRegexTest(input: String, param: String): String {
        val regex = Regex(param)
        val matches = regex.findAll(input).map { it.value }.toList()
        return if (matches.isEmpty()) "No matches found for pattern: $param"
        else "Found ${matches.size} match(es):\n\n" + matches.mapIndexed { i, v -> "${i + 1}. $v" }.joinToString("\n")
    }

    private fun computeUnitPrice(input: String, param: String): String {
        val unit = param.ifBlank { "unit" }
        val items = input.lines().map { it.trim() }.filter { it.isNotBlank() }.mapNotNull { line ->
            val p = line.split("|").map { it.trim() }
            val name = p.getOrElse(0) { return@mapNotNull null }
            val price = p.getOrElse(1) { return@mapNotNull null }.toDoubleOrNull() ?: return@mapNotNull null
            val qty = p.getOrElse(2) { return@mapNotNull null }.toDoubleOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            Triple(name, price / qty, "₹${fmt(price, 0)} / ${fmt(qty, 0)}$unit")
        }.sortedBy { it.second }
        if (items.isEmpty()) return "Format lines as: Name | Price | Quantity"
        return buildString {
            appendLine("Best Value First (per 100$unit):")
            items.forEachIndexed { idx, (n, rate, raw) ->
                val badge = if (idx == 0) " ★ BEST DEAL" else ""
                appendLine("${idx + 1}. $n — ₹${fmt(rate * 100, 2)}/100$unit ($raw)$badge")
            }
        }
    }

    private fun computeStudyPlan(input: String, param: String): String {
        val totalMin = ((input.trim().toDoubleOrNull() ?: 3.0) * 60.0).roundToInt().coerceIn(30, 720)
        val p = param.split("/").mapNotNull { it.trim().toIntOrNull() }
        val focus = p.getOrElse(0) { 50 }.coerceIn(10, 120)
        val brk = p.getOrElse(1) { 10 }.coerceIn(5, 30)
        var elapsed = 0
        var block = 1
        return buildString {
            appendLine("Total: $totalMin min ($focus min focus / $brk min break)\n")
            while (elapsed < totalMin && block <= 12) {
                val fEnd = min(elapsed + focus, totalMin)
                appendLine("Block $block: ${elapsed}–${fEnd}m  🎯 Focus")
                elapsed = fEnd
                if (elapsed < totalMin) {
                    val bEnd = min(elapsed + brk, totalMin)
                    appendLine("         ${elapsed}–${bEnd}m  ☕ Break")
                    elapsed = bEnd
                }
                block++
            }
        }
    }
}
