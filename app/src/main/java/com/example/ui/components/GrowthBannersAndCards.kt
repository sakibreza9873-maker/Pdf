package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.billing.BillingConfig
import com.example.data.billing.FlashSaleConfig
import com.example.data.billing.PromoCodeConfig
import com.example.data.billing.SubscriptionBillingEngine
import com.example.data.billing.SubscriptionPlan
import com.example.data.model.CustomWorkflow
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthColors
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import com.example.ui.theme.StudioGlass
import kotlinx.coroutines.delay

@Composable
fun FlashSaleCountdownBanner(
    flashSale: FlashSaleConfig,
    onClaimOffer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isLive = flashSale.enabled && (flashSale.endsAtMs == 0L || flashSale.endsAtMs > nowMs)
    LaunchedEffect(flashSale.enabled, flashSale.endsAtMs) {
        while (flashSale.enabled && (flashSale.endsAtMs == 0L || flashSale.endsAtMs > System.currentTimeMillis())) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    if (!isLive) return

    val countdown = if (flashSale.endsAtMs > nowMs) {
        SubscriptionBillingEngine.formatCountdown(flashSale.endsAtMs, nowMs)
    } else {
        "Limited Time"
    }

    val occasion = remember(flashSale.occasionTheme, flashSale.badgeText, flashSale.title, flashSale.promoCode) {
        PromoOccasionTheme.fromWire(
            flashSale.occasionTheme,
            "${flashSale.badgeText} ${flashSale.title} ${flashSale.promoCode}",
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth().testTag("flash_sale_banner"),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, occasion.borderColor.copy(alpha = 0.8f)),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            PromoBannerBackgroundLayer(
                occasionTheme = occasion,
                bannerImageUrl = flashSale.bannerImageUrl,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color.Black.copy(alpha = 0.34f),
                            border = BorderStroke(1.dp, occasion.accentColor.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = occasion.icon,
                                    contentDescription = null,
                                    tint = occasion.accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = flashSale.badgeText.ifBlank { occasion.defaultBadge },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = occasion.accentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        if (flashSale.promoPurpose.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Color.Black.copy(alpha = 0.36f),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                Text(
                                    text = flashSale.promoPurpose.trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = occasion.accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = countdown,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = occasion.accentColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Text(
                    text = flashSale.title.ifBlank { "Festive Offer: Extra Discount on Pro Plans" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                if (flashSale.subtitle.isNotBlank()) {
                    Text(
                        text = flashSale.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (flashSale.promoCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.32f),
                            border = BorderStroke(1.dp, occasion.accentColor.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = flashSale.promoCode.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = occasion.accentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        PromoCopyButton(
                            code = flashSale.promoCode,
                            accentColor = occasion.accentColor,
                            compact = true,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = { onClaimOffer(flashSale.promoCode) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF141413),
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("flash_sale_claim_btn"),
                    ) {
                        Text(
                            text = "Claim Offer",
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
fun RenewalAndGraceBanner(
    expiresAtMs: Long,
    activePlanName: String,
    isAdFreeActive: Boolean,
    subscriptionEnabled: Boolean,
    onRenewClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!subscriptionEnabled || expiresAtMs <= 0L) return
    val nowMs = System.currentTimeMillis()
    val threeDaysMs = 3L * 86_400_000L
    val remainingMs = expiresAtMs - nowMs
    val isExpiringSoon = isAdFreeActive && remainingMs in 1L..threeDaysMs
    val isInGracePeriod = !isAdFreeActive && remainingMs in -threeDaysMs..0L
    if (!isExpiringSoon && !isInGracePeriod) return

    val title = if (isExpiringSoon) {
        "Pro Plan Expiring Soon (${SubscriptionBillingEngine.formatCountdown(expiresAtMs, nowMs)})"
    } else {
        "Grace Period Active · Renew $activePlanName"
    }
    val subtitle = if (isExpiringSoon) {
        "Extend now to keep uninterrupted Ad-Free tools and zero countdown gap."
    } else {
        "Your Pro plan just ended. Renew within your 3-day grace window to restore Ad-Free instantly."
    }
    val accent = if (isExpiringSoon) SemanticWarning else Color(0xFFD93829)

    Surface(
        modifier = modifier.fillMaxWidth().testTag("renewal_grace_banner"),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = accent)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onRenewClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("renewal_grace_cta_btn"),
            ) {
                Text("Renew", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PromoCodeCheckoutBar(
    billingConfig: BillingConfig,
    selectedPlan: SubscriptionPlan,
    appliedPromo: PromoCodeConfig?,
    onApplyPromo: (PromoCodeConfig) -> Unit,
    onClearPromo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SplashAuthColors.current
    var codeInput by remember(appliedPromo) { mutableStateOf(appliedPromo?.code.orEmpty()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val activePromos = remember(billingConfig.promoCodes) {
        val now = System.currentTimeMillis()
        billingConfig.promoCodes.filter { it.isEnabled && (it.expiresAtMs == 0L || it.expiresAtMs > now) }
    }

    Surface(
        modifier = modifier.fillMaxWidth().testTag("promo_code_bar"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(1.dp, palette.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                Text(
                    text = "Promo Code & Flash Discounts",
                    style = AccountType.LabelLg,
                    color = palette.onSurface,
                )
            }

            if (appliedPromo != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.secondaryContainer,
                    border = BorderStroke(1.dp, palette.primary),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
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
                            style = AccountType.LabelMd,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onClearPromo(); codeInput = ""; feedback = null }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove promo", tint = palette.onSecondaryContainer, modifier = Modifier.size(18.dp))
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
                        onValueChange = { codeInput = it.uppercase(); feedback = null },
                        placeholder = { Text("Enter promo code", style = AccountType.BodySm, color = palette.onSurfaceVariant) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("promo_code_input"),
                    )
                    Button(
                        onClick = {
                            val res = SubscriptionBillingEngine.validatePromoCode(codeInput, selectedPlan, billingConfig)
                            res.onSuccess { valid ->
                                onApplyPromo(valid)
                                isError = false
                                feedback = "Applied ${valid.code} · ${valid.formatFullOfferLabel()}"
                            }.onFailure { err ->
                                isError = true
                                feedback = err.localizedMessage ?: "Invalid promo code."
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
                        modifier = Modifier.testTag("promo_code_apply_btn"),
                    ) {
                        Text("Apply", style = AccountType.LabelMd, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (activePromos.isNotEmpty() && appliedPromo == null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    activePromos.forEach { promo ->
                        val occasion = PromoOccasionTheme.fromWire(
                            promo.occasionTheme,
                            "${promo.code} ${promo.bannerTitle} ${promo.promoPurpose} ${promo.label}",
                        )
                        val fullOffer = promo.formatFullOfferLabel()
                        val subLine = promo.label.ifBlank {
                            if (promo.minOrderInr > 0.0) {
                                "Min plan ${SubscriptionBillingEngine.formatInr(promo.minOrderInr)}"
                            } else {
                                "Instant discount at checkout"
                            }
                        }
                        FestivalPromoOfferCard(
                            code = promo.code,
                            fullOfferText = fullOffer,
                            subtitleText = subLine,
                            occasionTheme = occasion,
                            bannerTitle = promo.bannerTitle,
                            promoPurpose = promo.promoPurpose,
                            bannerImageUrl = promo.bannerImageUrl,
                            isApplied = false,
                            onApplyClick = {
                                codeInput = promo.code
                                SubscriptionBillingEngine.validatePromoCode(promo.code, selectedPlan, billingConfig)
                                    .onSuccess {
                                        onApplyPromo(it)
                                        isError = false
                                        feedback = "Applied ${it.code} · ${it.formatFullOfferLabel()}"
                                    }
                                    .onFailure {
                                        isError = true
                                        feedback = it.localizedMessage
                                    }
                            },
                            modifier = Modifier.width(250.dp),
                        )
                    }
                }
            }

            feedback?.let { msg ->
                Text(
                    text = msg,
                    style = AccountType.BodySm,
                    color = if (isError) palette.onErrorContainer else palette.primary,
                )
            }
        }
    }
}

@Composable
fun PinnedWorkflowsAndWidgetStrip(
    workflows: List<CustomWorkflow>,
    onOpenWorkflowStudio: () -> Unit,
    onPinHomeWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SplashAuthColors.current
    val pinned = workflows.filter { it.isPinnedToHome }.ifEmpty { workflows.take(2) }

    Surface(
        modifier = modifier.fillMaxWidth().testTag("home_workflows_widget_strip"),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.secondaryContainer,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountTree,
                                contentDescription = null,
                                tint = palette.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = "1-Tap Workflows & Home Widget",
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedButton(
                    onClick = onPinHomeWidget,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("home_pin_widget_btn"),
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = palette.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Add Widget",
                        style = AccountType.LabelMd,
                        color = palette.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pinned.forEach { wf ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.clickable(onClick = onOpenWorkflowStudio),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(
                                text = wf.name,
                                style = AccountType.LabelMd,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = wf.description,
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
