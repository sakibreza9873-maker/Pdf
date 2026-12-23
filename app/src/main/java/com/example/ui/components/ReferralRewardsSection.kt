package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.WithdrawalRequest
import com.example.data.referral.ReferralStreakEngine
import com.example.data.referral.WithdrawalValidationResult
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.screens.AccountElevatedCard
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.SplashAuthPalette
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ReferralRewardsSection(
    userAccount: UserAccount?,
    billingConfig: BillingConfig,
    referrals: List<ReferralRecord>,
    withdrawals: List<WithdrawalRequest>,
    isSignedIn: Boolean,
    onApplyReferralCode: (String) -> Unit,
    onSubmitWithdrawal: (
        method: String,
        amountInr: Double,
        voucherBrand: String,
        upiId: String,
        bankAccountNumber: String,
        bankIfsc: String,
        accountHolderName: String,
        onDone: () -> Unit,
    ) -> Unit,
    onLocalFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val soundManager = LocalSoundEffectManager.current
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current
    val reducedMotion = rememberReducedMotion()

    var inputReferralCode by remember { mutableStateOf("") }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var lastApplyClickMs by remember { mutableLongStateOf(0L) }
    var selectedReferralTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Share & Code, 1 = Wallet & Payout, 2 = Applied & Team
    var copiedPrimaryCode by remember { mutableStateOf(false) }
    var copiedAppliedCode by remember { mutableStateOf(false) }

    LaunchedEffect(copiedPrimaryCode) {
        if (copiedPrimaryCode) {
            delay(1800L)
            copiedPrimaryCode = false
        }
    }
    LaunchedEffect(copiedAppliedCode) {
        if (copiedAppliedCode) {
            delay(1800L)
            copiedAppliedCode = false
        }
    }

    val availableInr = userAccount?.walletAvailableInr ?: 0.0
    val totalEarnedFromSubs = remember(referrals) {
        referrals.sumOf { it.subscriptionCommissionInr }
    }
    val fsqCode = userAccount?.fsqId?.ifBlank { userAccount.referralCode }.orEmpty()
    val hasAppliedReferral = !userAccount?.referredByUid.isNullOrBlank() || !userAccount?.referredByCode.isNullOrBlank()
    val isReferralBlocked = userAccount?.referralBlocked == true
    val isReferralSystemEnabled = billingConfig.referralEnabled

    val commissionPct = billingConfig.referralCommissionPercent
    val commissionPctLabel = ReferralStreakEngine.formatPercentLabel(commissionPct)
    val minVoucherLabel = ReferralStreakEngine.formatThresholdInr(billingConfig.minVoucherInr)
    val minBankUpiLabel = ReferralStreakEngine.formatThresholdInr(billingConfig.minBankUpiInr)

    val isWithdrawalWindowOpen = ReferralStreakEngine.isWithdrawalWindowOpen(billingConfig)
    val withdrawalWindowDesc = ReferralStreakEngine.withdrawalWindowDescription(billingConfig)
    val blockedWindowDesc = ReferralStreakEngine.blockedWithdrawalDaysDescription(billingConfig)
    val todayDayOrd = ReferralStreakEngine.formatOrdinal(ReferralStreakEngine.currentDayOfMonthIst())

    val joinedMs = (userAccount?.referralJoinedAtMs?.takeIf { it > 0L })
        ?: (userAccount?.createdAt?.toDate()?.time ?: 0L)
    val daysRemaining = ReferralStreakEngine.daysRemainingForWithdrawalEligibility(
        accountCreatedAtMs = joinedMs,
        minUsageDays = billingConfig.minUsageDaysForWithdrawal,
    )

    val paidReferralsCount = remember(referrals) {
        referrals.count { it.purchaseCount > 0 || it.subscriptionCommissionInr > 0.0 }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("referral_rewards_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Admin Kill-Switch Notice for Referral Program
        if (!isReferralSystemEnabled) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.tertiaryContainer,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("referral_paused_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircle,
                        contentDescription = "Referral program paused",
                        tint = palette.onTertiaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Referral Program Paused by Admin",
                            style = AccountType.LabelLg,
                            color = palette.onTertiaryContainer,
                        )
                        Text(
                            text = "New referral invites and code applications are temporarily paused. Your existing wallet balance remains safe.",
                            style = AccountType.BodySm,
                            color = palette.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        // Referral-only block alert if admin restricted this user
        if (isReferralBlocked) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.errorContainer,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("referral_blocked_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Referral Restricted",
                        tint = palette.onErrorContainer,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Referral Feature Restricted",
                            style = AccountType.LabelLg,
                            color = palette.onErrorContainer,
                        )
                        Text(
                            text = "Your account has been restricted from referral & payout actions by an administrator.",
                            style = AccountType.BodySm,
                            color = palette.onErrorContainer,
                        )
                    }
                }
            }
        }

        // Secondary 3-Tab Referral Switcher (Share & Code | Wallet & Payout | Applied & Team)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("referral_section_selector"),
            shape = RoundedCornerShape(14.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            val refTabs = listOf("Share & Code", "Wallet & Payout", "Applied & Team")
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
            ) {
                val gap = 4.dp
                val slotWidth = ((maxWidth - gap * (refTabs.size - 1)) / refTabs.size).coerceAtLeast(0.dp)
                val pillOffset by animateDpAsState(
                    targetValue = (slotWidth + gap) * selectedReferralTab.coerceIn(0, refTabs.lastIndex),
                    animationSpec = if (reducedMotion) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.76f, stiffness = 210f)
                    },
                    label = "referral_tab_pill_offset",
                )
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(slotWidth)
                        .height(48.dp)
                        .background(palette.secondaryContainer, RoundedCornerShape(10.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    refTabs.forEachIndexed { idx, label ->
                        val active = selectedReferralTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .fasynqBouncyLaunch(targetScale = 0.95f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    soundManager.playSoftTick()
                                    selectedReferralTab = idx
                                }
                                .testTag("referral_selector_tab_$idx"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = AccountType.LabelMd.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (active) palette.onSecondaryContainer else palette.onSurfaceVariant,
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

        // TAB 0: SHARE & CODE
        if (selectedReferralTab == 0) {
            // Card 1: Hero Referral Code & Share Actions
            AccountElevatedCard(
                palette = palette,
                modifier = Modifier.fasynqCardEntrance(delayMillis = 0),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                                text = "Refer & Earn $commissionPctLabel",
                                style = AccountType.TitleLg,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Instant wallet credit on every subscription & renewal",
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.secondaryContainer,
                        ) {
                            Text(
                                text = "RECURRING",
                                style = AccountType.LabelSm,
                                color = palette.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "YOUR REFERRAL CODE",
                                    style = AccountType.LabelSm,
                                    color = palette.onSurfaceVariant,
                                )
                                Text(
                                    text = when {
                                        isSignedIn && fsqCode.isNotBlank() -> fsqCode
                                        isSignedIn -> "PROVISIONING..."
                                        else -> "SIGN IN TO UNLOCK"
                                    },
                                    style = AccountType.HeadlineMd,
                                    color = if (isSignedIn && fsqCode.isNotBlank()) palette.primary else palette.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("user_fsq_code_label"),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isReferralSystemEnabled && !isReferralBlocked) {
                                    palette.secondaryContainer
                                } else {
                                    palette.tertiaryContainer
                                },
                            ) {
                                Text(
                                    text = when {
                                        isReferralBlocked -> "BLOCKED"
                                        isReferralSystemEnabled -> "ACTIVE"
                                        else -> "PAUSED"
                                    },
                                    style = AccountType.LabelSm,
                                    color = if (isReferralSystemEnabled && !isReferralBlocked) {
                                        palette.onSecondaryContainer
                                    } else {
                                        palette.onTertiaryContainer
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val copyBtnBg by animateColorAsState(
                            targetValue = if (copiedPrimaryCode) palette.secondaryContainer else palette.cardSurface,
                            animationSpec = tween(if (reducedMotion) 0 else 180),
                            label = "copy_primary_bg",
                        )
                        OutlinedButton(
                            onClick = {
                                if (isSignedIn && fsqCode.isNotBlank()) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Fasynq Referral Code", fsqCode))
                                    copiedPrimaryCode = true
                                    soundManager.playSoftTick()
                                    onLocalFeedback("Copied referral code $fsqCode")
                                } else {
                                    onLocalFeedback("Sign in with Google in Account to copy your FSQ code.")
                                }
                            },
                            enabled = isSignedIn && fsqCode.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (copiedPrimaryCode) palette.primary else palette.outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = copyBtnBg,
                                contentColor = if (copiedPrimaryCode) palette.primary else palette.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .fasynqBouncyLaunch(targetScale = 0.95f)
                                .testTag("copy_referral_code_button"),
                        ) {
                            Icon(
                                imageVector = if (copiedPrimaryCode) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Code",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copiedPrimaryCode) "Copied!" else "Copy Code",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        Button(
                            onClick = {
                                val shareText = ReferralStreakEngine.buildReferralShareMessage(
                                    referralCode = fsqCode,
                                    officialShareUrl = billingConfig.officialShareUrl,
                                    commissionPercent = commissionPct,
                                )
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Fasynq Referral Code $fsqCode")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Referral Link"))
                                }.onFailure {
                                    onLocalFeedback("Unable to open share sheet on this device.")
                                }
                            },
                            enabled = isSignedIn && fsqCode.isNotBlank() && !isReferralBlocked && isReferralSystemEnabled,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                                disabledContainerColor = palette.surfaceContainerHigh,
                                disabledContentColor = palette.onSurfaceVariant,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .fasynqBouncyLaunch(targetScale = 0.95f)
                                .testTag("share_referral_code_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share Code",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Share Link",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Text(
                        text = "Official Referral Link: ${billingConfig.officialShareUrl}",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Section 2: Compact 2-Column KPI Summary
            ReferralKpiRow(
                palette = palette,
                availableInr = availableInr,
                totalEarnedFromSubs = totalEarnedFromSubs,
                commissionPctLabel = commissionPctLabel,
                isWithdrawalWindowOpen = isWithdrawalWindowOpen,
                withdrawalWindowDesc = withdrawalWindowDesc,
                linkedCount = referrals.size,
            )

            // Card 3: Monthly Milestones (Full-width divided rows, zero clipping, NO leaderboard)
            MonthlyMilestonesCard(
                palette = palette,
                paidReferralsCount = paidReferralsCount,
                billingConfig = billingConfig,
            )

            // Card 4: Commission Rules
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Commission Rules",
                        style = AccountType.LabelLg,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "• Earn $commissionPctLabel into your Available Wallet whenever a referred user buys or renews a plan.",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "• Each account can apply 1 referral code (permanently locked). Reverse usage is blocked.",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }

        // TAB 1: WALLET & PAYOUT
        if (selectedReferralTab == 1) {
            ReferralKpiRow(
                palette = palette,
                availableInr = availableInr,
                totalEarnedFromSubs = totalEarnedFromSubs,
                commissionPctLabel = commissionPctLabel,
                isWithdrawalWindowOpen = isWithdrawalWindowOpen,
                withdrawalWindowDesc = withdrawalWindowDesc,
                linkedCount = referrals.size,
            )

            // Payout Window & Action Card
            AccountElevatedCard(
                palette = palette,
                modifier = Modifier.fasynqCardEntrance(delayMillis = 40),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val bannerBg = if (isWithdrawalWindowOpen) palette.secondaryContainer else palette.tertiaryContainer
                    val bannerFg = if (isWithdrawalWindowOpen) palette.onSecondaryContainer else palette.onTertiaryContainer

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bannerBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdrawal_window_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Withdrawal Schedule",
                                tint = bannerFg,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isWithdrawalWindowOpen) {
                                        "Withdrawal Window OPEN Today ($todayDayOrd)"
                                    } else {
                                        "Withdrawals Closed Today ($todayDayOrd)"
                                    },
                                    style = AccountType.TitleMd,
                                    color = bannerFg,
                                )
                                Text(
                                    text = "Allowed monthly payout dates: $withdrawalWindowDesc ($blockedWindowDesc). Min Gift Voucher $minVoucherLabel • Min UPI/Bank $minBankUpiLabel" +
                                        if (billingConfig.minUsageDaysForWithdrawal > 0) {
                                            " • Min ${billingConfig.minUsageDaysForWithdrawal}d usage."
                                        } else {
                                            "."
                                        },
                                    style = AccountType.BodySm,
                                    color = bannerFg,
                                )
                            }
                        }
                    }

                    val canWithdrawNow = isSignedIn && !isReferralBlocked && isWithdrawalWindowOpen && daysRemaining == 0
                    val withdrawBtnLabel = when {
                        !isSignedIn -> "Sign in to Withdraw"
                        isReferralBlocked -> "Withdrawals Disabled"
                        !isWithdrawalWindowOpen -> "Window Closed (Opens $withdrawalWindowDesc)"
                        daysRemaining > 0 -> "Eligible in $daysRemaining day(s)"
                        else -> "Withdraw Funds"
                    }

                    Button(
                        onClick = { showWithdrawDialog = true },
                        enabled = canWithdrawNow,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                            disabledContainerColor = palette.surfaceContainerHigh,
                            disabledContentColor = palette.onSurfaceVariant,
                        ),
                        border = if (!canWithdrawNow) BorderStroke(1.dp, palette.outlineVariant) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_withdraw_dialog_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "Withdraw",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = withdrawBtnLabel,
                            style = AccountType.LabelLg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Withdrawal History Card
            AccountElevatedCard(
                palette = palette,
                modifier = Modifier.testTag("withdrawal_history_card"),
            ) {
                if (withdrawals.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Withdrawal History",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "No withdrawal requests yet. Once you reach the minimum threshold during the open payout window, tap Withdraw Funds above.",
                            style = AccountType.BodyMd,
                            color = palette.onSurfaceVariant,
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Withdrawal History (${withdrawals.size})",
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                            )
                        }
                        withdrawals.take(10).forEach { req ->
                            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            Box(modifier = Modifier.padding(12.dp)) {
                                WithdrawalHistoryRow(
                                    request = req,
                                    onCopyCode = { code ->
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Fasynq Voucher Code", code))
                                        onLocalFeedback("Copied code: $code")
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // TAB 2: APPLIED & TEAM
        if (selectedReferralTab == 2) {
            // Card 1: Applied Referral Code (Locked OR Apply Input OR Sign-In Prompt)
            if (!isSignedIn) {
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.fasynqCardEntrance(delayMillis = 0),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Applied Referral Code",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Sign in with Google in the Account tab to apply a friend's referral code or view linked referrals.",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            } else if (hasAppliedReferral) {
                val appliedCode = userAccount?.referredByCode.orEmpty().ifBlank { "LOCKED" }
                val referrerName = userAccount?.referredByName.orEmpty().takeIf {
                    it.isNotBlank() && !it.equals(appliedCode, ignoreCase = true)
                }

                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier
                        .fasynqCardEntrance(delayMillis = 0)
                        .testTag("referral_applied_locked_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.secondaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked Referral Code",
                                            tint = palette.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Applied Referral Code",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                    Text(
                                        text = "1 code per account • Verified",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.secondaryContainer,
                            ) {
                                Text(
                                    text = "LOCKED",
                                    style = AccountType.LabelSm,
                                    color = palette.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("applied_referral_code_pill"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "REFERRED BY",
                                        style = AccountType.LabelSm,
                                        color = palette.onSurfaceVariant,
                                    )
                                    Text(
                                        text = appliedCode,
                                        style = AccountType.TitleLg,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("referred_by_details_text"),
                                    )
                                    if (!referrerName.isNullOrBlank()) {
                                        Text(
                                            text = referrerName,
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Applied Referral Code", appliedCode))
                                        copiedAppliedCode = true
                                        soundManager.playSoftTick()
                                        onLocalFeedback("Referral code $appliedCode copied")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (copiedAppliedCode) palette.primary else palette.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (copiedAppliedCode) palette.secondaryContainer else palette.cardSurface,
                                        contentColor = palette.primary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.95f),
                                ) {
                                    Icon(
                                        imageVector = if (copiedAppliedCode) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy applied referral code",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (copiedAppliedCode) "Copied!" else "Copy",
                                        style = AccountType.LabelMd,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Only one referral code is allowed per account. Your referrer automatically receives $commissionPctLabel commission whenever you purchase a subscription.",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            } else {
                // Input box to apply a friend's FSQ referral code (once only)
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.fasynqCardEntrance(delayMillis = 0),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.secondaryContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GroupAdd,
                                        contentDescription = "Apply Friend Referral Code",
                                        tint = palette.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Have a Friend's FSQ Referral Code?",
                                    style = AccountType.TitleMd,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "1 code per account • Permanent Lock",
                                    style = AccountType.BodySm,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            text = "Enter your friend's code below. Once applied, it locks permanently on your account (reverse referral is blocked).",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = inputReferralCode,
                                onValueChange = { inputReferralCode = it.uppercase(Locale.US).take(16) },
                                label = { Text("Enter FSQ Code") },
                                singleLine = true,
                                enabled = !isReferralBlocked && isReferralSystemEnabled,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("referral_code_input"),
                            )
                            Button(
                                onClick = {
                                    val now = System.currentTimeMillis()
                                    if (now - lastApplyClickMs >= 1200L) {
                                        lastApplyClickMs = now
                                        onApplyReferralCode(inputReferralCode)
                                        inputReferralCode = ""
                                    }
                                },
                                enabled = inputReferralCode.trim().length >= 6 && !isReferralBlocked && isReferralSystemEnabled,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                    disabledContainerColor = palette.surfaceContainerHigh,
                                    disabledContentColor = palette.onSurfaceVariant,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("apply_referral_code_button"),
                            ) {
                                Text(
                                    text = "Apply & Lock",
                                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // Card 2: Your Referred Users (Unified Divided Card)
            AccountElevatedCard(palette = palette) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Your Referred Users (${referrals.size})",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Total: +${SubscriptionBillingEngine.formatInr(totalEarnedFromSubs)}",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    if (referrals.isEmpty()) {
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        Text(
                            text = "No friends linked yet. Share your FSQ code from Share & Code to start earning $commissionPctLabel recurring commission.",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        referrals.take(20).forEach { ref ->
                            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            val hasPurchases = ref.purchaseCount > 0 || ref.subscriptionCommissionInr > 0.0
                            val friendLabel = ref.referredName.takeIf { it.isNotBlank() }
                                ?: ref.referredFsqId.ifBlank { "Referred User" }
                            val friendSubLabel = buildString {
                                if (ref.referredFsqId.isNotBlank()) append(ref.referredFsqId)
                                if (ref.purchaseCount > 0) {
                                    if (isNotEmpty()) append(" • ")
                                    append("${ref.purchaseCount} subscription purchase(s)")
                                } else {
                                    append(if (isNotEmpty()) " • " else "")
                                    append("No subscription purchased yet")
                                }
                                if (ref.lastPlanName.isNotBlank()) {
                                    append(" • Last: ${ref.lastPlanName}")
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = friendLabel,
                                        style = AccountType.LabelLg,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = friendSubLabel,
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (hasPurchases) palette.secondaryContainer else palette.tertiaryContainer,
                                    ) {
                                        Text(
                                            text = if (hasPurchases) "CREDITED" else "LINKED",
                                            style = AccountType.LabelSm,
                                            color = if (hasPurchases) palette.onSecondaryContainer else palette.onTertiaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = "+${SubscriptionBillingEngine.formatInr(ref.subscriptionCommissionInr)}",
                                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (ref.subscriptionCommissionInr > 0) palette.primary else palette.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog && userAccount != null) {
        WithdrawalRequestDialog(
            availableBalanceInr = availableInr,
            daysRemainingEligibility = daysRemaining,
            config = billingConfig,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { method, amount, brand, upi, accNo, ifsc, holder ->
                onSubmitWithdrawal(method, amount, brand, upi, accNo, ifsc, holder) {
                    showWithdrawDialog = false
                }
            },
        )
    }
}

@Composable
private fun ReferralKpiRow(
    palette: SplashAuthPalette,
    availableInr: Double,
    totalEarnedFromSubs: Double,
    commissionPctLabel: String,
    isWithdrawalWindowOpen: Boolean,
    withdrawalWindowDesc: String,
    linkedCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier
                .weight(1f)
                .testTag("wallet_available_tile"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Available Wallet",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = SubscriptionBillingEngine.formatInr(availableInr),
                    style = AccountType.HeadlineMd,
                    color = palette.primary,
                    maxLines = 1,
                )
                Text(
                    text = if (isWithdrawalWindowOpen) "Payouts open today" else "Opens $withdrawalWindowDesc",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AccountElevatedCard(
            palette = palette,
            modifier = Modifier
                .weight(1f)
                .testTag("wallet_pending_tile"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Commission ($commissionPctLabel)",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = SubscriptionBillingEngine.formatInr(totalEarnedFromSubs),
                    style = AccountType.HeadlineMd,
                    color = palette.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = if (linkedCount == 1) "1 friend linked" else "$linkedCount friends linked",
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
private fun MonthlyMilestonesCard(
    palette: SplashAuthPalette,
    paidReferralsCount: Int,
    billingConfig: BillingConfig,
) {
    val tiers = remember(billingConfig.referralMilestones) {
        billingConfig.referralMilestones.ifEmpty { BillingConfig.DEFAULT_MILESTONES }.sortedBy { it.targetReferrals }
    }
    val nextTier = tiers.firstOrNull { paidReferralsCount < it.targetReferrals } ?: tiers.last()
    val progress = (paidReferralsCount.toFloat() / nextTier.targetReferrals.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    AccountElevatedCard(
        palette = palette,
        modifier = Modifier.testTag("referral_milestones_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = "Monthly Milestones",
                            style = AccountType.TitleMd,
                            color = palette.onSurface,
                        )
                        Text(
                            text = if (paidReferralsCount >= nextTier.targetReferrals) {
                                "Unlocked ${nextTier.label} (+${SubscriptionBillingEngine.formatInr(nextTier.bonusInr)} bonus)"
                            } else {
                                "${nextTier.targetReferrals - paidReferralsCount} more paid referral(s) for +${SubscriptionBillingEngine.formatInr(nextTier.bonusInr)} bonus"
                            },
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = palette.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = palette.primary,
                    trackColor = palette.progressTrack,
                )
            }

            tiers.forEach { tier ->
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                val unlocked = paidReferralsCount >= tier.targetReferrals
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tier.label,
                            style = AccountType.LabelLg,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "${tier.targetReferrals} paid referrals",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (unlocked) {
                            Surface(
                                shape = CircleShape,
                                color = palette.secondaryContainer,
                            ) {
                                Text(
                                    text = "UNLOCKED",
                                    style = AccountType.LabelSm,
                                    color = palette.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = "+${SubscriptionBillingEngine.formatInr(tier.bonusInr)}",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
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
internal fun WithdrawalHistoryRow(
    request: WithdrawalRequest,
    onCopyCode: (String) -> Unit,
) {
    val palette = SplashAuthColors.current
    val statusBg = when (request.status) {
        "SUCCESSFUL" -> palette.secondaryContainer
        "REJECTED" -> palette.errorContainer
        else -> palette.tertiaryContainer
    }
    val statusFg = when (request.status) {
        "SUCCESSFUL" -> palette.onSecondaryContainer
        "REJECTED" -> palette.onErrorContainer
        else -> palette.onTertiaryContainer
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val dateLabel = request.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(1.dp, palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = when (request.method) {
                            "GIFT_VOUCHER" -> Icons.Rounded.CardGiftcard
                            else -> Icons.Rounded.AccountBalance
                        },
                        contentDescription = request.method,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (request.method) {
                                "GIFT_VOUCHER" -> "${request.voucherBrand.ifBlank { "Gift" }} Voucher"
                                "UPI" -> "UPI Payout (${request.upiId})"
                                else -> "Bank Transfer (${request.bankIfsc})"
                            },
                            style = AccountType.LabelLg,
                            color = palette.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = dateLabel,
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = SubscriptionBillingEngine.formatInr(request.amountInr),
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusBg,
                    ) {
                        Text(
                            text = request.status.replace('_', ' '),
                            style = AccountType.LabelSm,
                            color = statusFg,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (request.status == "SUCCESSFUL" && request.voucherCode.isNotBlank()) {
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voucher Code: ${request.voucherCode}",
                            style = AccountType.BodySm.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.primary,
                        )
                        if (request.voucherPin.isNotBlank() || request.voucherExpiryDate.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    request.voucherPin.takeIf { it.isNotBlank() }?.let { "PIN: $it" },
                                    request.voucherExpiryDate.takeIf { it.isNotBlank() }?.let { "Exp: $it" },
                                ).joinToString(" • "),
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = { onCopyCode(request.voucherCode) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Voucher",
                            tint = palette.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Copy",
                            style = AccountType.LabelMd,
                            color = palette.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (request.status == "SUCCESSFUL" && request.utrNumber.isNotBlank()) {
                Text(
                    text = "UTR / Reference: ${request.utrNumber}",
                    style = AccountType.BodySm.copy(fontFamily = FontFamily.Monospace),
                    color = palette.primary,
                )
            }
            if (request.adminNote.isNotBlank()) {
                Text(
                    text = "Admin Note: ${request.adminNote}",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun WithdrawalRequestDialog(
    availableBalanceInr: Double,
    daysRemainingEligibility: Int,
    config: BillingConfig,
    onDismiss: () -> Unit,
    onSubmit: (
        method: String,
        amountInr: Double,
        voucherBrand: String,
        upiId: String,
        bankAccountNumber: String,
        bankIfsc: String,
        accountHolderName: String,
    ) -> Unit,
) {
    val palette = SplashAuthColors.current

    var selectedMethod by remember { mutableStateOf("GIFT_VOUCHER") }
    var voucherBrand by remember { mutableStateOf(ReferralStreakEngine.GIFT_VOUCHER_BRANDS.first()) }
    var amountInput by remember { mutableStateOf(config.minVoucherInr.toInt().toString()) }
    var upiId by remember { mutableStateOf("") }
    var bankAccountNumber by remember { mutableStateOf("") }
    var bankIfsc by remember { mutableStateOf("") }
    var accountHolderName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var lastSubmitTapMs by remember { mutableLongStateOf(0L) }

    val windowDesc = ReferralStreakEngine.withdrawalWindowDescription(config)
    val isWindowOpen = ReferralStreakEngine.isWithdrawalWindowOpen(config)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = "Withdraw Referral Earnings",
                style = AccountType.TitleLg,
                color = palette.onSurface,
            )
        },
        text = {
            val minVoucherLabel = ReferralStreakEngine.formatThresholdInr(config.minVoucherInr)
            val minBankUpiLabel = ReferralStreakEngine.formatThresholdInr(config.minBankUpiInr)
            val blockedDesc = ReferralStreakEngine.blockedWithdrawalDaysDescription(config)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Available Balance: ${SubscriptionBillingEngine.formatInr(availableBalanceInr)}",
                    style = AccountType.TitleMd,
                    color = palette.primary,
                )

                Text(
                    text = "Monthly Payout Window: $windowDesc ($blockedDesc). Amount is deducted immediately on submission.",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )

                if (daysRemainingEligibility > 0) {
                    Text(
                        text = "Minimum ${config.minUsageDaysForWithdrawal}-day usage requirement active ($daysRemainingEligibility day(s) remaining).",
                        style = AccountType.LabelMd,
                        color = palette.tertiary,
                    )
                }

                // Method selector tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "GIFT_VOUCHER" to "Voucher\n(≥$minVoucherLabel)",
                        "UPI" to "UPI\n(≥$minBankUpiLabel)",
                        "BANK" to "Bank\n(≥$minBankUpiLabel)",
                    ).forEach { (key, title) ->
                        val selected = selectedMethod == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.primary else palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) palette.primary else palette.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !isSubmitting) {
                                    selectedMethod = key
                                    amountInput = if (key == "GIFT_VOUCHER") {
                                        config.minVoucherInr.toInt().toString()
                                    } else {
                                        config.minBankUpiInr.toInt().toString()
                                    }
                                    errorMessage = null
                                },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = title,
                                    style = AccountType.LabelSm,
                                    textAlign = TextAlign.Center,
                                    color = if (selected) palette.onPrimary else palette.onSurface,
                                )
                            }
                        }
                    }
                }

                if (selectedMethod == "GIFT_VOUCHER") {
                    Text(
                        text = "Select Voucher Brand",
                        style = AccountType.LabelSm,
                        color = palette.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReferralStreakEngine.GIFT_VOUCHER_BRANDS.chunked(3).forEach { rowBrands ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowBrands.forEach { brand ->
                                    val isSelected = voucherBrand == brand
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) palette.secondaryContainer else palette.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) palette.primary else palette.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .clickable(enabled = !isSubmitting) { voucherBrand = brand },
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = brand,
                                                style = AccountType.LabelSm,
                                                color = if (isSelected) palette.onSecondaryContainer else palette.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowBrands.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8)
                        errorMessage = null
                    },
                    label = { Text("Withdrawal Amount (INR)") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input"),
                )

                if (selectedMethod == "UPI") {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = {
                            upiId = it.take(80)
                            errorMessage = null
                        },
                        label = { Text("UPI ID (e.g. name@okaxis)") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_upi_input"),
                    )
                }

                if (selectedMethod == "BANK") {
                    OutlinedTextField(
                        value = accountHolderName,
                        onValueChange = {
                            accountHolderName = it.take(70)
                            errorMessage = null
                        },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bankAccountNumber,
                        onValueChange = {
                            bankAccountNumber = it.filter { ch -> ch.isDigit() }.take(24)
                            errorMessage = null
                        },
                        label = { Text("Bank Account Number") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bankIfsc,
                        onValueChange = {
                            bankIfsc = it.uppercase(Locale.US).take(15)
                            errorMessage = null
                        },
                        label = { Text("Bank IFSC Code") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = AccountType.BodySm.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.onErrorContainer,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting && isWindowOpen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                ),
                onClick = {
                    val now = System.currentTimeMillis()
                    if (isSubmitting || now - lastSubmitTapMs < 1500L) return@Button
                    val amount = amountInput.toDoubleOrNull() ?: 0.0
                    val validation = ReferralStreakEngine.validateWithdrawal(
                        method = selectedMethod,
                        amountInr = amount,
                        availableBalanceInr = availableBalanceInr,
                        voucherBrand = voucherBrand,
                        upiId = upiId,
                        bankAccountNumber = bankAccountNumber,
                        bankIfsc = bankIfsc,
                        accountHolderName = accountHolderName,
                        daysRemainingEligibility = daysRemainingEligibility,
                        config = config,
                        enforceDateWindow = true,
                    )
                    when (validation) {
                        is WithdrawalValidationResult.Invalid -> {
                            errorMessage = validation.reason
                        }
                        WithdrawalValidationResult.Valid -> {
                            isSubmitting = true
                            lastSubmitTapMs = now
                            onSubmit(
                                selectedMethod,
                                amount,
                                voucherBrand,
                                upiId,
                                bankAccountNumber,
                                bankIfsc,
                                accountHolderName,
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_withdraw_button"),
            ) {
                Text(if (isSubmitting) "Submitting..." else "Submit Request")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
            ) {
                Text("Cancel", color = palette.onSurfaceVariant)
            }
        },
    )
}
