package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.GoogleSignInButton
import com.example.core.signOut
import com.example.data.account.SupportTicket
import com.example.data.account.UserAccount
import com.example.data.billing.AppLegalPage
import com.example.data.billing.AppNotification
import com.example.data.billing.BillingConfig
import com.example.data.billing.FasynqCommerceRepository
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.data.billing.WithdrawalRequest
import com.example.data.local.OfflineActivityQueueRepository
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ToolDefinition
import com.example.data.referral.ReferralStreakEngine
import com.example.data.registry.ToolCatalog
import com.example.engine.FileExportHelper
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.components.LiveLegalPageDialog
import com.example.ui.components.NotificationsInboxDialog
import com.example.ui.components.WithdrawalRequestDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.heightIn
import com.example.ui.theme.AfacadFluxFamily
import com.example.ui.theme.BitterFamily
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.fasynqPressScale
import com.example.ui.theme.rememberReducedMotion
import com.example.viewmodel.PaymentAttemptFeedback
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private enum class AccountHubTab(
    val titleEn: String,
    val titleHi: String,
    val icon: ImageVector,
) {
    THEME_DEFAULTS("Prefs", "सेटिंग्स", Icons.Rounded.Palette),
    WALLET_PAYOUT("Wallet", "वॉलेट", Icons.Rounded.AccountBalanceWallet),
    SUPPORT_ID("Support", "सहायता", Icons.Rounded.SupportAgent),
    LIBRARY("Saved", "सेव", Icons.Rounded.Bookmark),
    STORAGE_SYNC("Storage", "स्टोरेज", Icons.Rounded.Storage),
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun AccountScreen(
    firebaseUser: FirebaseUser?,
    userAccount: UserAccount?,
    tickets: List<SupportTicket>,
    prefs: AppLocalPreferences,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onSignedIn: () -> Unit,
    onSignedOut: () -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onUpdateTheme: (String) -> Unit,
    onUpdateColorTheme: (String) -> Unit = {},
    onUpdateDefaultSaveLocation: (String) -> Unit = {},
    onUpdateLanguage: (String) -> Unit,
    onUpdateHaptic: (Boolean) -> Unit,
    onUpdateSound: (Boolean) -> Unit = {},
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateDefaultPdfQuality: (String) -> Unit,
    onUpdateDefaultImageFormat: (String) -> Unit,
    onOpenTool: (ToolDefinition) -> Unit = {},
    onRemoveSavedTool: (String) -> Unit = {},
    onOpenSearchQuery: (String) -> Unit = {},
    onOpenPrivacyCenter: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    onOpenVisitorGuide: () -> Unit = {},
    onClearLocalHistory: () -> Unit,
    onSubmitSupportTicket: (category: String, subject: String, message: String, onDone: () -> Unit) -> Unit,
    onDeleteAccountData: (onDone: () -> Unit) -> Unit,
    billingConfig: BillingConfig = BillingConfig(),
    subscriptions: List<SubscriptionRecord> = emptyList(),
    referrals: List<ReferralRecord> = emptyList(),
    withdrawals: List<WithdrawalRequest> = emptyList(),
    notifications: List<AppNotification> = emptyList(),
    appPages: Map<String, AppLegalPage> = FasynqCommerceRepository.DEFAULT_LEGAL_PAGES,
    lastPaymentAttempt: PaymentAttemptFeedback? = null,
    isPaymentInProgress: Boolean = false,
    inFlightSubscriptionId: String? = null,
    onPurchasePlan: (SubscriptionPlan) -> Unit = {},
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    onApplyReferralCode: (String) -> Unit = {},
    onSubmitWithdrawal: (String, Double, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soundManager = LocalSoundEffectManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isHindi = prefs.language == "HI"
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current
    val reducedMotion = rememberReducedMotion()

    var selectedHubTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedHubTab = AccountHubTab.entries[selectedHubTabIndex.coerceIn(0, AccountHubTab.entries.lastIndex)]

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showAccountWithdrawDialog by remember { mutableStateOf(false) }
    var accountReportPendingSub by remember { mutableStateOf<SubscriptionRecord?>(null) }
    var activeLegalPageKey by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var authErrorMsg by remember { mutableStateOf<String?>(null) }
    var cacheBytes by remember { mutableStateOf(FileExportHelper.getTempCacheSizeBytes(context)) }
    var localBanner by remember { mutableStateOf<String?>(null) }

    val savedTools = remember(prefs.favoriteToolIds) {
        prefs.favoriteToolIds.mapNotNull { ToolCatalog.getById(it) }.sortedBy { it.name }
    }
    val recentTools = remember(prefs.recentToolIds) {
        prefs.recentToolIds.mapNotNull { ToolCatalog.getById(it) }.take(8)
    }
    val pendingActivityQueue by remember(context) {
        OfflineActivityQueueRepository.observePendingQueue(context)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val activitySyncStatus by OfflineActivityQueueRepository.syncStatus.collectAsStateWithLifecycle()

    val displayName = userAccount?.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "Offline Local User"
    val email = userAccount?.email?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.email
        ?: "No cloud account linked"
    val activeColorTheme = AppColorTheme.fromId(prefs.colorTheme)

    val planLabel = userAccount?.planTier?.takeIf { it.isNotBlank() }
        ?: if (firebaseUser != null) "FREE" else "LOCAL"
    val fsqLabel = userAccount?.fsqId?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.uid?.take(10)?.uppercase()
        ?: "OFFLINE"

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
                .testTag("account_screen_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Shared Account Header (Personal Fasynq Logo + "Account" + Plan Pill + ID)
            item(key = "account_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fasynqCardEntrance(delayMillis = 0),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fasynq_logo),
                                contentDescription = "Fasynq logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .testTag("everytool_brand_logo"),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        Text(
                            text = if (isHindi) "अकाउंट" else "Account",
                            style = TextStyle(
                                fontFamily = BitterFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                                letterSpacing = (-0.15).sp,
                            ),
                            color = palette.onSurface,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Text(
                                text = planLabel.uppercase(),
                                style = AccountType.LabelSm,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Text(
                            text = fsqLabel,
                            style = AccountType.LabelSm,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            item(key = "status_banner") {
                AnimatedVisibility(
                    visible = !statusMessage.isNullOrBlank() || !localBanner.isNullOrBlank(),
                    enter = if (reducedMotion) fadeIn(tween(0)) else expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = if (reducedMotion) fadeOut(tween(0)) else shrinkVertically(tween(160)) + fadeOut(tween(160)),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.secondaryContainer,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = statusMessage ?: localBanner.orEmpty(),
                                style = AccountType.BodySm,
                                color = palette.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    onClearStatusMessage()
                                    localBanner = null
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "OK",
                                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Streamlined Profile Card + 4-Stat Summary Strip
            item(key = "profile_card") {
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.fasynqCardEntrance(delayMillis = 45),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(48.dp),
                                    shape = CircleShape,
                                    color = palette.secondaryContainer,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val initials = displayName.trim().split(" ").take(2)
                                            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                            .joinToString("").ifEmpty { "FQ" }
                                        Text(
                                            text = initials,
                                            style = AccountType.TitleMd,
                                            color = palette.onSecondaryContainer,
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = AccountType.TitleMd,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        val isProMember = userAccount?.isAdFree == true ||
                                            subscriptions.any { it.status.uppercase() in setOf("ACTIVE", "GRANTED") }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isProMember) palette.primary else palette.secondaryContainer,
                                        ) {
                                            Text(
                                                text = if (isProMember) "PRO" else planLabel.uppercase(),
                                                style = AccountType.LabelSm,
                                                color = if (isProMember) palette.onPrimary else palette.onSecondaryContainer,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = email,
                                        style = AccountType.BodySm,
                                        color = palette.supportingText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (firebaseUser != null) {
                                IconButton(
                                    onClick = { showEditNameDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("edit_profile_btn"),
                                ) {
                                    Surface(
                                        modifier = Modifier.size(36.dp),
                                        shape = CircleShape,
                                        color = palette.surfaceContainerLow,
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit profile",
                                                tint = palette.onSurface,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4-Stat Summary Strip (Saved | Recent | Inbox | Wallet) with smooth counters
                        val animSavedCount by animateIntAsState(
                            targetValue = savedTools.size,
                            animationSpec = if (reducedMotion) tween(0) else tween(360, easing = FasynqMotion.EaseOut),
                            label = "stat_saved_count",
                        )
                        val animRecentCount by animateIntAsState(
                            targetValue = recentTools.size,
                            animationSpec = if (reducedMotion) tween(0) else tween(360, easing = FasynqMotion.EaseOut),
                            label = "stat_recent_count",
                        )
                        val animInboxCount by animateIntAsState(
                            targetValue = notifications.size,
                            animationSpec = if (reducedMotion) tween(0) else tween(360, easing = FasynqMotion.EaseOut),
                            label = "stat_inbox_count",
                        )
                        val animWalletInr by animateFloatAsState(
                            targetValue = (userAccount?.walletAvailableInr ?: 0.0).toFloat(),
                            animationSpec = if (reducedMotion) tween(0) else tween(420, easing = FasynqMotion.EaseOut),
                            label = "stat_wallet_inr",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surfaceContainerLow),
                        ) {
                            ProfileStatCell(
                                value = "$animSavedCount",
                                label = if (isHindi) "सेव" else "Saved",
                                valueColor = palette.primary,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedHubTabIndex = AccountHubTab.LIBRARY.ordinal },
                            )
                            StatVerticalDivider(palette.outlineVariant)
                            ProfileStatCell(
                                value = "$animRecentCount",
                                label = if (isHindi) "हालिया" else "Recent",
                                valueColor = palette.onSurface,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedHubTabIndex = AccountHubTab.LIBRARY.ordinal },
                            )
                            StatVerticalDivider(palette.outlineVariant)
                            ProfileStatCell(
                                value = "$animInboxCount",
                                label = if (isHindi) "इनबॉक्स" else "Inbox",
                                valueColor = palette.onSurface,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("notifications_inbox_card")
                                    .clickable {
                                        soundManager.playClick()
                                        showNotificationsDialog = true
                                    },
                            )
                            StatVerticalDivider(palette.outlineVariant)
                            ProfileStatCell(
                                value = SubscriptionBillingEngine.formatInr(animWalletInr.toDouble()),
                                label = if (isHindi) "वॉलेट" else "Wallet",
                                valueColor = palette.primary,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedHubTabIndex = AccountHubTab.WALLET_PAYOUT.ordinal },
                            )
                        }

                        if (firebaseUser == null) {
                            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!authErrorMsg.isNullOrBlank()) {
                                    Text(
                                        text = authErrorMsg!!,
                                        style = AccountType.BodySm,
                                        color = palette.onErrorContainer,
                                    )
                                }
                                GoogleSignInButton(
                                    onAuthSuccess = {
                                        authErrorMsg = null
                                        onSignedIn()
                                    },
                                    onAuthError = { authErrorMsg = it },
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = AccountType.LabelLg,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Unified 5-Tab Account Switcher (Prefs | Wallet | Support | Saved | Storage)
            item(key = "account_hub_tabs") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_hub_tabs"),
                    shape = StudioGrid.ShapeBentoTile,
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    val hubTabs = AccountHubTab.entries
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                    ) {
                        val gap = 4.dp
                        val slotWidth = ((maxWidth - gap * (hubTabs.size - 1)) / hubTabs.size).coerceAtLeast(0.dp)
                        val pillOffset by animateDpAsState(
                            targetValue = (slotWidth + gap) * selectedHubTabIndex.coerceIn(0, hubTabs.lastIndex),
                            animationSpec = if (reducedMotion) {
                                tween(0)
                            } else {
                                spring(dampingRatio = 0.76f, stiffness = 210f)
                            },
                            label = "account_hub_pill_offset",
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = pillOffset)
                                .width(slotWidth)
                                .height(54.dp)
                                .background(palette.primary, RoundedCornerShape(12.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            hubTabs.forEachIndexed { index, tab ->
                                val isSelected = selectedHubTabIndex == index
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.94f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            soundManager.playSoftTick()
                                            selectedHubTabIndex = index
                                        }
                                        .testTag("account_hub_tab_${tab.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                            tint = if (isSelected) palette.onPrimary else palette.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (isHindi) tab.titleHi else tab.titleEn,
                                            style = AccountType.BodySm.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (isSelected) palette.onPrimary else palette.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Active Tab Content Panel with subtle transition
            item(key = "account_hub_active_panel_container") {
                val reduceMotion = rememberReducedMotion()
                AnimatedContent(
                    targetState = selectedHubTab,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 16 * dir }) togetherWith
                                (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { -it / 18 * dir })
                        }
                    },
                    label = "account_subtab_transition",
                ) { activeHubTab ->
                when (activeHubTab) {
                    AccountHubTab.THEME_DEFAULTS -> AccountPrefsTabPanel(
                        palette = palette,
                        isHindi = isHindi,
                        prefs = prefs,
                        activeColorTheme = activeColorTheme,
                        onUpdateTheme = onUpdateTheme,
                        onUpdateColorTheme = onUpdateColorTheme,
                        onUpdateLanguage = onUpdateLanguage,
                        onUpdateDefaultSaveLocation = onUpdateDefaultSaveLocation,
                        onUpdateDefaultPdfQuality = onUpdateDefaultPdfQuality,
                        onUpdateDefaultImageFormat = onUpdateDefaultImageFormat,
                        onUpdateSound = onUpdateSound,
                        onUpdateHaptic = onUpdateHaptic,
                        onUpdateNotifications = onUpdateNotifications,
                        onPlayClick = { soundManager.playClick() },
                        onShowBanner = { localBanner = it },
                    )

                    AccountHubTab.WALLET_PAYOUT -> AccountWalletTabPanel(
                        palette = palette,
                        isHindi = isHindi,
                        firebaseUser = firebaseUser,
                        userAccount = userAccount,
                        billingConfig = billingConfig,
                        referrals = referrals,
                        withdrawals = withdrawals,
                        context = context,
                        onOpenWithdrawDialog = { showAccountWithdrawDialog = true },
                        onShowBanner = { localBanner = it },
                    )

                    AccountHubTab.SUPPORT_ID -> AccountSupportTabPanel(
                        palette = palette,
                        isHindi = isHindi,
                        firebaseUser = firebaseUser,
                        userAccount = userAccount,
                        email = email,
                        subscriptions = subscriptions,
                        inFlightSubscriptionId = inFlightSubscriptionId,
                        notifications = notifications,
                        tickets = tickets,
                        appPages = appPages,
                        authErrorMsg = authErrorMsg,
                        onSetAuthError = { authErrorMsg = it },
                        onSignedIn = onSignedIn,
                        onSignOutClick = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        },
                        onDeleteDataClick = { showDeleteConfirm = true },
                        onCopySubId = { copiedId ->
                            copyAccountClipboardText(context, "Subscription ID", copiedId)
                            localBanner = "Copied Billing ID: $copiedId"
                        },
                        onReportPendingSub = { target -> accountReportPendingSub = target },
                        onOpenNotifications = {
                            soundManager.playClick()
                            showNotificationsDialog = true
                        },
                        onOpenSupportDialog = {
                            soundManager.playClick()
                            showSupportDialog = true
                        },
                        onOpenPrivacyCenter = {
                            soundManager.playClick()
                            onOpenPrivacyCenter()
                        },
                        onOpenFaqDialog = {
                            soundManager.playClick()
                            showFaqDialog = true
                        },
                        onOpenVisitorGuide = {
                            soundManager.playClick()
                            onOpenVisitorGuide()
                        },
                        onOpenDiagnostics = {
                            soundManager.playClick()
                            onOpenDiagnostics()
                        },
                        onOpenLegalPage = { pageKey ->
                            soundManager.playClick()
                            activeLegalPageKey = pageKey
                        },
                    )

                    AccountHubTab.LIBRARY -> AccountSavedTabPanel(
                        palette = palette,
                        isHindi = isHindi,
                        savedTools = savedTools,
                        recentTools = recentTools,
                        recentSearches = prefs.recentSearches,
                        onOpenTool = { tool ->
                            soundManager.playClick()
                            onOpenTool(tool)
                        },
                        onRemoveSavedTool = { id ->
                            soundManager.playSoftTick()
                            onRemoveSavedTool(id)
                        },
                        onOpenSearchQuery = { term ->
                            soundManager.playSoftTick()
                            onOpenSearchQuery(term)
                        },
                        onClearHistory = {
                            soundManager.playClick()
                            onClearLocalHistory()
                            localBanner = "Cleared recent tools and search history."
                        },
                    )

                    AccountHubTab.STORAGE_SYNC -> AccountStorageTabPanel(
                        palette = palette,
                        isHindi = isHindi,
                        cacheBytes = cacheBytes,
                        recentCount = prefs.recentToolIds.size,
                        pendingActivityQueue = pendingActivityQueue,
                        activitySyncStatus = activitySyncStatus,
                        onClearCache = {
                            soundManager.playClick()
                            val freed = FileExportHelper.cleanupTempFiles(context)
                            cacheBytes = FileExportHelper.getTempCacheSizeBytes(context)
                            localBanner = "Cleared ${FileExportHelper.formatFileSize(freed)} of temp cache."
                        },
                        onClearHistory = {
                            soundManager.playClick()
                            onClearLocalHistory()
                            localBanner = "Cleared local recent tool & search history."
                        },
                        onOpenDiagnostics = onOpenDiagnostics,
                        onSyncQueueNow = {
                            soundManager.playClick()
                            scope.launch {
                                val count = OfflineActivityQueueRepository.flushPendingEvents(triggerReason = "manual_button")
                                localBanner = if (count > 0) {
                                    "Synchronized $count queued activity event(s) to Firestore."
                                } else if (!activitySyncStatus.isOnline) {
                                    "Device is offline. ${pendingActivityQueue.size} event(s) safely stored in Room queue."
                                } else if (firebaseUser == null) {
                                    "Sign in with Google to synchronize ${pendingActivityQueue.size} queued event(s) to cloud."
                                } else {
                                    "All activity events are up to date."
                                }
                            }
                        },
                        onClearQueue = {
                            soundManager.playClick()
                            scope.launch {
                                OfflineActivityQueueRepository.clearLocalQueue()
                                localBanner = "Cleared local offline activity queue."
                            }
                        },
                    )
                }
                }
            }
        }
        }
    }

    if (showNotificationsDialog) {
        NotificationsInboxDialog(
            notifications = notifications,
            onDismiss = { showNotificationsDialog = false },
        )
    }

    val openLegalKey = activeLegalPageKey
    if (openLegalKey != null) {
        val page = appPages[openLegalKey]
            ?: FasynqCommerceRepository.DEFAULT_LEGAL_PAGES[openLegalKey]
        if (page != null) {
            LiveLegalPageDialog(
                page = page,
                onDismiss = { activeLegalPageKey = null },
            )
        }
    }

    if (showEditNameDialog) {
        var nameDraft by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = palette.cardSurface,
            title = { Text("Edit Display Name", color = palette.onSurface) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 60) nameDraft = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateDisplayName(nameDraft)
                        showEditNameDialog = false
                    },
                ) { Text("Save", color = palette.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showSupportDialog) {
        var category by remember { mutableStateOf("FEEDBACK") }
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = palette.cardSurface,
            title = { Text("Report a Problem / Feedback", color = palette.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    Text(
                        if (firebaseUser != null) "Submit directly to Fasynq Support (zero private documents attached)."
                        else "Please sign in with Google in Account to submit a support ticket.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        listOf("BUG" to "Bug", "FEEDBACK" to "Feedback", "TOOL_REQUEST" to "Tool").forEach { (id, lbl) ->
                            FilterChip(
                                selected = category == id,
                                onClick = { category = id },
                                label = { Text(lbl) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { if (it.length <= 120) subject = it },
                        label = { Text("Subject (min 3 chars)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { if (it.length <= 1000) message = it },
                        label = { Text("Details (min 5 chars)") },
                        minLines = 3,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = firebaseUser != null && subject.trim().length >= 3 && message.trim().length >= 5,
                    onClick = {
                        onSubmitSupportTicket(category, subject, message) {
                            showSupportDialog = false
                        }
                    },
                ) { Text("Submit", color = palette.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            containerColor = palette.cardSurface,
            title = { Text("Frequently Asked Questions", color = palette.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    Text("Q: Are my PDFs or images uploaded to Minesaf.in servers?", style = MaterialTheme.typography.titleSmall)
                    Text("No. All core PDF tools and BG Remover process directly on your Android device.", style = MaterialTheme.typography.bodySmall)
                    Text("Q: Do local tools work offline?", style = MaterialTheme.typography.titleSmall)
                    Text("Yes! Converters, Editors, Page Management, Compression, AES Security, Reader, and BG Remover work offline.", style = MaterialTheme.typography.bodySmall)
                    Text("Q: How do AI PDF Tools work?", style = MaterialTheme.typography.titleSmall)
                    Text("AI PDF Tools clearly display an Online AI Processing badge and ask your explicit permission before sending rendered pages to Gemini.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showFaqDialog = false }) { Text("Got It", color = palette.primary) } },
        )
    }

    if (showAboutDialog) {
        AboutUsDialog(
            versionName = BuildConfig.VERSION_NAME,
            onDismiss = { showAboutDialog = false },
        )
    }

    if (showContactDialog) {
        ContactUsDialog(
            onOpenSupportTicket = { showSupportDialog = true },
            onDismiss = { showContactDialog = false },
        )
    }

    if (showTermsDialog) {
        TermsAndConditionsDialog(
            onDismiss = { showTermsDialog = false },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.cardSurface,
            title = { Text("Delete Account Data?", color = palette.onSurface) },
            text = {
                Text("This permanently deletes your synced Fasynq account profile and support tickets from our server and signs you out. Local files saved in Downloads/Pictures remain untouched.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData {
                            signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                        }
                    },
                ) { Text("Delete & Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showAccountWithdrawDialog) {
        val availableBalanceInr = userAccount?.walletAvailableInr ?: 0.0
        val joinedMs = (userAccount?.referralJoinedAtMs?.takeIf { it > 0L })
            ?: (userAccount?.createdAt?.toDate()?.time ?: 0L)
        val daysRemainingEligibility = ReferralStreakEngine.daysRemainingForWithdrawalEligibility(
            accountCreatedAtMs = joinedMs,
            minUsageDays = billingConfig.minUsageDaysForWithdrawal,
        )
        WithdrawalRequestDialog(
            availableBalanceInr = availableBalanceInr,
            daysRemainingEligibility = daysRemainingEligibility,
            config = billingConfig,
            onDismiss = { showAccountWithdrawDialog = false },
            onSubmit = { method, amountInr, voucherBrand, upiId, bankAcc, bankIfsc, holderName ->
                onSubmitWithdrawal(
                    method,
                    amountInr,
                    voucherBrand,
                    upiId,
                    bankAcc,
                    bankIfsc,
                    holderName,
                ) {
                    showAccountWithdrawDialog = false
                    localBanner = "Withdrawal request submitted! Amount deducted from wallet."
                }
            },
        )
    }

    val pendingReportTarget = accountReportPendingSub
    if (pendingReportTarget != null) {
        AlertDialog(
            onDismissRequest = { accountReportPendingSub = null },
            containerColor = palette.cardSurface,
            title = { Text("Report Pending Subscription", color = palette.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                    Text(
                        text = "If your payment was deducted and your subscription is still Pending, our Minesaf.in billing desk can verify and activate it manually.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "Tap Continue to open your email app pre-filled with:\n" +
                            "• Subscription ID: ${pendingReportTarget.subscriptionId}\n" +
                            "• User ID: ${userAccount?.fsqId?.ifBlank { userAccount.userId } ?: pendingReportTarget.userId}\n" +
                            "• User Email: ${userAccount?.email?.ifBlank { pendingReportTarget.userEmail } ?: email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "Important: Please attach your bank or UPI payment screenshot in the email before sending.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RazorpayCheckoutHelper.launchPendingIssueEmail(
                            context = context,
                            supportEmail = billingConfig.supportEmail,
                            subscriptionId = pendingReportTarget.subscriptionId,
                            fsqId = userAccount?.fsqId.orEmpty(),
                            userUid = userAccount?.userId ?: pendingReportTarget.userId,
                            userEmail = userAccount?.email?.ifBlank { pendingReportTarget.userEmail } ?: email,
                            planName = pendingReportTarget.planName,
                            totalPayableInr = pendingReportTarget.totalPayableInr,
                        )
                        accountReportPendingSub = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    modifier = Modifier.testTag("account_confirm_report_pending_email"),
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountReportPendingSub = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ProfileStatCell(
    value: String,
    label: String,
    valueColor: Color,
    palette: SplashAuthPalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = AccountType.TitleMd,
            color = valueColor,
            maxLines = 1,
        )
        Text(
            text = label,
            style = AccountType.BodySm,
            color = palette.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatVerticalDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(52.dp)
            .background(color),
    )
}
