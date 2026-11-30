package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.WithdrawalRequest
import com.example.data.referral.ReferralStreakEngine
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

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
        bankAccount: String,
        bankIfsc: String,
        holderName: String,
        onDone: () -> Unit,
    ) -> Unit,
    onLocalFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var referralInput by remember { mutableStateOf("") }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    val fsqCode = userAccount?.fsqId?.takeIf { it.isNotBlank() } ?: "Sign in to generate"
    val streakCount = userAccount?.streakCount ?: 0
    val streakStatus = userAccount?.streakStatus ?: "NONE"
    val streakWindowDaysLeft = ReferralStreakEngine.daysRemainingInStreakWindow(
        streakStartAtMs = userAccount?.streakStartAtMs ?: 0L,
    )
    val joinedMs = userAccount?.referralJoinedAtMs?.takeIf { it > 0L }
        ?: (userAccount?.createdAt?.toDate()?.time ?: 0L)
    val daysRemaining = ReferralStreakEngine.daysRemainingForWithdrawalEligibility(
        accountCreatedAtMs = joinedMs,
        minUsageDays = billingConfig.minUsageDaysForWithdrawal,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("referral_rewards_card"),
            shape = StudioGrid.ShapeLg,
            contentPadding = PaddingValues(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                LuminousGlassIconBadge(
                    imageVector = Icons.Rounded.GroupAdd,
                    contentDescription = "Referral program",
                    boxSize = StudioGrid.IconBoxMd,
                    iconSize = 20.dp,
                    shape = StudioGrid.ShapeSm,
                    active = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Refer & Earn · Rewards Wallet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Both you & friend get ₹${billingConfig.signupBonusInr.toInt()} (7-day streak) + up to ₹${billingConfig.commission1yInr.toInt()} per plan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Permanent FSQ... Code & Share CTA
            Surface(
                shape = StudioGrid.ShapeMd,
                color = StudioGlass.glassContainerColor(),
                border = StudioGlass.cardBorder(highlighted = isSignedIn),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Your Permanent Fasynq ID & Code",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = fsqCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
                        IconButton(
                            onClick = {
                                if (isSignedIn && userAccount?.fsqId?.isNotBlank() == true) {
                                    copyToClipboard(context, "Fasynq Referral Code", userAccount.fsqId)
                                    onLocalFeedback("Copied referral code ${userAccount.fsqId}")
                                }
                            },
                            modifier = Modifier
                                .size(StudioGrid.TouchTarget)
                                .testTag("copy_fsq_code_btn"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy referral code")
                        }
                        IconButton(
                            onClick = {
                                if (isSignedIn && userAccount?.fsqId?.isNotBlank() == true) {
                                    val shareText = ReferralStreakEngine.buildReferralShareMessage(
                                        referralCode = userAccount.fsqId,
                                        officialShareUrl = billingConfig.officialShareUrl,
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Fasynq Referral"))
                                }
                            },
                            modifier = Modifier
                                .size(StudioGrid.TouchTarget)
                                .testTag("share_fsq_code_btn"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share referral link")
                        }
                    }
                }
            }

            // Wallet Balances Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                WalletMetricTile(
                    label = "Available",
                    value = SubscriptionBillingEngine.formatInr(userAccount?.walletAvailableInr ?: 0.0),
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                )
                WalletMetricTile(
                    label = "In Process",
                    value = SubscriptionBillingEngine.formatInr(userAccount?.walletPendingInr ?: 0.0),
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                )
                WalletMetricTile(
                    label = "Referrals",
                    value = "${maxOf(userAccount?.totalReferrals ?: 0, referrals.size)}",
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                )
            }

            // Commission Tier Info
            Text(
                text = "Subscription Rewards: 30 Days = ₹${billingConfig.commission30dInr.toInt()} · " +
                    "3 Months = ₹${billingConfig.commission3mInr.toInt()} · " +
                    "1 Year = ₹${billingConfig.commission1yInr.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 7-Day Consecutive Streak Tracker with 15-Day Expiry Countdown
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "7-Day Consecutive Streak",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = when (streakStatus) {
                            "COMPLETED" -> "Completed (7/7) · ₹${billingConfig.signupBonusInr.toInt()} unlocked"
                            "EXPIRED" -> "Expired (>15d) · ₹0"
                            "IN_PROGRESS" -> "Day $streakCount/7 · ${streakWindowDaysLeft}d left"
                            else -> "Apply a code to start"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when (streakStatus) {
                            "COMPLETED" -> MaterialTheme.colorScheme.primary
                            "EXPIRED" -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (day in 1..ReferralStreakEngine.STREAK_TARGET_DAYS) {
                        val completed = streakCount >= day && streakStatus != "EXPIRED"
                        Surface(
                            shape = CircleShape,
                            color = if (completed) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            } else {
                                StudioGlass.glassContainerColor()
                            },
                            border = StudioGlass.cardBorder(highlighted = completed),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (completed) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Day $day complete",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Text(
                                        text = "D$day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = if (streakStatus == "EXPIRED") {
                        "15-day streak window expired without 7 consecutive days — ₹0 awarded for this referral."
                    } else {
                        "Both users get ₹${billingConfig.signupBonusInr.toInt()} In Process. Open Fasynq 7 consecutive days within 15 days to unlock — missing 1 day resets to Day 1; failing within 15 days expires with ₹0."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (streakStatus == "EXPIRED") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Apply Referral Code Input (if not already linked)
            if (isSignedIn && userAccount?.referredByUid.isNullOrBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    OutlinedTextField(
                        value = referralInput,
                        onValueChange = { if (it.length <= 24) referralInput = it.uppercase() },
                        label = { Text("Enter Referral Code (FSQ...)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("referral_code_input"),
                    )
                    Button(
                        onClick = {
                            onApplyReferralCode(referralInput)
                            referralInput = ""
                        },
                        enabled = referralInput.trim().length >= 6,
                        modifier = Modifier
                            .heightIn(min = StudioGrid.TouchTarget)
                            .testTag("apply_referral_btn"),
                        shape = StudioGrid.ShapeSm,
                    ) {
                        Text("Apply")
                    }
                }
            } else if (!userAccount?.referredByCode.isNullOrBlank()) {
                Text(
                    text = "Referred by code: ${userAccount?.referredByCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Referral List & Per-Referral Streak/Reward Details
            if (referrals.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Your Referrals (${referrals.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                referrals.take(10).forEach { ref ->
                    val refDaysLeft = ReferralStreakEngine.daysRemainingInStreakWindow(ref.eligibilityStartsAtMs)
                    val isExpired = ref.streakStatus == "EXPIRED" || ref.signupBonusStatus == "EXPIRED"
                    val isCredited = ref.signupBonusStatus == "CREDITED"
                    val statusLabel = when {
                        isExpired -> "Expired · ₹0"
                        isCredited -> "₹${ref.signupBonusInr.toInt()} Credited"
                        ref.streakStatus == "COMPLETED" -> "7/7 Done · Pending Credit"
                        else -> "In Process · ${refDaysLeft}d left"
                    }
                    Surface(
                        shape = StudioGrid.ShapeSm,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = isCredited),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(StudioGrid.Space12),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ref.referredFsqId.ifBlank { ref.referredUid.take(10) },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isExpired -> MaterialTheme.colorScheme.error
                                        isCredited -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            Text(
                                text = "Streak: ${ref.streakDays}/7 days" +
                                    if (ref.subscriptionCommissionInr > 0.0) {
                                        " · Plan Commission: ${SubscriptionBillingEngine.formatInr(ref.subscriptionCommissionInr)}"
                                    } else {
                                        " · Reward: ${if (isExpired) "₹0" else "₹${ref.signupBonusInr.toInt()} each"}"
                                    },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Withdraw Button + Eligibility & Updated Limits Note
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = if (daysRemaining > 0) {
                    "Withdrawal eligibility: $daysRemaining day(s) remaining in ${billingConfig.minUsageDaysForWithdrawal}-day minimum usage period. Limits: Gift Voucher ≥ ₹${billingConfig.minVoucherInr.toInt()} · Bank/UPI ≥ ₹${billingConfig.minBankUpiInr.toInt()}."
                } else {
                    "Eligible for Gift Voucher (min ₹${billingConfig.minVoucherInr.toInt()}) & Bank/UPI (min ₹${billingConfig.minBankUpiInr.toInt()})."
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (daysRemaining == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { showWithdrawDialog = true },
                enabled = isSignedIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = StudioGrid.TouchTarget)
                    .testTag("open_withdraw_dialog_btn"),
                shape = StudioGrid.ShapeSm,
            ) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text("Withdraw Rewards (Voucher ₹${billingConfig.minVoucherInr.toInt()}+ / UPI & Bank ₹${billingConfig.minBankUpiInr.toInt()}+)")
            }

            // Withdrawal & Gift Voucher Status History
            if (withdrawals.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Withdrawal & Voucher History",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                withdrawals.take(8).forEach { wd ->
                    Surface(
                        shape = StudioGrid.ShapeSm,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = wd.status == "SUCCESSFUL"),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(StudioGrid.Space12),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (wd.method == "GIFT_VOUCHER") {
                                        "${wd.voucherBrand} Voucher · ${SubscriptionBillingEngine.formatInr(wd.amountInr)}"
                                    } else {
                                        "${wd.method} · ${SubscriptionBillingEngine.formatInr(wd.amountInr)}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = when (wd.status) {
                                        "SUCCESSFUL" -> "Successful"
                                        "REJECTED" -> "Rejected"
                                        else -> "In Process"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (wd.status == "SUCCESSFUL") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (wd.status == "SUCCESSFUL" && wd.method == "GIFT_VOUCHER" && wd.voucherCode.isNotBlank()) {
                                Text(
                                    text = "Code: ${wd.voucherCode} | Expiry: ${wd.voucherExpiryDate.ifBlank { "N/A" }}" +
                                        if (wd.voucherPin.isNotBlank()) " | PIN: ${wd.voucherPin}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                TextButton(
                                    onClick = {
                                        copyToClipboard(context, "Voucher Code", wd.voucherCode)
                                        onLocalFeedback("Copied voucher code ${wd.voucherCode}")
                                    },
                                ) {
                                    Text("Copy Voucher Code")
                                }
                            }
                            if (wd.status == "SUCCESSFUL" && wd.method != "GIFT_VOUCHER" && wd.utrNumber.isNotBlank()) {
                                Text(
                                    text = "UTR / Transaction UID: ${wd.utrNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (wd.adminNote.isNotBlank()) {
                                Text(
                                    text = "Note: ${wd.adminNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog) {
        WithdrawalRequestDialog(
            availableBalanceInr = userAccount?.walletAvailableInr ?: 0.0,
            billingConfig = billingConfig,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { method, amount, brand, upi, acc, ifsc, holder ->
                onSubmitWithdrawal(method, amount, brand, upi, acc, ifsc, holder) {
                    showWithdrawDialog = false
                }
            },
        )
    }
}

@Composable
private fun WalletMetricTile(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = StudioGrid.ShapeSm,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(highlighted = highlighted),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun WithdrawalRequestDialog(
    availableBalanceInr: Double,
    billingConfig: BillingConfig,
    onDismiss: () -> Unit,
    onSubmit: (String, Double, String, String, String, String, String) -> Unit,
) {
    var method by remember { mutableStateOf("GIFT_VOUCHER") }
    var amountText by remember { mutableStateOf("") }
    var voucherBrand by remember { mutableStateOf(ReferralStreakEngine.GIFT_VOUCHER_BRANDS.first()) }
    var upiId by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var bankIfsc by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        title = { Text("Withdraw Referral Rewards") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                Text(
                    text = "Available Balance: ${SubscriptionBillingEngine.formatInr(availableBalanceInr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("GIFT_VOUCHER" to "Voucher", "UPI" to "UPI", "BANK" to "Bank").forEach { (id, lbl) ->
                        FilterChip(
                            selected = method == id,
                            onClick = { method = id },
                            label = { Text(lbl) },
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = {
                        val minAmt = if (method == "GIFT_VOUCHER") billingConfig.minVoucherInr else billingConfig.minBankUpiInr
                        Text("Amount in INR (Min ₹${minAmt.toInt()})")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (method == "GIFT_VOUCHER") {
                    Text("Select Voucher Brand", style = MaterialTheme.typography.labelSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ReferralStreakEngine.GIFT_VOUCHER_BRANDS.chunked(3).forEach { rowBrands ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowBrands.forEach { b ->
                                    FilterChip(
                                        selected = voucherBrand == b,
                                        onClick = { voucherBrand = b },
                                        label = { Text(b) },
                                    )
                                }
                            }
                        }
                    }
                } else if (method == "UPI") {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (e.g. name@okaxis)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bankAccount,
                        onValueChange = { bankAccount = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Bank Account Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bankIfsc,
                        onValueChange = { bankIfsc = it.uppercase() },
                        label = { Text("IFSC Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    onSubmit(method, amount, voucherBrand, upiId, bankAccount, bankIfsc, holderName)
                },
                modifier = Modifier.testTag("submit_withdrawal_btn"),
            ) {
                Text("Submit Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
