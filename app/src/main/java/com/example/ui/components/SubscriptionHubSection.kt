package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlin.math.roundToInt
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.billing.FasynqPaymentMethod
import com.example.data.billing.FasynqPaymentMethodState
import com.example.data.billing.PromoCodeConfig
import com.example.data.billing.RazorpayCheckoutHelper
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.screens.AccountElevatedCard
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.SplashAuthPalette
import com.example.ui.screens.copyAccountClipboardText
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.fasynqPressScale
import com.example.ui.theme.rememberReducedMotion
import com.example.viewmodel.PaymentAttemptFeedback
import kotlinx.coroutines.delay

@Composable
fun SubscriptionHubSection(
    userAccount: UserAccount?,
    billingConfig: BillingConfig,
    subscriptions: List<SubscriptionRecord>,
    isSignedIn: Boolean,
    latestCompletedReceipt: SubscriptionRecord? = null,
    lastPaymentAttempt: PaymentAttemptFeedback? = null,
    isPaymentInProgress: Boolean = false,
    inFlightSubscriptionId: String? = null,
    onPurchasePlan: (SubscriptionPlan) -> Unit,
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    appliedPromo: PromoCodeConfig? = null,
    onApplyPromo: (PromoCodeConfig) -> Unit = {},
    onClearPromo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val soundManager = LocalSoundEffectManager.current
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    val visibleSubscriptions = remember(subscriptions, inFlightSubscriptionId) {
        if (inFlightSubscriptionId.isNullOrBlank()) {
            subscriptions
        } else {
            subscriptions.filterNot { it.subscriptionId == inFlightSubscriptionId }
        }
    }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val planSlots = remember(subscriptions, nowMs) {
        SubscriptionBillingEngine.resolvePlanSlots(subscriptions, nowMs)
    }
    val activeSubRecord = planSlots.activePlan
    val backupSubRecord = planSlots.backupPlan
    val latestExpiryMs = planSlots.unexpiredPlans.maxOfOrNull { it.expiresAtMs } ?: 0L
    val expiresAtMs = maxOf(userAccount?.subscriptionExpiresAtMs ?: 0L, latestExpiryMs)
    val isAdFreeActive = (
        userAccount != null && SubscriptionBillingEngine.isSubscriptionActive(
            isAdFreeFlag = userAccount.isAdFree,
            subscriptionExpiresAtMs = userAccount.subscriptionExpiresAtMs,
            nowMs = nowMs,
        )
        ) || planSlots.unexpiredPlans.isNotEmpty()
    val activePlanLabel = remember(userAccount, activeSubRecord) {
        activeSubRecord?.planName?.takeIf { it.isNotBlank() }
            ?: userAccount?.activePlanName?.takeIf { it.isNotBlank() }
            ?: "Ad-Free"
    }

    LaunchedEffect(expiresAtMs, isAdFreeActive) {
        while (expiresAtMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val plans = billingConfig.plans.ifEmpty { BillingConfig.DEFAULT_PLANS }
    var selectedPlanId by remember {
        mutableStateOf(plans.firstOrNull { it.isFeatured }?.planId ?: plans.first().planId)
    }
    LaunchedEffect(plans) {
        if (plans.none { it.planId == selectedPlanId }) {
            selectedPlanId = plans.firstOrNull { it.isFeatured }?.planId ?: plans.first().planId
        }
    }
    val selectedPlan = plans.firstOrNull { it.planId == selectedPlanId } ?: plans.first()
    val breakdown = remember(selectedPlan, billingConfig.gstPercent, billingConfig.processingFeeInr, appliedPromo) {
        SubscriptionBillingEngine.calculateBreakdown(
            plan = selectedPlan,
            gstPercent = billingConfig.gstPercent,
            processingFeeInr = billingConfig.processingFeeInr,
            promoCode = appliedPromo,
        )
    }

    var reportPendingSub by remember { mutableStateOf<SubscriptionRecord?>(null) }
    var inspectedReceiptSub by remember { mutableStateOf<SubscriptionRecord?>(null) }
    var dismissedCelebrationSubId by remember { mutableStateOf<String?>(null) }
    var showAllReceiptsScreen by remember { mutableStateOf(false) }

    val recentSubscriptions = remember(visibleSubscriptions, nowMs) {
        SubscriptionBillingEngine.filterReceiptsWithin40Days(visibleSubscriptions, nowMs)
    }
    val previewSubscriptions = remember(recentSubscriptions) {
        recentSubscriptions.take(3)
    }
    val latestVerifiedSub = remember(latestCompletedReceipt, activeSubRecord, backupSubRecord) {
        latestCompletedReceipt
            ?: backupSubRecord
            ?: activeSubRecord
    }

    var selectedPlanPanel by rememberSaveable { mutableIntStateOf(0) } // 0 = Choose Plan, 1 = My Slots, 2 = Receipts

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Secondary 3-Tab Subscriptions Selector with Elastic Sliding Pill (Choose Plan | My Slots (X/2) | Receipts (N))
        val reducePlanMotion = rememberReducedMotion()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fasynqCardEntrance(delayMillis = 0)
                .testTag("plans_section_selector"),
            shape = StudioGrid.ShapeBentoTile,
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            val planTabs = listOf(
                "Choose Plan",
                "My Slots (${planSlots.usedSlots}/${planSlots.maxAllowed})",
                "Receipts (${recentSubscriptions.size})",
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
            ) {
                val gap = 4.dp
                val slotW = ((maxWidth - gap * 2) / 3f).coerceAtLeast(0.dp)
                val pillX by animateDpAsState(
                    targetValue = (slotW + gap) * selectedPlanPanel,
                    animationSpec = if (reducePlanMotion) tween(0) else spring(
                        dampingRatio = 0.76f,
                        stiffness = 210f,
                    ),
                    label = "plans_section_pill_x",
                )
                Box(
                    modifier = Modifier
                        .offset(x = pillX)
                        .width(slotW)
                        .height(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.secondaryContainer),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    planTabs.forEachIndexed { idx, label ->
                        val active = selectedPlanPanel == idx
                        val labelTint by animateColorAsState(
                            targetValue = if (active) palette.onSecondaryContainer else palette.onSurfaceVariant,
                            animationSpec = tween(durationMillis = if (reducePlanMotion) 0 else 160),
                            label = "plans_section_tint_$idx",
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .fasynqBouncyLaunch(targetScale = 0.95f)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable {
                                    soundManager.playSoftTick()
                                    selectedPlanPanel = idx
                                }
                                .testTag("plans_selector_tab_$idx"),
                            shape = RoundedCornerShape(13.dp),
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
                                    color = labelTint,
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

        // Renewal Reminder (3 days before expiry) & Grace Period Banner
        RenewalAndGraceBanner(
            expiresAtMs = expiresAtMs,
            activePlanName = activePlanLabel,
            isAdFreeActive = isAdFreeActive,
            subscriptionEnabled = billingConfig.subscriptionEnabled,
            onRenewClick = {
                selectedPlanPanel = 0
                onPurchasePlan(selectedPlan)
            },
        )

        // PANEL 0: CHOOSE PLAN & INSTANT RAZORPAY CHECKOUT / PANEL 1: MY SLOTS / PANEL 2: RECEIPTS
        AnimatedContent(
            targetState = selectedPlanPanel,
            transitionSpec = {
                fadeIn(tween(FasynqMotion.TabTransitionMs)) togetherWith fadeOut(tween(150))
            },
            label = "subscription_panel_transition",
        ) { activePanel ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
        if (activePanel == 0) {
            if (latestVerifiedSub != null) {
                val verifiedSubId = latestVerifiedSub.subscriptionId.ifBlank { latestVerifiedSub.id }
                if (dismissedCelebrationSubId != verifiedSubId) {
                    val verifiedSlotLabel = planSlots.slotLabelFor(verifiedSubId)
                        ?: if (latestVerifiedSub.status == "QUEUED") "SLOT 2 • BACKUP PLAN" else "SLOT 1 • ACTIVE PLAN"
                    PaymentVerifiedCelebrationBanner(
                        subscription = latestVerifiedSub,
                        slotLabel = verifiedSlotLabel,
                        onCopyId = { id -> copyAccountClipboardText(context, "Subscription ID", id) },
                        onViewReceipt = { rec -> inspectedReceiptSub = rec },
                        onDismiss = { dismissedCelebrationSubId = verifiedSubId },
                    )
                }
            }

            if (!billingConfig.subscriptionEnabled) {
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.testTag("subscription_disabled_notice"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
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
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Ad-supported access",
                                    tint = palette.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Ad-Supported Free Mode Active",
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Subscription purchases are currently paused by Admin. Enjoy full PDF & BG Remover tools free with ads.",
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                val checkoutValidation = RazorpayCheckoutHelper.validateCheckoutReady(
                    razorpayKeyId = billingConfig.razorpayKeyId,
                    paymentMode = billingConfig.razorpayMode,
                    amountPaise = breakdown.totalPaise,
                    subscriptionEnabled = billingConfig.subscriptionEnabled,
                    secretConfigured = billingConfig.razorpaySecretConfigured,
                )
                val canLaunchCheckout = isSignedIn && checkoutValidation.isSuccess

                LaunchedEffect(canLaunchCheckout) {
                    if (canLaunchCheckout) {
                        RazorpayCheckoutHelper.preloadIfNeeded(context)
                    }
                }

                val selectedBaseBreakdown = remember(selectedPlan, billingConfig.gstPercent, billingConfig.processingFeeInr) {
                    SubscriptionBillingEngine.calculateBreakdown(
                        plan = selectedPlan,
                        gstPercent = billingConfig.gstPercent,
                        processingFeeInr = billingConfig.processingFeeInr,
                    )
                }
                val perDayInr = remember(selectedPlan) {
                    (selectedPlan.baseAmountInr / selectedPlan.durationDays.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
                }

                // CARD 1: Select Pro Pass + Tappable Duration Grid + Selected Plan Spotlight
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.testTag("subscription_plans_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FasynqProPassVectorIllustration(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(50.dp),
                                animated = true,
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Select Pro Pass",
                                    style = AccountType.TitleLg,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = if (planSlots.canPurchaseAnotherPlan) {
                                        "Next: ${planSlots.nextPurchaseSlotLabel}"
                                    } else {
                                        "2/2 Plan Slots Active (Slot 1 Active + Slot 2 Backup)"
                                    },
                                    style = AccountType.BodySm,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.surfaceContainerLow,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Text(
                                    text = "Razorpay",
                                    style = AccountType.LabelSm,
                                    color = palette.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // 4-Column Elastic Sliding Duration Selector (7d / 30d / 3m / 1y)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plans_horizontal_selector"),
                            shape = StudioGrid.ShapeBentoTile,
                            color = palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                plans.chunked(4).forEach { rowPlans ->
                                    val selectedCol = rowPlans.indexOfFirst { it.planId == selectedPlan.planId }
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val gap = 4.dp
                                        val slotW = ((maxWidth - gap * 3) / 4f).coerceAtLeast(0.dp)
                                        if (selectedCol >= 0) {
                                            val pillX by animateDpAsState(
                                                targetValue = (slotW + gap) * selectedCol,
                                                animationSpec = if (reducePlanMotion) tween(0) else spring(
                                                    dampingRatio = 0.76f,
                                                    stiffness = 210f,
                                                ),
                                                label = "plan_duration_pill_x",
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = pillX)
                                                    .width(slotW)
                                                    .height(52.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.primary),
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(gap),
                                        ) {
                                            rowPlans.forEach { plan ->
                                                val isSelected = plan.planId == selectedPlan.planId
                                                val itemTextTint by animateColorAsState(
                                                    targetValue = if (isSelected) palette.onPrimary else palette.onSurfaceVariant,
                                                    animationSpec = tween(durationMillis = if (reducePlanMotion) 0 else 160),
                                                    label = "plan_duration_tint_${plan.planId}",
                                                )
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 52.dp)
                                                        .fasynqBouncyLaunch(targetScale = 0.94f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable(enabled = !isPaymentInProgress) {
                                                            soundManager.playSoftTick()
                                                            selectedPlanId = plan.planId
                                                        }
                                                        .testTag("plan_option_${plan.planId}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.Transparent,
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    ) {
                                                        Text(
                                                            text = compactPlanTabLabel(plan),
                                                            style = AccountType.LabelMd.copy(
                                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                            ),
                                                            color = itemTextTint,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = SubscriptionBillingEngine.formatInr(plan.baseAmountInr),
                                                            style = AccountType.BodySm,
                                                            color = itemTextTint,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(4 - rowPlans.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Plan Spotlight Box
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("selected_plan_spotlight"),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainerLow,
                            border = BorderStroke(1.5.dp, palette.primary),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = selectedPlan.name,
                                            style = AccountType.TitleLg,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        val spotlightBadge = when {
                                            selectedBaseBreakdown.discountPercent > 0 -> "${selectedBaseBreakdown.discountPercent}% OFF"
                                            selectedPlan.badgeText.isNotBlank() -> selectedPlan.badgeText.uppercase()
                                            else -> ""
                                        }
                                        if (spotlightBadge.isNotBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = palette.tertiaryContainer,
                                            ) {
                                                Text(
                                                    text = spotlightBadge,
                                                    style = AccountType.LabelSm,
                                                    color = palette.onTertiaryContainer,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${selectedPlan.durationDays} days • ₹$perDayInr/day • Ad-Free",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text(
                                        text = SubscriptionBillingEngine.formatInr(selectedPlan.baseAmountInr),
                                        style = AccountType.HeadlineMd,
                                        color = palette.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    if (selectedPlan.referenceAmountInr > selectedPlan.baseAmountInr) {
                                        Text(
                                            text = SubscriptionBillingEngine.formatInr(selectedPlan.referenceAmountInr),
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                            textDecoration = TextDecoration.LineThrough,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        var showPlanPerks by rememberSaveable { mutableStateOf(false) }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showPlanPerks = !showPlanPerks }
                                .testTag("plan_benefits_toggle"),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Included in Pro Pass",
                                        style = AccountType.LabelLg,
                                        color = palette.onSurface,
                                    )
                                    Icon(
                                        imageVector = if (showPlanPerks) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle included features",
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                AnimatedVisibility(visible = showPlanPerks) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            "100% Ad-Free Across All Tools (No App-Open or Rewarded Ads)",
                                            "Uninterrupted Batch PDF, Image & Studio Processing",
                                            "Priority Queue for Slot 2 Backup Extensions",
                                            "Sync Active Plan & Store Library across Devices",
                                        ).forEach { perk ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.primary,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = perk,
                                                    style = AccountType.BodySm,
                                                    color = palette.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // CARD 2: Flash Sale Offer & Promo Code Card
                SubscriptionPromoAndOfferCard(
                    palette = palette,
                    billingConfig = billingConfig,
                    selectedPlan = selectedPlan,
                    appliedPromo = appliedPromo,
                    nowMs = nowMs,
                    onApplyPromo = onApplyPromo,
                    onClearPromo = onClearPromo,
                    onPlayClick = { soundManager.playSoftTick() },
                )

                // CARD 3: Checkout Billing Summary & Primary Razorpay Action (expandable breakdown)
                var checkoutExpanded by rememberSaveable { mutableStateOf(true) }
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier
                        .fasynqCardEntrance(delayMillis = 60)
                        .testTag("checkout_billing_summary_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { checkoutExpanded = !checkoutExpanded }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Checkout Billing Summary",
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                            )
                            Icon(
                                imageVector = if (checkoutExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle billing details",
                                tint = palette.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        AnimatedVisibility(
                            visible = checkoutExpanded,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(150)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BillingLineRow(
                                    palette = palette,
                                    label = "Base Amount (${selectedPlan.name})",
                                    value = SubscriptionBillingEngine.formatInr(breakdown.baseAmountInr),
                                )
                                if (breakdown.discountPercent > 0) {
                                    BillingLineRow(
                                        palette = palette,
                                        label = "Savings vs MRP",
                                        value = "-${SubscriptionBillingEngine.formatInr(breakdown.savingsAmountInr)} (${breakdown.discountPercent}% OFF)",
                                        highlight = true,
                                    )
                                }
                                if (breakdown.promoDiscountInr > 0.0 && breakdown.appliedPromoCode.isNotBlank()) {
                                    BillingLineRow(
                                        palette = palette,
                                        label = "Promo (${breakdown.appliedPromoCode})",
                                        value = "-${SubscriptionBillingEngine.formatInr(breakdown.promoDiscountInr)}",
                                        highlight = true,
                                    )
                                }
                                BillingLineRow(
                                    palette = palette,
                                    label = "GST (${breakdown.gstPercent.toInt()}%)",
                                    value = SubscriptionBillingEngine.formatInr(breakdown.gstAmountInr),
                                )
                                BillingLineRow(
                                    palette = palette,
                                    label = "Processing Fee",
                                    value = SubscriptionBillingEngine.formatInr(breakdown.processingFeeInr),
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total Payable",
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                            )
                            Text(
                                text = SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr),
                                style = AccountType.HeadlineMd,
                                color = palette.primary,
                            )
                        }

                        val hasPlayProduct = billingConfig.playBillingEnabled &&
                            com.example.data.billing.PlayBillingManager.resolveProductIdForPlan(billingConfig, selectedPlan).isNotBlank()
                        val hasValidGooglePayConfig = hasPlayProduct ||
                            (billingConfig.googlePayEnabled && RazorpayCheckoutHelper.isValidUpiId(billingConfig.googlePayUpiId))
                        if (checkoutValidation.isFailure && !hasValidGooglePayConfig) {
                            Text(
                                text = "Payments are temporarily unavailable. Please try again soon.",
                                style = AccountType.BodySm,
                                color = palette.onErrorContainer,
                            )
                        }

                        if (!planSlots.canPurchaseAnotherPlan) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.secondaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = "2-Plan Limit Reached",
                                        tint = palette.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "You already have 2 unexpired plans (1 Active + 1 Backup). New purchases unlock once Slot 1 ends.",
                                        style = AccountType.BodySm,
                                        color = palette.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        val canUseGooglePay = isSignedIn &&
                            billingConfig.subscriptionEnabled &&
                            (hasValidGooglePayConfig || (billingConfig.razorpayEnabled && canLaunchCheckout))

                        if (billingConfig.playBillingEnabled || billingConfig.googlePayEnabled) {
                            Button(
                                onClick = {
                                    if (!isPaymentInProgress && planSlots.canPurchaseAnotherPlan) {
                                        soundManager.playSoftTick()
                                        FasynqPaymentMethodState.selected = FasynqPaymentMethod.GOOGLE_PAY
                                        onPurchasePlan(selectedPlan)
                                    }
                                },
                                enabled = canUseGooglePay && !isPaymentInProgress && planSlots.canPurchaseAnotherPlan,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1F2937),
                                    contentColor = Color.White,
                                    disabledContainerColor = palette.surfaceContainerHigh,
                                    disabledContentColor = palette.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.97f)
                                    .testTag("subscribe_google_pay_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        !isSignedIn -> "Sign In to Pay with Google Pay"
                                        !planSlots.canPurchaseAnotherPlan -> "2/2 Plan Slots Full"
                                        !canUseGooglePay -> "Google Pay Unavailable"
                                        hasPlayProduct -> "Continue with Google Play • ${SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr)}"
                                        else -> "Continue with Google Pay • ${SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr)}"
                                    },
                                    style = AccountType.LabelLg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (billingConfig.razorpayEnabled) {
                            Button(
                                onClick = {
                                    if (!isPaymentInProgress && planSlots.canPurchaseAnotherPlan) {
                                        soundManager.playSoftTick()
                                        FasynqPaymentMethodState.selected = FasynqPaymentMethod.RAZORPAY
                                        onPurchasePlan(selectedPlan)
                                    }
                                },
                                enabled = canLaunchCheckout && !isPaymentInProgress && planSlots.canPurchaseAnotherPlan,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                    disabledContainerColor = palette.surfaceContainerHigh,
                                    disabledContentColor = palette.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.97f)
                                    .testTag("subscribe_razorpay_btn"),
                            ) {
                                if (isPaymentInProgress) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Connecting to payment...", style = AccountType.LabelLg)
                                } else {
                                    Icon(
                                        imageVector = if (planSlots.canPurchaseAnotherPlan) Icons.Rounded.CreditCard else Icons.Rounded.Shield,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            !isSignedIn -> "Sign In with Google to Subscribe"
                                            !planSlots.canPurchaseAnotherPlan -> "2/2 Plan Slots Full"
                                            checkoutValidation.isFailure -> "Currently Unavailable"
                                            else -> "Continue with Razorpay • ${SubscriptionBillingEngine.formatInr(breakdown.totalPayableInr)}"
                                        },
                                        style = AccountType.LabelLg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                if (lastPaymentAttempt != null) {
                    AccountElevatedCard(
                        palette = palette,
                        modifier = Modifier.testTag("payment_attempt_feedback_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReportProblem,
                                    contentDescription = "Payment status",
                                    tint = if (lastPaymentAttempt.isCancelled) palette.tertiary else palette.onErrorContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lastPaymentAttempt.isCancelled) {
                                            "Payment Cancelled (${lastPaymentAttempt.plan.name})"
                                        } else {
                                            "Payment Failed (${lastPaymentAttempt.plan.name})"
                                        },
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                    Text(
                                        text = lastPaymentAttempt.message,
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { if (!isPaymentInProgress) onRetryPayment() },
                                    enabled = isSignedIn && !isPaymentInProgress,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("retry_razorpay_btn"),
                                ) {
                                    if (isPaymentInProgress) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Connecting...")
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Retry Payment", style = AccountType.LabelMd)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onDismissPaymentFeedback,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dismiss_payment_feedback_btn"),
                                ) {
                                    Text("Dismiss", style = AccountType.LabelMd, color = palette.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        // PANEL 1: MY SLOTS (Matches uploaded fasynq_plans_my_slots_d73a0027.html)
        if (activePanel == 1) {
            // Card 1: Active Access Countdown Banner
            AccountElevatedCard(
                palette = palette,
                modifier = Modifier.testTag("subscription_status_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.secondaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isAdFreeActive) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                                    contentDescription = "Subscription plan",
                                    tint = palette.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when {
                                    isAdFreeActive -> "Fasynq Pro • $activePlanLabel"
                                    !billingConfig.subscriptionEnabled -> "Fasynq Free • Ad-Supported"
                                    else -> "Fasynq Free Plan"
                                },
                                style = AccountType.TitleMd,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    isAdFreeActive && expiresAtMs > nowMs ->
                                        "Remaining: ${SubscriptionBillingEngine.formatCountdown(expiresAtMs, nowMs)}"
                                    isAdFreeActive -> "Unlimited Ad-Free Access Enabled"
                                    !billingConfig.subscriptionEnabled -> "All tools unlocked via light ad support."
                                    else -> "Upgrade to remove App Open & Rewarded Ads."
                                },
                                style = AccountType.BodySm,
                                color = if (isAdFreeActive) palette.primary else palette.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = palette.secondaryContainer,
                    ) {
                        Text(
                            text = "${planSlots.usedSlots}/${planSlots.maxAllowed} SLOTS",
                            style = AccountType.LabelSm,
                            color = palette.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Card 2: Slot 1 & Slot 2 Unified Divided Card
            AccountElevatedCard(palette = palette) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PlanSlotItemSection(
                        palette = palette,
                        slotTitle = "Slot 1 • Active Plan",
                        icon = Icons.Rounded.Schedule,
                        record = activeSubRecord,
                        emptyBadgeText = "EMPTY",
                        emptySubtitle = "No active plan in Slot 1. Choose a plan to activate ad-free Pro access immediately.",
                        nowMs = nowMs,
                        isActiveSlot = true,
                        onCopyId = { id -> copyAccountClipboardText(context, "Subscription ID", id) },
                        onViewReceipt = { rec -> inspectedReceiptSub = rec },
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                    PlanSlotItemSection(
                        palette = palette,
                        slotTitle = "Slot 2 • Backup Plan",
                        icon = Icons.Rounded.Layers,
                        record = backupSubRecord,
                        emptyBadgeText = if (activeSubRecord != null) "AVAILABLE" else "LOCKED",
                        emptySubtitle = if (activeSubRecord != null) {
                            "Available • Queue 1 backup plan that auto-starts after Slot 1 finishes."
                        } else {
                            "Unlocks automatically once Slot 1 is active, letting you queue your next renewal."
                        },
                        nowMs = nowMs,
                        isActiveSlot = false,
                        onCopyId = { id -> copyAccountClipboardText(context, "Subscription ID", id) },
                        onViewReceipt = { rec -> inspectedReceiptSub = rec },
                    )
                }
            }

            // Card 3: Security Policy & Primary CTA
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "2-Plan Security Limit",
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (planSlots.canPurchaseAnotherPlan) {
                                "Security Policy: Maximum 2 plans per account (1 Active + 1 Backup). Your next purchase fills ${planSlots.nextPurchaseSlotLabel}."
                            } else {
                                "Security Policy: 2/2 Plan Slots Full (1 Active + 1 Backup). New purchases unlock once Slot 1 completes."
                            },
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = {
                            soundManager.playClick()
                            selectedPlanPanel = 0
                        },
                        enabled = billingConfig.subscriptionEnabled && planSlots.canPurchaseAnotherPlan,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                            disabledContainerColor = palette.surfaceContainerHigh,
                            disabledContentColor = palette.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("slots_choose_plan_btn"),
                    ) {
                        Text(
                            text = when {
                                !billingConfig.subscriptionEnabled -> "Plans Paused by Admin"
                                !planSlots.canPurchaseAnotherPlan -> "2/2 Plan Slots Full"
                                activeSubRecord != null -> "Queue a Backup Plan"
                                else -> "Choose a Pro Plan"
                            },
                            style = AccountType.LabelLg,
                        )
                    }
                }
            }
        }

        // PANEL 2: RECEIPTS (Matches uploaded fasynq_plans_receipts_596c0152.html)
        if (activePanel == 2) {
            if (recentSubscriptions.isEmpty()) {
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.testTag("subscription_history_empty_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = palette.secondaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = palette.onSecondaryContainer,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "No Subscription Receipts Yet",
                                style = AccountType.TitleLg,
                                color = palette.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Your Razorpay receipts and active Pro Pass records will appear here immediately after purchase.",
                                style = AccountType.BodyMd,
                                color = palette.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Button(
                            onClick = {
                                soundManager.playClick()
                                selectedPlanPanel = 0
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("empty_receipts_browse_plans_btn"),
                        ) {
                            Text("Browse Plans", style = AccountType.LabelLg)
                        }
                    }
                }
            } else {
                AccountElevatedCard(
                    palette = palette,
                    modifier = Modifier.testTag("subscription_history_card"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Subscription history",
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "Receipts (${recentSubscriptions.size})",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                    Text(
                                        text = "Showing latest ${previewSubscriptions.size} • Auto-deletes after 40d",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showAllReceiptsScreen = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("view_all_subscriptions_btn"),
                            ) {
                                Text(
                                    text = "View All",
                                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primary,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "View all subscriptions and receipts",
                                    tint = palette.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        previewSubscriptions.forEach { sub ->
                            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            val resolvedId = sub.subscriptionId.ifBlank { sub.id }
                            val slotBadge = planSlots.slotLabelFor(resolvedId)
                            val daysLeft = SubscriptionBillingEngine.daysUntilReceiptAutoDelete(sub, nowMs)
                            Box(modifier = Modifier.padding(16.dp)) {
                                SubscriptionReceiptCardItem(
                                    palette = palette,
                                    sub = sub,
                                    slotBadge = slotBadge,
                                    daysUntilAutoDelete = daysLeft,
                                    onCopyId = { id -> copyAccountClipboardText(context, "Subscription ID", id) },
                                    onViewReceipt = { inspectedReceiptSub = it },
                                    onReportIssue = { reportPendingSub = it },
                                )
                            }
                        }

                        if (recentSubscriptions.size > previewSubscriptions.size) {
                            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                            Box(modifier = Modifier.padding(16.dp)) {
                                OutlinedButton(
                                    onClick = { showAllReceiptsScreen = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("view_all_subscriptions_footer_btn"),
                                ) {
                                    Text(
                                        text = "View All ${recentSubscriptions.size} Receipts",
                                        style = AccountType.LabelLg,
                                        color = palette.onSurface,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(16.dp),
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

    if (showAllReceiptsScreen) {
        AllSubscriptionsReceiptsDialog(
            subscriptions = recentSubscriptions,
            planSlots = planSlots,
            nowMs = nowMs,
            onCopyId = { id -> copyAccountClipboardText(context, "Subscription ID", id) },
            onInspectReceipt = { inspectedReceiptSub = it },
            onReportIssue = { reportPendingSub = it },
            onDismiss = { showAllReceiptsScreen = false },
        )
    }

    val receiptTarget = inspectedReceiptSub
    if (receiptTarget != null) {
        val resolvedId = receiptTarget.subscriptionId.ifBlank { receiptTarget.id }
        SubscriptionReceiptDetailsDialog(
            subscription = receiptTarget,
            slotLabel = planSlots.slotLabelFor(resolvedId)
                ?: if (receiptTarget.status == "QUEUED") "SLOT 2 • BACKUP PLAN" else "SLOT 1 • ACTIVE PLAN",
            onDismiss = { inspectedReceiptSub = null },
        )
    }

    val pendingTarget = reportPendingSub
    if (pendingTarget != null) {
        AlertDialog(
            onDismissRequest = { reportPendingSub = null },
            containerColor = palette.cardSurface,
            title = { Text("Report Pending Subscription", style = AccountType.TitleLg, color = palette.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "If your payment was deducted and this subscription is still Pending, our Minesaf.in billing desk can verify and activate it manually.",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "Tap Continue to open your email app pre-filled with:\n" +
                            "• Subscription ID: ${pendingTarget.subscriptionId}\n" +
                            "• User ID: ${userAccount?.fsqId?.ifBlank { userAccount.userId } ?: pendingTarget.userId}\n" +
                            "• User Email: ${userAccount?.email?.ifBlank { pendingTarget.userEmail } ?: "Not set"}",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "Important: Please attach your bank or UPI payment screenshot in the email before sending.",
                        style = AccountType.LabelMd,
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
                            subscriptionId = pendingTarget.subscriptionId,
                            fsqId = userAccount?.fsqId.orEmpty(),
                            userUid = userAccount?.userId ?: pendingTarget.userId,
                            userEmail = userAccount?.email?.ifBlank { pendingTarget.userEmail }.orEmpty(),
                            planName = pendingTarget.planName,
                            totalPayableInr = pendingTarget.totalPayableInr,
                        )
                        reportPendingSub = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    modifier = Modifier.testTag("confirm_report_pending_email"),
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportPendingSub = null }) {
                    Text("Cancel", color = palette.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun PlanSlotItemSection(
    palette: SplashAuthPalette,
    slotTitle: String,
    icon: ImageVector,
    record: SubscriptionRecord?,
    emptyBadgeText: String,
    emptySubtitle: String,
    nowMs: Long,
    isActiveSlot: Boolean,
    onCopyId: (String) -> Unit,
    onViewReceipt: (SubscriptionRecord) -> Unit,
) {
    val subId = record?.subscriptionId?.ifBlank { record.id }.orEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
                    imageVector = if (record != null) Icons.Rounded.Verified else icon,
                    contentDescription = null,
                    tint = if (record != null || isActiveSlot) palette.primary else palette.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = slotTitle,
                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.onSurface,
                )
            }
            Surface(
                shape = CircleShape,
                color = if (record != null) palette.secondaryContainer else palette.surfaceContainerLow,
                border = if (record == null) BorderStroke(1.dp, palette.outlineVariant) else null,
            ) {
                Text(
                    text = if (record != null) {
                        if (isActiveSlot) "ACTIVE" else "QUEUED"
                    } else {
                        emptyBadgeText
                    },
                    style = AccountType.LabelSm,
                    color = if (record != null) palette.onSecondaryContainer else palette.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (record == null) {
            Text(
                text = emptySubtitle,
                style = AccountType.BodyMd,
                color = palette.onSurfaceVariant,
            )
        } else {
            Text(
                text = "${record.planName} (${record.durationDays} Days • ${SubscriptionBillingEngine.formatInr(record.totalPayableInr)})",
                style = AccountType.TitleMd,
                color = palette.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { onCopyId(subId) },
            ) {
                Text(
                    text = "Subscription ID: $subId",
                    style = AccountType.BodySm.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primary,
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy Subscription ID",
                    tint = palette.primary,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (record.razorpayPaymentId.isNotBlank()) {
                Text(
                    text = "Payment ID: ${record.razorpayPaymentId}",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )
            }
            Text(
                text = if (isActiveSlot && record.expiresAtMs > nowMs) {
                    "Active Now • Expires ${SubscriptionBillingEngine.formatEpochDateTime(record.expiresAtMs)} (${SubscriptionBillingEngine.formatCountdown(record.expiresAtMs, nowMs)})"
                } else {
                    "Auto-Starts ${SubscriptionBillingEngine.formatEpochDateTime(record.startsAtMs)} → Ends ${SubscriptionBillingEngine.formatEpochDateTime(record.expiresAtMs)}"
                },
                style = AccountType.BodySm,
                color = palette.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = { onViewReceipt(record) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View Full Receipt", style = AccountType.LabelMd, color = palette.primary)
                }
            }
        }
    }
}

private fun compactPlanTabLabel(plan: SubscriptionPlan): String {
    return when (plan.durationDays) {
        7 -> "7 Days"
        28, 30, 31 -> "30 Days"
        90, 91, 92 -> "3 Months"
        180, 182, 183 -> "6 Months"
        365, 366 -> "1 Year"
        else -> plan.name
            .replace(" Pro", "", ignoreCase = true)
            .replace(" Pass", "", ignoreCase = true)
            .trim()
            .ifBlank { "${plan.durationDays}d" }
    }
}

@Composable
private fun SubscriptionPromoAndOfferCard(
    palette: SplashAuthPalette,
    billingConfig: BillingConfig,
    selectedPlan: SubscriptionPlan,
    appliedPromo: PromoCodeConfig?,
    nowMs: Long,
    onApplyPromo: (PromoCodeConfig) -> Unit,
    onClearPromo: () -> Unit,
    onPlayClick: () -> Unit,
) {
    val flashSale = billingConfig.flashSale
    val flashLive = flashSale.enabled && (flashSale.endsAtMs == 0L || flashSale.endsAtMs > nowMs)
    val flashCountdown = if (flashSale.endsAtMs > nowMs) {
        SubscriptionBillingEngine.formatCountdown(flashSale.endsAtMs, nowMs)
    } else {
        "Limited Time"
    }
    val activePromos = remember(billingConfig.promoCodes, nowMs) {
        billingConfig.promoCodes.filter { it.isEnabled && (it.expiresAtMs == 0L || it.expiresAtMs > nowMs) }
    }

    var codeInput by remember(appliedPromo) { mutableStateOf(appliedPromo?.code.orEmpty()) }
    var promoFeedback by remember { mutableStateOf<String?>(null) }
    var isPromoError by remember { mutableStateOf(false) }

    fun tryApplyPromoCode(rawCode: String) {
        onPlayClick()
        val normalized = rawCode.trim().uppercase()
        if (normalized.isEmpty()) {
            isPromoError = true
            promoFeedback = "Enter a valid promo code."
            return
        }
        codeInput = normalized
        SubscriptionBillingEngine.validatePromoCode(normalized, selectedPlan, billingConfig)
            .onSuccess { valid ->
                onApplyPromo(valid)
                isPromoError = false
                promoFeedback = "Applied ${valid.code} · ${valid.formatFullOfferLabel()}"
            }
            .onFailure { err ->
                isPromoError = true
                promoFeedback = err.localizedMessage ?: "Invalid or expired promo code."
            }
    }

    AccountElevatedCard(
        palette = palette,
        modifier = Modifier.testTag("promo_code_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (flashLive) {
                val flashClaimed = appliedPromo != null &&
                    flashSale.promoCode.isNotBlank() &&
                    appliedPromo.code.equals(flashSale.promoCode, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flash_sale_banner"),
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
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalOffer,
                                    contentDescription = null,
                                    tint = palette.onTertiaryContainer,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "${flashSale.badgeText.ifBlank { "FLASH SALE" }.uppercase()} • $flashCountdown",
                                    style = AccountType.LabelSm,
                                    color = palette.onTertiaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = flashSale.title.ifBlank { "Extra Discount on Pro Plans" },
                                style = AccountType.TitleMd,
                                color = palette.onTertiaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val codeToClaim = flashSale.promoCode.ifBlank {
                                        activePromos.firstOrNull()?.code.orEmpty()
                                    }
                                    if (codeToClaim.isNotBlank()) {
                                        tryApplyPromoCode(codeToClaim)
                                    }
                                }
                                .testTag("flash_sale_claim_btn"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (flashClaimed) palette.primary else palette.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (flashClaimed) palette.primary else palette.outlineVariant,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (flashClaimed) "Applied" else "Claim",
                                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (flashClaimed) palette.onPrimary else palette.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            if (appliedPromo != null) {
                val reducePromoMotion = rememberReducedMotion()
                val promoPopScale = remember { Animatable(1f) }
                LaunchedEffect(appliedPromo.code, reducePromoMotion) {
                    if (!reducePromoMotion) {
                        promoPopScale.snapTo(0.85f)
                        promoPopScale.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        )
                    } else {
                        promoPopScale.snapTo(1f)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.secondaryContainer,
                    border = BorderStroke(1.dp, palette.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = promoPopScale.value
                            scaleY = promoPopScale.value
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${appliedPromo.code} · ${appliedPromo.formatFullOfferLabel()}",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                onPlayClick()
                                onClearPromo()
                                codeInput = ""
                                promoFeedback = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("promo_code_clear_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove promo code",
                                tint = palette.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it.uppercase()
                            promoFeedback = null
                        },
                        placeholder = {
                            Text(
                                text = "Enter promo code",
                                style = AccountType.BodyMd,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.surfaceContainerLow,
                            unfocusedContainerColor = palette.surfaceContainerLow,
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.outlineVariant,
                            focusedTextColor = palette.onSurface,
                            unfocusedTextColor = palette.onSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("promo_code_input"),
                    )
                    Button(
                        onClick = { tryApplyPromoCode(codeInput) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("promo_code_apply_btn"),
                    ) {
                        Text(
                            text = "Apply",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            val featuredPromo = activePromos.firstOrNull {
                !it.code.equals(flashSale.promoCode, ignoreCase = true)
            } ?: activePromos.firstOrNull()

            if (promoFeedback != null || (appliedPromo == null && featuredPromo != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = promoFeedback ?: featuredPromo?.let { p ->
                            val desc = p.label.ifBlank { p.formatFullOfferLabel() }
                            "$desc with ${p.code}"
                        }.orEmpty(),
                        style = AccountType.BodySm,
                        color = when {
                            promoFeedback != null && isPromoError -> palette.onErrorContainer
                            promoFeedback != null -> palette.primary
                            else -> palette.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    if (appliedPromo == null && featuredPromo != null) {
                        Text(
                            text = "Use ${featuredPromo.code}",
                            style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { tryApplyPromoCode(featuredPromo.code) }
                                .padding(horizontal = 6.dp, vertical = 12.dp)
                                .testTag("quick_promo_use_btn"),
                        )
                    }
                }
            }

            val extraPromos = if (appliedPromo == null) {
                activePromos.filter { it.code != featuredPromo?.code }
            } else {
                emptyList()
            }
            if (extraPromos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    extraPromos.forEach { promo ->
                        Surface(
                            shape = CircleShape,
                            color = palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { tryApplyPromoCode(promo.code) },
                        ) {
                            Text(
                                text = "${promo.code} · ${promo.formatFullOfferLabel()}",
                                style = AccountType.LabelSm,
                                color = palette.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
