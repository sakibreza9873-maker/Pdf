package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ContactSupport
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.core.GoogleSignInButton
import com.example.data.account.SupportTicket
import com.example.data.account.UserAccount
import com.example.data.billing.AppLegalPage
import com.example.data.billing.AppNotification
import com.example.data.billing.BillingConfig
import com.example.data.billing.FasynqCommerceRepository
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionRecord
import com.example.data.billing.WithdrawalRequest
import com.example.data.local.ActivitySyncStatus
import com.example.data.local.db.QueuedUserActivityEntity
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLocalPreferences
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.SaveLocationOption
import com.example.data.model.ToolDefinition
import com.example.data.referral.ReferralStreakEngine
import com.example.engine.FileExportHelper
import com.example.ui.components.ToolIcons
import com.example.ui.components.WithdrawalHistoryRow
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.fasynqPressScale
import com.example.ui.theme.rememberReducedMotion
import com.google.firebase.auth.FirebaseUser

@Composable
internal fun AccountPrefsTabPanel(
    palette: SplashAuthPalette,
    isHindi: Boolean,
    prefs: AppLocalPreferences,
    activeColorTheme: AppColorTheme,
    onUpdateTheme: (String) -> Unit,
    onUpdateColorTheme: (String) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateDefaultSaveLocation: (String) -> Unit,
    onUpdateDefaultPdfQuality: (String) -> Unit,
    onUpdateDefaultImageFormat: (String) -> Unit,
    onUpdateSound: (Boolean) -> Unit,
    onUpdateHaptic: (Boolean) -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onPlayClick: () -> Unit,
    onShowBanner: (String) -> Unit,
) {
    var showAllColorThemes by rememberSaveable { mutableStateOf(false) }
    val featuredThemes = remember(activeColorTheme) {
        val base = listOf(
            AppColorTheme.FASYNQ_NIGHT to if (isHindi) "फासिंक नाइट" else "Fasynq Night",
            AppColorTheme.TEAL_PROFESSIONAL to if (isHindi) "नियो-मिंट" else "Neo-Mint",
            AppColorTheme.EDITORIAL_SLATE to if (isHindi) "स्लेट टील" else "Slate Teal",
        )
        if (base.any { it.first == activeColorTheme }) {
            base
        } else {
            listOf(
                activeColorTheme to (if (isHindi) activeColorTheme.labelHi else activeColorTheme.label),
                AppColorTheme.FASYNQ_NIGHT to if (isHindi) "फासिंक नाइट" else "Fasynq Night",
                AppColorTheme.TEAL_PROFESSIONAL to if (isHindi) "नियो-मिंट" else "Neo-Mint",
            )
        }
    }
    val extraThemes = remember(featuredThemes) {
        val featuredSet = featuredThemes.map { it.first }.toSet()
        AppColorTheme.entries.filterNot { it in featuredSet }
    }
    val activeSaveLocation = SaveLocationOption.fromId(prefs.defaultSaveLocation)
    val reducedMotion = rememberReducedMotion()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Card 1: Color Theme Studio
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier
                .fasynqCardEntrance(delayMillis = 0)
                .testTag("color_theme_studio_card"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (isHindi) "कलर थीम स्टूडियो" else "Color Theme Studio",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isHindi) "सक्रिय: ${activeColorTheme.labelHi}" else "Active: ${activeColorTheme.label}",
                            style = AccountType.BodySm,
                            color = palette.supportingText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.secondaryContainer,
                    ) {
                        Text(
                            text = prefs.themeMode,
                            style = AccountType.LabelSm,
                            color = palette.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // 4-Mode Theme Selector: Light / Dark / AMOLED / Auto with elastic pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val themeModes = listOf(
                        "LIGHT" to "Light",
                        "DARK" to "Dark",
                        "AMOLED" to "AMOLED",
                        "SYSTEM" to "Auto",
                    )
                    val selectedModeIndex = themeModes.indexOfFirst { it.first == prefs.themeMode }.coerceAtLeast(0)
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                    ) {
                        val gap = 4.dp
                        val slotWidth = ((maxWidth - gap * (themeModes.size - 1)) / themeModes.size).coerceAtLeast(0.dp)
                        val pillOffset by animateDpAsState(
                            targetValue = (slotWidth + gap) * selectedModeIndex,
                            animationSpec = if (reducedMotion) {
                                tween(0)
                            } else {
                                spring(dampingRatio = 0.76f, stiffness = 210f)
                            },
                            label = "theme_mode_pill_offset",
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = pillOffset)
                                .width(slotWidth)
                                .height(48.dp)
                                .background(palette.primary, RoundedCornerShape(12.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            themeModes.forEach { (id, lbl) ->
                                val selected = prefs.themeMode == id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.95f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onUpdateTheme(id) }
                                        .testTag("setting_theme_${id.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = AccountType.LabelMd.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (selected) palette.onPrimary else palette.supportingText,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_theme_picker_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    featuredThemes.forEach { (theme, shortLabel) ->
                        AccountThemeSwatchCard(
                            theme = theme,
                            label = shortLabel,
                            selected = theme.id == activeColorTheme.id,
                            palette = palette,
                            onClick = {
                                onUpdateColorTheme(theme.id)
                                onShowBanner("Applied ${theme.label} color theme.")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setting_color_theme_${theme.id.lowercase()}"),
                        )
                    }
                }

                // Expandable drawer to pick from all 14 Studio Color Themes
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAllColorThemes = !showAllColorThemes },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (showAllColorThemes) {
                                if (isHindi) "अतिरिक्त थीम छुपाएं" else "Hide Extra Studio Themes"
                            } else {
                                if (isHindi) "सभी ${AppColorTheme.entries.size} स्टूडियो थीम्स देखें" else "Browse All ${AppColorTheme.entries.size} Studio Themes"
                            },
                            style = AccountType.LabelMd,
                            color = palette.primary,
                        )
                        Icon(
                            imageVector = if (showAllColorThemes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = showAllColorThemes) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        extraThemes.chunked(3).forEach { rowThemes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowThemes.forEach { theme ->
                                    AccountThemeSwatchCard(
                                        theme = theme,
                                        label = if (isHindi) theme.labelHi else theme.label,
                                        selected = theme.id == activeColorTheme.id,
                                        palette = palette,
                                        onClick = {
                                            onUpdateColorTheme(theme.id)
                                            onShowBanner("Applied ${theme.label} color theme.")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("setting_color_theme_${theme.id.lowercase()}"),
                                    )
                                }
                                repeat(3 - rowThemes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Language, Export Defaults, Tactile & Notification Controls
        AccountElevatedCard(palette = palette) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isHindi) "भाषा और एक्सपोर्ट" else "Language & Export",
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                    )
                    Surface(
                        shape = CircleShape,
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf("EN" to "English", "HI" to "हिन्दी").forEach { (langId, langLbl) ->
                                val selected = prefs.language == langId
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onUpdateLanguage(langId) }
                                        .testTag("setting_language_${langId.lowercase()}"),
                                    shape = CircleShape,
                                    color = if (selected) palette.primary else Color.Transparent,
                                ) {
                                    Text(
                                        text = langLbl,
                                        style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                                        color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // Save Location Row + Selector Pills
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_save_location_title),
                                style = AccountType.LabelMd,
                                color = palette.onSurface,
                            )
                        }
                        Text(
                            text = activeSaveLocation.pathPreview,
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SaveLocationOption.entries.forEach { option ->
                            val isSelected = activeSaveLocation == option
                            AccountOptionPill(
                                label = option.label,
                                selected = isSelected,
                                palette = palette,
                                onClick = {
                                    onUpdateDefaultSaveLocation(option.id)
                                    onShowBanner("Default save location set to ${option.pathPreview}.")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setting_save_location_${option.id.lowercase()}"),
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)

                // PDF Quality | Image Format 2-Column Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "PDF Quality",
                            style = AccountType.LabelMd,
                            color = palette.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("LOW" to "Low", "RECOMMENDED" to "Auto", "HIGH" to "High").forEach { (id, lbl) ->
                                AccountOptionPill(
                                    label = lbl,
                                    selected = prefs.defaultPdfQuality == id,
                                    palette = palette,
                                    onClick = { onUpdateDefaultPdfQuality(id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Image Format",
                            style = AccountType.LabelMd,
                            color = palette.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("PNG" to "PNG", "JPG" to "JPG", "WEBP" to "WEBP").forEach { (id, lbl) ->
                                AccountOptionPill(
                                    label = lbl,
                                    selected = prefs.defaultImageFormat == id,
                                    palette = palette,
                                    onClick = { onUpdateDefaultImageFormat(id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)

                // Restored Tactile Sound / Haptics / Updates Trio
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccountToggleChip(
                        icon = if (prefs.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        label = if (isHindi) "साउंड" else "Sound",
                        checked = prefs.soundEnabled,
                        palette = palette,
                        onClick = {
                            val next = !prefs.soundEnabled
                            onUpdateSound(next)
                            if (next) onPlayClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setting_sound_toggle"),
                    )
                    AccountToggleChip(
                        icon = Icons.Rounded.Vibration,
                        label = if (isHindi) "हैप्टिक" else "Haptics",
                        checked = prefs.hapticFeedback,
                        palette = palette,
                        onClick = { onUpdateHaptic(!prefs.hapticFeedback) },
                        modifier = Modifier.weight(1f),
                    )
                    AccountToggleChip(
                        icon = Icons.Rounded.Notifications,
                        label = if (isHindi) "अपडेट्स" else "Updates",
                        checked = prefs.notificationsEnabled,
                        palette = palette,
                        onClick = { onUpdateNotifications(!prefs.notificationsEnabled) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AccountWalletTabPanel(
    palette: SplashAuthPalette,
    isHindi: Boolean,
    firebaseUser: FirebaseUser?,
    userAccount: UserAccount?,
    billingConfig: BillingConfig,
    referrals: List<ReferralRecord>,
    withdrawals: List<WithdrawalRequest>,
    context: Context,
    onOpenWithdrawDialog: () -> Unit,
    onShowBanner: (String) -> Unit,
) {
    val walletBalanceInr = userAccount?.walletAvailableInr ?: 0.0
    val totalEarnedInr = remember(referrals) { referrals.sumOf { it.subscriptionCommissionInr } }
    val totalWithdrawnInr = remember(withdrawals) {
        withdrawals.filter { it.status != "REJECTED" }.sumOf { it.amountInr }
    }
    val isWindowOpen = ReferralStreakEngine.isWithdrawalWindowOpen(billingConfig)
    val windowDesc = ReferralStreakEngine.withdrawalWindowDescription(billingConfig)
    val blockedWindowDesc = ReferralStreakEngine.blockedWithdrawalDaysDescription(billingConfig)
    val commissionPctLabel = ReferralStreakEngine.formatPercentLabel(billingConfig.referralCommissionPercent)
    val minVoucherLabel = ReferralStreakEngine.formatThresholdInr(billingConfig.minVoucherInr)
    val minBankUpiLabel = ReferralStreakEngine.formatThresholdInr(billingConfig.minBankUpiInr)
    val isReferralBlocked = userAccount?.referralBlocked == true
    val joinedMs = (userAccount?.referralJoinedAtMs?.takeIf { it > 0L })
        ?: (userAccount?.createdAt?.toDate()?.time ?: 0L)
    val daysRemainingEligibility = ReferralStreakEngine.daysRemainingForWithdrawalEligibility(
        accountCreatedAtMs = joinedMs,
        minUsageDays = billingConfig.minUsageDaysForWithdrawal,
    )
    val canWithdrawNow = firebaseUser != null && !isReferralBlocked && isWindowOpen && daysRemainingEligibility == 0

    AccountElevatedCard(
        palette = palette,
        modifier = Modifier.testTag("account_wallet_withdrawals_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isHindi) "वॉलेट और विड्रॉल" else "Wallet & Withdrawals",
                        style = AccountType.TitleLg,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "$commissionPctLabel Commission • Voucher ≥ $minVoucherLabel • UPI/Bank ≥ $minBankUpiLabel",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = when {
                        isReferralBlocked -> palette.errorContainer
                        isWindowOpen -> palette.secondaryContainer
                        else -> palette.tertiaryContainer
                    },
                ) {
                    Text(
                        text = when {
                            isReferralBlocked -> "RESTRICTED"
                            isWindowOpen -> "OPEN"
                            else -> "CLOSED"
                        },
                        style = AccountType.LabelSm,
                        color = when {
                            isReferralBlocked -> palette.onErrorContainer
                            isWindowOpen -> palette.onSecondaryContainer
                            else -> palette.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            // 3-Column Divided Stat Grid (Available | Earned | Withdrawn)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    WalletGridCell(
                        value = SubscriptionBillingEngine.formatInr(walletBalanceInr),
                        label = "Available",
                        valueColor = palette.primary,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalCellDivider(palette.outlineVariant)
                    WalletGridCell(
                        value = SubscriptionBillingEngine.formatInr(totalEarnedInr),
                        label = "Earned",
                        valueColor = palette.onSurface,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalCellDivider(palette.outlineVariant)
                    WalletGridCell(
                        value = SubscriptionBillingEngine.formatInr(totalWithdrawnInr),
                        label = "Withdrawn",
                        valueColor = palette.onSurface,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Payout Window Explanation Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = palette.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Payout Window: $windowDesc",
                            style = AccountType.LabelMd,
                            color = palette.onSurface,
                        )
                        Text(
                            text = buildString {
                                append(if (isWindowOpen) "Window active — instant deduction enabled." else blockedWindowDesc)
                                if (billingConfig.minUsageDaysForWithdrawal > 0) {
                                    append(". Requires at least ${billingConfig.minUsageDaysForWithdrawal} days of active usage.")
                                }
                                if (firebaseUser != null && daysRemainingEligibility > 0 && !isReferralBlocked) {
                                    append(" ($daysRemainingEligibility day(s) remaining)")
                                }
                            },
                            style = AccountType.BodySm,
                            color = if (isReferralBlocked) palette.onErrorContainer else palette.onSurfaceVariant,
                        )
                    }
                }
            }

            // Withdraw CTA Button
            val buttonEnabled = firebaseUser == null || canWithdrawNow
            Button(
                onClick = {
                    if (firebaseUser == null) {
                        onShowBanner("Sign in with Google to request a payout.")
                    } else {
                        onOpenWithdrawDialog()
                    }
                },
                enabled = buttonEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("account_open_withdraw_dialog_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                    disabledContainerColor = palette.surfaceContainerHigh,
                    disabledContentColor = palette.onSurfaceVariant,
                ),
                border = if (!buttonEnabled) BorderStroke(1.dp, palette.outlineVariant) else null,
            ) {
                Icon(
                    imageVector = if (buttonEnabled) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.LockClock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        firebaseUser == null -> "Withdraw Funds (Sign In Required)"
                        isReferralBlocked -> "Withdrawals Restricted"
                        !isWindowOpen -> "Withdrawals Open $windowDesc"
                        daysRemainingEligibility > 0 -> "Eligible in $daysRemainingEligibility Day(s)"
                        else -> "Withdraw Funds (Instant Deduction)"
                    },
                    style = AccountType.LabelLg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (withdrawals.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                Text(
                    text = "Recent Withdrawal Requests (${withdrawals.size})",
                    style = AccountType.LabelMd,
                    color = palette.onSurfaceVariant,
                )
                withdrawals.take(4).forEach { req ->
                    WithdrawalHistoryRow(
                        request = req,
                        onCopyCode = { code ->
                            copyAccountClipboardText(context, "Voucher Code", code)
                            onShowBanner("Copied voucher code: $code")
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun AccountSupportTabPanel(
    palette: SplashAuthPalette,
    isHindi: Boolean,
    firebaseUser: FirebaseUser?,
    userAccount: UserAccount?,
    email: String,
    subscriptions: List<SubscriptionRecord>,
    inFlightSubscriptionId: String?,
    notifications: List<AppNotification>,
    tickets: List<SupportTicket>,
    appPages: Map<String, AppLegalPage>,
    authErrorMsg: String?,
    onSetAuthError: (String?) -> Unit,
    onSignedIn: () -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteDataClick: () -> Unit,
    onCopySubId: (String) -> Unit,
    onReportPendingSub: (SubscriptionRecord) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupportDialog: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onOpenFaqDialog: () -> Unit,
    onOpenVisitorGuide: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLegalPage: (String) -> Unit,
) {
    val latestSub = subscriptions.firstOrNull()
    val pendingSub = subscriptions.firstOrNull { it.status.equals("PENDING", ignoreCase = true) } ?: latestSub
    val displaySubId = latestSub?.subscriptionId?.ifBlank { latestSub.id }
        ?: inFlightSubscriptionId?.takeIf { it.isNotBlank() }
        ?: userAccount?.fsqId?.takeIf { it.isNotBlank() }?.let { "SUB-$it" }
        ?: "No subscription recorded yet"

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Card 1: Subscription & Billing ID
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier.testTag("account_subscription_id_report_card"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isHindi) "सब्सक्रिप्शन और बिलिंग ID" else "Subscription & Billing ID",
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                    )
                    Text(
                        text = latestSub?.let { "${it.planName} • Status: ${it.status}" }
                            ?: "Instant verification ID for support escalation",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BILLING ID",
                                style = AccountType.LabelSm,
                                color = palette.onSurfaceVariant,
                            )
                            Text(
                                text = displaySubId,
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onCopySubId(displaySubId) }
                                .testTag("account_copy_sub_id_btn"),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy billing ID",
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val target = pendingSub ?: SubscriptionRecord(
                            id = displaySubId,
                            subscriptionId = displaySubId,
                            userId = userAccount?.userId ?: firebaseUser?.uid.orEmpty(),
                            userEmail = email,
                            planName = userAccount?.planTier?.ifBlank { "Pro Plan" } ?: "Pro Plan",
                            status = "PENDING",
                        )
                        onReportPendingSub(target)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("account_report_pending_sub_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.cardSurface,
                        contentColor = palette.onSurface,
                    ),
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Report Pending Payment Issue",
                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        // Card 2: Support, Inbox & Legal Divided List
        AccountElevatedCard(palette = palette) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isHindi) "सहायता, इनबॉक्स और कानूनी" else "Support, Inbox & Legal",
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                SupportActionRow(
                    icon = Icons.Rounded.Notifications,
                    iconBoxColor = palette.secondaryContainer,
                    iconTint = palette.onSecondaryContainer,
                    title = "Admin Inbox",
                    subtitle = "${notifications.size} message(s)",
                    palette = palette,
                    onClick = onOpenNotifications,
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                SupportActionRow(
                    icon = Icons.Rounded.ChatBubble,
                    iconBoxColor = palette.surfaceContainerLow,
                    iconTint = palette.onSurfaceVariant,
                    title = "Report Issue & Tickets",
                    subtitle = "${tickets.size} open ticket(s)",
                    palette = palette,
                    onClick = onOpenSupportDialog,
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                SupportActionRow(
                    icon = Icons.Rounded.Security,
                    iconBoxColor = palette.surfaceContainerLow,
                    iconTint = palette.onSurfaceVariant,
                    title = "Privacy Center & Legal",
                    subtitle = "100% On-Device • Terms & FAQs",
                    palette = palette,
                    onClick = onOpenPrivacyCenter,
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                SupportActionRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    iconBoxColor = palette.surfaceContainerLow,
                    iconTint = palette.onSurfaceVariant,
                    title = "Help & FAQs",
                    subtitle = "Quick offline & AI PDF answers",
                    palette = palette,
                    onClick = onOpenFaqDialog,
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                SupportActionRow(
                    icon = Icons.Rounded.Explore,
                    iconBoxColor = palette.surfaceContainerLow,
                    iconTint = palette.onSurfaceVariant,
                    title = if (isHindi) "विज़िटर गाइड" else stringResource(R.string.visitor_guide_tile_title),
                    subtitle = if (isHindi) "ऐप टूर फिर से देखें" else stringResource(R.string.visitor_guide_tile_subtitle),
                    palette = palette,
                    onClick = onOpenVisitorGuide,
                    modifier = Modifier.testTag("account_visitor_guide_tile"),
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                SupportActionRow(
                    icon = Icons.Rounded.VerifiedUser,
                    iconBoxColor = palette.surfaceContainerLow,
                    iconTint = palette.onSurfaceVariant,
                    title = if (isHindi) "डायग्नोस्टिक्स" else "Engine Diagnostics",
                    subtitle = "System, PDF & ML Kit health check",
                    palette = palette,
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.testTag("account_diagnostics_tile"),
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FasynqCommerceRepository.LEGAL_PAGE_ORDER, key = { it.first }) { (pageKey, fallbackTitle) ->
                        val page = appPages[pageKey] ?: FasynqCommerceRepository.DEFAULT_LEGAL_PAGES[pageKey]
                        val rowIcon = when (pageKey) {
                            "privacy_policy" -> Icons.Rounded.Shield
                            "about" -> Icons.Rounded.Info
                            "contact", "support_team" -> Icons.AutoMirrored.Rounded.ContactSupport
                            else -> Icons.Rounded.Description
                        }
                        AssistChip(
                            onClick = { onOpenLegalPage(pageKey) },
                            leadingIcon = {
                                Icon(
                                    imageVector = rowIcon,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = page?.title ?: fallbackTitle,
                                    style = AccountType.BodySm,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = palette.surfaceContainerLow,
                            ),
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        )
                    }
                }
            }
        }

        // Card 3: Brand Footer (Personal Fasynq Logo) & Isolated Session Actions
        AccountElevatedCard(palette = palette) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_fasynq_logo),
                            contentDescription = "Fasynq app icon",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Fasynq v${BuildConfig.VERSION_NAME}",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "A Minesaf.in Product • On-Device Studio",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)

                if (firebaseUser == null) {
                    if (!authErrorMsg.isNullOrBlank()) {
                        Text(
                            text = authErrorMsg,
                            style = AccountType.BodySm,
                            color = palette.onErrorContainer,
                        )
                    }
                    GoogleSignInButton(
                        onAuthSuccess = {
                            onSetAuthError(null)
                            onSignedIn()
                        },
                        onAuthError = onSetAuthError,
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = AccountType.LabelLg,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSignOutClick,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("sign_out_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.surfaceContainerLow,
                                contentColor = palette.onSurface,
                            ),
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sign Out",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }

                        Button(
                            onClick = onDeleteDataClick,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.errorContainer,
                                contentColor = palette.onErrorContainer,
                            ),
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Delete Data",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountSavedTabPanel(
    palette: SplashAuthPalette,
    isHindi: Boolean,
    savedTools: List<ToolDefinition>,
    recentTools: List<ToolDefinition>,
    recentSearches: List<String>,
    onOpenTool: (ToolDefinition) -> Unit,
    onRemoveSavedTool: (String) -> Unit,
    onOpenSearchQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Card 1: Saved Tools
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier.testTag("account_saved_tools_section"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isHindi) "सेव किए गए टूल्स" else "Saved Tools",
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "${savedTools.size} PINNED",
                        style = AccountType.LabelSm,
                        color = palette.primary,
                    )
                }

                if (savedTools.isEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                    Text(
                        text = "No saved tools yet. Tap the bookmark icon on any tool to pin it here.",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    savedTools.forEach { tool ->
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTool(tool) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("saved_tool_item_${tool.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.secondaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = ToolIcons.forTool(tool),
                                            contentDescription = tool.name,
                                            tint = palette.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.name,
                                        style = AccountType.LabelLg,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (tool.privacy == ProcessingPrivacy.ON_DEVICE) {
                                            "Offline Ready"
                                        } else if (isHindi) {
                                            tool.privacy.badgeLabelHi
                                        } else {
                                            tool.privacy.badgeLabel
                                        },
                                        style = AccountType.BodySm,
                                        color = palette.primary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemoveSavedTool(tool.id) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("remove_saved_tool_${tool.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = "Remove ${tool.name} from saved",
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Recent Tools & Searches
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier.testTag("account_recent_section"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isHindi) "हालिया टूल्स और खोज" else "Recent Tools & Searches",
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                    )
                    if (recentTools.isNotEmpty() || recentSearches.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onClearHistory)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("account_clear_recent_btn"),
                        )
                    }
                }

                if (recentTools.isEmpty() && recentSearches.isEmpty()) {
                    Text(
                        text = "No recent tools or searches yet.",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        recentTools.forEach { tool ->
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenTool(tool) },
                                shape = CircleShape,
                                color = palette.surfaceContainerLow,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = ToolIcons.forTool(tool),
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = tool.shortName,
                                        style = AccountType.LabelMd,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        recentSearches.take(6).forEach { term ->
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenSearchQuery(term) },
                                shape = CircleShape,
                                color = palette.surfaceContainerLow,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = term,
                                        style = AccountType.LabelMd,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AccountStorageTabPanel(
    palette: SplashAuthPalette,
    isHindi: Boolean,
    cacheBytes: Long,
    recentCount: Int,
    pendingActivityQueue: List<QueuedUserActivityEntity>,
    activitySyncStatus: ActivitySyncStatus,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onSyncQueueNow: () -> Unit,
    onClearQueue: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Card 1: Device Storage & Diagnostics
        AccountElevatedCard(palette = palette) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isHindi) "डिवाइस स्टोरेज और डायग्नोस्टिक्स" else "Device Storage & Diagnostics",
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                StorageActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    iconBoxColor = palette.secondaryContainer,
                    iconTint = palette.onSecondaryContainer,
                    title = "Clear Temp Cache",
                    subtitle = "${FileExportHelper.formatFileSize(cacheBytes)} used on device",
                    trailingText = "Clean",
                    palette = palette,
                    onClick = onClearCache,
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                StorageActionRow(
                    icon = Icons.Rounded.History,
                    iconBoxColor = palette.surfaceContainerLow,
                    iconTint = palette.onSurfaceVariant,
                    title = "Clear Recent History",
                    subtitle = "$recentCount item(s) stored locally",
                    trailingText = "Clear",
                    palette = palette,
                    onClick = onClearHistory,
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDiagnostics)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainerLow,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Engine Diagnostics",
                                style = AccountType.LabelLg,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Fasynq Core v${BuildConfig.VERSION_NAME} • Healthy",
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Card 2: Offline Activity Sync Queue
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier.testTag("offline_activity_queue_card"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (isHindi) "ऑफ़लाइन एक्टिविटी सिंक क्यू" else "Offline Activity Sync Queue",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Room SQLite • ${activitySyncStatus.lastSyncMessage}",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (activitySyncStatus.isOnline) {
                            palette.secondaryContainer
                        } else {
                            palette.tertiaryContainer
                        },
                    ) {
                        Text(
                            text = when {
                                activitySyncStatus.isSyncing -> "SYNCING..."
                                activitySyncStatus.isOnline -> "ONLINE • ${pendingActivityQueue.size}"
                                else -> "OFFLINE • ${pendingActivityQueue.size}"
                            },
                            style = AccountType.LabelSm,
                            color = if (activitySyncStatus.isOnline) {
                                palette.onSecondaryContainer
                            } else {
                                palette.onTertiaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                if (pendingActivityQueue.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pendingActivityQueue.take(4).forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surfaceContainerLow,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.actionType,
                                            style = AccountType.LabelMd,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = item.details,
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = if (item.attemptCount > 0) "Retry #${item.attemptCount}" else "Queued",
                                        style = AccountType.LabelSm,
                                        color = palette.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSyncQueueNow,
                        enabled = !activitySyncStatus.isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sync_offline_activity_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sync Queue Now (${pendingActivityQueue.size})",
                            style = AccountType.LabelLg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (pendingActivityQueue.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearQueue,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("clear_offline_activity_btn"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Text(
                                text = "Clear",
                                style = AccountType.LabelMd,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AccountElevatedCard(
    palette: SplashAuthPalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = com.example.ui.theme.StudioGlass.isDarkThemeSurface()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = StudioGrid.ShapeBentoHero,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 2.5.dp,
        content = content,
    )
}

@Composable
private fun AccountThemeSwatchCard(
    theme: AppColorTheme,
    label: String,
    selected: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swatchColor = Color(theme.lightPrimaryHex)
    Surface(
        modifier = modifier
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.secondaryContainer else palette.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) palette.primary else palette.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, palette.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected theme",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = label,
                style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                color = if (selected) palette.onSecondaryContainer else palette.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AccountOptionPill(
    label: String,
    selected: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.secondaryContainer else palette.surfaceContainerLow,
        animationSpec = tween(160),
        label = "option_pill_bg",
    )
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (selected) palette.primary else palette.outlineVariant),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = AccountType.BodySm.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                color = if (selected) palette.onSecondaryContainer else palette.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AccountToggleChip(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (checked) palette.secondaryContainer else palette.surfaceContainerLow,
        animationSpec = tween(160),
        label = "toggle_chip_bg",
    )
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (checked) palette.primary else palette.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (checked) palette.onSecondaryContainer else palette.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = AccountType.BodySm.copy(fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium),
                color = if (checked) palette.onSecondaryContainer else palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WalletGridCell(
    value: String,
    label: String,
    valueColor: Color,
    palette: SplashAuthPalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = value,
            style = AccountType.TitleLg,
            color = valueColor,
            maxLines = 1,
        )
        Text(
            text = label,
            style = AccountType.BodySm,
            color = palette.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun VerticalCellDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(60.dp)
            .background(color),
    )
}

@Composable
private fun SupportActionRow(
    icon: ImageVector,
    iconBoxColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(14.dp),
                color = iconBoxColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AccountType.LabelLg,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun StorageActionRow(
    icon: ImageVector,
    iconBoxColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingText: String,
    palette: SplashAuthPalette,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(14.dp),
                color = iconBoxColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AccountType.LabelLg,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = trailingText,
            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

internal fun copyAccountClipboardText(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager ?: return
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
}

internal object AccountType {
    val HeadlineMd = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.45).sp,
    )
    val TitleLg = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.25).sp,
    )
    val TitleMd = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 20.5.sp,
        letterSpacing = (-0.15).sp,
    )
    val LabelLg = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.05).sp,
    )
    val LabelMd = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
    )
    val LabelSm = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp,
    )
    val BodyMd = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.5.sp,
        letterSpacing = 0.sp,
    )
    val BodySm = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.5.sp,
        letterSpacing = 0.05.sp,
    )
}
