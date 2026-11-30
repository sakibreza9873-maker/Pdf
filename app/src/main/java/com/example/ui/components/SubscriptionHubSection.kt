package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.PaymentAttemptFeedback
import kotlinx.coroutines.delay

@Composable
fun SubscriptionHubSection(
    userAccount: UserAccount?,
    billingConfig: BillingConfig,
    subscriptions: List<SubscriptionRecord>,
    isSignedIn: Boolean,
    lastPaymentAttempt: PaymentAttemptFeedback? = null,
    onPurchasePlan: (SubscriptionPlan) -> Unit,
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val expiresAtMs = userAccount?.subscriptionExpiresAtMs ?: 0L
    val isAdFreeActive = userAccount != null && SubscriptionBillingEngine.isSubscriptionActive(
        isAdFreeFlag = userAccount.isAdFree,
        subscriptionExpiresAtMs = expiresAtMs,
        nowMs = nowMs,
    )

    LaunchedEffect(expiresAtMs, isAdFreeActive) {
        while (expiresAtMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val plans = billingConfig.plans.ifEmpty { BillingConfig.DEFAULT_PLANS }
    var selectedPlanId by remember(plans) {
        mutableStateOf(plans.firstOrNull { it.isFeatured }?.planId ?: plans.first().planId)
    }
    val selectedPlan = plans.firstOrNull { it.planId == selectedPlanId } ?: plans.first()
    val breakdown = remember(selectedPlan, billingConfig.gstPercent, billingConfig.processingFeeInr) {
        SubscriptionBillingEngine.calculateBreakdown(
            plan = selectedPlan,
            gstPercent = billingConfig.gstPercent,
            processingFeeInr = billingConfig.processingFeeInr,
        )
    }

    var reportPendingSub by remember { mutableStateOf<SubscriptionRecord?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
    ) {
        // 1. Active Plan & Live Countdown Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("subscription_status_card"),
            shape = StudioGrid.ShapeLg,
            highlighted = isAdFreeActive,
            contentPadding = PaddingValues(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                LuminousGlassIconBadge(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Subscription plan",
                    boxSize = StudioGrid.IconBoxMd,
                    iconSize = 22.dp,
                    shape = StudioGrid.ShapeSm,
                    active = isAdFreeActive,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                ) {
                    Text(
                        text = when {
                            isAdFreeActive -> "Fasynq Pro · Ad-Free Active"
                            !billingConfig.subscriptionEnabled -> "Fasynq Free · Ad-Supported Access"
                            else -> "Fasynq Free Plan"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (isAdFreeActive && expiresAtMs > nowMs) {
                            "Expires in: ${SubscriptionBillingEngine.formatCountdown(expiresAtMs, nowMs)}"
                        } else if (isAdFreeActive) {
                            "Unlimited Ad-Free Access Enabled"
                        } else if (!billingConfig.subscriptionEnabled) {
                            "All PDF & Image tools are 100% unlocked via light ad support."
                        } else {
                            "Upgrade to remove App Open & Rewarded Ads across all tools."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAdFreeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(highlighted = isAdFreeActive),
                ) {
                    Text(
                        text = "${userAccount?.subscriptionCount ?: subscriptions.size} Plans",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
                    )
                }
            }

            if (isAdFreeActive && expiresAtMs > nowMs) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(highlighted = true),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(StudioGrid.Space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Countdown",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Queue Enabled: Buying a new plan now automatically extends after your current countdown ends.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (!billingConfig.subscriptionEnabled) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subscription_disabled_notice"),
                shape = StudioGrid.ShapeLg,
                contentPadding = PaddingValues(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                ) {
                    LuminousGlassIconBadge(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Ad-supported access",
                        boxSize = StudioGrid.IconBoxSm,
                        iconSize = 18.dp,
                        shape = StudioGrid.ShapeXs,
                        active = true,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Ad-Supported Free Mode Active",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Subscription purchases are currently paused by Admin. Enjoy full PDF & PG Remover tools free with ads.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            if (lastPaymentAttempt != null) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_attempt_feedback_card"),
                    shape = StudioGrid.ShapeLg,
                    highlighted = false,
                    contentPadding = PaddingValues(StudioGrid.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReportProblem,
                            contentDescription = "Payment status",
                            tint = if (lastPaymentAttempt.isCancelled) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lastPaymentAttempt.isCancelled) {
                                    "Payment Cancelled (${lastPaymentAttempt.plan.name})"
                                } else {
                                    "Payment Failed (${lastPaymentAttempt.plan.name})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = lastPaymentAttempt.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Button(
                            onClick = onRetryPayment,
                            enabled = isSignedIn,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = StudioGrid.TouchTarget)
                                .testTag("retry_razorpay_btn"),
                            shape = StudioGrid.ShapeSm,
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text("Retry Payment")
                        }
                        OutlinedButton(
                            onClick = onDismissPaymentFeedback,
                            modifier = Modifier
                                .heightIn(min = StudioGrid.TouchTarget)
                                .testTag("dismiss_payment_feedback_btn"),
                            shape = StudioGrid.ShapeSm,
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            // 2. Dynamic Subscription Plans & Checkout Breakdown
            val checkoutValidation = RazorpayCheckoutHelper.validateCheckoutReady(
                razorpayKeyId = billingConfig.razorpayKeyId,
                paymentMode = billingConfig.razorpayMode,
                amountPaise = breakdown.totalPaise,
                subscriptionEnabled = billingConfig.subscriptionEnabled,
            )
            val canLaunchCheckout = isSignedIn && checkoutValidation.isSuccess

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subscription_plans_card"),
                shape = StudioGrid.ShapeLg,
                contentPadding = PaddingValues(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ad-Free Subscription Plans",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Razorpay ${billingConfig.razorpayMode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

            Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                plans.forEach { plan ->
                    val planBreakdown = SubscriptionBillingEngine.calculateBreakdown(
                        plan = plan,
                        gstPercent = billingConfig.gstPercent,
                        processingFeeInr = billingConfig.processingFeeInr,
                    )
                    val isSelected = plan.planId == selectedPlan.planId
                    Surface(
                        shape = StudioGrid.ShapeMd,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            StudioGlass.glassContainerColor()
                        },
                        border = StudioGlass.cardBorder(highlighted = isSelected),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(StudioGrid.ShapeMd)
                            .clickable { selectedPlanId = plan.planId }
                            .testTag("plan_option_${plan.planId}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(StudioGrid.Space12),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                                ) {
                                    Text(
                                        text = plan.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (planBreakdown.discountPercent > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        ) {
                                            Text(
                                                text = "${planBreakdown.discountPercent}% OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${plan.durationDays} days ad-free access" +
                                        if (plan.badgeText.isNotBlank()) " · ${plan.badgeText}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = SubscriptionBillingEngine.formatInr(plan.baseAmountInr),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (plan.referenceAmountInr > plan.baseAmountInr) {
                                    Text(
                                        text = SubscriptionBillingEngine.formatInr(plan.referenceAmountInr),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = TextDecoration.LineThrough,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Dynamic Billing Summary
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Checkout Billing Summary",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                BillingLineRow("Base Amount (${selectedPlan.name})", SubscriptionBillingEngine.formatInr(breakdown.baseAmountInr))
                if (breakdown.discountPercent > 0) {
                    BillingLineRow(
                        "Savings vs Reference",
                        "-${SubscriptionBillingEngine.formatInr(breakdown.savingsAmountInr)} (${breakdown.discountPercent}% OFF)",
                        highlight = true,
                    )
                }
                BillingLineRow(
                    "GST (${breakdown.gstPercent.toInt()}%)",
                    SubscriptionBillingEngine.formatInr(breakdown.gstAmountInr),
                )
                BillingLineRow(
                    "Payment / Processing Fee",
                    SubscriptionBillingEngine.formatInr(breakdown.processingFeeInr),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Total Payable",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (checkoutValidation.isFailure) {
                Text(
                    text = checkoutValidation.exceptionOrNull()?.localizedMessage
                        ?: "Configure a valid Razorpay Key ID in Admin Panel to enable checkout.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = { onPurchasePlan(selectedPlan) },
                enabled = canLaunchCheckout,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = StudioGrid.TouchTarget)
                    .testTag("subscribe_razorpay_btn"),
                shape = StudioGrid.ShapeSm,
            ) {
                Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(
                    text = if (!isSignedIn) {
                        "Sign In with Google to Subscribe"
                    } else if (checkoutValidation.isFailure) {
                        "Gateway Config Required"
                    } else if (isAdFreeActive) {
                        "Queue & Extend (${SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr)})"
                    } else {
                        "Pay ${SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr)} via Razorpay"
                    },
                )
            }
            }
        }

        // 3. Subscription History & Pending Issue Report
        if (subscriptions.isNotEmpty()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subscription_history_card"),
                shape = StudioGrid.ShapeLg,
                contentPadding = PaddingValues(StudioGrid.CardPadding),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Subscription history",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Subscription History (${subscriptions.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                subscriptions.take(10).forEachIndexed { idx, sub ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${sub.planName} · ${SubscriptionBillingEngine.formatInr(sub.totalPayableInr)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "ID: ${sub.subscriptionId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (sub.razorpayPaymentId.isNotBlank()) {
                                    Text(
                                        text = "Ref: ${sub.razorpayPaymentId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (sub.failureReason.isNotBlank() && sub.status in setOf("CANCELLED", "FAILED")) {
                                    Text(
                                        text = sub.failureReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sub.status == "FAILED") {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.tertiary
                                        },
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = StudioGlass.glassContainerColor(),
                                border = StudioGlass.cardBorder(highlighted = sub.status in setOf("ACTIVE", "GRANTED", "QUEUED")),
                            ) {
                                Text(
                                    text = sub.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (sub.status) {
                                        "ACTIVE", "GRANTED" -> MaterialTheme.colorScheme.primary
                                        "PENDING", "CANCELLED" -> MaterialTheme.colorScheme.tertiary
                                        "FAILED" -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (sub.status == "PENDING") {
                            OutlinedButton(
                                onClick = { reportPendingSub = sub },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = StudioGrid.TouchTarget)
                                    .testTag("report_pending_sub_${sub.subscriptionId}"),
                                shape = StudioGrid.ShapeSm,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.tertiary,
                                ),
                            ) {
                                Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(StudioGrid.Space8))
                                Text("Report Issue (Pending Payment)")
                            }
                        }
                    }
                    if (idx < subscriptions.take(10).lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    // Pending Subscription Report Issue Instruction Popup
    val pendingTarget = reportPendingSub
    if (pendingTarget != null) {
        AlertDialog(
            onDismissRequest = { reportPendingSub = null },
            containerColor = StudioGlass.modalContainerColor(),
            title = { Text("Report Pending Subscription") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8)) {
                    Text(
                        text = "If your payment was deducted and this subscription is still Pending, our Minesaf.in billing desk can verify and activate it manually.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "Tap Continue to open your email app pre-filled with:\n" +
                            "• Subscription ID: ${pendingTarget.subscriptionId}\n" +
                            "• User ID: ${userAccount?.fsqId?.ifBlank { userAccount.userId } ?: pendingTarget.userId}\n" +
                            "• User Email: ${userAccount?.email?.ifBlank { pendingTarget.userEmail } ?: "Not set"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Important: Please attach your bank or UPI payment screenshot in the email before sending.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RazorpayCheckoutHelper.launchPendingIssueEmail(
                            context = context,
                            supportEmail = billingConfig.supportEmail,
                            subscriptionId = pendingTarget.subscriptionId,
                            fsqId = userAccount?.fsqId.orEmpty(),
                            userUid = userAccount?.userId ?: pendingTarget.userId,
                            userEmail = userAccount?.email?.ifBlank { pendingTarget.userEmail }.orEmpty(),
                            planName = pendingTarget.planName,
                            totalPayableInr = pendingTarget.totalPayableInr,
                        )
                        reportPendingSub = null
                    },
                    modifier = Modifier.testTag("confirm_report_pending_email"),
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportPendingSub = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun BillingLineRow(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
