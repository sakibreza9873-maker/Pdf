package com.example.data.registry

import com.example.data.model.ImageCategory
import com.example.data.model.PdfCategory
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace

/**
 * 50 new real, working, 100% on-device Adobe / iLoveVideo / iLovePDF inspired Pro Suite tools.
 */
object ProVideoAndUtilitySuiteRegistry {

    val videoStudioTools: List<ToolDefinition> = listOf(
        proTool("pro_video_bitrate_calc", "Video Bitrate & Size Calculator", "Video Bitrate", "Calculate exact H.264/H.265 video bitrate for target file size MB or estimate video size from Mbps.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("MP4", "MOV", "MBPS"), listOf("video", "bitrate", "size", "mbps", "compress", "ilovevideo"), popular = true),
        proTool("pro_video_aspect_crop", "Video Aspect & Safe-Zone Guide", "Aspect Crop", "Get exact center-crop pixel coordinates, 10% safe margins, and FFmpeg crop filters for 9:16 Reels, 4:5, 1:1, or 21:9.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("9:16", "16:9", "4:5"), listOf("video", "crop", "aspect", "reels", "shorts", "safe zone")),
        proTool("pro_video_fps_timecode", "FPS & Timecode Converter", "FPS Timecode", "Convert frame numbers ↔ SMPTE timecode (HH:MM:SS:FF) and frame durations across 24/25/30/50/60 fps.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("24FPS", "30FPS", "60FPS"), listOf("fps", "timecode", "frames", "premiere", "editing")),
        proTool("pro_srt_to_vtt", "Subtitle Converter (SRT ↔ VTT)", "SRT ↔ VTT", "Convert SRT subtitles to WebVTT, WebVTT to SRT, or strip timestamps into clean readable plain text.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("SRT", "VTT", "TXT"), listOf("subtitle", "srt", "vtt", "captions", "convert"), popular = true),
        proTool("pro_subtitle_shifter", "Subtitle Timestamp Shifter", "Sync Subtitles", "Shift every timestamp inside an SRT subtitle file forward or backward (± seconds) to fix audio drift.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("SRT", "SYNC"), listOf("subtitle", "shift", "sync", "delay", "captions")),
        proTool("pro_youtube_chapters", "YouTube Chapters Builder", "YT Chapters", "Format timestamped chapter markers with automatic 0:00 validation for YouTube video descriptions.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("YT", "TXT"), listOf("youtube", "chapters", "timestamps", "video")),
        proTool("pro_video_export_preset", "Social Export Preset Studio", "Export Preset", "Get ideal resolution, codec, bitrate, LUFS audio, and keyframe export specs for Reels, Shorts, YouTube 4K, and WhatsApp.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("4K", "HD", "HEVC"), listOf("export", "preset", "reels", "youtube", "adobe", "premiere"), popular = true),
        proTool("pro_video_script_teleprompter", "Video Script Duration Estimator", "Script Timer", "Estimate exact video or Reel speaking duration from word count and WPM speaking speed.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("WPM", "SCRIPT"), listOf("script", "duration", "reel", "teleprompter", "timer")),
        proTool("pro_video_hook_title_lab", "Video Title CTR Analyzer", "Title Lab", "Score video titles for length, numbers, and power keywords to improve thumbnail click-through rate.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("CTR", "SEO"), listOf("title", "ctr", "youtube", "hook", "viral")),
        proTool("pro_video_ffmpeg_builder", "FFmpeg Video Command Builder", "FFmpeg Gen", "Build ready-to-run FFmpeg commands for compressing, trimming, GIF making, muting, cropping vertical, or extracting MP3.", ToolWorkspace.AV_UTILITY, "Video Studio", listOf("MP4", "GIF", "MP3"), listOf("ffmpeg", "video", "compress", "trim", "gif", "ilovevideo"), popular = true),
    )

    val audioStudioTools: List<ToolDefinition> = listOf(
        proTool("pro_audio_size_calc", "Audio Bitrate & Size Calculator", "Audio Size", "Estimate MP3, WAV, FLAC, and AAC file sizes and storage per hour cleanly on-device.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("MP3", "WAV", "FLAC"), listOf("audio", "size", "bitrate", "wav", "mp3")),
        proTool("pro_bpm_tap_tempo_delay", "BPM Delay & Reverb Calculator", "BPM Delay", "Calculate musical 1/2, 1/4, 1/8, dotted, and 1/16 note delay times plus reverb decay in milliseconds.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("BPM", "MS"), listOf("bpm", "delay", "reverb", "music", "audio")),
        proTool("pro_audio_eq_guide", "EQ Voice & Mix Cheatsheet", "EQ Guide", "Frequency presets for crisp podcast voice, bass punch, mud cuts, and airy masters.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("EQ", "HZ"), listOf("eq", "voice", "podcast", "audio", "audition")),
        proTool("pro_podcast_show_notes", "Podcast Show Notes Formatter", "Show Notes", "Turn raw episode info and timestamps into clean Markdown or YouTube-ready podcast show notes.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("MD", "TXT"), listOf("podcast", "show notes", "chapters", "markdown")),
        proTool("pro_loudness_lufs_calc", "Loudness (LUFS) Target Calc", "LUFS Calc", "Compute exact dB gain adjustment to hit YouTube, Spotify, Apple Music, or Podcast loudness targets.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("LUFS", "DB"), listOf("lufs", "loudness", "gain", "mastering", "spotify")),
        proTool("pro_audio_fade_curve_calc", "Audio Fade & Crossfade Planner", "Fade Planner", "Compute fade-in/out cue timestamps and FFmpeg afade filters for clean audio intros and outros.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("SEC", "AFADE"), listOf("fade", "crossfade", "audio", "outro", "intro")),
        proTool("pro_pitch_semitone_calc", "Pitch & Tempo Ratio Calc", "Pitch Calc", "Convert semitone pitch shifts to frequency multipliers, shifted Hz, and cents.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("HZ", "ST"), listOf("pitch", "semitone", "tempo", "hz", "audio")),
        proTool("pro_voiceover_pacing", "Voiceover Pacing Planner", "VO Pacing", "Calculate the ideal script word budget for 30s, 60s, or 90s voiceovers by tone.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("VO", "WPM"), listOf("voiceover", "pacing", "script", "words", "reel")),
        proTool("pro_sample_rate_conv", "Sample Rate & Latency Calc", "Latency Calc", "Calculate one-way and round-trip audio interface latency from buffer size and sample rate.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("KHZ", "MS"), listOf("sample rate", "latency", "buffer", "audio")),
        proTool("pro_audio_cue_sheet", "Audio Track Cue Sheet Builder", "CUE Sheet", "Generate structured .CUE tracklists with timestamps, artist names, and titles for long mixes.", ToolWorkspace.AV_UTILITY, "Audio Studio", listOf("CUE", "TXT"), listOf("cue", "tracklist", "mix", "audio", "dj")),
    )

    val pdfOfficeProTools: List<ToolDefinition> = listOf(
        proTool("pro_pdf_print_layout", "PDF Booklet & N-Up Planner", "Booklet Plan", "Calculate physical duplex sheets and exact front/back booklet imposition page order for printing PDFs.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("PDF", "A4"), listOf("pdf", "booklet", "print", "imposition", "2up", "4up"), pdfCat = PdfCategory.PAGE_MANAGEMENT, popular = true),
        proTool("pro_pdf_dpi_check", "PDF Image DPI & Quality Check", "DPI Check", "Verify if image pixel dimensions meet crisp 300 DPI print standards for A4, 4×6, or passport sheets.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("DPI", "PRINT"), listOf("dpi", "pdf", "print", "resolution", "quality"), pdfCat = PdfCategory.COMPRESSION),
        proTool("pro_pdf_page_range_parser", "Smart PDF Page Range Parser", "Page Range", "Expand expressions like '1-3, 5, 8-12', 'odd', or 'even' into exact verified page lists.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("PDF", "PAGES"), listOf("pdf", "range", "split", "odd", "even", "pages"), pdfCat = PdfCategory.PAGE_MANAGEMENT),
        proTool("pro_resume_ats_checker", "Resume ATS Score Auditor", "ATS Checker", "Score your resume text against target job keywords and detect missing impact metrics locally.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("ATS", "PDF"), listOf("resume", "ats", "cv", "score", "keywords", "job"), pdfCat = PdfCategory.READER_VIEWER, popular = true),
        proTool("pro_invoice_number_gen", "Invoice & Tax Summary Builder", "Invoice Gen", "Build itemized GST invoices with automatic subtotal, CGST/SGST split, and total due.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("GST", "TXT"), listOf("invoice", "gst", "bill", "tax", "summary"), pdfCat = PdfCategory.EDITORS),
        proTool("pro_email_template_pro", "Business Email Template Studio", "Email Studio", "Generate crisp client proposals, follow-ups, invoice notes, and leave request emails in 1 tap.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("EMAIL", "TXT"), listOf("email", "template", "proposal", "followup", "leave"), pdfCat = PdfCategory.EDITORS),
        proTool("pro_meeting_minutes_fmt", "Meeting Minutes (MoM) Builder", "MoM Builder", "Format raw meeting bullet notes into clean Markdown minutes with numbered action item checkboxes.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("MD", "DOC"), listOf("meeting", "minutes", "mom", "notes", "office"), pdfCat = PdfCategory.EDITORS),
        proTool("pro_contract_clause_gen", "Freelance Proposal Builder", "Proposal Gen", "Create clear scope, timeline, budget, and 50/50 or 40/30/30 milestone proposal drafts locally.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("MD", "DOC"), listOf("proposal", "contract", "freelance", "scope"), pdfCat = PdfCategory.EDITORS),
        proTool("pro_markdown_to_html", "Markdown to Clean HTML", "MD → HTML", "Convert Markdown headings, bold/italic text, code spans, and lists into clean HTML documents.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("MD", "HTML"), listOf("markdown", "html", "convert", "document"), pdfCat = PdfCategory.CONVERTERS),
        proTool("pro_citation_generator", "Academic Citation Builder", "Citations", "Generate APA, MLA, and IEEE formatted academic citations instantly from source details.", ToolWorkspace.PDF, "PDF Pro Suite", listOf("APA", "MLA"), listOf("citation", "apa", "mla", "ieee", "research"), pdfCat = PdfCategory.READER_VIEWER),
    )

    val designColorLabTools: List<ToolDefinition> = listOf(
        proTool("pro_color_contrast_wcag", "WCAG Color Contrast Checker", "Contrast Lab", "Check foreground/background HEX pairs for exact WCAG 2.1 contrast ratio and AA/AAA compliance.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("HEX", "AA/AAA"), listOf("color", "contrast", "wcag", "accessibility", "ui"), imgCat = ImageCategory.IMAGE_UTILITIES, popular = true),
        proTool("pro_hex_rgb_hsl_conv", "HEX ↔ RGB ↔ HSL ↔ CMYK", "Color Conv", "Convert HEX colors into RGB, HSL, print-ready CMYK, and Jetpack Compose Color literals.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("HEX", "CMYK"), listOf("hex", "rgb", "hsl", "cmyk", "color", "adobe"), imgCat = ImageCategory.IMAGE_UTILITIES),
        proTool("pro_palette_harmony_gen", "Color Harmony Palette Gen", "Palette Gen", "Generate complementary, analogous, triadic, and split-complementary brand palettes from 1 HEX.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("HEX", "PALETTE"), listOf("palette", "harmony", "triadic", "brand", "color"), imgCat = ImageCategory.IMAGE_UTILITIES),
        proTool("pro_css_gradient_studio", "CSS & Compose Gradient Gen", "Gradient Gen", "Generate matching CSS linear-gradient and Jetpack Compose Brush.linearGradient code.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("CSS", "KT"), listOf("gradient", "css", "compose", "brush", "ui"), imgCat = ImageCategory.IMAGE_UTILITIES),
        proTool("pro_print_bleed_calc", "Print Bleed & Safe Margin Calc", "Bleed Calc", "Compute full-bleed mm dimensions and 300 DPI pixel canvas sizes for posters, cards, and flyers.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("MM", "DPI"), listOf("bleed", "print", "margin", "poster", "adobe"), imgCat = ImageCategory.IMAGE_EDITING),
        proTool("pro_svg_badge_maker", "Custom SVG Badge Generator", "SVG Badge", "Build crisp vector shield badges as ready-to-embed SVG files for READMEs and dashboards.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("SVG", "VEC"), listOf("svg", "badge", "vector", "shield", "maker"), imgCat = ImageCategory.IMAGE_CONVERSION),
        proTool("pro_typography_scale_gen", "Modular Type Scale Builder", "Type Scale", "Generate balanced caption-to-display modular typography scales for Android, Web, and Figma.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("SP", "PX"), listOf("typography", "scale", "font", "ui", "design"), imgCat = ImageCategory.IMAGE_UTILITIES),
        proTool("pro_golden_ratio_layout", "Golden Ratio Layout Calc", "Golden Ratio", "Split any canvas width/height by φ = 1.618 for balanced editorial grids and hero frames.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("DP", "PX"), listOf("golden ratio", "grid", "layout", "design"), imgCat = ImageCategory.IMAGE_UTILITIES),
        proTool("pro_shadow_elevation_gen", "Glass & Shadow CSS Builder", "Glass Shadow", "Generate smooth frosted glass backdrop-filter, border hairline, and box-shadow CSS tokens.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("CSS", "BLUR"), listOf("glass", "shadow", "css", "blur", "elevation"), imgCat = ImageCategory.IMAGE_UTILITIES),
        proTool("pro_image_aspect_scaler", "Batch Image Aspect Scaler", "Aspect Scale", "Scale high-res photos to 1080px, 1280px, or 1920px while locking aspect ratio and checking savings.", ToolWorkspace.IMAGE, "Design & Color Lab", listOf("PX", "RATIO"), listOf("image", "scale", "resize", "aspect", "iloveimg"), imgCat = ImageCategory.IMAGE_EDITING),
    )

    val creatorSeoSmartTools: List<ToolDefinition> = listOf(
        proTool("pro_utm_link_builder", "Campaign UTM Link Builder", "UTM Builder", "Generate clean tracked marketing URLs with utm_source, utm_medium, and utm_campaign parameters.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("URL", "UTM"), listOf("utm", "link", "marketing", "campaign", "seo")),
        proTool("pro_seo_meta_generator", "SEO Meta & OpenGraph Tags", "SEO Meta", "Create clean HTML title, description, keyword, and OpenGraph tags for web pages and apps.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("HTML", "SEO"), listOf("seo", "meta", "opengraph", "tags", "html")),
        proTool("pro_hashtag_organizer", "Hashtag Deduplicator & Clean", "Hashtags", "Clean, lowercase, deduplicate, and cap social media hashtags for Instagram, Shorts, and LinkedIn.", ToolWorkspace.AV_UTILITY, "Creator & SEO", listOf("TAGS", "IG"), listOf("hashtag", "reels", "instagram", "dedupe", "tags")),
        proTool("pro_json_to_csv", "JSON Array to CSV Converter", "JSON → CSV", "Convert structured JSON arrays directly into Excel/Sheets-ready CSV text.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("JSON", "CSV"), listOf("json", "csv", "convert", "excel", "table")),
        proTool("pro_csv_to_markdown", "CSV to Markdown Table", "CSV → MD", "Convert CSV rows into aligned Markdown tables ready for GitHub READMEs and Notion.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("CSV", "MD"), listOf("csv", "markdown", "table", "readme")),
        proTool("pro_password_entropy", "Password Strength & Entropy", "Pass Audit", "Audit password bit entropy and character-pool strength 100% locally — never transmitted.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("BITS", "SEC"), listOf("password", "entropy", "strength", "security")),
        proTool("pro_cron_explainer", "Cron Expression Explainer", "Cron Helper", "Break down 5-field crontab schedules into readable English descriptions with timezone notes.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("CRON", "DEV"), listOf("cron", "schedule", "crontab", "devops")),
        proTool("pro_regex_cheat_tester", "Smart Regex Match Extractor", "Regex Lab", "Extract emails, numbers, hashtags, or custom regex matches instantly from any pasted text.", ToolWorkspace.DEV_WEB, "Creator & SEO", listOf("REGEX", "TXT"), listOf("regex", "extract", "email", "pattern", "dev")),
        proTool("pro_unit_price_compare", "Unit Price Value Comparator", "Best Deal", "Compare grocery or supply packs by price per 100g/ml/pcs to highlight the best value deal.", ToolWorkspace.AV_UTILITY, "Creator & SEO", listOf("₹", "DEAL"), listOf("price", "unit", "compare", "shopping", "deal")),
        proTool("pro_study_pomodoro_plan", "Study & Focus Block Planner", "Focus Plan", "Generate complete Focus / Break schedules (25/5, 50/10, 90/20) for any study or work session.", ToolWorkspace.AV_UTILITY, "Creator & SEO", listOf("MIN", "PLAN"), listOf("study", "pomodoro", "focus", "schedule", "planner")),
    )

    val allTools: List<ToolDefinition> by lazy {
        videoStudioTools +
            audioStudioTools +
            pdfOfficeProTools +
            designColorLabTools +
            creatorSeoSmartTools
    }

    private fun proTool(
        id: String,
        name: String,
        shortName: String,
        description: String,
        workspace: ToolWorkspace,
        subGroup: String,
        formats: List<String>,
        keywords: List<String>,
        pdfCat: PdfCategory? = null,
        imgCat: ImageCategory? = null,
        popular: Boolean = false,
    ): ToolDefinition = ToolDefinition(
        id = id,
        name = name,
        shortName = shortName,
        description = description,
        workspace = workspace,
        pdfCategory = pdfCat,
        imageCategory = imgCat,
        subGroup = subGroup,
        supportedFormats = formats,
        keywords = keywords,
        privacy = ProcessingPrivacy.ON_DEVICE,
        executionKind = ToolExecutionKind.AV_DAILY_TOOL,
        isPopular = popular,
        isNew = true,
    )
}
