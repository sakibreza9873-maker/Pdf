package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioTrack
import android.net.Uri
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.SaveLocationOption
import com.example.data.model.ToolDefinition
import com.example.engine.AmbientNoisePreset
import com.example.engine.FileExportHelper
import com.example.engine.TripParticipantExpense
import com.example.engine.ViralImageOutput
import com.example.engine.ViralStudioEngine
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.FasynqConfettiBurstCheck
import com.example.ui.theme.FasynqCuteProcessingOrbit
import com.example.ui.theme.FasynqPlayfulFloatBadge
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViralStudioToolsScreen(
    tool: ToolDefinition,
    prefs: AppLocalPreferences,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHapticFeedbackManager(enabled = prefs.hapticFeedback)
    val palette = SplashAuthColors.current

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<ViralImageOutput?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showFullPreview by rememberSaveable { mutableStateOf(false) }
    var exportedPathNote by remember { mutableStateOf("") }

    // Per-tool options
    var aspectMode by rememberSaveable(tool.id) { mutableStateOf("1:1") }
    var backdropStyle by rememberSaveable(tool.id) { mutableStateOf("BLUR") }
    var slideCount by rememberSaveable(tool.id) { mutableIntStateOf(3) }
    var inkPreset by rememberSaveable(tool.id) { mutableStateOf("BLACK") }
    var inkThreshold by rememberSaveable(tool.id) { mutableFloatStateOf(185f) }
    var maskTopFrac by rememberSaveable(tool.id) { mutableFloatStateOf(0.56f) }
    var maskWidthFrac by rememberSaveable(tool.id) { mutableFloatStateOf(0.68f) }
    var maskUseMosaic by rememberSaveable(tool.id) { mutableStateOf(true) }
    var quoteText by rememberSaveable(tool.id) { mutableStateOf("Small daily tools save hours every week. Create faster on-device with Fasynq.") }
    var quoteAuthor by rememberSaveable(tool.id) { mutableStateOf("Aarav Sharma") }
    var quoteHandle by rememberSaveable(tool.id) { mutableStateOf("@minesaf.in") }
    var quoteTheme by rememberSaveable(tool.id) { mutableStateOf("TEAL_GLASS") }
    var safeZoneFormat by rememberSaveable(tool.id) { mutableStateOf("REELS_9_16") }
    var creatorBadge by rememberSaveable(tool.id) { mutableStateOf("") }
    var showSafeGuides by rememberSaveable(tool.id) { mutableStateOf(true) }

    // QR card states (UPI, Wi-Fi, vCard)
    var qrField1 by rememberSaveable(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "viral_upi_collect_poster" -> "store@upi"
                "viral_wifi_guest_card" -> "Fasynq_Guest_5G"
                "viral_vcard_bio_card" -> "Aarav Sharma"
                else -> ""
            },
        )
    }
    var qrField2 by rememberSaveable(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "viral_upi_collect_poster" -> "Minesaf Studio"
                "viral_wifi_guest_card" -> "fasynq2027"
                "viral_vcard_bio_card" -> "Product Lead · Minesaf.in"
                else -> ""
            },
        )
    }
    var qrField3 by rememberSaveable(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "viral_upi_collect_poster" -> ""
                "viral_wifi_guest_card" -> "WPA"
                "viral_vcard_bio_card" -> "+919876543210"
                else -> ""
            },
        )
    }
    var qrField4 by rememberSaveable(tool.id) {
        mutableStateOf(
            when (tool.id) {
                "viral_upi_collect_poster" -> "Thank you for your order!"
                "viral_vcard_bio_card" -> "https://minesaf.in"
                else -> ""
            },
        )
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            output = null
            errorMsg = null
            exportedPathNote = ""
        }
    }

    val needsImagePicker = tool.id in setOf(
        "viral_nocrop_blur_dp",
        "viral_carousel_slicer",
        "viral_signature_extractor",
        "viral_id_privacy_masker",
        "viral_color_palette_card",
        "viral_reels_thumbnail_safezone",
    )

    fun runImageOrQrTool() {
        errorMsg = null
        exportedPathNote = ""
        isProcessing = true
        scope.launch {
            runCatching {
                when (tool.id) {
                    "viral_nocrop_blur_dp" -> ViralStudioEngine.renderNoCropBlurDp(
                        context = context,
                        uri = requireNotNull(selectedImageUri) { "Pick a photo first." },
                        aspectMode = aspectMode,
                        backdropStyle = backdropStyle,
                    )
                    "viral_carousel_slicer" -> ViralStudioEngine.sliceCarouselSlides(
                        context = context,
                        uri = requireNotNull(selectedImageUri) { "Pick a landscape/banner photo first." },
                        slideCount = slideCount,
                    )
                    "viral_signature_extractor" -> ViralStudioEngine.extractTransparentSignature(
                        context = context,
                        uri = requireNotNull(selectedImageUri) { "Pick a photo of a handwritten signature first." },
                        inkPreset = inkPreset,
                        thresholdBias = inkThreshold.toInt(),
                    )
                    "viral_id_privacy_masker" -> ViralStudioEngine.redactPrivacyBands(
                        context = context,
                        uri = requireNotNull(selectedImageUri) { "Pick an ID card or document photo first." },
                        topBandYFrac = maskTopFrac,
                        bandWidthFrac = maskWidthFrac,
                        useMosaic = maskUseMosaic,
                    )
                    "viral_color_palette_card" -> ViralStudioEngine.generateColorPaletteCard(
                        context = context,
                        uri = requireNotNull(selectedImageUri) { "Pick any photo to extract its brand HEX palette." },
                    )
                    "viral_quote_card_maker" -> ViralStudioEngine.renderQuoteCard(
                        context = context,
                        quote = quoteText,
                        author = quoteAuthor,
                        handle = quoteHandle,
                        themeId = quoteTheme,
                    )
                    "viral_reels_thumbnail_safezone" -> ViralStudioEngine.renderThumbnailSafeZoneExport(
                        context = context,
                        uri = requireNotNull(selectedImageUri) { "Pick a photo for Reels/YouTube safe-zone check." },
                        formatMode = safeZoneFormat,
                        badgeText = creatorBadge,
                        includeSafeGuides = showSafeGuides,
                    )
                    "viral_upi_collect_poster" -> ViralStudioEngine.renderUpiCollectPoster(
                        context = context,
                        upiId = qrField1,
                        merchantName = qrField2,
                        amount = qrField3,
                        note = qrField4,
                    )
                    "viral_wifi_guest_card" -> ViralStudioEngine.renderWifiQrCard(
                        context = context,
                        ssid = qrField1,
                        password = qrField2,
                        security = qrField3,
                    )
                    "viral_vcard_bio_card" -> ViralStudioEngine.renderBusinessContactCard(
                        context = context,
                        fullName = qrField1,
                        roleCompany = qrField2,
                        phone = qrField3,
                        emailOrWeb = qrField4,
                    )
                    else -> error("Unsupported tool")
                }
            }.onSuccess { res ->
                output = res
                isProcessing = false
                haptics.performProcessingComplete()
            }.onFailure { err ->
                errorMsg = err.message ?: "Unable to process tool."
                isProcessing = false
            }
        }
    }

    Box(
        modifier = StudioGlass.ambientBackdropModifier(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassmorphicTopBar(
                title = tool.name,
                subtitle = tool.description,
                highlighted = true,
                onBack = {
                    haptics.performLightTick()
                    onBack()
                },
                isFavorite = isFavorite,
                onToggleFavorite = {
                    haptics.performLightTick()
                    onToggleFavorite()
                },
                favoriteButtonTestTag = "viral_tool_favorite_btn",
                actions = {
                    output?.let { res ->
                        FullPreviewActionPill(
                            onClick = { showFullPreview = true },
                            testTag = "viral_full_preview_btn",
                        )
                    }
                },
                bottomContent = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE, isHindi = false)
                        Surface(
                            shape = CircleShape,
                            color = palette.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "VIRAL STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (tool.id) {
                    "viral_trip_bill_splitter" -> TripBillSplitterPane(
                        onCopyReport = { report -> copyViralText(context, tool.name, report) },
                    )
                    "viral_focus_sound_mixer" -> FocusAmbientNoisePane()
                    else -> {
                        if (needsImagePicker) {
                            GlassCard(
                                highlighted = selectedImageUri == null,
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    FasynqPlayfulFloatBadge(
                                        isSelected = selectedImageUri != null,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.primary.copy(alpha = 0.14f),
                                            modifier = Modifier.size(50.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoLibrary,
                                                    contentDescription = "Select Photo",
                                                    tint = palette.primary,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (selectedImageUri == null) "Pick Photo from Gallery" else "Photo Ready",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (selectedImageUri == null) {
                                                "Uses Android Photo Picker (100% private & offline)"
                                            } else {
                                                "Adjust studio controls below & tap Generate"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.supportingText,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        com.example.core.SafePickerLaunchers.launch(
                                            launcher = photoPicker,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            context = context,
                                            fallbackErrorMessage = "No gallery photo picker available.",
                                        )
                                    },
                                    shape = StudioGrid.ShapeBentoTile,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fasynqBouncyLaunch()
                                        .testTag("viral_pick_photo_btn"),
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (selectedImageUri == null) "Choose Image" else "Change Image")
                                }
                            }
                        }

                        // Per-tool Interactive Controls
                        GlassCard(contentPadding = PaddingValues(16.dp)) {
                            when (tool.id) {
                                "viral_nocrop_blur_dp" -> {
                                    Text("Frame Aspect & Backdrop", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("1:1", "4:5", "9:16").forEach { mode ->
                                            FilterChip(
                                                selected = aspectMode == mode,
                                                onClick = { aspectMode = mode },
                                                label = { Text(if (mode == "1:1") "1:1 Square DP" else mode) },
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("BLUR" to "Blurred Photo", "DARK" to "AMOLED Dark", "TEAL" to "Fasynq Teal", "MINT" to "Mint", "WHITE" to "Pure White").forEach { (id, lbl) ->
                                            FilterChip(
                                                selected = backdropStyle == id,
                                                onClick = { backdropStyle = id },
                                                label = { Text(lbl) },
                                            )
                                        }
                                    }
                                }

                                "viral_carousel_slicer" -> {
                                    Text("Number of Swipe Slides (1080×1080 each)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(2, 3, 4).forEach { count ->
                                            FilterChip(
                                                selected = slideCount == count,
                                                onClick = { slideCount = count },
                                                label = { Text("$count Slides") },
                                            )
                                        }
                                    }
                                }

                                "viral_signature_extractor" -> {
                                    Text("Signature Ink Color & Threshold", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("BLACK" to "Jet Black Ink", "BLUE" to "Royal Blue Ink", "TEAL" to "Teal Ink", "WHITE" to "White Ink").forEach { (id, lbl) ->
                                            FilterChip(selected = inkPreset == id, onClick = { inkPreset = id }, label = { Text(lbl) })
                                        }
                                    }
                                    Text("Paper Cutoff Sensitivity: ${inkThreshold.toInt()}", style = MaterialTheme.typography.labelLarge)
                                    Slider(value = inkThreshold, onValueChange = { inkThreshold = it }, valueRange = 110f..225f)
                                }

                                "viral_id_privacy_masker" -> {
                                    Text("Privacy Mask Band Position & Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Vertical Band Position: ${(maskTopFrac * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                                    Slider(value = maskTopFrac, onValueChange = { maskTopFrac = it }, valueRange = 0.12f..0.88f)
                                    Text("Mask Width Coverage: ${(maskWidthFrac * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                                    Slider(value = maskWidthFrac, onValueChange = { maskWidthFrac = it }, valueRange = 0.25f..0.95f)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(if (maskUseMosaic) "Pixel Mosaic Blur" else "Solid Blackout Bar", fontWeight = FontWeight.SemiBold)
                                        Switch(checked = maskUseMosaic, onCheckedChange = { maskUseMosaic = it })
                                    }
                                }

                                "viral_color_palette_card" -> {
                                    Text(
                                        "Pick any photo and tap Generate to quantize top 6 dominant HEX colors into a designer card.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.supportingText,
                                    )
                                }

                                "viral_quote_card_maker" -> {
                                    OutlinedTextField(
                                        value = quoteText,
                                        onValueChange = { quoteText = it },
                                        label = { Text("Quote or Post Text") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("viral_quote_input"),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = quoteAuthor,
                                            onValueChange = { quoteAuthor = it },
                                            label = { Text("Author Name") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = quoteHandle,
                                            onValueChange = { quoteHandle = it },
                                            label = { Text("Handle / Brand") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("Card Theme", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("TEAL_GLASS" to "Teal Glass", "MIDNIGHT" to "Midnight", "PAPER_SERIF" to "Cream Serif", "CYAN_CYBER" to "Cyber Cyan").forEach { (id, lbl) ->
                                            FilterChip(selected = quoteTheme == id, onClick = { quoteTheme = id }, label = { Text(lbl) })
                                        }
                                    }
                                }

                                "viral_reels_thumbnail_safezone" -> {
                                    Text("Creator Format & Corner Badge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = safeZoneFormat == "REELS_9_16", onClick = { safeZoneFormat = "REELS_9_16" }, label = { Text("9:16 Reels / Shorts") })
                                        FilterChip(selected = safeZoneFormat == "YT_16_9", onClick = { safeZoneFormat = "YT_16_9" }, label = { Text("16:9 YouTube Thumb") })
                                    }
                                    OutlinedTextField(
                                        value = creatorBadge,
                                        onValueChange = { creatorBadge = it },
                                        label = { Text("Optional Corner Badge (e.g. NEW, 4K, GUIDE)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Overlay Red Safe-Zone Guides", fontWeight = FontWeight.SemiBold)
                                        Switch(checked = showSafeGuides, onCheckedChange = { showSafeGuides = it })
                                    }
                                }

                                "viral_upi_collect_poster" -> {
                                    OutlinedTextField(value = qrField1, onValueChange = { qrField1 = it }, label = { Text("UPI ID (e.g. shop@okaxis)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(value = qrField2, onValueChange = { qrField2 = it }, label = { Text("Store / Payee Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = qrField3, onValueChange = { qrField3 = it }, label = { Text("Fixed Amount ₹ (Optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = qrField4, onValueChange = { qrField4 = it }, label = { Text("Poster Footer Note") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                }

                                "viral_wifi_guest_card" -> {
                                    OutlinedTextField(value = qrField1, onValueChange = { qrField1 = it }, label = { Text("Wi-Fi Name (SSID)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(value = qrField2, onValueChange = { qrField2 = it }, label = { Text("Wi-Fi Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("WPA", "WEP", "NOPASS").forEach { sec ->
                                            FilterChip(selected = qrField3 == sec, onClick = { qrField3 = sec }, label = { Text(sec) })
                                        }
                                    }
                                }

                                "viral_vcard_bio_card" -> {
                                    OutlinedTextField(value = qrField1, onValueChange = { qrField1 = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(value = qrField2, onValueChange = { qrField2 = it }, label = { Text("Role / Studio / Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = qrField3, onValueChange = { qrField3 = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = qrField4, onValueChange = { qrField4 = it }, label = { Text("Website or Email") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    haptics.performButtonPress()
                                    runImageOrQrTool()
                                },
                                enabled = !isProcessing,
                                shape = StudioGrid.ShapeBentoTile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fasynqBouncyLaunch()
                                    .testTag("viral_generate_btn"),
                            ) {
                                Icon(
                                    imageVector = if (tool.id.contains("qr") || tool.id.contains("upi") || tool.id.contains("wifi") || tool.id.contains("vcard")) {
                                        Icons.Rounded.QrCode2
                                    } else {
                                        Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (isProcessing) "Processing on device…" else "Generate Result")
                            }
                        }

                        if (isProcessing) {
                            GlassCard(highlighted = true, contentPadding = PaddingValues(18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    FasynqCuteProcessingOrbit(
                                        primaryColor = palette.primary,
                                        secondaryColor = palette.tertiary,
                                        size = 44.dp,
                                    )
                                    Column {
                                        Text("Rendering studio output…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("100% local & private", style = MaterialTheme.typography.bodySmall, color = palette.supportingText)
                                    }
                                }
                            }
                        }

                        errorMsg?.let { err ->
                            Surface(
                                shape = StudioGrid.ShapeBentoTile,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                            }
                        }

                        output?.let { res ->
                            GlassCard(highlighted = true, contentPadding = PaddingValues(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FasynqConfettiBurstCheck(
                                        accentColor = palette.primary,
                                        secondaryColor = palette.tertiary,
                                        size = 38.dp,
                                    )
                                    Text(
                                        text = res.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Image(
                                    bitmap = res.primaryBitmap.asImageBitmap(),
                                    contentDescription = "${tool.name} output preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                        .clip(StudioGrid.ShapeBentoTile)
                                        .background(palette.surfaceContainerLow)
                                        .clickable { showFullPreview = true }
                                        .testTag("viral_output_preview"),
                                )

                                if (res.paletteHexes.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text("Tap any HEX swatch to copy:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        res.paletteHexes.forEach { hex ->
                                            Surface(
                                                shape = CircleShape,
                                                color = palette.cardSurface,
                                                border = BorderStroke(1.dp, palette.outlineVariant),
                                                modifier = Modifier.clickable { copyViralText(context, "HEX Color", hex) },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(android.graphics.Color.parseColor(hex))),
                                                    )
                                                    Text(hex, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                if (res.slideBitmaps.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text("Individual Swipe Slides:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(res.slideBitmaps) { idx, slideBmp ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Image(
                                                    bitmap = slideBmp.asImageBitmap(),
                                                    contentDescription = "Slide ${idx + 1}",
                                                    modifier = Modifier
                                                        .size(96.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            res.extraFiles.getOrNull(idx)?.let { f ->
                                                                FileExportHelper.shareFile(context, f, "image/png")
                                                            }
                                                        },
                                                    contentScale = ContentScale.Crop,
                                                )
                                                Text("Slide ${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val saveLocation = SaveLocationOption.fromId(prefs.defaultSaveLocation)
                                            val targetFile = res.extraFiles.lastOrNull { it.extension.equals("zip", ignoreCase = true) } ?: res.primaryFile
                                            val mime = if (targetFile.extension == "zip") "application/zip" else "image/png"
                                            val savedPath = FileExportHelper.saveFileToDevice(
                                                context = context,
                                                sourceFile = targetFile,
                                                mimeType = mime,
                                                displayName = targetFile.name,
                                                preferredLocation = saveLocation,
                                            ).getOrElse { "" }
                                            exportedPathNote = savedPath
                                            Toast.makeText(
                                                context,
                                                if (savedPath.isNotBlank()) "Saved to $savedPath" else "Unable to save output",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        shape = StudioGrid.ShapeBentoTile,
                                        modifier = Modifier.weight(1f).fasynqBouncyLaunch().testTag("viral_save_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            FileExportHelper.shareFile(context, res.primaryFile, "image/png")
                                        },
                                        shape = StudioGrid.ShapeBentoTile,
                                        modifier = Modifier.weight(1f).fasynqBouncyLaunch().testTag("viral_share_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                                if (exportedPathNote.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Saved: $exportedPathNote", style = MaterialTheme.typography.bodySmall, color = palette.primary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showFullPreview && output != null) {
        FullScreenImagePreviewModal(
            title = tool.name,
            primaryBitmap = output!!.primaryBitmap,
            onDismiss = { showFullPreview = false },
        )
    }
}

@Composable
private fun TripBillSplitterPane(onCopyReport: (String) -> Unit) {
    val context = LocalContext.current
    val members = remember {
        mutableStateListOf(
            TripParticipantExpense("Aarav", 1800.0),
            TripParticipantExpense("Priya", 600.0),
            TripParticipantExpense("Rohan", 0.0),
        )
    }
    var newName by remember { mutableStateOf("") }
    var newPaid by remember { mutableStateOf("") }
    val split = remember(members.toList()) { ViralStudioEngine.settleTripExpenses(members) }

    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Text("Add Friend & Expense Paid", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("trip_member_name_input"),
            )
            OutlinedTextField(
                value = newPaid,
                onValueChange = { newPaid = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Paid ₹") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("trip_member_paid_input"),
            )
            IconButton(
                onClick = {
                    if (newName.isNotBlank()) {
                        members += TripParticipantExpense(newName.trim(), newPaid.toDoubleOrNull() ?: 0.0)
                        newName = ""
                        newPaid = ""
                    }
                },
                modifier = Modifier.testTag("trip_add_member_btn"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add participant")
            }
        }
        Spacer(Modifier.height(10.dp))
        members.forEachIndexed { idx, entry ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(entry.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("₹${String.format(Locale.US, "%,.0f", entry.paidAmount)}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                if (members.size > 2) {
                    IconButton(onClick = { members.removeAt(idx) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${entry.name}", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    GlassCard(highlighted = true, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Total: ₹${String.format(Locale.US, "%,.2f", split.totalSpend)}  •  Per Person: ₹${String.format(Locale.US, "%,.2f", split.perPersonShare)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(split.shareableReport, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onCopyReport(split.shareableReport) },
                modifier = Modifier.weight(1f).fasynqBouncyLaunch(),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Summary")
            }
            OutlinedButton(
                onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, split.shareableReport)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "Share Split Settlement"))
                },
                modifier = Modifier.weight(1f).fasynqBouncyLaunch(),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("WhatsApp Share")
            }
        }
    }
}

@Composable
private fun FocusAmbientNoisePane() {
    var selectedPreset by rememberSaveable { mutableStateOf(AmbientNoisePreset.BROWN) }
    var includePulse by rememberSaveable { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }

    fun stopAudio() {
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
        isPlaying = false
    }

    fun startPreset(preset: AmbientNoisePreset, pulse: Boolean) {
        stopAudio()
        val track = ViralStudioEngine.createLoopingAmbientTrack(preset, includeFocusPulse = pulse)
        if (track != null) {
            runCatching { track.play() }
            activeTrack = track
            isPlaying = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

    GlassCard(highlighted = true, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FasynqPlayfulFloatBadge(isSelected = isPlaying) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SurroundSound,
                            contentDescription = "Focus Noise",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(selectedPreset.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(selectedPreset.subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(14.dp))
        AmbientNoisePreset.entries.forEach { preset ->
            val selected = preset == selectedPreset
            Surface(
                shape = StudioGrid.ShapeBentoTile,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = StudioGlass.cardBorder(highlighted = selected),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable {
                        selectedPreset = preset
                        if (isPlaying) startPreset(preset, includePulse)
                    },
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(preset.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(preset.subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("40Hz Deep Focus Hum Blend", fontWeight = FontWeight.SemiBold)
            Switch(
                checked = includePulse,
                onCheckedChange = {
                    includePulse = it
                    if (isPlaying) startPreset(selectedPreset, it)
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (isPlaying) stopAudio() else startPreset(selectedPreset, includePulse)
            },
            shape = StudioGrid.ShapeBentoTile,
            modifier = Modifier.fillMaxWidth().fasynqBouncyLaunch().testTag("viral_noise_play_btn"),
        ) {
            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isPlaying) "Stop Ambient Sound" else "Play ${selectedPreset.title}")
        }
    }
}

private fun copyViralText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
