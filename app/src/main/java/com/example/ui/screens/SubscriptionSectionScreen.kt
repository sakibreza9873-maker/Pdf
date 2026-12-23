package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.account.UserAccount
import com.example.data.billing.BillingConfig
import com.example.data.billing.PromoCodeConfig
import com.example.data.billing.ReferralRecord
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.billing.SubscriptionRecord
import com.example.data.billing.WithdrawalRequest
import com.example.ui.audio.LocalSoundEffectManager
import com.example.ui.components.ReferralRewardsSection
import com.example.ui.components.SubscriptionHubSection
import com.example.ui.theme.BitterFamily
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.viewmodel.PaymentAttemptFeedback
import com.google.firebase.auth.FirebaseUser

@Composable
fun SubscriptionSectionScreen(
    firebaseUser: FirebaseUser?,
    userAccount: UserAccount?,
    billingConfig: BillingConfig,
    subscriptions: List<SubscriptionRecord>,
    referrals: List<ReferralRecord>,
    withdrawals: List<WithdrawalRequest>,
    latestCompletedReceipt: SubscriptionRecord? = null,
    lastPaymentAttempt: PaymentAttemptFeedback? = null,
    isPaymentInProgress: Boolean = false,
    inFlightSubscriptionId: String? = null,
    onPurchasePlan: (SubscriptionPlan) -> Unit = {},
    onRetryPayment: () -> Unit = {},
    onDismissPaymentFeedback: () -> Unit = {},
    onApplyReferralCode: (String) -> Unit = {},
    onSubmitWithdrawal: (String, Double, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    appliedPromo: PromoCodeConfig? = null,
    onApplyPromo: (PromoCodeConfig) -> Unit = {},
    onClearPromo: () -> Unit = {},
    onLocalFeedback: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    val soundManager = LocalSoundEffectManager.current
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Subscriptions, 1 = Referral

    val isProActive = remember(userAccount, subscriptions) {
        val now = System.currentTimeMillis()
        (userAccount != null && SubscriptionBillingEngine.isSubscriptionActive(
            isAdFreeFlag = userAccount.isAdFree,
            subscriptionExpiresAtMs = userAccount.subscriptionExpiresAtMs,
            nowMs = now,
        )) || subscriptions.any {
            it.status in setOf("ACTIVE", "GRANTED", "QUEUED") && it.expiresAtMs > now
        }
    }
    val planBadgeText = when {
        isProActive -> "PRO"
        !userAccount?.planTier.isNullOrBlank() -> userAccount?.planTier.orEmpty().uppercase()
        firebaseUser != null -> "FREE"
        else -> "LOCAL"
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("subscription_section_screen"),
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
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Shared Plans Header (Personal Fasynq Logo + "Plans" + Plan Badge + Version)
            item(key = "sub_section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                    .testTag("plans_brand_logo"),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        Text(
                            text = "Plans",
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
                                text = planBadgeText,
                                style = AccountType.LabelSm,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = AccountType.LabelSm,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // 2. Primary Mode Switcher: Subscriptions vs Referral
            item(key = "sub_section_tabs") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = StudioGrid.ShapeBentoTile,
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val tabs = listOf(
                            Triple(0, "Subscriptions", Pair(Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium)),
                            Triple(1, "Referral", Pair(Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard)),
                        )
                        tabs.forEach { (idx, label, icons) ->
                            val isSelected = selectedSubTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.95f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .clickable {
                                        soundManager.playSoftTick()
                                        selectedSubTab = idx
                                    }
                                    .testTag("sub_tab_$idx"),
                                shape = RoundedCornerShape(13.dp),
                                color = if (isSelected) palette.primary else Color.Transparent,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) icons.first else icons.second,
                                        contentDescription = null,
                                        tint = if (isSelected) palette.onPrimary else palette.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = AccountType.LabelMd.copy(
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

            // 3. Active Mode Content
            item(key = "sub_section_content_$selectedSubTab") {
                if (selectedSubTab == 0) {
                    SubscriptionHubSection(
                        userAccount = userAccount,
                        billingConfig = billingConfig,
                        subscriptions = subscriptions,
                        isSignedIn = firebaseUser != null,
                        latestCompletedReceipt = latestCompletedReceipt,
                        lastPaymentAttempt = lastPaymentAttempt,
                        isPaymentInProgress = isPaymentInProgress,
                        inFlightSubscriptionId = inFlightSubscriptionId,
                        onPurchasePlan = onPurchasePlan,
                        onRetryPayment = onRetryPayment,
                        onDismissPaymentFeedback = onDismissPaymentFeedback,
                        appliedPromo = appliedPromo,
                        onApplyPromo = onApplyPromo,
                        onClearPromo = onClearPromo,
                    )
                } else {
                    ReferralRewardsSection(
                        userAccount = userAccount,
                        billingConfig = billingConfig,
                        referrals = referrals,
                        withdrawals = withdrawals,
                        isSignedIn = firebaseUser != null,
                        onApplyReferralCode = onApplyReferralCode,
                        onSubmitWithdrawal = onSubmitWithdrawal,
                        onLocalFeedback = onLocalFeedback,
                    )
                }
            }
        }
        }
    }
}
