package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.billing.BillingConfig
import com.example.data.local.OfflineActivityQueueRepository
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace
import com.example.data.registry.DevAndUtilityToolRegistry
import com.example.data.registry.ImageToolRegistry
import com.example.data.registry.PdfToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.ui.components.FasynqEmptyStateVectorIllustration
import com.example.ui.components.FasynqProPassVectorIllustration
import com.example.ui.components.FestivalPromoOfferCard
import com.example.ui.components.PinnedWorkflowsAndWidgetStrip
import com.example.ui.components.PromoOccasionTheme
import com.example.ui.components.RenewalAndGraceBanner
import com.example.ui.components.SearchMatchIndicatorChip
import com.example.ui.components.ToolEditorialArtworkBadge
import com.example.ui.components.ToolIcons
import com.example.ui.components.ToolVisualCatalog
import com.example.ui.components.ToolVisualPreviewStage
import com.example.ui.components.VoiceToTextMicButton
import com.example.ui.components.rememberHighlightedSearchText
import com.example.ui.components.resolveEditorialStagePalette
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.fasynqPressScale
import java.util.Calendar
import java.util.Locale

private data class HomePromoOfferEntry(
    val code: String,
    val fullOfferText: String,
    val subtitleText: String,
    val occasionTheme: PromoOccasionTheme,
    val bannerTitle: String,
    val promoPurpose: String,
    val bannerImageUrl: String,
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    displayName: String,
    isSignedIn: Boolean,
    prefs: AppLocalPreferences,
    searchQuery: String,
    searchResults: List<ToolDefinition>,
    isRefreshing: Boolean,
    refreshTick: Int,
    billingConfig: BillingConfig = BillingConfig(),
    isAdFreeActive: Boolean = false,
    subscriptionExpiresAtMs: Long = 0L,
    activePlanName: String = "Pro",
    onClaimFlashSale: (String) -> Unit = {},
    onPinHomeWidget: () -> Unit = {},
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearRecentHistory: () -> Unit,
    onOpenPdfWorkspace: () -> Unit,
    onOpenImageWorkspace: () -> Unit,
    onOpenToolsHub: () -> Unit = onOpenPdfWorkspace,
    onOpenAccountTab: () -> Unit,
    onOpenSubscriptionTab: () -> Unit = {},
    onOpenTool: (ToolDefinition) -> Unit,
    onQuickAction: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleCustomHomeTool: (String) -> Unit = {},
    onResetCustomHomeTools: () -> Unit = {},
    onOpenPrivacyCenter: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenVisitorGuide: () -> Unit = {},
    onUpdateColorTheme: (String) -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isHindi = prefs.language.equals("HI", ignoreCase = true)
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    var selectedHomeFilter by remember { mutableStateOf<ToolWorkspace?>(null) }
    var showCustomizeHomeDialog by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var appliedHomePromoCode by remember { mutableStateOf("") }

    val pendingOfflineActivities by remember(context) {
        OfflineActivityQueueRepository.observePendingQueue(context)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val totalToolLaunches = remember(prefs.toolUsageCounts) {
        prefs.toolUsageCounts.values.sum()
    }

    val contextualGreeting = remember(isHindi, isSignedIn, displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = if (isHindi) {
            when {
                hour < 12 -> "सुप्रभात"
                hour < 17 -> "नमस्ते"
                else -> "शुभ संध्या"
            }
        } else {
            when {
                hour < 12 -> "Good morning"
                hour < 17 -> "Good afternoon"
                else -> "Good evening"
            }
        }
        if (isSignedIn && displayName.isNotBlank()) {
            "$timeGreeting, $displayName"
        } else {
            timeGreeting
        }
    }

    val filteredCatalog = remember(searchQuery, searchResults, selectedHomeFilter) {
        val base = if (searchQuery.isBlank()) {
            ToolCatalog.allTools
        } else {
            searchResults
        }
        if (selectedHomeFilter == null) base else base.filter { it.workspace == selectedHomeFilter }
    }

    val savedTools = remember(prefs.favoriteToolIds, refreshTick) {
        prefs.favoriteToolIds.mapNotNull { ToolCatalog.getById(it) }
    }
    val recentTools = remember(prefs.recentToolIds, refreshTick) {
        prefs.recentToolIds.mapNotNull { ToolCatalog.getById(it) }
    }
    val customHomeTools = remember(prefs.customHomeToolIds, refreshTick) {
        val list = prefs.customHomeToolIds.mapNotNull { ToolCatalog.getById(it) }
        list.ifEmpty { ToolCatalog.allTools.take(6) }
    }
    val suggestedTools = remember(prefs.recentToolIds, prefs.favoriteToolIds, prefs.toolUsageCounts, refreshTick) {
        val topUsed = prefs.toolUsageCounts.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .mapNotNull { ToolCatalog.getById(it.key) }
        val defaults = listOf(
            "merge_pdf",
            "split_pdf",
            "compress_pdf",
            "pg_remover",
            "pdf_to_word",
            "jpg_to_pdf",
            "exam_photo_resizer",
            "instant_copy_ocr",
        ).mapNotNull { ToolCatalog.getById(it) }
        (topUsed + defaults).distinctBy { it.id }.take(10).ifEmpty {
            ToolCatalog.highDemandUtilities()
        }
    }
    val quickSlotTools = remember(prefs.toolUsageCounts, refreshTick) {
        val topUsed = prefs.toolUsageCounts.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .mapNotNull { ToolCatalog.getById(it.key) }
        val highFreqDefaults = listOf(
            "pg_remover",
            "compress_pdf",
            "merge_pdf",
            "jpg_to_pdf",
            "ocr_scanner",
            "qr_barcode_studio",
            "exam_photo_resizer",
            "image_compressor",
            "split_pdf",
            "passport_backdrop_studio",
        ).mapNotNull { ToolCatalog.getById(it) }
        (topUsed + highFreqDefaults).distinctBy { it.id }.take(10)
    }
    val trendingTools = remember(refreshTick) {
        listOf(
            "viral_nocrop_blur_dp",
            "viral_upi_collect_poster",
            "viral_signature_extractor",
            "viral_id_privacy_masker",
            "pg_remover",
            "doc_scanner_pro",
            "ai_doc_assistant",
            "viral_quote_card_maker",
            "viral_carousel_slicer",
            "viral_trip_bill_splitter",
            "exam_photo_resizer",
            "merge_pdf",
            "qr_barcode_studio",
        ).mapNotNull { ToolCatalog.getById(it) }
    }
    val activeHomePromos = remember(billingConfig.promoCodes, billingConfig.flashSale, billingConfig.subscriptionEnabled) {
        if (!billingConfig.subscriptionEnabled) {
            emptyList()
        } else {
            val now = System.currentTimeMillis()
            val merged = linkedMapOf<String, HomePromoOfferEntry>()

            billingConfig.promoCodes
                .filter { promo -> promo.isEnabled && (promo.expiresAtMs == 0L || promo.expiresAtMs > now) }
                .forEach { promo ->
                    val normCode = promo.code.trim().uppercase(Locale.ROOT)
                    if (normCode.isNotEmpty() && !merged.containsKey(normCode)) {
                        merged[normCode] = HomePromoOfferEntry(
                            code = normCode,
                            fullOfferText = promo.formatFullOfferLabel(),
                            subtitleText = promo.label.ifBlank { "Tap Apply to claim discount on Plans" },
                            occasionTheme = PromoOccasionTheme.fromWire(
                                promo.occasionTheme,
                                "$normCode ${promo.bannerTitle} ${promo.promoPurpose} ${promo.label}",
                            ),
                            bannerTitle = promo.bannerTitle,
                            promoPurpose = promo.promoPurpose,
                            bannerImageUrl = promo.bannerImageUrl,
                        )
                    }
                }

            val fs = billingConfig.flashSale
            val flashLive = fs.enabled && (fs.endsAtMs == 0L || fs.endsAtMs > now)
            if (flashLive) {
                val fsCode = fs.promoCode.trim().uppercase(Locale.ROOT).ifBlank { "FLASH" }
                val existing = merged[fsCode]
                if (existing != null) {
                    merged[fsCode] = existing.copy(
                        bannerTitle = existing.bannerTitle.ifBlank { fs.title },
                        promoPurpose = existing.promoPurpose.ifBlank { fs.promoPurpose.ifBlank { fs.badgeText } },
                        bannerImageUrl = existing.bannerImageUrl.ifBlank { fs.bannerImageUrl },
                        subtitleText = if (existing.subtitleText == "Tap Apply to claim discount on Plans" && fs.subtitle.isNotBlank()) {
                            fs.subtitle
                        } else {
                            existing.subtitleText
                        },
                    )
                } else {
                    val offerTitle = fs.title.trim().takeIf { it.isNotEmpty() && it.any(Char::isLetter) }
                        ?: "Limited-Time Offer on Pro Plans"
                    merged[fsCode] = HomePromoOfferEntry(
                        code = fsCode,
                        fullOfferText = offerTitle,
                        subtitleText = fs.subtitle.ifBlank { "Tap Apply to claim limited-time savings on Plans" },
                        occasionTheme = PromoOccasionTheme.fromWire(
                            fs.occasionTheme,
                            "${fs.badgeText} ${fs.title} $fsCode",
                        ),
                        bannerTitle = fs.title,
                        promoPurpose = fs.promoPurpose.ifBlank { fs.badgeText },
                        bannerImageUrl = fs.bannerImageUrl,
                    )
                }
            }

            merged.values.toList()
        }
    }

    val currentColorTheme = remember(prefs.colorTheme) {
        AppColorTheme.fromId(prefs.colorTheme)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.surface,
    ) {
        Box(
            modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize()),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("home_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // 0. Open-Canvas Flagship Brand Masthead (Clean, unboxed, airy hierarchy)
                item(key = "home_top_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                            .fasynqCardEntrance(delayMillis = 0),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                modifier = Modifier.size(42.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = if (isDark) 0.30f else 0.16f)),
                                shadowElevation = if (isDark) 0.dp else 2.dp,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_fasynq_logo),
                                    contentDescription = "Fasynq logo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .testTag("everytool_brand_logo"),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Text(
                                        text = "Fasynq",
                                        style = TextStyle(
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 23.sp,
                                            lineHeight = 26.sp,
                                            letterSpacing = (-0.6).sp,
                                        ),
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isAdFreeActive) palette.primary else palette.secondaryContainer,
                                        border = BorderStroke(
                                            width = 0.75.dp,
                                            color = palette.primary.copy(alpha = if (isDark) 0.32f else 0.20f),
                                        ),
                                    ) {
                                        Text(
                                            text = if (isAdFreeActive) "PRO" else "STUDIO",
                                            style = AccountType.LabelSm.copy(fontSize = 9.5.sp, letterSpacing = 0.5.sp),
                                            color = if (isAdFreeActive) palette.onPrimary else palette.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = if (isHindi) "प्राइवेट PDF & इमेज स्टूडियो" else "Minesaf.in · Privacy-First Studio",
                                    style = AccountType.BodySm.copy(fontSize = 11.5.sp),
                                    color = palette.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    val all = AppColorTheme.entries
                                    val nextIdx = (all.indexOf(currentColorTheme) + 1) % all.size
                                    onUpdateColorTheme(all[nextIdx].id)
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("home_color_theme_cycle_btn"),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = if (isDark) 0.dp else 1.5.dp,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.92f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = "Switch Color Theme (${currentColorTheme.label})",
                                            tint = palette.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onOpenVisitorGuide,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("home_visitor_guide_btn"),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = if (isDark) 0.dp else 1.5.dp,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.92f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                            contentDescription = "Open Visitor Walkthrough Guide",
                                            tint = palette.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    val nextMode = when (prefs.themeMode.uppercase()) {
                                        "LIGHT" -> "DARK"
                                        "DARK" -> "AMOLED"
                                        "AMOLED" -> "SYSTEM"
                                        else -> "LIGHT"
                                    }
                                    onUpdateThemeMode(nextMode)
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("home_theme_toggle_btn"),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    shadowElevation = if (isDark) 0.dp else 1.5.dp,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.92f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val icon = when (prefs.themeMode.uppercase()) {
                                            "DARK" -> Icons.Default.DarkMode
                                            "AMOLED" -> Icons.Default.Bedtime
                                            "LIGHT" -> Icons.Default.LightMode
                                            else -> Icons.Default.Contrast
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = "Cycle Light, Dark, AMOLED, and System theme",
                                            tint = if (prefs.themeMode.equals("AMOLED", ignoreCase = true)) palette.primary else palette.onSurface,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. EDITORIAL GREETING, ELEVATED SEARCH BAR & QUICK CHIPS
                item(key = "home_hero_search") {
                    val heroBorderColor by animateColorAsState(
                        targetValue = if (isSearchFocused || searchQuery.isNotBlank()) palette.primary else palette.outlineVariant,
                        animationSpec = tween(durationMillis = FasynqMotion.SearchFocusMs),
                        label = "home_search_focus_border",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fasynqCardEntrance(delayMillis = 40)
                            .testTag("home_hero_masthead"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Open Greeting Row directly on the ambient canvas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = contextualGreeting,
                                        style = TextStyle(
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp,
                                            lineHeight = 26.sp,
                                            letterSpacing = (-0.4).sp,
                                        ),
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.secondaryContainer.copy(alpha = if (isDark) 0.72f else 0.90f),
                                    ) {
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME}",
                                            style = AccountType.LabelSm.copy(fontSize = 9.5.sp),
                                            color = palette.primary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = if (isHindi) {
                                        "सभी PDF, इमेज, डेव और यूटिलिटी टूल्स — तेज़ और 100% प्राइवेट।"
                                    } else {
                                        "All-in-one PDF, Image & AI utilities — fast and private on device."
                                    },
                                    style = AccountType.BodySm,
                                    color = palette.supportingText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = if (isDark) 0.30f else 0.20f)),
                                shadowElevation = if (isDark) 0.dp else 1.5.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .fasynqBouncyLaunch(targetScale = 0.93f)
                                    .clip(CircleShape)
                                    .clickable(onClick = onRefresh)
                                    .testTag("home_refresh_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh Workspace",
                                        modifier = Modifier.size(14.dp),
                                        tint = palette.primary,
                                    )
                                    Text(
                                        text = if (isRefreshing) {
                                            if (isHindi) "सिंक..." else "Syncing..."
                                        } else {
                                            if (isHindi) "रीफ़्रेश" else "Refresh"
                                        },
                                        style = AccountType.LabelMd.copy(fontSize = 11.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        // Elevated Spotlight Universal Search Bar with Focus Glow & Voice Mic
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(
                                width = StudioGrid.HairlineBorder,
                                color = heroBorderColor.copy(alpha = if (isSearchFocused || searchQuery.isNotBlank()) 0.85f else if (isDark) 0.20f else 0.16f),
                            ),
                            shadowElevation = if (isDark) 0.dp else if (isSearchFocused) 6.dp else 2.5.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { state -> isSearchFocused = state.isFocused }
                                        .testTag("universal_search_input"),
                                    placeholder = {
                                        Text(
                                            text = if (isHindi) {
                                                "कोई भी टूल खोजें (Merge, Compress, OCR)..."
                                            } else {
                                                "Search tools (Merge, Compress, BG Remover)..."
                                            },
                                            style = AccountType.BodyMd,
                                            color = palette.supportingText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search tools",
                                            tint = if (isSearchFocused || searchQuery.isNotBlank()) palette.primary else palette.iconAccent,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (searchQuery.isNotBlank()) {
                                                SearchMatchIndicatorChip(
                                                    label = "${filteredCatalog.size}",
                                                    compact = true,
                                                )
                                            }
                                            VoiceToTextMicButton(
                                                onResult = { spoken ->
                                                    onSearchQueryChange(spoken)
                                                    onCommitSearch(spoken)
                                                },
                                                tint = palette.primary,
                                                testTag = "universal_search_voice_mic_btn",
                                                prompt = if (isHindi) "टूल का नाम बोलें..." else "Speak tool name to search...",
                                            )
                                            if (searchQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { onSearchQueryChange("") },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("clear_search_btn"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Clear,
                                                        contentDescription = "Clear search",
                                                        tint = palette.supportingText,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = AccountType.BodyMd.copy(color = palette.onSurface),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        cursorColor = palette.primary,
                                    ),
                                )
                            }
                        }

                            // Quick Filter Chips
                            val quickFilterItems = remember {
                                listOf(
                                    Triple("AI Assistant", "AI Assistant", Icons.Default.AutoAwesome),
                                    Triple("Doc Scanner", "Doc Scanner", Icons.Default.DocumentScanner),
                                    Triple("BG Remover", "BG Remover", Icons.Default.AutoAwesome),
                                    Triple("Image", "Image", Icons.Default.Image),
                                    Triple("PDF Tools", "PDF", Icons.Default.PictureAsPdf),
                                    Triple("OCR", "OCR", Icons.Default.DocumentScanner),
                                )
                            }
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_quick_filter_chips_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(quickFilterItems, key = { it.first }) { (chipLabel, queryValue, chipIcon) ->
                                    val isSelectedChip = searchQuery.equals(queryValue, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelectedChip,
                                        onClick = {
                                            when (chipLabel) {
                                                "AI Assistant" -> ToolCatalog.getById("ai_doc_assistant")?.let(onOpenTool)
                                                "Doc Scanner" -> ToolCatalog.getById("doc_scanner_pro")?.let(onOpenTool)
                                                "BG Remover" -> ToolCatalog.getById("pg_remover")?.let(onOpenTool)
                                                else -> if (isSelectedChip) {
                                                    onSearchQueryChange("")
                                                } else {
                                                    onSearchQueryChange(queryValue)
                                                    onCommitSearch(queryValue)
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                text = chipLabel,
                                                style = AccountType.LabelMd.copy(fontSize = 12.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = chipIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = palette.cardSurface,
                                            labelColor = palette.onSurface,
                                            iconColor = palette.primary,
                                            selectedContainerColor = palette.primary,
                                            selectedLabelColor = palette.onPrimary,
                                            selectedLeadingIconColor = palette.onPrimary,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelectedChip,
                                            borderColor = palette.outlineVariant,
                                            selectedBorderColor = palette.primary,
                                        ),
                                        modifier = Modifier
                                            .fasynqBouncyLaunch(targetScale = 0.94f)
                                            .testTag("home_quick_chip_${chipLabel.lowercase().replace(" ", "_")}"),
                                    )
                                }
                            }

                            // Interactive Universal Search Results & Suggestions Panel
                            AnimatedVisibility(
                                visible = isSearchFocused || searchQuery.isNotBlank(),
                                enter = expandVertically(tween(FasynqMotion.SearchFocusMs)) + fadeIn(tween(FasynqMotion.SearchFocusMs)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(150)),
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_interactive_search_panel"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.primary.copy(alpha = if (isDark) 0.24f else 0.16f)),
                                    shadowElevation = if (isDark) 0.dp else 4.dp,
                                ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (searchQuery.isBlank()) {
                                        Text(
                                            text = if (isHindi) "त्वरित सुझाव" else "TRY NATURAL SEARCHES",
                                            style = AccountType.LabelSm,
                                            color = palette.primary,
                                        )
                                        val naturalPrompts = remember {
                                            listOf(
                                                "reduce file size",
                                                "combine documents",
                                                "remove background",
                                                "passport photo",
                                                "scan notes",
                                            )
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(naturalPrompts, key = { "nl_prompt_$it" }) { promptText ->
                                                AssistChip(
                                                    onClick = {
                                                        onSearchQueryChange(promptText)
                                                        onCommitSearch(promptText)
                                                    },
                                                    label = {
                                                        Text(
                                                            text = promptText,
                                                            style = AccountType.LabelMd,
                                                            color = palette.onSurface,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.Search,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = palette.primary,
                                                        )
                                                    },
                                                    colors = AssistChipDefaults.assistChipColors(
                                                        containerColor = palette.surfaceContainerLow,
                                                    ),
                                                    border = AssistChipDefaults.assistChipBorder(
                                                        enabled = true,
                                                        borderColor = palette.outlineVariant,
                                                    ),
                                                )
                                            }
                                        }
                                    } else if (filteredCatalog.isEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                                .testTag("home_search_empty_state"),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                FasynqEmptyStateVectorIllustration(
                                                    modifier = Modifier
                                                        .width(86.dp)
                                                        .height(54.dp),
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = if (isHindi) "\"$searchQuery\" के लिए कोई टूल नहीं मिला" else "No exact tools for \"$searchQuery\"",
                                                        style = AccountType.TitleMd,
                                                        color = palette.onSurface,
                                                    )
                                                    Text(
                                                        text = if (isHindi) "इन सुझावों में से चुनें:" else "Try these smart suggestions instead:",
                                                        style = AccountType.BodySm,
                                                        color = palette.supportingText,
                                                    )
                                                }
                                            }
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(listOf("compress pdf", "merge pdf", "remove background", "ocr"), key = { "empty_rec_$it" }) { rec ->
                                                    AssistChip(
                                                        onClick = {
                                                            onSearchQueryChange(rec)
                                                            onCommitSearch(rec)
                                                        },
                                                        label = { Text(rec, style = AccountType.LabelMd, color = palette.primary) },
                                                        colors = AssistChipDefaults.assistChipColors(containerColor = palette.secondaryContainer),
                                                        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = palette.primary.copy(alpha = 0.35f)),
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = if (isHindi) "शीर्ष मिलान (${filteredCatalog.size})" else "TOP MATCHES (${filteredCatalog.size})",
                                            style = AccountType.LabelSm,
                                            color = palette.primary,
                                        )
                                        filteredCatalog.take(5).forEach { matchedTool ->
                                            val toolIcon = remember(matchedTool.id) { ToolIcons.forTool(matchedTool) }
                                            val matchLabel = remember(matchedTool.id, searchQuery) {
                                                ToolCatalog.matchedAliasLabel(matchedTool, searchQuery)
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fasynqPressScale(targetScale = 0.98f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onCommitSearch(searchQuery)
                                                        onOpenTool(matchedTool)
                                                    }
                                                    .testTag("home_search_result_${matchedTool.id}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = palette.surfaceContainerLow,
                                                border = BorderStroke(1.dp, palette.outlineVariant),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = toolIcon,
                                                        contentDescription = null,
                                                        tint = palette.primary,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = rememberHighlightedSearchText(matchedTool.name, searchQuery),
                                                            style = AccountType.LabelLg,
                                                            color = palette.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = rememberHighlightedSearchText(matchedTool.description, searchQuery),
                                                            style = AccountType.BodySm,
                                                            color = palette.supportingText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    if (matchLabel.isNotBlank()) {
                                                        SearchMatchIndicatorChip(label = matchLabel, compact = true)
                                                    }
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = "Open ${matchedTool.name}",
                                                        tint = palette.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Recent Search Tags
                            AnimatedVisibility(visible = prefs.recentSearches.isNotEmpty()) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (isHindi) "हाल की खोजें" else "RECENT SEARCHES",
                                            style = AccountType.LabelSm,
                                            color = palette.supportingText,
                                        )
                                        Text(
                                            text = if (isHindi) "साफ़ करें" else "Clear",
                                            style = AccountType.LabelSm,
                                            color = palette.primary,
                                            modifier = Modifier
                                                .clickable(onClick = onClearSearchHistory)
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(prefs.recentSearches.take(5)) { suggestion ->
                                            AssistChip(
                                                onClick = {
                                                    onSearchQueryChange(suggestion)
                                                    onCommitSearch(suggestion)
                                                },
                                                label = {
                                                    Text(
                                                        text = suggestion,
                                                        style = AccountType.LabelMd,
                                                        color = palette.onSurface,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.History,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = palette.primary,
                                                    )
                                                },
                                                colors = AssistChipDefaults.assistChipColors(
                                                    containerColor = palette.surfaceContainerLow,
                                                ),
                                                border = AssistChipDefaults.assistChipBorder(
                                                    enabled = true,
                                                    borderColor = palette.outlineVariant,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1A. QUICK SLOTS · MOST USED (1-Tap Instant Launch Strip)
                if (searchQuery.isBlank() && quickSlotTools.isNotEmpty()) {
                    item(key = "home_quick_slots") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_quick_slots_section"),
                        ) {
                            EditorialSectionHeader(
                                eyebrow = "QUICK SLOTS · 1-TAP",
                                title = if (isHindi) "त्वरित शॉर्टकट्स (Quick Slots)" else "Quick Slots · Most Used",
                                subtitle = if (isHindi) "रोज़ाना के सबसे ज़रूरी टूल्स को एक टैप में खोलें" else "Launch high-frequency tools in one tap without browsing",
                                actionLabel = if (isHindi) "सभी टूल्स →" else "All Tools →",
                                palette = palette,
                                onAction = onOpenToolsHub,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(quickSlotTools, key = { "quick_slot_${it.id}" }) { tool ->
                                    HomeQuickSlotTile(
                                        tool = tool,
                                        usageCount = prefs.toolUsageCounts[tool.id] ?: 0,
                                        isDark = isDark,
                                        palette = palette,
                                        onClick = { onOpenTool(tool) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 1B. RENEWAL / GRACE BANNER, SINGLE PROMO OFFER SECTION & WORKFLOWS STRIP
                if (searchQuery.isBlank()) {
                    item(key = "home_renewal_and_flash_sale") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RenewalAndGraceBanner(
                                expiresAtMs = subscriptionExpiresAtMs,
                                activePlanName = activePlanName,
                                isAdFreeActive = isAdFreeActive,
                                subscriptionEnabled = billingConfig.subscriptionEnabled,
                                onRenewClick = onOpenSubscriptionTab,
                            )
                            if (activeHomePromos.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_festival_promos_section"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    EditorialSectionHeader(
                                        eyebrow = "FESTIVE & PROMO OFFERS",
                                        title = if (isHindi) "सक्रिय ऑफ़र और कूपन (${activeHomePromos.size})" else "Active Offers & Promo Codes (${activeHomePromos.size})",
                                        subtitle = if (isHindi) "प्लान्स पर तुरंत छूट पाने के लिए Apply दबाएं" else "Tap Apply to unlock instant savings on Plans",
                                        actionLabel = if (isHindi) "प्लान्स देखें" else "View Plans",
                                        palette = palette,
                                        onAction = onOpenSubscriptionTab,
                                    )
                                    if (activeHomePromos.size == 1) {
                                        val promo = activeHomePromos.first()
                                        FestivalPromoOfferCard(
                                            code = promo.code,
                                            fullOfferText = promo.fullOfferText,
                                            subtitleText = promo.subtitleText,
                                            occasionTheme = promo.occasionTheme,
                                            bannerTitle = promo.bannerTitle,
                                            promoPurpose = promo.promoPurpose,
                                            bannerImageUrl = promo.bannerImageUrl,
                                            isApplied = appliedHomePromoCode.equals(promo.code, ignoreCase = true),
                                            onApplyClick = {
                                                appliedHomePromoCode = promo.code
                                                onClaimFlashSale(promo.code)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("home_promo_card_${promo.code}"),
                                        )
                                    } else {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            items(activeHomePromos, key = { "home_promo_${it.code}" }) { promo ->
                                                FestivalPromoOfferCard(
                                                    code = promo.code,
                                                    fullOfferText = promo.fullOfferText,
                                                    subtitleText = promo.subtitleText,
                                                    occasionTheme = promo.occasionTheme,
                                                    bannerTitle = promo.bannerTitle,
                                                    promoPurpose = promo.promoPurpose,
                                                    bannerImageUrl = promo.bannerImageUrl,
                                                    isApplied = appliedHomePromoCode.equals(promo.code, ignoreCase = true),
                                                    onApplyClick = {
                                                        appliedHomePromoCode = promo.code
                                                        onClaimFlashSale(promo.code)
                                                    },
                                                    modifier = Modifier
                                                        .width(276.dp)
                                                        .testTag("home_promo_card_${promo.code}"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            PinnedWorkflowsAndWidgetStrip(
                                workflows = prefs.customWorkflows,
                                onOpenWorkflowStudio = {
                                    ToolCatalog.getById("workflow_studio")?.let(onOpenTool)
                                },
                                onPinHomeWidget = onPinHomeWidget,
                            )

                            // Smart Activity Card backed strictly by real local launches & offline queue
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_smart_activity_card"),
                                shape = RoundedCornerShape(18.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                shadowElevation = if (isDark) 0.dp else 2.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.secondaryContainer,
                                        modifier = Modifier.size(42.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.History,
                                                contentDescription = "Workspace Activity",
                                                tint = palette.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isHindi) "स्मार्ट एक्टिविटी" else "Smart Activity",
                                            style = AccountType.LabelLg,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = buildString {
                                                append(if (isHindi) "$totalToolLaunches टूल उपयोग" else "$totalToolLaunches local tool runs")
                                                recentTools.firstOrNull()?.let { latest ->
                                                    append(" · ${latest.shortName}")
                                                }
                                                if (pendingOfflineActivities.isNotEmpty()) {
                                                    append(" · ${pendingOfflineActivities.size} queued sync")
                                                }
                                            },
                                            style = AccountType.BodySm,
                                            color = palette.supportingText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    recentTools.firstOrNull()?.let { latest ->
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.primary,
                                            modifier = Modifier
                                                .fasynqBouncyLaunch(targetScale = 0.94f)
                                                .clip(CircleShape)
                                                .clickable { onOpenTool(latest) }
                                                .testTag("smart_activity_resume_btn"),
                                        ) {
                                            Text(
                                                text = if (isHindi) "जारी रखें" else "Resume",
                                                style = AccountType.LabelMd.copy(fontSize = 11.5.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = palette.onPrimary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. NEO-MINT AD-FREE SUBSCRIPTION BANNER (Admin Kill-Switch Controlled)
                if (billingConfig.subscriptionEnabled) {
                    item(key = "home_ad_free_banner") {
                        NeoMintAdFreeSubscriptionBanner(
                            isAdFreeActive = isAdFreeActive,
                            headline = if (isHindi) "100% विज्ञापन-मुक्त अनुभव और रेफरल रिवॉर्ड पाएं" else "Go 100% Ad-Free & Earn Referral Rewards",
                            subtext = if (isHindi) "इंस्टेंट Razorpay चेकआउट • एक्सटेंडेबल वैधता" else "Instant Razorpay checkout • Extendable validity & recurring rewards",
                            isHindi = isHindi,
                            palette = palette,
                            onOpenSubscriptionTab = onOpenSubscriptionTab,
                        )
                    }
                }

                // 3. CUSTOMIZABLE WORKSPACE (Pinned Home Tools)
                if (searchQuery.isBlank()) {
                    item(key = "home_customizable_workspace") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_customizable_tools_section"),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "CUSTOMIZABLE WORKSPACE",
                                            style = AccountType.LabelSm,
                                            color = palette.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (isHindi) "मेरे होम टूल्स (${customHomeTools.size})" else "Pinned Home Tools (${customHomeTools.size})",
                                            style = AccountType.TitleMd,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { showCustomizeHomeDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("customize_home_tools_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = palette.primary,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isHindi) "कस्टमाइज़" else "Customize",
                                            style = AccountType.LabelMd,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                val rows = customHomeTools.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    rows.forEach { rowTools ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            rowTools.forEach { tool ->
                                                EditorialCompactToolTile(
                                                    tool = tool,
                                                    isDark = isDark,
                                                    palette = palette,
                                                    onClick = { onOpenTool(tool) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("custom_home_tool_${tool.id}"),
                                                )
                                            }
                                            if (rowTools.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. TRENDING, SUGGESTED, RECENT & SAVED TOOLS
                if (searchQuery.isBlank()) {
                    if (trendingTools.isNotEmpty()) {
                        item(key = "home_trending_tools") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_trending_tools_section"),
                            ) {
                                EditorialSectionHeader(
                                    eyebrow = "TRENDING STUDIO",
                                    title = if (isHindi) "ट्रेंडिंग और वायरल टूल्स" else "Trending & Viral Tools",
                                    subtitle = if (isHindi) "सबसे लोकप्रिय BG रिमूवर, AI असिस्टेंट, OCR और एग्ज़ाम फोटो टूल्स" else "Most-used BG Remover, AI Assistant, OCR & Exam Photo utilities",
                                    actionLabel = if (isHindi) "देखें" else "Explore",
                                    palette = palette,
                                    onAction = onOpenPdfWorkspace,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(trendingTools, key = { "trending_${it.id}" }) { tool ->
                                        EditorialHorizontalToolCard(
                                            tool = tool,
                                            badgeText = "TRENDING",
                                            isSaved = prefs.favoriteToolIds.contains(tool.id),
                                            isDark = isDark,
                                            palette = palette,
                                            onClick = { onOpenTool(tool) },
                                            onToggleSave = { onToggleFavorite(tool.id) },
                                            testTag = "trending_tool_${tool.id}",
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Suggested Tools
                    item(key = "home_suggested_tools") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_suggested_tools_section"),
                        ) {
                            EditorialSectionHeader(
                                eyebrow = "EDITORIAL PICKS",
                                title = if (isHindi) "सुझाए गए टूल्स (Suggested)" else "Suggested Tools",
                                subtitle = if (isHindi) "तुरंत उपयोग के लिए चुनिंदा PDF और इमेज टूल्स" else "High-frequency PDF & Image utilities ready for 1-tap launch",
                                actionLabel = if (isHindi) "सभी टूल्स →" else "All Tools →",
                                palette = palette,
                                onAction = onOpenToolsHub,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(suggestedTools, key = { "suggested_${it.id}" }) { tool ->
                                    EditorialHorizontalToolCard(
                                        tool = tool,
                                        badgeText = "SUGGESTED",
                                        isSaved = prefs.favoriteToolIds.contains(tool.id),
                                        isDark = isDark,
                                        palette = palette,
                                        onClick = { onOpenTool(tool) },
                                        onToggleSave = { onToggleFavorite(tool.id) },
                                        testTag = "suggested_tool_${tool.id}",
                                    )
                                }
                            }
                        }
                    }

                    // Recent Tools
                    item(key = "home_recent_tools") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_recent_tools_section"),
                        ) {
                            EditorialSectionHeader(
                                eyebrow = "WORKFLOW CONTINUITY",
                                title = if (isHindi) "हाल के टूल्स (Recent Tools)" else "Recent Tools",
                                subtitle = if (recentTools.isEmpty()) {
                                    if (isHindi) "खोले गए टूल्स यहाँ स्वतः दिखेंगे" else "Tools you launch appear here automatically"
                                } else {
                                    if (isHindi) "जहाँ छोड़ा था वहाँ से जारी रखें" else "Continue where you left off"
                                },
                                actionLabel = if (recentTools.isNotEmpty()) (if (isHindi) "साफ़ करें" else "Clear") else null,
                                palette = palette,
                                onAction = if (recentTools.isNotEmpty()) onClearRecentHistory else null,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Crossfade(
                                targetState = recentTools.isEmpty(),
                                animationSpec = tween(durationMillis = 220),
                                label = "home_recent_crossfade",
                            ) { emptyRecent ->
                                if (emptyRecent) {
                                    EditorialEmptyHintRow(
                                        icon = Icons.Default.History,
                                        title = if (isHindi) "अभी कोई हालिया टूल नहीं है" else "No recent tools used yet",
                                        subtitle = if (isHindi) "कोई भी PDF या इमेज टूल खोलें ताकि वह यहाँ जुड़ जाए।" else "Open any PDF or Image tool below to populate your recent strip.",
                                        palette = palette,
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        items(recentTools, key = { "recent_${it.id}" }) { tool ->
                                            EditorialHorizontalToolCard(
                                                tool = tool,
                                                badgeText = "RECENT",
                                                isSaved = prefs.favoriteToolIds.contains(tool.id),
                                                isDark = isDark,
                                                palette = palette,
                                                onClick = { onOpenTool(tool) },
                                                onToggleSave = { onToggleFavorite(tool.id) },
                                                testTag = "recent_tool_${tool.id}",
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Saved Tools
                    item(key = "home_saved_tools") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_saved_tools_section"),
                        ) {
                            EditorialSectionHeader(
                                eyebrow = "BOOKMARKED",
                                title = if (isHindi) "सेव किए गए टूल्स (Saved Tools)" else "Saved Tools",
                                subtitle = if (isHindi) "तुरंत एक्सेस के लिए सेव टूल्स (${savedTools.size})" else "Starred tools for instant access (${savedTools.size})",
                                palette = palette,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (savedTools.isEmpty()) {
                                EditorialEmptyHintRow(
                                    icon = Icons.Default.BookmarkBorder,
                                    title = if (isHindi) "कोई सेव किया गया टूल नहीं" else "No bookmarked tools yet",
                                    subtitle = if (isHindi) "किसी भी टूल कार्ड के बुकमार्क आइकन पर टैप करें।" else "Tap the bookmark icon on any tool card to pin it to Saved Tools.",
                                    palette = palette,
                                )
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(savedTools, key = { "saved_${it.id}" }) { tool ->
                                        EditorialHorizontalToolCard(
                                            tool = tool,
                                            badgeText = "SAVED",
                                            isSaved = true,
                                            isDark = isDark,
                                            palette = palette,
                                            onClick = { onOpenTool(tool) },
                                            onToggleSave = { onToggleFavorite(tool.id) },
                                            testTag = "saved_tool_${tool.id}",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. QUICK FILE ACTIONS BAR (4 Instant Utility Buttons)
                if (searchQuery.isBlank()) {
                    item(key = "home_quick_file_actions") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            EditorialSectionHeader(
                                eyebrow = "DIRECT INPUT",
                                title = if (isHindi) "त्वरित फ़ाइल एक्शन" else "Quick File Actions",
                                subtitle = if (isHindi) "फ़ाइल चुनें या सीधे स्कैन करके टूल खोलें" else "Open files or scan directly into the appropriate tool",
                                palette = palette,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                QuickActionTile(
                                    title = if (isHindi) "PDF खोलें" else "Open PDF",
                                    icon = Icons.Default.PictureAsPdf,
                                    accentColor = palette.tertiary,
                                    palette = palette,
                                    onClick = { onQuickAction("OPEN_PDF") },
                                    testTag = "quick_action_open_pdf",
                                    modifier = Modifier.weight(1f),
                                )
                                QuickActionTile(
                                    title = if (isHindi) "कटआउट फ़ोटो" else "Cutout Photo",
                                    icon = Icons.Default.Image,
                                    accentColor = palette.primary,
                                    palette = palette,
                                    onClick = { onQuickAction("SELECT_IMAGE") },
                                    testTag = "quick_action_select_image",
                                    modifier = Modifier.weight(1f),
                                )
                                QuickActionTile(
                                    title = if (isHindi) "स्कैन डॉक" else "Scan Doc",
                                    icon = Icons.Default.DocumentScanner,
                                    accentColor = palette.secondary,
                                    palette = palette,
                                    onClick = { onQuickAction("SCAN_DOC") },
                                    testTag = "quick_action_scan_doc",
                                    modifier = Modifier.weight(1f),
                                )
                                QuickActionTile(
                                    title = if (isHindi) "शेयर करें" else "Easy Share",
                                    icon = Icons.Default.Share,
                                    accentColor = Color(0xFFB45309),
                                    palette = palette,
                                    onClick = { onQuickAction("EASY_SHARE") },
                                    testTag = "quick_action_easy_share",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // 6. ASYMMETRICAL BENTO SUITE CARDS (PDF Suite & Image Studio)
                if (searchQuery.isBlank()) {
                    item(key = "home_dedicated_suites") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DedicatedCategoryBannerCard(
                                title = "PDF Suite",
                                subtitle = if (isHindi) "मर्ज, स्प्लिट, कम्प्रेस, साइन और OCR" else "Merge, Split, Compress, Sign & OCR",
                                toolCount = if (isHindi) "सभी PDF टूल्स" else "All PDF Tools",
                                icon = Icons.Default.PictureAsPdf,
                                accentColor = palette.tertiary,
                                palette = palette,
                                onClick = onOpenPdfWorkspace,
                                testTag = "home_pdf_category_card",
                                modifier = Modifier.weight(1.15f),
                            )
                            DedicatedCategoryBannerCard(
                                title = "Image Studio",
                                subtitle = if (isHindi) "BG रिमूवर, कम्प्रेस, रिसाइज़ और एग्ज़ाम फ़ोटो" else "BG Remover, Compress, Resize & Exam Photo",
                                toolCount = if (isHindi) "सभी इमेज टूल्स" else "All Image Tools",
                                icon = Icons.Default.Image,
                                accentColor = palette.primary,
                                palette = palette,
                                onClick = onOpenImageWorkspace,
                                testTag = "home_image_category_card",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 7. COMPLETE TOOL DIRECTORY ON HOME (Uncounted "All Tools" Directory)
                item(key = "home_complete_index_header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BENTO TOOL INDEX",
                                    style = AccountType.LabelSm,
                                    color = palette.primary,
                                )
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        if (isHindi) "सभी टूल्स" else "All Tools"
                                    } else {
                                        if (isHindi) "खोज परिणाम (${filteredCatalog.size})" else "Search Results (${filteredCatalog.size})"
                                    },
                                    style = AccountType.TitleLg,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (searchQuery.isBlank()) {
                                    Text(
                                        text = if (isHindi) "PDF, इमेज, डेव और स्टूडियो" else "PDF, Image, Dev & Studio",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = palette.secondaryContainer.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .fasynqBouncyLaunch(targetScale = 0.94f)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenToolsHub)
                                    .testTag("home_view_all_tools_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (isHindi) "टूल्स हब" else "All Tools Hub",
                                        style = AccountType.LabelMd,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = palette.primary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("home_bento_filter_strip"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomeFilterPill(
                                label = if (isHindi) "सभी टूल्स" else "All Tools",
                                selected = selectedHomeFilter == null,
                                palette = palette,
                                onClick = { selectedHomeFilter = null },
                            )
                            HomeFilterPill(
                                label = if (isHindi) "PDF टूल्स" else "PDF Tools",
                                selected = selectedHomeFilter == ToolWorkspace.PDF,
                                palette = palette,
                                onClick = { selectedHomeFilter = ToolWorkspace.PDF },
                            )
                            HomeFilterPill(
                                label = if (isHindi) "इमेज टूल्स" else "Image Tools",
                                selected = selectedHomeFilter == ToolWorkspace.IMAGE,
                                palette = palette,
                                onClick = { selectedHomeFilter = ToolWorkspace.IMAGE },
                            )
                            HomeFilterPill(
                                label = if (isHindi) "डेव और वेब" else "Dev & Web",
                                selected = selectedHomeFilter == ToolWorkspace.DEV_WEB,
                                palette = palette,
                                onClick = { selectedHomeFilter = ToolWorkspace.DEV_WEB },
                            )
                            HomeFilterPill(
                                label = if (isHindi) "ऑडियो और डेली" else "Audio & Daily",
                                selected = selectedHomeFilter == ToolWorkspace.AV_UTILITY,
                                palette = palette,
                                onClick = { selectedHomeFilter = ToolWorkspace.AV_UTILITY },
                            )
                        }
                    }
                }

                item(key = "home_bento_tool_grid") {
                    if (filteredCatalog.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_grid_empty_state"),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = if (isHindi) "कोई टूल नहीं मिला" else "No matching tools found",
                                    style = AccountType.TitleMd,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = if (isHindi) "फ़िल्टर रीसेट करें या दूसरा कीवर्ड खोजें।" else "Try a different keyword or reset the active workspace filter.",
                                    style = AccountType.BodySm,
                                    color = palette.supportingText,
                                )
                                Button(
                                    onClick = {
                                        onSearchQueryChange("")
                                        selectedHomeFilter = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary,
                                    ),
                                ) {
                                    Text(
                                        text = if (isHindi) "फ़िल्टर साफ़ करें" else "Reset Search",
                                        style = AccountType.LabelMd,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    } else {
                        val chunkedTools = filteredCatalog.take(32).chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            chunkedTools.forEach { rowTools ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowTools.forEach { tool ->
                                        HomeBentoToolCard(
                                            tool = tool,
                                            searchQuery = searchQuery,
                                            isSaved = prefs.favoriteToolIds.contains(tool.id),
                                            isDark = isDark,
                                            palette = palette,
                                            onClick = { onOpenTool(tool) },
                                            onToggleSave = { onToggleFavorite(tool.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (rowTools.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredCatalog.isNotEmpty()) {
                    item(key = "home_browse_all_tools_footer") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fasynqBouncyLaunch(targetScale = 0.97f)
                                .clip(StudioGrid.ShapeBentoTile)
                                .clickable(onClick = onOpenToolsHub)
                                .testTag("home_browse_all_tools_footer_btn"),
                            shape = StudioGrid.ShapeBentoTile,
                            color = palette.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.primary,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.GridView,
                                            contentDescription = null,
                                            tint = palette.onPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHindi) "सभी टूल्स हब में देखें" else "Browse All Tools in Tools Hub",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isHindi) {
                                            "PDF, इमेज, वायरल, डेव और ऑडियो के सभी टूल्स एक साथ खोलें"
                                        } else {
                                            "Open the full PDF, Image, Viral, Dev & Audio directory"
                                        },
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open All Tools",
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // 8. PRIVACY ASSURANCE & RELEASE NOTES FOOTER CARDS
                if (searchQuery.isBlank()) {
                    item(key = "home_footer_cards") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fasynqPressScale(targetScale = 0.98f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenPrivacyCenter)
                                    .testTag("home_privacy_center_card"),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (isHindi) "प्राइवेसी और सुरक्षा" else "Privacy & Security",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                    Text(
                                        text = if (isHindi) "100% ऑन-डिवाइस फ़ाइल प्रोसेसिंग, शून्य बैकग्राउंड अपलोड।" else "100% on-device file processing with zero background uploads.",
                                        style = AccountType.BodySm,
                                        color = palette.supportingText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fasynqPressScale(targetScale = 0.98f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenWhatsNew)
                                    .testTag("home_whats_new_card"),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "What's New in v${BuildConfig.VERSION_NAME}",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isHindi) "नियो-मिंट UI, कस्टम आर्टवर्क और तेज़ Razorpay चेकआउट।" else "Neo-Mint Editorial UI, bespoke tool artwork & instant Razorpay checkout.",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeHomeDialog) {
        CustomizeHomeWorkspaceDialog(
            selectedToolIds = prefs.customHomeToolIds,
            isDark = isDark,
            palette = palette,
            onToggleTool = onToggleCustomHomeTool,
            onResetDefaults = onResetCustomHomeTools,
            onDismiss = { showCustomizeHomeDialog = false },
        )
    }
}

@Composable
private fun NeoMintAdFreeSubscriptionBanner(
    isAdFreeActive: Boolean,
    headline: String,
    subtext: String,
    isHindi: Boolean,
    palette: SplashAuthPalette,
    onOpenSubscriptionTab: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fasynqBouncyLaunch(targetScale = 0.975f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenSubscriptionTab)
            .testTag("home_editorial_subscription_banner"),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF09131E),
        border = BorderStroke(1.dp, Color(0xFF14B8A6).copy(alpha = 0.45f)),
        shadowElevation = 6.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A1D24),
                            Color(0xFF09131E),
                            Color(0xFF0F2438),
                        ),
                    ),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FasynqProPassVectorIllustration(
                    modifier = Modifier
                        .width(64.dp)
                        .height(48.dp),
                    animated = true,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdFreeActive) "PRO AD-FREE ACTIVE" else "FASYNQ AD-FREE PASS",
                        style = AccountType.LabelSm.copy(fontSize = 10.sp, letterSpacing = 0.7.sp),
                        color = Color(0xFF2DD4BF),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isAdFreeActive) {
                            if (isHindi) "शून्य विज्ञापन • प्राथमिकता बैच क्यू चालू" else "Zero Ads • Priority Batch Queue Enabled"
                        } else {
                            headline.ifBlank { "Go 100% Ad-Free & Earn Referral Rewards" }
                        },
                        style = AccountType.TitleMd,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isAdFreeActive) {
                            if (isHindi) "सक्रिय प्लान, एक्सटेंशन और रेफरल कमाई प्रबंधित करें" else "Manage active plans, queue extensions & referral commissions"
                        } else {
                            subtext.ifBlank { "Instant Razorpay checkout • Extendable validity & recurring rewards" }
                        },
                        style = AccountType.BodySm,
                        color = Color(0xFF9AC8C2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF14B8A6),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isAdFreeActive) (if (isHindi) "प्रबंधित" else "Manage") else (if (isHindi) "प्लान्स" else "Plans"),
                            style = AccountType.LabelMd,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF041A17),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF041A17),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialCompactToolTile(
    tool: ToolDefinition,
    isDark: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }

    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(StudioGrid.ShapeBentoTile)
            .clickable(onClick = onClick),
        shape = StudioGrid.ShapeBentoTile,
        color = palette.surfaceContainerLow,
        border = BorderStroke(1.dp, palette.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolEditorialArtworkBadge(
                tool = tool,
                palette = toolPalette,
                isDark = isDark,
                boxSize = 38.dp,
                iconSize = 18.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.shortName,
                    style = AccountType.LabelMd,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = toolPalette.badgeTag,
                    style = AccountType.LabelSm,
                    color = toolPalette.primaryColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EditorialHorizontalToolCard(
    tool: ToolDefinition,
    badgeText: String,
    isSaved: Boolean,
    isDark: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    testTag: String,
) {
    val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
    val visualSpec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val stagePalette = remember(visualSpec.overlayStyle, visualSpec.useSecondaryAccent, isDark) {
        resolveEditorialStagePalette(
            style = visualSpec.overlayStyle,
            useSecondaryAccent = visualSpec.useSecondaryAccent,
            isDark = isDark,
        )
    }
    val toolIcon = remember(tool.id) { ToolIcons.forTool(tool) }
    val accent = stagePalette.accent

    Surface(
        modifier = Modifier
            .width(206.dp)
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(StudioGrid.ShapeBentoTile)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, if (isSaved) accent.copy(alpha = 0.65f) else palette.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
            ) {
                ToolVisualPreviewStage(
                    spec = visualSpec,
                    icon = toolIcon,
                    contentDescription = tool.name,
                    showTransformPill = true,
                    showCornerIcon = true,
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stagePalette.chromeSurface,
                        border = BorderStroke(1.dp, stagePalette.chromeBorder),
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                    ) {
                        Text(
                            text = badgeText,
                            style = AccountType.LabelSm.copy(fontSize = 9.sp),
                            color = stagePalette.accent,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    IconButton(onClick = onToggleSave) {
                        Surface(
                            shape = CircleShape,
                            color = stagePalette.chromeSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSaved) accent.copy(alpha = 0.85f) else stagePalette.chromeBorder,
                            ),
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Save tool",
                                    tint = if (isSaved) accent else stagePalette.onChromeTint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = tool.name,
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tool.description,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EditorialEmptyHintRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: SplashAuthPalette,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AccountType.LabelLg,
                    color = palette.onSurface,
                )
                Text(
                    text = subtitle,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CustomizeHomeWorkspaceDialog(
    selectedToolIds: List<String>,
    isDark: Boolean,
    palette: SplashAuthPalette,
    onToggleTool: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .testTag("customize_home_workspace_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEO-MINT WORKSPACE",
                            style = AccountType.LabelSm,
                            color = palette.primary,
                        )
                        Text(
                            text = "Customize Pinned Home Tools",
                            style = AccountType.HeadlineMd,
                            color = palette.onSurface,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.onSurface)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select the tools you want pinned to your Home Customizable Workspace (${selectedToolIds.size} selected).",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ToolCatalog.allTools, key = { "custom_pick_${it.id}" }) { tool ->
                        val isSelected = selectedToolIds.contains(tool.id)
                        val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleTool(tool.id) }
                                .testTag("toggle_custom_home_${tool.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) palette.secondaryContainer.copy(alpha = 0.45f) else palette.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) palette.primary else palette.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ToolEditorialArtworkBadge(
                                    tool = tool,
                                    palette = toolPalette,
                                    isDark = isDark,
                                    boxSize = 36.dp,
                                    iconSize = 18.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.name,
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                    Text(
                                        text = tool.description,
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleTool(tool.id) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.primary,
                                        checkmarkColor = palette.onPrimary,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onResetDefaults,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reset_custom_home_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset Defaults",
                            style = AccountType.LabelMd,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("done_custom_home_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Done",
                            style = AccountType.LabelMd,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFilterPill(
    label: String,
    selected: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) palette.primary else palette.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) palette.primary else palette.outlineVariant,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = AccountType.LabelMd,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.onPrimary else palette.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun HomeBentoToolCard(
    tool: ToolDefinition,
    searchQuery: String = "",
    isSaved: Boolean,
    isDark: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
    val visualSpec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val stagePalette = remember(visualSpec.overlayStyle, visualSpec.useSecondaryAccent, isDark) {
        resolveEditorialStagePalette(
            style = visualSpec.overlayStyle,
            useSecondaryAccent = visualSpec.useSecondaryAccent,
            isDark = isDark,
        )
    }
    val toolIcon = remember(tool.id) { ToolIcons.forTool(tool) }
    val accent = stagePalette.accent

    Surface(
        modifier = modifier
            .fasynqBouncyLaunch(targetScale = 0.96f)
            .clip(StudioGrid.ShapeBentoHero)
            .clickable(onClick = onClick)
            .testTag("tool_card_${tool.id}"),
        shape = StudioGrid.ShapeBentoHero,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, if (isSaved) accent.copy(alpha = 0.55f) else palette.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 2.5.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
            ) {
                ToolVisualPreviewStage(
                    spec = visualSpec,
                    icon = toolIcon,
                    contentDescription = tool.name,
                    showTransformPill = true,
                    showCornerIcon = true,
                    modifier = Modifier.fillMaxSize(),
                )

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("save_tool_btn_${tool.id}"),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = stagePalette.chromeSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSaved) accent.copy(alpha = 0.80f) else stagePalette.chromeBorder,
                        ),
                        shadowElevation = if (isDark) 0.dp else 2.dp,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark Tool",
                                tint = if (isSaved) accent else stagePalette.onChromeTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 12.dp),
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) rememberHighlightedSearchText(tool.name, searchQuery) else AnnotatedString(tool.name),
                    style = AccountType.TitleMd.copy(fontSize = 14.5.sp),
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = if (searchQuery.isNotBlank()) rememberHighlightedSearchText(tool.description, searchQuery) else AnnotatedString(tool.description),
                    style = AccountType.BodySm.copy(fontSize = 11.5.sp),
                    color = palette.supportingText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2,
                )

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.55f), thickness = 1.dp)

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = toolPalette.badgeTag,
                        style = AccountType.LabelSm.copy(fontSize = 10.sp),
                        color = if (isDark) toolPalette.secondaryColor else accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Open",
                            style = AccountType.LabelMd.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = if (isDark) toolPalette.secondaryColor else accent,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    palette: SplashAuthPalette,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = eyebrow,
                style = AccountType.LabelSm.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                color = palette.primary,
            )
            Text(
                text = title,
                style = AccountType.TitleLg,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = AccountType.BodySm.copy(fontSize = 12.sp),
                color = palette.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = CircleShape,
                color = palette.secondaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fasynqBouncyLaunch(targetScale = 0.94f),
            ) {
                Text(
                    text = actionLabel,
                    style = AccountType.LabelMd.copy(fontSize = 11.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeQuickSlotTile(
    tool: ToolDefinition,
    usageCount: Int,
    isDark: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
) {
    val toolPalette = remember(tool.id) { ToolIcons.paletteForTool(tool) }
    val accent = if (isDark) toolPalette.secondaryColor else toolPalette.primaryColor

    Surface(
        modifier = Modifier
            .width(122.dp)
            .heightIn(min = 108.dp)
            .fasynqBouncyLaunch(targetScale = 0.94f)
            .clip(StudioGrid.ShapeBentoTile)
            .clickable(onClick = onClick)
            .testTag("home_quick_slot_${tool.id}"),
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(horizontal = 11.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolEditorialArtworkBadge(
                    tool = tool,
                    palette = toolPalette,
                    isDark = isDark,
                    boxSize = 38.dp,
                    iconSize = 19.dp,
                )
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = if (usageCount > 0) "${usageCount}×" else toolPalette.badgeTag,
                        style = AccountType.LabelSm.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = tool.shortName,
                style = AccountType.LabelMd.copy(fontSize = 12.sp, lineHeight = 16.sp),
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2,
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    Surface(
        modifier = modifier
            .heightIn(min = 82.dp)
            .fasynqBouncyLaunch(targetScale = 0.93f)
            .clip(StudioGrid.ShapeBentoTile)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = StudioGrid.ShapeBentoTile,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = accentColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = AccountType.LabelMd.copy(fontSize = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                color = palette.onSurface,
            )
        }
    }
}

@Composable
private fun DedicatedCategoryBannerCard(
    title: String,
    subtitle: String,
    toolCount: String,
    icon: ImageVector,
    accentColor: Color,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    Surface(
        modifier = modifier
            .fasynqBouncyLaunch(targetScale = 0.96f)
            .clip(StudioGrid.ShapeBentoHero)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = StudioGrid.ShapeBentoHero,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.30f else 0.20f)),
        shadowElevation = if (isDark) 0.dp else 2.5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.12f else 0.06f),
                            palette.cardSurface,
                        ),
                    ),
                )
                .padding(15.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = AccountType.TitleMd,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = AccountType.BodySm,
                color = palette.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.12f),
            ) {
                Text(
                    text = toolCount,
                    style = AccountType.LabelSm.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
