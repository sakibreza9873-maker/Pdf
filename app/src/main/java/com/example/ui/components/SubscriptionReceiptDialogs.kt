package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionRecord
import com.example.ui.screens.AccountElevatedCard
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.SplashAuthPalette
import com.example.ui.screens.copyAccountClipboardText
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.rememberReducedMotion
import com.example.viewmodel.CheckoutConnectingState
import kotlinx.coroutines.launch

@Composable
internal fun SubscriptionReceiptCardItem(
    palette: SplashAuthPalette,
    sub: SubscriptionRecord,
    slotBadge: String?,
    daysUntilAutoDelete: Int,
    onCopyId: (String) -> Unit,
    onViewReceipt: (SubscriptionRecord) -> Unit,
    onReportIssue: (SubscriptionRecord) -> Unit,
) {
    val resolvedId = sub.subscriptionId.ifBlank { sub.id }
    val statusBg = when (sub.status) {
        "ACTIVE", "GRANTED", "QUEUED" -> palette.secondaryContainer
        "PENDING", "CANCELLED" -> palette.tertiaryContainer
        "FAILED", "INVALID" -> palette.errorContainer
        else -> palette.surfaceContainerLow
    }
    val statusFg = when (sub.status) {
        "ACTIVE", "GRANTED", "QUEUED" -> palette.onSecondaryContainer
        "PENDING", "CANCELLED" -> palette.onTertiaryContainer
        "FAILED", "INVALID" -> palette.onErrorContainer
        else -> palette.onSurfaceVariant
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "${sub.planName} • ${SubscriptionBillingEngine.formatInr(sub.totalPayableInr)}",
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable { onCopyId(resolvedId) },
                ) {
                    Text(
                        text = "Subscription ID: $resolvedId",
                        style = AccountType.LabelMd,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Subscription ID",
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (sub.razorpayPaymentId.isNotBlank()) {
                    Text(
                        text = "Payment ID: ${sub.razorpayPaymentId}",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (sub.expiresAtMs > 0L) {
                    Text(
                        text = "Valid: ${SubscriptionBillingEngine.formatEpochDateTime(sub.startsAtMs)} → ${SubscriptionBillingEngine.formatEpochDateTime(sub.expiresAtMs)}",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                }
                if (sub.failureReason.isNotBlank() && sub.status in setOf("CANCELLED", "FAILED", "INVALID")) {
                    Text(
                        text = sub.failureReason,
                        style = AccountType.BodySm,
                        color = if (sub.status in setOf("FAILED", "INVALID")) palette.onErrorContainer else palette.tertiary,
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = statusBg,
                ) {
                    Text(
                        text = sub.status,
                        style = AccountType.LabelSm,
                        color = statusFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (slotBadge != null) {
                    Surface(
                        shape = CircleShape,
                        color = palette.secondaryContainer,
                    ) {
                        Text(
                            text = slotBadge,
                            style = AccountType.LabelSm,
                            color = palette.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = "Deletes in ${daysUntilAutoDelete}d",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onViewReceipt(sub) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.surfaceContainerLow,
                    contentColor = palette.onSurface,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("view_receipt_sub_$resolvedId"),
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Receipt & Details",
                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (sub.status == "PENDING") {
                OutlinedButton(
                    onClick = { onReportIssue(sub) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.tertiaryContainer,
                        contentColor = palette.onTertiaryContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_pending_sub_$resolvedId"),
                ) {
                    Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Report Issue",
                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AllSubscriptionsReceiptsDialog(
    subscriptions: List<SubscriptionRecord>,
    planSlots: SubscriptionBillingEngine.UserPlanSlotStatus,
    nowMs: Long,
    onCopyId: (String) -> Unit,
    onInspectReceipt: (SubscriptionRecord) -> Unit,
    onReportIssue: (SubscriptionRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filteredSubs = remember(subscriptions, selectedFilter) {
        when (selectedFilter) {
            "SUCCESS" -> subscriptions.filter {
                it.status.uppercase() in setOf("ACTIVE", "GRANTED", "QUEUED", "SUCCESS", "SUCCESSFUL")
            }
            "PENDING" -> subscriptions.filter { it.status.equals("PENDING", ignoreCase = true) }
            "CLOSED" -> subscriptions.filter {
                it.status.uppercase() in setOf("CANCELLED", "FAILED", "INVALID", "EXPIRED")
            }
            else -> subscriptions
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("all_subscriptions_receipts_dialog"),
            color = palette.surface,
        ) {
            Scaffold(
                containerColor = palette.surface,
                topBar = {
                    Surface(
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_all_receipts_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Close all receipts",
                                    tint = palette.onSurface,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Subscriptions & Receipts",
                                    style = AccountType.TitleLg,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "${subscriptions.size} records • Auto-deletes every 40 days",
                                    style = AccountType.BodySm,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val filters = listOf(
                            "ALL" to "All (${subscriptions.size})",
                            "SUCCESS" to "Successful",
                            "PENDING" to "Pending",
                            "CLOSED" to "Failed / Closed",
                        )
                        items(filters, key = { it.first }) { (key, label) ->
                            val selected = selectedFilter == key
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFilter = key },
                                label = { Text(label, style = AccountType.LabelMd) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.secondaryContainer,
                                    selectedLabelColor = palette.onSecondaryContainer,
                                ),
                                modifier = Modifier.testTag("receipt_filter_${key.lowercase()}"),
                            )
                        }
                    }

                    if (filteredSubs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No transactions found in the last 40 days for this filter.",
                                style = AccountType.BodyMd,
                                color = palette.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("all_receipts_lazy_column"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(
                                items = filteredSubs,
                                key = { index, item -> item.subscriptionId.ifBlank { item.id }.ifBlank { "row_$index" } },
                            ) { _, sub ->
                                val resolvedId = sub.subscriptionId.ifBlank { sub.id }
                                AccountElevatedCard(palette = palette) {
                                    Box(modifier = Modifier.padding(16.dp)) {
                                        SubscriptionReceiptCardItem(
                                            palette = palette,
                                            sub = sub,
                                            slotBadge = planSlots.slotLabelFor(resolvedId),
                                            daysUntilAutoDelete = SubscriptionBillingEngine.daysUntilReceiptAutoDelete(sub, nowMs),
                                            onCopyId = onCopyId,
                                            onViewReceipt = onInspectReceipt,
                                            onReportIssue = onReportIssue,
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
}

@Composable
fun SubscriptionReceiptDetailsDialog(
    subscription: SubscriptionRecord,
    slotLabel: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current
    val resolvedSubId = subscription.subscriptionId.ifBlank { subscription.id }
    val isSuccessful = subscription.status.uppercase() in setOf("ACTIVE", "GRANTED", "QUEUED", "SUCCESS", "SUCCESSFUL")

    val reduceMotion = rememberReducedMotion()
    val dialogScale = remember { Animatable(if (reduceMotion) 1f else 0.92f) }
    val dialogAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(resolvedSubId, reduceMotion) {
        if (reduceMotion) {
            dialogScale.snapTo(1f)
            dialogAlpha.snapTo(1f)
        } else {
            launch {
                dialogScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.78f, stiffness = 260f),
                )
            }
            launch {
                dialogAlpha.animateTo(1f, tween(180))
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    scaleX = dialogScale.value
                    scaleY = dialogScale.value
                    alpha = dialogAlpha.value
                }
                .testTag("subscription_receipt_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isSuccessful) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PaymentSuccessLottieAnimation(
                            triggerKey = "${resolvedSubId}_${subscription.razorpayPaymentId}",
                            canvasSize = 104.dp,
                        )
                        Text(
                            text = "Payment Verified & Plan Activated!",
                            style = AccountType.TitleLg,
                            color = palette.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${subscription.planName} • $slotLabel",
                            style = AccountType.LabelMd,
                            color = palette.primary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.secondaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = "Subscription Receipt",
                                    tint = palette.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Subscription Order Details",
                                style = AccountType.TitleLg,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "${subscription.planName} • $slotLabel",
                                style = AccountType.LabelMd,
                                color = palette.primary,
                            )
                        }
                    }
                }

                // Copyable Subscription ID & Payment ID Box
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { copyAccountClipboardText(context, "Subscription ID", resolvedSubId) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SUBSCRIPTION ID",
                                    style = AccountType.LabelSm,
                                    color = palette.onSurfaceVariant,
                                )
                                Text(
                                    text = resolvedSubId,
                                    style = AccountType.TitleMd,
                                    color = palette.primary,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Subscription ID",
                                        tint = palette.onSecondaryContainer,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "Copy ID",
                                        style = AccountType.LabelSm,
                                        color = palette.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        if (subscription.razorpayPaymentId.isNotBlank()) {
                            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        copyAccountClipboardText(context, "Razorpay Payment ID", subscription.razorpayPaymentId)
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RAZORPAY PAYMENT ID",
                                        style = AccountType.LabelSm,
                                        color = palette.onSurfaceVariant,
                                    )
                                    Text(
                                        text = subscription.razorpayPaymentId,
                                        style = AccountType.BodyMd.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.onSurface,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Payment ID",
                                    tint = palette.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Plan Schedule & Breakdown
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
                        BillingLineRow(palette, "Status", subscription.status, highlight = isSuccessful)
                        BillingLineRow(palette, "Assigned Plan Slot", slotLabel, highlight = true)
                        BillingLineRow(palette, "Plan Duration", "${subscription.durationDays} Days")
                        if (subscription.startsAtMs > 0L) {
                            BillingLineRow(
                                palette,
                                "Activation Date",
                                SubscriptionBillingEngine.formatEpochDateTime(subscription.startsAtMs),
                            )
                        }
                        if (subscription.expiresAtMs > 0L) {
                            BillingLineRow(
                                palette,
                                "Valid Until",
                                SubscriptionBillingEngine.formatEpochDateTime(subscription.expiresAtMs),
                                highlight = true,
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        BillingLineRow(
                            palette,
                            "Base Plan Amount",
                            SubscriptionBillingEngine.formatInr(subscription.baseAmountInr),
                        )
                        BillingLineRow(
                            palette,
                            "GST (${subscription.gstPercent.toInt()}%)",
                            SubscriptionBillingEngine.formatInr(subscription.gstAmountInr),
                        )
                        BillingLineRow(
                            palette,
                            "Gateway & Platform Fee",
                            SubscriptionBillingEngine.formatInr(subscription.processingFeeInr),
                        )
                        BillingLineRow(
                            palette,
                            "Total Paid",
                            SubscriptionBillingEngine.formatInr(subscription.totalPayableInr),
                            highlight = true,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("Fasynq Pro Subscription Receipt")
                                appendLine("Subscription ID: $resolvedSubId")
                                if (subscription.razorpayPaymentId.isNotBlank()) {
                                    appendLine("Payment ID: ${subscription.razorpayPaymentId}")
                                }
                                appendLine("Plan: ${subscription.planName} ($slotLabel)")
                                appendLine("Amount: ${SubscriptionBillingEngine.formatInr(subscription.totalPayableInr)}")
                                if (subscription.expiresAtMs > 0L) {
                                    append("Valid Until: ${SubscriptionBillingEngine.formatEpochDateTime(subscription.expiresAtMs)}")
                                }
                            }
                            copyAccountClipboardText(context, "Subscription Receipt", summary)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Copy Receipt",
                            style = AccountType.LabelMd,
                            color = palette.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("close_receipt_dialog_btn"),
                    ) {
                        Text(
                            text = "Done",
                            style = AccountType.LabelLg,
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
internal fun BillingLineRow(
    palette: SplashAuthPalette,
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = AccountType.BodySm,
            color = palette.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = AccountType.BodySm.copy(
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (highlight) palette.primary else palette.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun RazorpayConnectingDialog(
    state: CheckoutConnectingState,
) {
    val palette = SplashAuthColors.current
    val reduceMotion = rememberReducedMotion()
    val connScale = remember { Animatable(if (reduceMotion) 1f else 0.93f) }
    val connAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            connScale.snapTo(1f)
            connAlpha.snapTo(1f)
        } else {
            launch { connScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 260f)) }
            launch { connAlpha.animateTo(1f, tween(160)) }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        AccountElevatedCard(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = connScale.value
                    scaleY = connScale.value
                    alpha = connAlpha.value
                }
                .testTag("razorpay_connecting_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.isVerifying) {
                    FasynqSecurityShieldVectorIllustration(
                        modifier = Modifier
                            .width(120.dp)
                            .heightIn(min = 76.dp),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(60.dp),
                            strokeWidth = 3.dp,
                            color = palette.primary,
                        )
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = palette.secondaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = "Connecting to Razorpay payment gateway",
                                    tint = palette.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    text = state.statusMessage,
                    style = AccountType.TitleMd,
                    textAlign = TextAlign.Center,
                    color = palette.onSurface,
                )
                Text(
                    text = if (state.isVerifying) {
                        "Confirming transaction for ${state.planName} (${SubscriptionBillingEngine.formatInr(state.totalPayableInr)})"
                    } else {
                        "Preparing secure checkout for ${state.planName} (${SubscriptionBillingEngine.formatInr(state.totalPayableInr)})"
                    },
                    style = AccountType.BodySm,
                    textAlign = TextAlign.Center,
                    color = palette.onSurfaceVariant,
                )
                Text(
                    text = if (state.isVerifying) {
                        "Never closing early — Pro unlocks immediately once verification completes."
                    } else {
                        "Please wait while the payment page opens smoothly."
                    },
                    style = AccountType.LabelSm,
                    textAlign = TextAlign.Center,
                    color = palette.primary,
                )
            }
        }
    }
}
