package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ContactSupport
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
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
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.data.billing.WithdrawalRequest
import com.example.data.model.AppLocalPreferences
import com.example.data.model.SaveLocationOption
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolWorkspace
import com.example.data.registry.ToolCatalog
import com.example.engine.FileExportHelper
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.components.BuildArtifactsDashboardCard
import com.example.ui.components.EveryToolBrandLogo
import com.example.ui.components.FasynqAdaptiveBannerSlot
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.LiveLegalPageDialog
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.NotificationsInboxDialog
import com.example.ui.components.ReferralRewardsSection
import com.example.ui.components.SubscriptionHubSection
import com.example.ui.components.ToolIcons
import com.example.ui.components.ToolPrivacyChip
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.PaymentAttemptFeedback
import com.google.firebase.auth.FirebaseUser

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
    onPurchasePlan: (SubscriptionPlan) -> Unit = {},
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    onApplyReferralCode: (String) -> Unit = {},
    onSubmitWithdrawal: (String, Double, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soundManager = LocalSoundEffectManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isHindi = prefs.language == "HI"

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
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

    val displayName = userAccount?.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "Offline Local User"
    val email = userAccount?.email?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.email
        ?: "No cloud account linked"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("account_screen_list"),
        contentPadding = PaddingValues(
            horizontal = StudioGrid.ScreenHorizontal,
            vertical = StudioGrid.ScreenVertical,
        ),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
    ) {
        item(key = "account_header") {
            GlassmorphicTopBar(
                title = if (isHindi) "अकाउंट और सेटिंग्स" else "Account & Settings",
                subtitle = "Profile · Theme · Defaults · Privacy · Support",
                subtitleAccentColor = true,
                leadingIcon = Icons.Rounded.VerifiedUser,
                leadingIconContentDescription = "Account and Settings",
            )
        }

        if (!statusMessage.isNullOrBlank() || !localBanner.isNullOrBlank()) {
            item(key = "status_banner") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusMessage ?: localBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                onClearStatusMessage()
                                localBanner = null
                            },
                        ) { Text("OK") }
                    }
                }
            }
        }

        // 6.1 User Profile & 6.2 Account Management
        item(key = "profile_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = StudioGrid.ShapeLg,
                contentPadding = PaddingValues(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
            ) {
                Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.floatingCapsuleBorder(),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(StudioGlass.heroDualAccentBrush()),
                                contentAlignment = Alignment.Center,
                            ) {
                                val initials = displayName.trim().split(" ").take(2)
                                    .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                    .joinToString("").ifEmpty { "FQ" }
                                Text(initials, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                        ) {
                            Text(displayName, style = MaterialTheme.typography.titleLarge)
                            Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (firebaseUser != null) {
                                val fsqLabel = userAccount?.fsqId?.takeIf { it.isNotBlank() }
                                    ?: firebaseUser.uid.take(12)
                                Text(
                                    text = "ID: $fsqLabel · Verified Google Account",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (userAccount?.isBlocked == true) {
                                Text(
                                    text = "Account Restricted by Admin · Contact ${billingConfig.supportEmail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        if (firebaseUser != null) {
                            IconButton(
                                onClick = { showEditNameDialog = true },
                                modifier = Modifier
                                    .size(StudioGrid.TouchTarget)
                                    .testTag("edit_profile_btn"),
                            ) {
                                LuminousGlassIconBadge(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit profile",
                                    boxSize = StudioGrid.IconBoxSm,
                                    iconSize = 16.dp,
                                    shape = CircleShape,
                                    active = false,
                                )
                            }
                        }
                    }

                    if (firebaseUser == null) {
                        if (!authErrorMsg.isNullOrBlank()) {
                            Text(authErrorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        GoogleSignInButton(
                            onAuthSuccess = {
                                authErrorMsg = null
                                onSignedIn()
                            },
                            onAuthError = { authErrorMsg = it },
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(StudioGrid.TouchTarget)
                                    .testTag("sign_out_btn"),
                                shape = StudioGrid.ShapeSm,
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(StudioGrid.Space8))
                                Text("Sign Out")
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(StudioGrid.TouchTarget),
                                shape = StudioGrid.ShapeSm,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) {
                                Icon(Icons.Rounded.DeleteForever, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(StudioGrid.Space8))
                                Text("Delete Data")
                            }
                        }
                    }
            }
        }

        // Dedicated Saved Tools Section (with Bookmarks icon, Open & Remove controls)
        item(key = "saved_tools_section") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_saved_tools_section"),
                shape = StudioGrid.ShapeLg,
                highlighted = savedTools.isNotEmpty(),
                contentPadding = PaddingValues(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            LuminousGlassIconBadge(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = "Saved tools",
                                boxSize = StudioGrid.IconBoxSm,
                                iconSize = 18.dp,
                                shape = StudioGrid.ShapeXs,
                                active = true,
                            )
                            Column {
                                Text(
                                    text = if (isHindi) "सेव किए गए टूल्स" else "Saved Tools",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Quick access to your pinned PDF & Image tools",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = savedTools.isNotEmpty()),
                        ) {
                            Text(
                                text = "${savedTools.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
                            )
                        }
                    }

                    if (savedTools.isEmpty()) {
                        Text(
                            text = "No saved tools yet. Tap the bookmark icon on any PDF or Image tool to pin it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                            savedTools.forEachIndexed { idx, tool ->
                                val isImg = tool.workspace == ToolWorkspace.IMAGE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(StudioGrid.ShapeSm)
                                        .clickable {
                                            soundManager.playClick()
                                            onOpenTool(tool)
                                        }
                                        .padding(vertical = StudioGrid.Space4)
                                        .testTag("saved_tool_item_${tool.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                                ) {
                                    LuminousGlassIconBadge(
                                        imageVector = ToolIcons.forTool(tool),
                                        contentDescription = tool.name,
                                        boxSize = StudioGrid.IconBoxMd,
                                        iconSize = 20.dp,
                                        shape = StudioGrid.ShapeXs,
                                        active = true,
                                        useSecondaryAccent = isImg,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                                    ) {
                                        Text(
                                            text = tool.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        ToolPrivacyChip(privacy = tool.privacy, isHindi = isHindi)
                                    }
                                    IconButton(
                                        onClick = {
                                            soundManager.playSoftTick()
                                            onRemoveSavedTool(tool.id)
                                        },
                                        modifier = Modifier
                                            .size(StudioGrid.TouchTarget)
                                            .testTag("remove_saved_tool_${tool.id}"),
                                    ) {
                                        LuminousVectorIcon(
                                            imageVector = Icons.Rounded.BookmarkRemove,
                                            contentDescription = "Remove ${tool.name} from Saved Tools",
                                            size = 20.dp,
                                            active = false,
                                        )
                                    }
                                }
                                if (idx < savedTools.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
            }
        }

        // Dedicated Recent Section (Recently Used Tools + Recent Searches with Open & Clear)
        item(key = "recent_activity_section") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_recent_section"),
                shape = StudioGrid.ShapeLg,
                contentPadding = PaddingValues(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            LuminousGlassIconBadge(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Recent history",
                                boxSize = StudioGrid.IconBoxSm,
                                iconSize = 18.dp,
                                shape = StudioGrid.ShapeXs,
                                active = true,
                                useSecondaryAccent = true,
                            )
                            Text(
                                text = if (isHindi) "हाल की गतिविधि" else "Recent",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (recentTools.isNotEmpty() || prefs.recentSearches.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    soundManager.playClick()
                                    onClearLocalHistory()
                                    localBanner = "Cleared recent tools and search history."
                                },
                                modifier = Modifier
                                    .heightIn(min = StudioGrid.MinTapTarget)
                                    .testTag("account_clear_recent_btn"),
                            ) {
                                Text("Clear History")
                            }
                        }
                    }

                    if (recentTools.isEmpty() && prefs.recentSearches.isEmpty()) {
                        Text(
                            text = "No recent tools or searches yet. Opened tools and searches appear here locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        if (recentTools.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                items(recentTools, key = { "acc_rec_${it.id}" }) { tool ->
                                    AssistChip(
                                        onClick = {
                                            soundManager.playClick()
                                            onOpenTool(tool)
                                        },
                                        modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                                        leadingIcon = {
                                            Icon(
                                                imageVector = ToolIcons.forTool(tool),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text(tool.shortName, maxLines = 1) },
                                        shape = StudioGrid.ShapeSm,
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        ),
                                    )
                                }
                            }
                        }
                        if (prefs.recentSearches.isNotEmpty()) {
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                                items(prefs.recentSearches.take(6), key = { "acc_srch_$it" }) { term ->
                                    AssistChip(
                                        onClick = {
                                            soundManager.playSoftTick()
                                            onOpenSearchQuery(term)
                                        },
                                        modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text(term, maxLines = 1) },
                                        shape = StudioGrid.ShapeSm,
                                    )
                                }
                            }
                        }
                    }
            }
        }

        // 6.7 Subscriptions, Razorpay Billing, Live Countdown & Queue
        item(key = "plan_card") {
            SubscriptionHubSection(
                userAccount = userAccount,
                billingConfig = billingConfig,
                subscriptions = subscriptions,
                isSignedIn = firebaseUser != null,
                lastPaymentAttempt = lastPaymentAttempt,
                onPurchasePlan = onPurchasePlan,
                onRetryPayment = onRetryPayment,
                onDismissPaymentFeedback = onDismissPaymentFeedback,
            )
        }

        // 6.8 Referral Program, 5-Day Streak, Rewards Wallet & Gift Voucher / Bank-UPI Withdrawals
        item(key = "referral_rewards_section") {
            ReferralRewardsSection(
                userAccount = userAccount,
                billingConfig = billingConfig,
                referrals = referrals,
                withdrawals = withdrawals,
                isSignedIn = firebaseUser != null,
                onApplyReferralCode = onApplyReferralCode,
                onSubmitWithdrawal = onSubmitWithdrawal,
                onLocalFeedback = { localBanner = it },
            )
        }

        item(key = "account_banner_ad") {
            FasynqAdaptiveBannerSlot(placementTag = "account_mid")
        }

        // 6.9 Live Notifications Inbox
        item(key = "notifications_inbox_card") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notifications_inbox_card"),
                shape = StudioGrid.ShapeLg,
                contentPadding = PaddingValues(StudioGrid.CardPadding),
            ) {
                SettingActionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications & Announcements",
                    subtitle = if (notifications.isEmpty()) {
                        "No new notifications from Fasynq Admin"
                    } else {
                        "${notifications.size} message(s) · Tap to view inbox"
                    },
                    onClick = {
                        soundManager.playClick()
                        showNotificationsDialog = true
                    },
                )
            }
        }

        // 6.3 Application Settings
        item(key = "app_settings") {
            SettingsSectionCard(title = if (isHindi) "एप्लीकेशन सेटिंग्स" else "Application Settings") {
                val activeSaveLocation = SaveLocationOption.fromId(prefs.defaultSaveLocation)
                SettingChipGroup(
                    icon = Icons.Rounded.Palette,
                    label = "Theme Mode",
                    subtitle = "Persisted locally across restarts via DataStore",
                    options = listOf("DARK" to "Dark", "LIGHT" to "Light", "SYSTEM" to "System"),
                    selected = prefs.themeMode,
                    testTagPrefix = "setting_theme",
                    onSelect = onUpdateTheme,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingChipGroup(
                    icon = Icons.Rounded.Folder,
                    label = stringResource(R.string.settings_save_location_title),
                    subtitle = "Active folder: ${activeSaveLocation.pathPreview}",
                    options = SaveLocationOption.entries.map { it.id to it.label },
                    selected = activeSaveLocation.id,
                    testTagPrefix = "setting_save_location",
                    onSelect = { locId ->
                        onUpdateDefaultSaveLocation(locId)
                        val chosen = SaveLocationOption.fromId(locId)
                        localBanner = "Default save location set to ${chosen.pathPreview}."
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingChipGroup(
                    icon = Icons.Rounded.Translate,
                    label = "Language",
                    options = listOf("EN" to "English", "HI" to "हिन्दी"),
                    selected = prefs.language,
                    testTagPrefix = "setting_language",
                    onSelect = onUpdateLanguage,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingChipGroup(
                    icon = Icons.Rounded.Info,
                    label = "Default PDF Compression",
                    options = listOf("LOW" to "Low", "RECOMMENDED" to "Balanced", "HIGH" to "High"),
                    selected = prefs.defaultPdfQuality,
                    onSelect = onUpdateDefaultPdfQuality,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingChipGroup(
                    icon = Icons.Rounded.Bookmark,
                    label = "Default Image Format",
                    options = listOf("PNG" to "PNG", "JPG" to "JPG", "WEBP" to "WEBP"),
                    selected = prefs.defaultImageFormat,
                    onSelect = onUpdateDefaultImageFormat,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = if (prefs.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    title = if (isHindi) "साउंड इफेक्ट्स" else "Sound",
                    subtitle = "Subtle copyright-free micro-click on key taps & saves",
                    checked = prefs.soundEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSound(enabled)
                        if (enabled) soundManager.playClick()
                    },
                    testTag = "setting_sound_toggle",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation during PG Remover & exports",
                    checked = prefs.hapticFeedback,
                    onCheckedChange = onUpdateHaptic,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Product Updates",
                    subtitle = "Show badge when new tools & improvements arrive",
                    checked = prefs.notificationsEnabled,
                    onCheckedChange = onUpdateNotifications,
                )
            }
        }

        // 6.4 Privacy & Security
        item(key = "privacy_security") {
            SettingsSectionCard(title = if (isHindi) "प्राइवेसी और सुरक्षा" else "Privacy & Storage") {
                SettingActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Clear Temp Cache",
                    subtitle = "Currently ${FileExportHelper.formatFileSize(cacheBytes)} cached locally on device",
                    onClick = {
                        soundManager.playClick()
                        val freed = FileExportHelper.cleanupTempFiles(context)
                        cacheBytes = FileExportHelper.getTempCacheSizeBytes(context)
                        localBanner = "Cleared ${FileExportHelper.formatFileSize(freed)} of temporary cache."
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingActionRow(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Clear Local Recent Tool History",
                    subtitle = "${prefs.recentToolIds.size} recent tool(s) stored strictly on this device",
                    onClick = {
                        onClearLocalHistory()
                        localBanner = "Cleared local recent tool & search history."
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingActionRow(
                    icon = Icons.Rounded.FactCheck,
                    title = stringResource(R.string.diagnostics_title),
                    subtitle = stringResource(R.string.diagnostics_subtitle),
                    onClick = onOpenDiagnostics,
                )
            }
        }

        // 6.5 Build Artifacts Tracker
        item(key = "account_build_artifacts") {
            BuildArtifactsDashboardCard(isHindi = isHindi)
        }

        // 6.6 Help, Legal & Company Info (Live Editable Pages synced from Admin Panel)
        item(key = "help_support") {
            SettingsSectionCard(title = if (isHindi) "सहायता और कानूनी जानकारी" else "Help, Legal & About") {
                FasynqCommerceRepository.LEGAL_PAGE_ORDER.forEach { (pageKey, fallbackTitle) ->
                    val page = appPages[pageKey] ?: FasynqCommerceRepository.DEFAULT_LEGAL_PAGES[pageKey]
                    val rowIcon = when (pageKey) {
                        "privacy_policy" -> Icons.Rounded.Shield
                        "about" -> Icons.Rounded.Info
                        "contact", "support_team" -> Icons.Rounded.ContactSupport
                        else -> Icons.Rounded.Description
                    }
                    SettingActionRow(
                        icon = rowIcon,
                        title = page?.title ?: fallbackTitle,
                        subtitle = page?.content?.lineSequence()?.firstOrNull()?.take(72) ?: "Synced live from Minesaf.in",
                        onClick = {
                            soundManager.playClick()
                            activeLegalPageKey = pageKey
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                SettingActionRow(
                    icon = Icons.Rounded.Shield,
                    title = "On-Device Privacy Center",
                    subtitle = "100% local-first file processing & cache inspector",
                    onClick = {
                        soundManager.playClick()
                        onOpenPrivacyCenter()
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingActionRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = "Help Center & FAQs",
                    subtitle = "How local processing, Photo Picker & AI PDF tools work",
                    onClick = {
                        soundManager.playClick()
                        showFaqDialog = true
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingActionRow(
                    icon = Icons.Rounded.Feedback,
                    title = "Report a Problem / Send Feedback",
                    subtitle = if (firebaseUser != null) "${tickets.size} submitted report(s)" else "Sign in to sync support reports",
                    onClick = {
                        soundManager.playClick()
                        showSupportDialog = true
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = StudioGrid.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                ) {
                    EveryToolBrandLogo(
                        size = StudioGrid.IconBoxLg,
                        cornerRadius = StudioGrid.RadiusSm,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                    ) {
                        Text("Fasynq", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "v${BuildConfig.VERSION_NAME} · A Minesaf.in Product\nPrivacy-First On-Device PDF & Image Studio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(StudioGrid.Space16)) }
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
            containerColor = StudioGlass.modalContainerColor(),
            title = { Text("Edit Display Name") },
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
                ) { Text("Save") }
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
            containerColor = StudioGlass.modalContainerColor(),
            title = { Text("Report a Problem / Feedback") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    Text(
                        if (firebaseUser != null) "Submit directly to Fasynq Support (zero private documents attached)."
                        else "Please sign in with Google in Account to submit a support ticket.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                        listOf("BUG" to "Bug", "FEEDBACK" to "Feedback", "TOOL_REQUEST" to "Tool").forEach { (id, lbl) ->
                            FilterChip(
                                selected = category == id,
                                onClick = { category = id },
                                label = { Text(lbl) },
                                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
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
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            containerColor = StudioGlass.modalContainerColor(),
            title = { Text("Frequently Asked Questions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12)) {
                    Text("Q: Are my PDFs or images uploaded to Minesaf.in servers?", style = MaterialTheme.typography.titleSmall)
                    Text("No. All core PDF tools and PG Remover process directly on your Android device.", style = MaterialTheme.typography.bodySmall)
                    Text("Q: Do local tools work offline?", style = MaterialTheme.typography.titleSmall)
                    Text("Yes! Converters, Editors, Page Management, Compression, AES Security, Reader, and PG Remover work offline.", style = MaterialTheme.typography.bodySmall)
                    Text("Q: How do AI PDF Tools work?", style = MaterialTheme.typography.titleSmall)
                    Text("AI PDF Tools clearly display an Online AI Processing badge and ask your explicit permission before sending rendered pages to Gemini.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showFaqDialog = false }) { Text("Got It") } },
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
            containerColor = StudioGlass.modalContainerColor(),
            title = { Text("Delete Account Data?") },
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
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = StudioGrid.ShapeLg,
        contentPadding = PaddingValues(StudioGrid.CardPadding),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun SettingChipGroup(
    icon: ImageVector,
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    subtitle: String? = null,
    testTagPrefix: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            LuminousGlassIconBadge(
                imageVector = icon,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxSm,
                iconSize = 18.dp,
                shape = StudioGrid.ShapeXs,
                active = false,
            )
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
            items(options, key = { it.first }) { (id, text) ->
                FilterChip(
                    selected = selected == id,
                    onClick = { onSelect(id) },
                    label = { Text(text) },
                    modifier = Modifier
                        .heightIn(min = StudioGrid.MinTapTarget)
                        .let { base ->
                            if (testTagPrefix != null) base.testTag("${testTagPrefix}_${id.lowercase()}") else base
                        },
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = StudioGrid.TouchTarget)
            .let { base -> if (testTag != null) base.testTag(testTag) else base },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        LuminousGlassIconBadge(
            imageVector = icon,
            contentDescription = null,
            boxSize = StudioGrid.IconBoxSm,
            iconSize = 18.dp,
            shape = StudioGrid.ShapeXs,
            active = checked,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = StudioGrid.TouchTarget)
            .clip(StudioGrid.ShapeSm)
            .clickable(onClick = onClick)
            .padding(vertical = StudioGrid.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        LuminousGlassIconBadge(
            imageVector = icon,
            contentDescription = null,
            boxSize = StudioGrid.IconBoxSm,
            iconSize = 18.dp,
            shape = StudioGrid.ShapeXs,
            active = true,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
