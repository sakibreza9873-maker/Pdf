package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContactPage
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.MoveUp
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.PresentToAll
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Scanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewArray
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ImageCategory
import com.example.data.model.PdfCategory
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace

/**
 * Distinct color palette token for each tool tile inspired by iLovePDF and Adobe Acrobat tool hubs.
 * Every category and specialty tool gets a recognizable, high-contrast color badge so users can
 * scan and tap tools by color + icon memory at a glance.
 */
data class ToolTilePalette(
    val primaryColor: Color,
    val secondaryColor: Color,
    val badgeTag: String,
)

object ToolIcons {

    fun forPdfCategory(category: PdfCategory): ImageVector = when (category) {
        PdfCategory.CONVERTERS -> Icons.Rounded.SwapHoriz
        PdfCategory.EDITORS -> Icons.Rounded.Edit
        PdfCategory.PAGE_MANAGEMENT -> Icons.Rounded.Layers
        PdfCategory.COMPRESSION -> Icons.Rounded.Compress
        PdfCategory.SECURITY -> Icons.Rounded.Security
        PdfCategory.SCANNER_OCR -> Icons.Rounded.DocumentScanner
        PdfCategory.FORMS -> Icons.Rounded.DynamicForm
        PdfCategory.READER_VIEWER -> Icons.AutoMirrored.Rounded.MenuBook
        PdfCategory.REPAIR_VALIDATION -> Icons.Rounded.Build
        PdfCategory.AI_PDF -> Icons.Rounded.AutoAwesome
    }

    fun forImageCategory(category: ImageCategory): ImageVector = when (category) {
        ImageCategory.PG_REMOVER -> Icons.Rounded.AutoFixHigh
        ImageCategory.IMAGE_EDITING -> Icons.Rounded.Tune
        ImageCategory.IMAGE_CONVERSION -> Icons.Rounded.SwapHoriz
        ImageCategory.IMAGE_COMPRESSION -> Icons.Rounded.Compress
        ImageCategory.IMAGE_UTILITIES -> Icons.Rounded.PhotoFilter
        ImageCategory.DEV_WEB_SECURITY -> Icons.Rounded.Code
        ImageCategory.AV_DAILY_UTILITIES -> Icons.Rounded.GraphicEq
    }

    /**
     * Returns a distinct, purpose-matched vector icon for every tool in ToolCatalog so no two
     * unrelated tools share a generic icon.
     */
    fun forTool(tool: ToolDefinition): ImageVector {
        val id = tool.id
        return when (id) {
            // Featured & Image Studio Tools
            "pg_remover" -> Icons.Rounded.AutoFixHigh
            "in_image_text_editor" -> Icons.Rounded.FormatColorText
            "exam_photo_resizer" -> Icons.Rounded.PhotoSizeSelectLarge
            "qr_barcode_studio" -> Icons.Rounded.QrCodeScanner
            "upi_wifi_qr_generator" -> Icons.Rounded.QrCode2
            "instant_copy_ocr" -> Icons.Rounded.ContentCopy
            "text_case_word_counter" -> Icons.Rounded.Spellcheck
            "quick_notes_pdf" -> Icons.Rounded.EditNote
            "quick_calculator" -> Icons.Rounded.Calculate
            "image_compressor" -> Icons.Rounded.Compress
            "image_converter" -> Icons.Rounded.SwapHoriz
            "image_format_converter" -> Icons.Rounded.Collections
            "image_resizer" -> Icons.Rounded.CropFree
            "image_cropper" -> Icons.Rounded.Crop
            "image_editor" -> Icons.Rounded.Tune
            "image_collage_maker" -> Icons.Rounded.GridView
            "add_text_to_image" -> Icons.Rounded.TextFields
            "image_watermark" -> Icons.Rounded.WaterDrop
            "image_metadata_viewer" -> Icons.Rounded.Info

            // Page Management (Merge, Split, Rotate, Organize)
            "batch_merge_pdf" -> Icons.Rounded.MergeType
            "merge_pdf" -> Icons.AutoMirrored.Rounded.CallMerge
            "split_pdf" -> Icons.AutoMirrored.Rounded.CallSplit
            "split_by_range" -> Icons.Rounded.LinearScale
            "split_individual_pages" -> Icons.Rounded.ViewCarousel
            "split_double_page" -> Icons.Rounded.Splitscreen
            "organize_pdf" -> Icons.Rounded.ViewModule
            "reorder_pages" -> Icons.Rounded.Reorder
            "rotate_pages" -> Icons.Rounded.RotateRight
            "delete_pages" -> Icons.Rounded.DeleteSweep
            "extract_pages" -> Icons.Rounded.ContentCut
            "insert_pages" -> Icons.Rounded.PostAdd
            "duplicate_pages" -> Icons.Rounded.ContentCopy
            "replace_pages" -> Icons.Rounded.FindReplace
            "reverse_page_order" -> Icons.Rounded.SwapVert
            "move_pages" -> Icons.Rounded.MoveUp
            "select_specific_pages" -> Icons.Rounded.SelectAll
            "extract_images" -> Icons.Rounded.PhotoLibrary
            "extract_attachments" -> Icons.Rounded.Unarchive
            "combine_pdf_images" -> Icons.Rounded.AddPhotoAlternate
            "create_pdf_booklet" -> Icons.AutoMirrored.Rounded.MenuBook
            "pdf_pages_per_sheet" -> Icons.Rounded.GridOn

            // PDF Compression & Optimization
            "compress_pdf" -> Icons.Rounded.Compress
            "advanced_compression" -> Icons.Rounded.Tune
            "reduce_image_quality" -> Icons.Rounded.HighQuality
            "reduce_resolution" -> Icons.Rounded.PhotoSizeSelectLarge
            "optimize_for_web" -> Icons.Rounded.Bolt
            "grayscale_pdf" -> Icons.Rounded.FilterBAndW
            "bw_pdf" -> Icons.Rounded.Contrast
            "invert_pdf_colors" -> Icons.Rounded.InvertColors
            "remove_unused_objects" -> Icons.Rounded.CleaningServices
            "remove_metadata" -> Icons.Rounded.LayersClear
            "optimize_fonts" -> Icons.Rounded.FontDownload
            "linearize_pdf" -> Icons.Rounded.LinearScale

            // PDF Converters (Images / Office / Web -> PDF & PDF -> Formats)
            "jpg_to_pdf", "jpeg_to_pdf" -> Icons.Rounded.Image
            "png_to_pdf" -> Icons.Rounded.PhotoLibrary
            "webp_to_pdf", "heic_to_pdf", "tiff_to_pdf", "svg_to_pdf", "bmp_to_pdf", "gif_to_pdf" -> Icons.Rounded.Collections
            "word_to_pdf", "doc_to_pdf", "docx_to_pdf", "odt_to_pdf", "rtf_to_pdf" -> Icons.Rounded.Description
            "excel_to_pdf", "xls_to_pdf", "xlsx_to_pdf", "ods_to_pdf", "csv_to_pdf" -> Icons.Rounded.TableChart
            "ppt_suite_to_pdf", "ppt_to_pdf", "pptx_to_pdf", "odp_to_pdf" -> Icons.Rounded.Slideshow
            "txt_to_pdf", "markdown_to_pdf" -> Icons.Rounded.TextSnippet
            "html_to_pdf" -> Icons.Rounded.Code
            "url_to_pdf" -> Icons.Rounded.Public
            "epub_to_pdf" -> Icons.Rounded.AutoStories
            "pdf_to_pdfa" -> Icons.Rounded.Archive
            "pdf_to_jpg", "pdf_to_png", "pdf_to_webp", "pdf_to_tiff", "pdf_to_svg" -> Icons.Rounded.ImageSearch
            "pdf_to_word" -> Icons.Rounded.Description
            "pdf_to_excel", "pdf_to_csv" -> Icons.Rounded.TableView
            "pdf_to_powerpoint" -> Icons.Rounded.PresentToAll
            "pdf_to_txt", "pdf_to_markdown" -> Icons.Rounded.TextSnippet
            "pdf_to_html" -> Icons.Rounded.Web
            "pdf_to_epub" -> Icons.Rounded.AutoStories

            // PDF Editors & Annotations
            "edit_pdf_text" -> Icons.Rounded.EditNote
            "add_text" -> Icons.Rounded.TextFields
            "add_image" -> Icons.Rounded.AddPhotoAlternate
            "replace_pdf_image" -> Icons.Rounded.FindReplace
            "add_shapes" -> Icons.Rounded.Style
            "draw_on_pdf" -> Icons.Rounded.Brush
            "highlight_pdf" -> Icons.Rounded.Highlight
            "underline_pdf" -> Icons.Rounded.FormatUnderlined
            "strikeout_pdf" -> Icons.Rounded.FormatStrikethrough
            "comments_pdf" -> Icons.Rounded.Comment
            "sticky_notes" -> Icons.Rounded.StickyNote2
            "stamps_pdf" -> Icons.Rounded.Verified
            "add_watermark" -> Icons.Rounded.WaterDrop
            "remove_watermark" -> Icons.Rounded.CleaningServices
            "page_numbers" -> Icons.Rounded.FormatListNumbered
            "header_footer" -> Icons.Rounded.ViewDay
            "crop_pdf" -> Icons.Rounded.Crop
            "resize_pages" -> Icons.Rounded.CropFree
            "change_page_bg" -> Icons.Rounded.FormatColorFill
            "change_page_color" -> Icons.Rounded.Palette
            "pdf_overlay" -> Icons.Rounded.FlipToFront
            "add_background" -> Icons.Rounded.Layers
            "flatten_pdf" -> Icons.Rounded.ViewCompact
            "add_bookmarks" -> Icons.Rounded.BookmarkAdd
            "edit_bookmarks" -> Icons.Rounded.Bookmarks
            "edit_metadata" -> Icons.Rounded.Info

            // PDF Security & Signatures
            "password_protect_pdf" -> Icons.Rounded.Lock
            "unlock_pdf" -> Icons.Rounded.LockOpen
            "change_password" -> Icons.Rounded.LockReset
            "remove_permissions" -> Icons.Rounded.Key
            "encrypt_pdf" -> Icons.Rounded.EnhancedEncryption
            "decrypt_pdf" -> Icons.Rounded.LockOpen
            "redact_pdf" -> Icons.Rounded.VisibilityOff
            "remove_hidden_info" -> Icons.Rounded.LayersClear
            "remove_sensitive_metadata" -> Icons.Rounded.Shield
            "digital_signature" -> Icons.Rounded.WorkspacePremium
            "verify_digital_signature" -> Icons.Rounded.VerifiedUser
            "electronic_signature" -> Icons.Rounded.Draw
            "fill_and_sign" -> Icons.Rounded.HistoryEdu

            // Scanner & OCR
            "ocr_scanner" -> Icons.Rounded.DocumentScanner
            "scan_to_pdf" -> Icons.Rounded.Scanner
            "camera_to_pdf" -> Icons.Rounded.CameraAlt
            "image_scanner" -> Icons.Rounded.FilterCenterFocus
            "ocr_pdf" -> Icons.Rounded.ManageSearch
            "image_to_text" -> Icons.Rounded.TextFormat
            "extract_text" -> Icons.Rounded.TextSnippet
            "searchable_pdf" -> Icons.Rounded.Search
            "handwriting_recognition" -> Icons.Rounded.Gesture
            "table_extraction" -> Icons.Rounded.TableRows
            "auto_doc_detection" -> Icons.Rounded.CropFree
            "auto_crop_scan" -> Icons.Rounded.Crop
            "deskew_scan" -> Icons.Rounded.Straighten
            "remove_scan_noise" -> Icons.Rounded.CleaningServices
            "scan_enhancement" -> Icons.Rounded.AutoFixHigh

            // PDF Forms
            "fill_pdf_forms" -> Icons.Rounded.DynamicForm
            "create_pdf_forms" -> Icons.AutoMirrored.Rounded.NoteAdd
            "edit_pdf_forms" -> Icons.Rounded.Edit
            "form_text_fields" -> Icons.Rounded.TextFields
            "form_checkbox" -> Icons.Rounded.CheckBox
            "form_radio_buttons" -> Icons.Rounded.RadioButtonChecked
            "form_dropdown_fields" -> Icons.AutoMirrored.Rounded.FormatListBulleted
            "form_date_fields" -> Icons.Rounded.CalendarMonth
            "form_signature_fields" -> Icons.Rounded.Draw
            "export_form_data" -> Icons.Rounded.Download
            "import_form_data" -> Icons.Rounded.UploadFile
            "create_fillable_pdf" -> Icons.Rounded.Checklist
            "flatten_pdf_forms" -> Icons.Rounded.ViewCompact

            // PDF Reader & Viewer
            "pdf_viewer" -> Icons.Rounded.RemoveRedEye
            "pdf_reader" -> Icons.AutoMirrored.Rounded.MenuBook
            "pdf_fullscreen" -> Icons.Rounded.Fullscreen
            "pdf_search_text" -> Icons.Rounded.Search
            "pdf_find_replace" -> Icons.Rounded.FindReplace
            "pdf_zoom" -> Icons.Rounded.ZoomIn
            "pdf_page_nav" -> Icons.Rounded.Numbers
            "pdf_single_page" -> Icons.Rounded.ViewArray
            "pdf_two_page" -> Icons.Rounded.ViewColumn
            "pdf_continuous_scroll" -> Icons.Rounded.ViewAgenda
            "pdf_dark_mode" -> Icons.Rounded.DarkMode
            "print_pdf" -> Icons.Rounded.Print
            "download_save_pdf" -> Icons.Rounded.Download
            "share_pdf" -> Icons.Rounded.IosShare
            "read_aloud_pdf" -> Icons.Rounded.RecordVoiceOver
            "presentation_mode" -> Icons.Rounded.PresentToAll

            // PDF Repair & Validation
            "repair_corrupted_pdf" -> Icons.Rounded.Build
            "validate_pdf" -> Icons.Rounded.FactCheck
            "compare_two_pdfs" -> Icons.Rounded.Compare
            "check_pdf_version" -> Icons.Rounded.Info
            "check_pdfa_compliance" -> Icons.Rounded.Archive
            "check_pdfua_accessibility" -> Icons.Rounded.Rule
            "check_pdf_metadata" -> Icons.Rounded.ManageSearch
            "verify_pdf_integrity" -> Icons.Rounded.VerifiedUser
            "check_digital_certificates" -> Icons.Rounded.WorkspacePremium
            "validate_pdf_signatures" -> Icons.Rounded.Verified

            // AI PDF Studio
            "ai_chat_pdf" -> Icons.AutoMirrored.Rounded.Chat
            "ai_pdf_summarizer" -> Icons.Rounded.Summarize
            "ai_qa_pdf" -> Icons.Rounded.QuestionAnswer
            "ai_pdf_translator" -> Icons.Rounded.Translate
            "ai_doc_explainer" -> Icons.Rounded.Lightbulb
            "ai_key_points" -> Icons.AutoMirrored.Rounded.FormatListBulleted
            "ai_notes_generator" -> Icons.Rounded.EditNote
            "ai_flashcards" -> Icons.Rounded.Style
            "ai_quiz_generator" -> Icons.Rounded.Quiz
            "ai_table_extractor" -> Icons.Rounded.TableChart
            "ai_doc_comparison" -> Icons.AutoMirrored.Rounded.CompareArrows
            "ai_doc_classification" -> Icons.Rounded.AccountTree
            "ai_data_extraction" -> Icons.Rounded.Dataset
            "ai_doc_search" -> Icons.Rounded.ManageSearch
            "ai_doc_rewriting" -> Icons.Rounded.Edit
            "ai_grammar_checker" -> Icons.Rounded.Spellcheck
            "ai_pdf_to_audio" -> Icons.Rounded.RecordVoiceOver
            "ai_study_assistant" -> Icons.Rounded.School
            "ai_doc_insights" -> Icons.Rounded.Insights
            "ai_multi_pdf_analysis" -> Icons.Rounded.Psychology

            // Developer, Web, Security & Data Tools (176-205)
            "json_formatter" -> Icons.Rounded.DataObject
            "html_formatter" -> Icons.Rounded.Code
            "css_formatter" -> Icons.Rounded.Palette
            "js_formatter" -> Icons.Rounded.Terminal
            "url_encoder" -> Icons.Rounded.Link
            "html_entity_encoder" -> Icons.Rounded.Code
            "jwt_decoder" -> Icons.Rounded.VpnKey
            "password_generator" -> Icons.Rounded.Password
            "password_strength_analyzer" -> Icons.Rounded.Shield
            "hash_generator" -> Icons.Rounded.Fingerprint
            "uuid_generator" -> Icons.Rounded.Key
            "color_palette_gradient" -> Icons.Rounded.Gradient
            "css_shadow_radius" -> Icons.Rounded.Layers
            "meta_tag_og_generator" -> Icons.Rounded.Public
            "robots_sitemap_helper" -> Icons.Rounded.AccountTree
            "csv_json_converter" -> Icons.Rounded.TableChart
            "xml_formatter_json" -> Icons.Rounded.DataObject
            "yaml_json_converter" -> Icons.Rounded.SwapHoriz
            "sql_formatter" -> Icons.Rounded.Storage
            "regex_tester" -> Icons.Rounded.Search
            "unix_timestamp_converter" -> Icons.Rounded.Schedule
            "device_viewport_inspector" -> Icons.Rounded.Monitor
            "http_status_lookup" -> Icons.Rounded.Http
            "cron_generator" -> Icons.Rounded.Timer
            "ipv4_subnet_calculator" -> Icons.Rounded.Lan
            "svg_previewer" -> Icons.Rounded.Brush
            "json_mock_generator" -> Icons.Rounded.Dataset
            "utm_link_builder" -> Icons.Rounded.Link
            "social_share_link_builder" -> Icons.Rounded.Share
            "privacy_terms_generator" -> Icons.Rounded.Policy

            // Audio, Video & Daily Utility Tools (206-218)
            "audio_trimmer" -> Icons.Rounded.ContentCut
            "voice_recorder" -> Icons.Rounded.Mic
            "audio_info_inspector" -> Icons.Rounded.Audiotrack
            "video_frame_grabber" -> Icons.Rounded.Movie
            "video_resolution_checker" -> Icons.Rounded.AspectRatio
            "screen_mic_test" -> Icons.Rounded.Monitor
            "pomodoro_timer" -> Icons.Rounded.Timer
            "habit_tracker" -> Icons.Rounded.Checklist
            "expense_budget_logger" -> Icons.Rounded.AccountBalanceWallet
            "flashcard_deck_player" -> Icons.Rounded.Style
            "world_clock_planner" -> Icons.Rounded.AccessTime
            "zip_archive_tool" -> Icons.Rounded.FolderZip
            "quick_scratchpad" -> Icons.Rounded.EditNote

            // Extended PDF Tools (15)
            "pdf_blank_page_remover" -> Icons.Rounded.CleaningServices
            "pdf_split_even_odd" -> Icons.Rounded.ViewColumn
            "pdf_n_up_2page" -> Icons.Rounded.ViewAgenda
            "pdf_mirror_flip" -> Icons.Rounded.SwapHoriz
            "pdf_margins_adder" -> Icons.Rounded.CropFree
            "pdf_bates_numbering" -> Icons.Rounded.FormatListNumbered
            "pdf_word_stats" -> Icons.Rounded.Insights
            "pdf_split_half_page" -> Icons.Rounded.Splitscreen
            "pdf_poster_tile_splitter" -> Icons.Rounded.GridView
            "pdf_sepia_reading_tint" -> Icons.Rounded.AutoStories
            "pdf_high_contrast_boost" -> Icons.Rounded.Contrast
            "pdf_grid_lined_paper_gen" -> Icons.Rounded.GridOn
            "pdf_invoice_receipt_maker" -> Icons.Rounded.AccountBalanceWallet
            "pdf_certificate_maker" -> Icons.Rounded.WorkspacePremium
            "pdf_resume_layout_builder" -> Icons.Rounded.Description

            // Extended Image Studio Tools (13)
            "image_blur_pixelate" -> Icons.Rounded.GridView
            "image_circle_avatar_crop" -> Icons.Rounded.FilterCenterFocus
            "image_rounded_corner_frame" -> Icons.Rounded.CropFree
            "image_polaroid_frame" -> Icons.Rounded.PhotoLibrary
            "image_palette_extractor" -> Icons.Rounded.Palette
            "image_aspect_padding" -> Icons.Rounded.AspectRatio
            "image_flip_rotate_studio" -> Icons.Rounded.Rotate90DegreesCcw
            "image_grayscale_sepia" -> Icons.Rounded.FilterBAndW
            "image_vignette_enhancer" -> Icons.Rounded.PhotoFilter
            "image_split_tiles_grid" -> Icons.Rounded.GridOn
            "image_exif_stripper" -> Icons.Rounded.LayersClear
            "image_meme_captioner" -> Icons.Rounded.TextFields
            "image_dpi_print_checker" -> Icons.Rounded.Print

            // Extended Dev, Web & Text Tools (12)
            "base64_codec" -> Icons.Rounded.Code
            "hex_binary_ascii_converter" -> Icons.Rounded.Terminal
            "markdown_html_converter" -> Icons.Rounded.TextSnippet
            "json_diff_checker" -> Icons.Rounded.Compare
            "text_diff_checker" -> Icons.AutoMirrored.Rounded.CompareArrows
            "hmac_sha256_generator" -> Icons.Rounded.VerifiedUser
            "toml_json_converter" -> Icons.Rounded.DataObject
            "query_string_parser" -> Icons.Rounded.Link
            "crontab_next_runs" -> Icons.Rounded.Schedule
            "lorem_ipsum_generator" -> Icons.Rounded.EditNote
            "slug_case_normalizer" -> Icons.Rounded.TextFormat
            "semver_comparator" -> Icons.Rounded.Rule

            // Extended Daily, Math & Wellness Tools (10)
            "sip_compound_calculator" -> Icons.Rounded.AccountBalanceWallet
            "age_date_diff_calculator" -> Icons.Rounded.CalendarMonth
            "bmi_health_calculator" -> Icons.Rounded.Insights
            "percentage_split_tip_calc" -> Icons.Rounded.Calculate
            "stopwatch_lap_timer" -> Icons.Rounded.Timer
            "random_picker_dice_spinner" -> Icons.Rounded.Style
            "breathing_box_timer" -> Icons.Rounded.AutoAwesome
            "unit_price_value_comparator" -> Icons.Rounded.Compare
            "scientific_constants_ref" -> Icons.Rounded.School
            "morse_code_translator" -> Icons.Rounded.GraphicEq

            // Viral Trending Suite (12)
            "viral_nocrop_blur_dp" -> Icons.Rounded.AspectRatio
            "viral_carousel_slicer" -> Icons.Rounded.ViewCarousel
            "viral_signature_extractor" -> Icons.Rounded.Draw
            "viral_id_privacy_masker" -> Icons.Rounded.VerifiedUser
            "viral_color_palette_card" -> Icons.Rounded.Palette
            "viral_quote_card_maker" -> Icons.Rounded.FormatQuote
            "viral_reels_thumbnail_safezone" -> Icons.Rounded.SmartDisplay
            "viral_upi_collect_poster" -> Icons.Rounded.QrCode2
            "viral_wifi_guest_card" -> Icons.Rounded.Wifi
            "viral_vcard_bio_card" -> Icons.Rounded.ContactPage
            "viral_trip_bill_splitter" -> Icons.Rounded.AccountBalanceWallet
            "viral_focus_sound_mixer" -> Icons.Rounded.SurroundSound

            else -> when {
                id.startsWith("img_") -> when {
                    "watermark" in id -> Icons.Rounded.WaterDrop
                    "grid" in id || "golden" in id -> Icons.Rounded.GridOn
                    "histogram" in id || "channel" in id -> Icons.Rounded.Insights
                    "youtube" in id || "linkedin" in id || "x_header" in id -> Icons.Rounded.AspectRatio
                    "favicon" in id || "sticker" in id || "dpi" in id -> Icons.Rounded.HighQuality
                    "border" in id -> Icons.Rounded.CropFree
                    "mirror" in id -> Icons.Rounded.FlipToFront
                    else -> Icons.Rounded.PhotoFilter
                }
                id.startsWith("pdf_gen_") -> Icons.Rounded.StickyNote2
                id.startsWith("pdf_stamp_") -> Icons.Rounded.Verified
                id.startsWith("pdf_") && ("4page" in id || "booklet" in id || "duplicate" in id || "reverse" in id || "crop_half" in id) -> Icons.Rounded.Layers
                id.startsWith("dev_") -> when {
                    "sha" in id || "md5" in id || "crc" in id || "jwt" in id || "csp" in id || "auth" in id -> Icons.Rounded.EnhancedEncryption
                    "color" in id || "wcag" in id || "px_rem" in id || "aspect" in id -> Icons.Rounded.Palette
                    "cidr" in id || "mac" in id || "curl" in id || "user_agent" in id -> Icons.Rounded.Lan
                    else -> Icons.Rounded.Terminal
                }
                id.startsWith("calc_") -> Icons.Rounded.Calculate
                id.startsWith("media_") -> when {
                    "srt" in id || "chapter" in id || "podcast" in id -> Icons.Rounded.Subtitles
                    "bpm" in id || "guitar" in id || "frequency" in id || "wav" in id -> Icons.Rounded.GraphicEq
                    else -> Icons.Rounded.Videocam
                }
                id.startsWith("ai_") -> Icons.Rounded.AutoAwesome
                tool.pdfCategory != null -> forPdfCategory(tool.pdfCategory)
                tool.imageCategory != null -> forImageCategory(tool.imageCategory)
                tool.workspace == ToolWorkspace.DEV_WEB -> Icons.Rounded.Code
                tool.workspace == ToolWorkspace.AV_UTILITY -> Icons.Rounded.GraphicEq
                else -> Icons.Rounded.PictureAsPdf
            }
        }
    }

    /**
     * Returns an iLovePDF / Adobe-inspired vibrant color accent and short action tag
     * for each tool so every card in the Tool Hub grid has an unmistakable visual identity.
     */
    fun paletteForTool(tool: ToolDefinition): ToolTilePalette {
        val id = tool.id
        return when {
            // Merge / Split / Organize -> Coral Red & Orange (classic iLovePDF Merge/Split aesthetic)
            id.contains("merge") || id.contains("combine") -> ToolTilePalette(
                primaryColor = Color(0xFFD93829), // Editorial Vermilion
                secondaryColor = Color(0xFFFCA5A5),
                badgeTag = "MERGE",
            )
            id.contains("split") || id.contains("extract_pages") -> ToolTilePalette(
                primaryColor = Color(0xFFF97316), // Vibrant Coral Orange
                secondaryColor = Color(0xFFFDBA74),
                badgeTag = "SPLIT",
            )
            id.contains("rotate") || id.contains("reorder") || id.contains("organize") -> ToolTilePalette(
                primaryColor = Color(0xFFEA580C), // Amber Orange
                secondaryColor = Color(0xFFFED7AA),
                badgeTag = "PAGES",
            )
            // Compression & Size Reduction -> Emerald Green
            id.contains("compress") || id.contains("reduce") || id.contains("optimize") ||
                tool.pdfCategory == PdfCategory.COMPRESSION || tool.imageCategory == ImageCategory.IMAGE_COMPRESSION -> ToolTilePalette(
                primaryColor = Color(0xFF10B981), // Emerald Green
                secondaryColor = Color(0xFF6EE7B7),
                badgeTag = "SHRINK",
            )
            // Word / Docs Conversion -> Royal Office Blue
            id.contains("word") || id.contains("doc_") || id.contains("docx") || id.contains("txt") || id.contains("rtf") -> ToolTilePalette(
                primaryColor = Color(0xFF2563EB), // Office Blue
                secondaryColor = Color(0xFF93C5FD),
                badgeTag = "DOCX",
            )
            // Excel / CSV / Table -> Spreadsheet Green
            id.contains("excel") || id.contains("xls") || id.contains("csv") || id.contains("table") -> ToolTilePalette(
                primaryColor = Color(0xFF059669), // Excel Green
                secondaryColor = Color(0xFF6EE7B7),
                badgeTag = "SHEET",
            )
            // PowerPoint / Slides -> Presentation Amber-Orange
            id.contains("ppt") || id.contains("powerpoint") || id.contains("presentation") -> ToolTilePalette(
                primaryColor = Color(0xFFD97706), // Slide Amber
                secondaryColor = Color(0xFFFCD34D),
                badgeTag = "SLIDES",
            )
            // JPG / PNG / Image to PDF & PDF to Image -> Golden Amber / Sky Blue
            id.contains("jpg") || id.contains("png") || id.contains("webp") || id.contains("heic") -> ToolTilePalette(
                primaryColor = Color(0xFFF59E0B), // Photo Amber
                secondaryColor = Color(0xFFFDE68A),
                badgeTag = "IMAGE",
            )
            // PG Remover & Cutout -> Electric Violet / Magenta
            id == "pg_remover" -> ToolTilePalette(
                primaryColor = Color(0xFF8B5CF6), // Studio Violet
                secondaryColor = Color(0xFFC4B5FD),
                badgeTag = "STUDIO",
            )
            // QR & Barcode Studio -> Electric Cyan
            id.contains("qr") || id.contains("barcode") -> ToolTilePalette(
                primaryColor = Color(0xFF06B6D4), // Studio Cyan
                secondaryColor = Color(0xFF67E8F9),
                badgeTag = "QR",
            )
            // Text Case & Word Counter -> Indigo / Azure
            id == "text_case_word_counter" || id.contains("word_counter") -> ToolTilePalette(
                primaryColor = Color(0xFF6366F1), // Indigo
                secondaryColor = Color(0xFFA5B4FC),
                badgeTag = "CASE",
            )
            // Scanner & OCR -> Cyan Teal
            tool.pdfCategory == PdfCategory.SCANNER_OCR || id.contains("ocr") || id.contains("scan") -> ToolTilePalette(
                primaryColor = Color(0xFF0D9488), // Scanner Teal
                secondaryColor = Color(0xFF5EEAD4),
                badgeTag = "OCR",
            )
            // Security, Lock, Unlock, Sign -> Indigo / Slate Blue
            tool.pdfCategory == PdfCategory.SECURITY || id.contains("password") || id.contains("sign") || id.contains("encrypt") -> ToolTilePalette(
                primaryColor = Color(0xFF4F46E5), // Security Indigo
                secondaryColor = Color(0xFFA5B4FC),
                badgeTag = "SECURE",
            )
            // AI PDF Tools -> Purple / Fuchsia Sparkle
            tool.pdfCategory == PdfCategory.AI_PDF || id.startsWith("ai_") -> ToolTilePalette(
                primaryColor = Color(0xFF9333EA), // AI Purple
                secondaryColor = Color(0xFFD8B4FE),
                badgeTag = "AI",
            )
            // PDF Editors, Watermark, Page Numbers -> Cyan / Sky Blue
            tool.pdfCategory == PdfCategory.EDITORS -> ToolTilePalette(
                primaryColor = Color(0xFF0284C7), // Editor Sky Blue
                secondaryColor = Color(0xFF7DD3FC),
                badgeTag = "EDIT",
            )
            // PDF Forms -> Teal Blue
            tool.pdfCategory == PdfCategory.FORMS -> ToolTilePalette(
                primaryColor = Color(0xFF0891B2), // Forms Cyan
                secondaryColor = Color(0xFF67E8F9),
                badgeTag = "FORM",
            )
            // Reader & Viewer -> Editorial Vermilion / Slate
            tool.pdfCategory == PdfCategory.READER_VIEWER -> ToolTilePalette(
                primaryColor = Color(0xFFD93829), // Editorial Vermilion
                secondaryColor = Color(0xFFFCA5A5),
                badgeTag = "READ",
            )
            // Repair & Validation -> Slate / Amber
            tool.pdfCategory == PdfCategory.REPAIR_VALIDATION -> ToolTilePalette(
                primaryColor = Color(0xFFD97706), // Diagnostic Amber
                secondaryColor = Color(0xFFFCD34D),
                badgeTag = "FIX",
            )
            // Developer, Web, Security & Data -> Emerald Terminal / Indigo Security / Cyan Code
            tool.workspace == ToolWorkspace.DEV_WEB && (id.contains("password") || id.contains("jwt") || id.contains("hash") || id.contains("uuid") || id.contains("privacy") || id.contains("sha") || id.contains("md5") || id.contains("crc") || id.contains("csp") || id.contains("auth")) -> ToolTilePalette(
                primaryColor = Color(0xFF4F46E5),
                secondaryColor = Color(0xFFA5B4FC),
                badgeTag = "SEC",
            )
            tool.workspace == ToolWorkspace.DEV_WEB && (id.contains("color") || id.contains("css") || id.contains("svg") || id.contains("meta") || id.contains("html") || id.contains("wcag") || id.contains("px_rem")) -> ToolTilePalette(
                primaryColor = Color(0xFF0EA5E9),
                secondaryColor = Color(0xFF7DD3FC),
                badgeTag = "WEB",
            )
            tool.workspace == ToolWorkspace.DEV_WEB -> ToolTilePalette(
                primaryColor = Color(0xFF0F766E),
                secondaryColor = Color(0xFF5EEAD4),
                badgeTag = "CODE",
            )
            // Audio, Video & Daily Utilities
            tool.workspace == ToolWorkspace.AV_UTILITY && (id.contains("audio") || id.contains("voice") || id.contains("mic") || id.contains("guitar") || id.contains("frequency") || id.contains("wav") || id.contains("bpm")) -> ToolTilePalette(
                primaryColor = Color(0xFF0D9488), // Studio Audio Teal
                secondaryColor = Color(0xFF5EEAD4),
                badgeTag = "AUDIO",
            )
            tool.workspace == ToolWorkspace.AV_UTILITY && (id.contains("video") || id.contains("srt") || id.contains("fps") || id.contains("dof") || id.contains("yt_") || id.contains("podcast") || id.contains("kelvin")) -> ToolTilePalette(
                primaryColor = Color(0xFF7C3AED),
                secondaryColor = Color(0xFFC4B5FD),
                badgeTag = "MEDIA",
            )
            tool.workspace == ToolWorkspace.AV_UTILITY && id.startsWith("calc_") -> ToolTilePalette(
                primaryColor = Color(0xFF005F55),
                secondaryColor = Color(0xFF5EEAD4),
                badgeTag = "CALC",
            )
            tool.workspace == ToolWorkspace.AV_UTILITY -> ToolTilePalette(
                primaryColor = Color(0xFFD97706),
                secondaryColor = Color(0xFFFCD34D),
                badgeTag = "DAILY",
            )
            // Image Editing & Smart Utilities -> Electric Blue
            tool.workspace == ToolWorkspace.IMAGE -> ToolTilePalette(
                primaryColor = Color(0xFF3B82F6), // Studio Blue
                secondaryColor = Color(0xFF93C5FD),
                badgeTag = "PHOTO",
            )
            else -> ToolTilePalette(
                primaryColor = Color(0xFFD93829), // Editorial Vermilion
                secondaryColor = Color(0xFFFCA5A5),
                badgeTag = "PDF",
            )
        }
    }
}

/**
 * Custom-tailored Modern Editorial visual artwork tile for each tool's exact function.
 * Draws bespoke geometric editorial motifs (merging sheets, split rules, compression chevrons,
 * cutout grid, scan reticles, security vault ring, or format badge) behind the tool's vector glyph.
 */
@androidx.compose.runtime.Composable
fun ToolEditorialArtworkBadge(
    tool: ToolDefinition,
    palette: ToolTilePalette = ToolIcons.paletteForTool(tool),
    isDark: Boolean = false,
    boxSize: androidx.compose.ui.unit.Dp = 46.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
) {
    val iconVector = androidx.compose.runtime.remember(tool.id) { ToolIcons.forTool(tool) }
    val bgTint = palette.primaryColor.copy(alpha = if (isDark) 0.20f else 0.10f)
    val borderTint = palette.primaryColor.copy(alpha = if (isDark) 0.48f else 0.28f)
    val glyphTint = if (isDark) palette.secondaryColor else palette.primaryColor

    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        color = bgTint,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderTint),
        modifier = modifier.size(boxSize),
    ) {
        androidx.compose.foundation.layout.Box(
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            androidx.compose.foundation.Canvas(
                modifier = androidx.compose.ui.Modifier.fillMaxSize(),
            ) {
                val w = size.width
                val h = size.height
                val motifColor = palette.primaryColor.copy(alpha = if (isDark) 0.28f else 0.18f)
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f * density)

                // Top editorial accent bar inside the medallion
                drawRect(
                    color = palette.primaryColor.copy(alpha = if (isDark) 0.75f else 0.65f),
                    topLeft = androidx.compose.ui.geometry.Offset(w * 0.18f, 0f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, 2.2f * density),
                )

                when (palette.badgeTag) {
                    "MERGE" -> {
                        drawRoundRect(
                            color = motifColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.10f, h * 0.16f),
                            size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.44f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * density),
                            style = stroke,
                        )
                        drawRoundRect(
                            color = motifColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.54f, h * 0.40f),
                            size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.44f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * density),
                            style = stroke,
                        )
                    }
                    "SPLIT" -> {
                        drawLine(
                            color = motifColor,
                            start = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.50f),
                            end = androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.50f),
                            strokeWidth = 1.6f * density,
                        )
                    }
                    "SHRINK" -> {
                        drawCircle(
                            color = motifColor,
                            radius = w * 0.38f,
                            style = stroke,
                        )
                    }
                    "STUDIO", "PHOTO", "IMAGE" -> {
                        val cell = w * 0.14f
                        drawRect(
                            color = motifColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.14f),
                            size = androidx.compose.ui.geometry.Size(cell, cell),
                        )
                        drawRect(
                            color = motifColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w - cell - w * 0.12f, h - cell - h * 0.14f),
                            size = androidx.compose.ui.geometry.Size(cell, cell),
                        )
                    }
                    "QR" -> {
                        val box = w * 0.22f
                        val pad = w * 0.14f
                        drawRect(motifColor, androidx.compose.ui.geometry.Offset(pad, pad), androidx.compose.ui.geometry.Size(box, box), style = stroke)
                        drawRect(motifColor, androidx.compose.ui.geometry.Offset(w - pad - box, pad), androidx.compose.ui.geometry.Size(box, box), style = stroke)
                        drawRect(motifColor, androidx.compose.ui.geometry.Offset(pad, h - pad - box), androidx.compose.ui.geometry.Size(box, box), style = stroke)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.50f), androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.50f), strokeWidth = 1.4f * density)
                    }
                    "CASE" -> {
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.28f), androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.28f), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.50f), androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.50f), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.72f), androidx.compose.ui.geometry.Offset(w * 0.54f, h * 0.72f), strokeWidth = 1.6f * density)
                    }
                    "OCR" -> {
                        val len = w * 0.18f
                        val pad = w * 0.13f
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(pad, pad), androidx.compose.ui.geometry.Offset(pad + len, pad), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(pad, pad), androidx.compose.ui.geometry.Offset(pad, pad + len), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w - pad, h - pad), androidx.compose.ui.geometry.Offset(w - pad - len, h - pad), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w - pad, h - pad), androidx.compose.ui.geometry.Offset(w - pad, h - pad - len), strokeWidth = 1.6f * density)
                    }
                    "CODE", "WEB", "SEC" -> {
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.24f, h * 0.30f), androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.50f), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.50f), androidx.compose.ui.geometry.Offset(w * 0.24f, h * 0.70f), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.76f, h * 0.30f), androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.50f), strokeWidth = 1.6f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.50f), androidx.compose.ui.geometry.Offset(w * 0.76f, h * 0.70f), strokeWidth = 1.6f * density)
                    }
                    "AUDIO", "VIDEO", "DAILY" -> {
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.62f), androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.38f), strokeWidth = 2f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.66f), androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.34f), strokeWidth = 2f * density)
                        drawCircle(color = motifColor, radius = w * 0.38f, style = stroke)
                    }
                    else -> {
                        // Adobe/iLovePDF folded dog-ear corner silhouette
                        val l = w * 0.16f
                        val t = h * 0.14f
                        val r = w * 0.84f
                        val b = h * 0.86f
                        val f = w * 0.18f
                        val foldPath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(l, t)
                            lineTo(r - f, t)
                            lineTo(r, t + f)
                            lineTo(r, b)
                            lineTo(l, b)
                            close()
                        }
                        drawPath(path = foldPath, color = motifColor, style = stroke)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(r - f, t), androidx.compose.ui.geometry.Offset(r - f, t + f), strokeWidth = 1.3f * density)
                        drawLine(motifColor, androidx.compose.ui.geometry.Offset(r - f, t + f), androidx.compose.ui.geometry.Offset(r, t + f), strokeWidth = 1.3f * density)
                    }
                }
            }

            androidx.compose.material3.Icon(
                imageVector = iconVector,
                contentDescription = tool.name,
                tint = glyphTint,
                modifier = androidx.compose.ui.Modifier.size(iconSize),
            )
        }
    }
}
