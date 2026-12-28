package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.SafePickerLaunchers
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.store.EbookDeliveryMode
import com.example.data.store.StoreCartSummary
import com.example.data.store.StoreIssueReport
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StoreLibraryEntry
import com.example.data.store.StoreOrder
import com.example.data.store.StorePromo
import com.example.data.store.StorePromoEngine
import com.example.ui.components.FasynqEmptyStateVectorIllustration
import com.example.ui.components.FasynqStoreHeroVectorIllustration
import com.example.ui.components.FestivalPromoOfferCard
import com.example.ui.components.PromoOccasionTheme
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.fasynqCardEntrance
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CartTotalHeadline = TextStyle(
    fontFamily = SpaceGroteskFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 27.sp,
    letterSpacing = (-0.4).sp,
)

@Composable
fun StoreCartOverlayScreen(
    cartSummary: StoreCartSummary,
    promoInputText: String,
    eligiblePromos: List<StorePromo>,
    isCheckoutBusy: Boolean,
    onPromoInputChange: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onClearPromo: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onCheckoutCart: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current
    val errorColor = if (isDark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_cart_screen"),
        color = palette.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Contextual Cart Header matching fasynq_store_cart.html
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("cart_close_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = CircleShape,
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close Cart",
                                tint = palette.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Store Cart",
                        style = AccountType.HeadlineMd,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "${cartSummary.items.size} item(s) • Single checkout with promo support",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                }
            }

            if (cartSummary.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = StudioGrid.ShapeBentoTile,
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .fasynqCardEntrance(delayMillis = 0),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            FasynqStoreHeroVectorIllustration(
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(80.dp),
                                animated = false,
                            )
                            Text(
                                text = "Your Cart is Empty",
                                style = AccountType.TitleLg,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Add multiple E-books or Courses to purchase together and apply promo discounts.",
                                style = AccountType.BodyMd,
                                color = palette.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onClose,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cart_browse_button"),
                            ) {
                                Text("Browse Store", style = AccountType.LabelLg)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(cartSummary.items, key = { it.itemId }) { item ->
                        Surface(
                            shape = StudioGrid.ShapeBentoTile,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fasynqCardEntrance(delayMillis = 0),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surfaceContainerLow,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                ) {
                                    StoreThumbnailImage(
                                        url = item.thumbnailUrl,
                                        itemType = item.itemType,
                                        contentDescription = item.title,
                                        modifier = Modifier
                                            .width(64.dp)
                                            .height(80.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (item.itemType == StoreItemType.EBOOK) {
                                            "E-book • ${item.deliveryMode.label}"
                                        } else {
                                            "Course • Lifetime Access"
                                        },
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                    )
                                    Text(
                                        text = StorePromoEngine.formatInr(item.priceInr),
                                        style = AccountType.TitleMd,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveItem(item.itemId) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("cart_remove_${item.itemId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove ${item.title}",
                                        tint = errorColor,
                                    )
                                }
                            }
                        }
                    }

                    // Apply Promo Code Card matching Bento Editorial Glass specs
                    item {
                        Surface(
                            shape = StudioGrid.ShapeBentoTile,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fasynqCardEntrance(delayMillis = 40),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalOffer,
                                        contentDescription = "Promo Code",
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Apply Promo Code",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = promoInputText,
                                        onValueChange = onPromoInputChange,
                                        placeholder = {
                                            Text(
                                                text = "Enter promo code",
                                                style = AccountType.BodyMd,
                                                color = palette.onSurfaceVariant,
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = palette.surfaceContainerLow,
                                            unfocusedContainerColor = palette.surfaceContainerLow,
                                            focusedBorderColor = palette.primary,
                                            unfocusedBorderColor = palette.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("cart_promo_input"),
                                    )
                                    if (cartSummary.appliedPromo != null) {
                                        OutlinedButton(
                                            onClick = onClearPromo,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                            modifier = Modifier
                                                .heightIn(min = 50.dp)
                                                .testTag("cart_promo_clear"),
                                        ) {
                                            Text("Remove", style = AccountType.LabelMd, color = palette.onSurface)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onApplyPromo(promoInputText) },
                                            enabled = promoInputText.isNotBlank(),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.primary,
                                                contentColor = palette.onPrimary,
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 50.dp)
                                                .testTag("cart_promo_apply"),
                                        ) {
                                            Text("Apply", style = AccountType.LabelMd, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = !cartSummary.promoMessage.isNullOrBlank(),
                                    enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(150)) + fadeOut(tween(150)),
                                ) {
                                    val reducePromoMotion = rememberReducedMotion()
                                    val checkPop = remember { Animatable(1f) }
                                    LaunchedEffect(cartSummary.appliedPromo?.promoId, reducePromoMotion) {
                                        if (!reducePromoMotion && cartSummary.appliedPromo != null && !cartSummary.promoIsError) {
                                            checkPop.snapTo(0.7f)
                                            checkPop.animateTo(
                                                1f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                            )
                                        } else {
                                            checkPop.snapTo(1f)
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (cartSummary.appliedPromo != null && !cartSummary.promoIsError) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.primary,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .graphicsLayer {
                                                        scaleX = checkPop.value
                                                        scaleY = checkPop.value
                                                    },
                                            )
                                        }
                                        Text(
                                            text = cartSummary.promoMessage.orEmpty(),
                                            style = AccountType.LabelMd,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (cartSummary.promoIsError) errorColor else palette.primary,
                                        )
                                    }
                                }

                                if (eligiblePromos.isNotEmpty()) {
                                    Text(
                                        text = "Available Offers (Tap to Apply)",
                                        style = AccountType.LabelSm,
                                        color = palette.onSurfaceVariant,
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(eligiblePromos, key = { it.promoId }) { promo ->
                                            val isSelected = cartSummary.appliedPromo?.promoId == promo.promoId
                                            val occasion = PromoOccasionTheme.fromWire(
                                                promo.occasionTheme,
                                                "${promo.code} ${promo.bannerTitle} ${promo.promoPurpose} ${promo.label}",
                                            )
                                            val fullOffer = StorePromoEngine.formatFullOfferLabel(promo)
                                            val sub = promo.label.ifBlank {
                                                if (promo.minCartInr > 0) {
                                                    "Min cart ${StorePromoEngine.formatInr(promo.minCartInr)}"
                                                } else {
                                                    "Instant discount at checkout"
                                                }
                                            }
                                            FestivalPromoOfferCard(
                                                code = promo.code,
                                                fullOfferText = fullOffer,
                                                subtitleText = sub,
                                                occasionTheme = occasion,
                                                bannerTitle = promo.bannerTitle,
                                                promoPurpose = promo.promoPurpose,
                                                bannerImageUrl = promo.bannerImageUrl,
                                                isApplied = isSelected,
                                                onApplyClick = { onApplyPromo(promo.code) },
                                                modifier = Modifier
                                                    .width(252.dp)
                                                    .testTag("promo_chip_${promo.code}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Order Summary & Razorpay Checkout Card (with expandable line items)
                    item {
                        var summaryExpanded by remember { mutableStateOf(true) }
                        Surface(
                            shape = StudioGrid.ShapeBentoTile,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fasynqCardEntrance(delayMillis = 80),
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
                                        .clickable { summaryExpanded = !summaryExpanded }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Order Summary",
                                        style = AccountType.TitleMd,
                                        color = palette.onSurface,
                                    )
                                    Icon(
                                        imageVector = if (summaryExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle order breakdown",
                                        tint = palette.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                AnimatedVisibility(
                                    visible = summaryExpanded,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(160)) + fadeOut(tween(160)),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "Subtotal (${cartSummary.items.size} items)",
                                                style = AccountType.BodyMd,
                                                color = palette.onSurfaceVariant,
                                            )
                                            Text(
                                                text = StorePromoEngine.formatInr(cartSummary.subtotalInr),
                                                style = AccountType.BodyMd,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.onSurface,
                                            )
                                        }
                                        if (cartSummary.discountInr > 0.0) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = "Promo Discount (${cartSummary.appliedPromo?.code.orEmpty()})",
                                                    style = AccountType.BodyMd,
                                                    color = palette.primary,
                                                )
                                                Text(
                                                    text = "-${StorePromoEngine.formatInr(cartSummary.discountInr)}",
                                                    style = AccountType.BodyMd,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primary,
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = palette.outlineVariant)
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
                                        text = StorePromoEngine.formatInr(cartSummary.finalPayableInr),
                                        style = CartTotalHeadline,
                                        color = palette.primary,
                                    )
                                }
                                if (cartSummary.finalPayableInr > 0.0 && !isCheckoutBusy) {
                                    Button(
                                        onClick = {
                                            com.example.data.billing.FasynqPaymentMethodState.selected =
                                                com.example.data.billing.FasynqPaymentMethod.GOOGLE_PAY
                                            onCheckoutCart()
                                        },
                                        enabled = !isCheckoutBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF1F2937),
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .fasynqBouncyLaunch(targetScale = 0.97f)
                                            .testTag("cart_google_pay_button"),
                                    ) {
                                        Text(
                                            text = "Continue with Google Play / GPay • ${StorePromoEngine.formatInr(cartSummary.finalPayableInr)}",
                                            style = AccountType.LabelLg,
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                Button(
                                    onClick = {
                                        com.example.data.billing.FasynqPaymentMethodState.selected =
                                            com.example.data.billing.FasynqPaymentMethod.RAZORPAY
                                        onCheckoutCart()
                                    },
                                    enabled = !isCheckoutBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .fasynqBouncyLaunch(targetScale = 0.97f)
                                        .testTag("cart_checkout_button"),
                                ) {
                                    if (isCheckoutBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.onPrimary,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Processing...", style = AccountType.LabelLg)
                                    } else if (cartSummary.finalPayableInr <= 0.0) {
                                        Text("Unlock All Free Now", style = AccountType.LabelLg)
                                    } else {
                                        Text(
                                            text = "Continue with Razorpay • ${StorePromoEngine.formatInr(cartSummary.finalPayableInr)}",
                                            style = AccountType.LabelLg,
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
fun StoreLibraryAndOrdersOverlayScreen(
    library: Map<String, StoreLibraryEntry>,
    allItems: List<StoreItem>,
    orders: List<StoreOrder>,
    issueReports: List<StoreIssueReport>,
    onReadEbook: (StoreItem) -> Unit,
    onDownloadEbook: (StoreItem) -> Unit,
    onWatchCourse: (StoreItem) -> Unit,
    onReportIssue: (StoreOrder) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    var subTab by remember { mutableIntStateOf(0) } // 0 = My Library, 1 = Order History
    val unlockedEntries = remember(library) { library.values.sortedByDescending { it.unlockedAtMs } }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_library_orders_screen"),
        color = palette.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Contextual Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("library_close_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = CircleShape,
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close Library",
                                tint = palette.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Library & Orders",
                        style = AccountType.HeadlineMd,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "${unlockedEntries.size} unlocked • ${orders.size} order(s)",
                        style = AccountType.BodySm,
                        color = palette.onSurfaceVariant,
                    )
                }
            }

            // Bento Elastic Pill Switcher (My Library | Order History)
            val reduceLibMotion = rememberReducedMotion()
            val libTabs = listOf("My Library (${unlockedEntries.size})", "Order History (${orders.size})")
            Surface(
                shape = StudioGrid.ShapeBentoTile,
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                ) {
                    val gap = 4.dp
                    val slotW = ((maxWidth - gap) / 2f).coerceAtLeast(0.dp)
                    val pillX by animateDpAsState(
                        targetValue = (slotW + gap) * subTab,
                        animationSpec = if (reduceLibMotion) tween(0) else spring(
                            dampingRatio = 0.76f,
                            stiffness = 210f,
                        ),
                        label = "lib_tab_pill_x",
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = pillX)
                            .width(slotW)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.primary),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        libTabs.forEachIndexed { idx, label ->
                            val selected = subTab == idx
                            val labelTint by animateColorAsState(
                                targetValue = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                animationSpec = tween(durationMillis = if (reduceLibMotion) 0 else 160),
                                label = "lib_tab_tint_$idx",
                            )
                            Surface(
                                onClick = { subTab = idx },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .fasynqBouncyLaunch(targetScale = 0.96f)
                                    .testTag(if (idx == 0) "library_tab_items" else "library_tab_orders"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = AccountType.LabelMd,
                                        fontWeight = FontWeight.SemiBold,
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

            Spacer(Modifier.height(6.dp))

            if (subTab == 0) {
                if (unlockedEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(24.dp),
                            ) {
                                FasynqEmptyStateVectorIllustration(
                                    modifier = Modifier
                                        .width(124.dp)
                                        .height(74.dp),
                                )
                                Text(
                                    text = "No Unlocked Items Yet",
                                    style = AccountType.TitleLg,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "Purchased and free E-books or Courses will stay permanently unlocked right here.",
                                    style = AccountType.BodyMd,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(unlockedEntries, key = { it.itemId }) { entry ->
                            val liveItem = allItems.firstOrNull { it.itemId == entry.itemId }
                            val type = StoreItemType.fromWire(entry.itemType)
                            Surface(
                                shape = StudioGrid.ShapeBentoTile,
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                shadowElevation = 0.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surfaceContainerLow,
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                    ) {
                                        StoreThumbnailImage(
                                            url = liveItem?.thumbnailUrl ?: entry.thumbnailUrl,
                                            itemType = type,
                                            contentDescription = entry.title,
                                            modifier = Modifier
                                                .width(68.dp)
                                                .height(84.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = liveItem?.title ?: entry.title,
                                            style = AccountType.TitleMd,
                                            color = palette.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (type == StoreItemType.EBOOK) {
                                                val modeLabel = liveItem?.deliveryMode?.label ?: "E-book"
                                                "Unlocked E-book • $modeLabel"
                                            } else {
                                                "Unlocked Course • Watch Anytime"
                                            },
                                            style = AccountType.LabelMd,
                                            color = palette.primary,
                                        )
                                        if (type == StoreItemType.EBOOK && entry.lastReadProgress > 0.0) {
                                            val pct = (entry.lastReadProgress * 100).toInt().coerceIn(0, 100)
                                            LinearProgressIndicator(
                                                progress = { entry.lastReadProgress.toFloat().coerceIn(0f, 1f) },
                                                color = palette.primary,
                                                trackColor = palette.progressTrack,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape),
                                            )
                                            Text(
                                                text = "Reading progress: $pct%",
                                                style = AccountType.BodySm,
                                                color = palette.onSurfaceVariant,
                                            )
                                        }
                                        if (liveItem != null) {
                                            Spacer(Modifier.height(2.dp))
                                            if (type == StoreItemType.EBOOK) {
                                                if (liveItem.deliveryMode == EbookDeliveryMode.IN_APP_READ_ONLY) {
                                                    Button(
                                                        onClick = { onReadEbook(liveItem) },
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.primary,
                                                            contentColor = palette.onPrimary,
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("lib_read_${entry.itemId}"),
                                                    ) {
                                                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = if (liveItem.enableReadAloud || liveItem.hasAttachedAudio) "Read & Listen" else "Read Now",
                                                            style = AccountType.LabelMd,
                                                        )
                                                    }
                                                } else {
                                                    Button(
                                                        onClick = { onDownloadEbook(liveItem) },
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.primary,
                                                            contentColor = palette.onPrimary,
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("lib_download_${entry.itemId}"),
                                                    ) {
                                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Download", style = AccountType.LabelMd)
                                                    }
                                                }
                                            } else if (type == StoreItemType.COURSE) {
                                                Button(
                                                    onClick = { onWatchCourse(liveItem) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.primary,
                                                        contentColor = palette.onPrimary,
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("lib_watch_${entry.itemId}"),
                                                ) {
                                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Watch Course", style = AccountType.LabelMd)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Order History + Issue Report status
                if (orders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(24.dp),
                            ) {
                                FasynqEmptyStateVectorIllustration(
                                    modifier = Modifier
                                        .width(124.dp)
                                        .height(74.dp),
                                )
                                Text("No Store Orders Yet", style = AccountType.TitleLg, color = palette.onSurface)
                                Text(
                                    text = "Your receipts, payment IDs, and Report Issue controls appear here.",
                                    style = AccountType.BodyMd,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(orders, key = { it.orderId }) { order ->
                            val latestReport = issueReports.firstOrNull { it.orderId == order.orderId }
                            Surface(
                                shape = StudioGrid.ShapeBentoTile,
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                shadowElevation = 0.dp,
                            ) {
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
                                        Text(
                                            text = order.orderId,
                                            style = AccountType.LabelLg,
                                            color = palette.onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = when (order.status) {
                                                "PAID_UNLOCKED" -> palette.secondaryContainer
                                                "PENDING" -> palette.tertiaryContainer
                                                else -> palette.errorContainer
                                            },
                                        ) {
                                            Text(
                                                text = order.status.replace("_", " "),
                                                style = AccountType.LabelSm,
                                                color = when (order.status) {
                                                    "PAID_UNLOCKED" -> palette.onSecondaryContainer
                                                    "PENDING" -> palette.onTertiaryContainer
                                                    else -> palette.onErrorContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    if (order.createdAtMs > 0L) {
                                        Text(
                                            text = dateFormat.format(Date(order.createdAtMs)),
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }

                                    order.items.forEach { oi ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "• ${oi.title} (${oi.itemType})",
                                                style = AccountType.BodyMd,
                                                color = palette.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = StorePromoEngine.formatInr(oi.priceInr),
                                                style = AccountType.BodyMd,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.onSurface,
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = palette.outlineVariant)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val promoMeta = if (order.promoCode.isNotBlank()) {
                                            "Promo ${order.promoCode} (-${StorePromoEngine.formatInr(order.discountInr)})"
                                        } else if (order.finalPaidInr <= 0.0) {
                                            "Free Unlock"
                                        } else {
                                            "Paid via Razorpay"
                                        }
                                        Text(
                                            text = promoMeta,
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "Paid: ${StorePromoEngine.formatInr(order.finalPaidInr)}",
                                            style = AccountType.TitleMd,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primary,
                                        )
                                    }

                                    if (order.razorpayPaymentId.isNotBlank()) {
                                        Text(
                                            text = "Payment ID: ${order.razorpayPaymentId}",
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }

                                    if (latestReport != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.secondaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = palette.onSecondaryContainer,
                                                )
                                                Text(
                                                    text = "Issue Report (${latestReport.status}): ${latestReport.adminNote.ifBlank { "Received by Admin" }}",
                                                    style = AccountType.BodySm,
                                                    color = palette.onSecondaryContainer,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        OutlinedButton(
                                            onClick = { onReportIssue(order) },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("order_report_issue_${order.orderId}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ReportProblem,
                                                contentDescription = null,
                                                tint = palette.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Report Issue", style = AccountType.LabelMd, color = palette.onSurface)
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
}

/**
 * Dialog for submitting a real unlock/download/payment issue report to Firestore (`store_issue_reports`)
 * with optional zero-permission Photo Picker screenshot attachment.
 */
@Composable
fun StoreIssueReportDialog(
    order: StoreOrder,
    isSubmitting: Boolean,
    onSubmit: (message: String, screenshotDataUrl: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = SplashAuthColors.current
    var message by remember(order.orderId) { mutableStateOf("") }
    var screenshotDataUrl by remember(order.orderId) { mutableStateOf("") }
    var screenshotLabel by remember(order.orderId) { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeCompressedScreenshot(context, uri)
                if (encoded != null) {
                    screenshotDataUrl = encoded
                    screenshotLabel = "Screenshot attached (${encoded.length / 1024} KB)"
                } else {
                    screenshotLabel = "Could not attach image"
                }
            }
        }
    }

    val photoFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeCompressedScreenshot(context, uri)
                if (encoded != null) {
                    screenshotDataUrl = encoded
                    screenshotLabel = "Screenshot attached (${encoded.length / 1024} KB)"
                } else {
                    screenshotLabel = "Could not attach image"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = "Report Order / Unlock Issue",
                style = AccountType.TitleLg,
                color = palette.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Order: ${order.orderId}" +
                        if (order.razorpayPaymentId.isNotBlank()) "\nPayment ID: ${order.razorpayPaymentId}" else "",
                    style = AccountType.LabelMd,
                    color = palette.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Describe what went wrong", style = AccountType.LabelMd) },
                    placeholder = { Text("e.g., Payment deducted but E-book or Course did not unlock...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceContainerLow,
                        unfocusedContainerColor = palette.surfaceContainerLow,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("issue_report_message_input"),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            SafePickerLaunchers.launch(
                                launcher = photoPicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                context = context,
                                onFallback = { photoFallbackPicker.launch(arrayOf("image/*")) },
                            )
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("issue_report_attach_screenshot"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (screenshotDataUrl.isBlank()) "Attach Screenshot" else "Change Screenshot",
                            style = AccountType.LabelMd,
                        )
                    }
                    if (screenshotDataUrl.isNotBlank()) {
                        IconButton(
                            onClick = {
                                screenshotDataUrl = ""
                                screenshotLabel = ""
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove Screenshot", tint = palette.onSurfaceVariant)
                        }
                    }
                }
                if (screenshotLabel.isNotBlank()) {
                    Text(
                        text = screenshotLabel,
                        style = AccountType.BodySm,
                        color = palette.primary,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(message, screenshotDataUrl) },
                enabled = !isSubmitting && message.trim().length >= 5,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                ),
                modifier = Modifier.testTag("issue_report_submit_button"),
            ) {
                Text(if (isSubmitting) "Submitting..." else "Submit Report", style = AccountType.LabelMd)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel", style = AccountType.LabelMd, color = palette.onSurfaceVariant)
            }
        },
    )
}

private suspend fun encodeCompressedScreenshot(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            val rawBitmap = stream.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
            val maxDim = 720
            val scale = minOf(1f, maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat())
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                rawBitmap
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
            if (scaled !== rawBitmap) scaled.recycle()
            rawBitmap.recycle()
            val bytes = out.toByteArray()
            if (bytes.size > 210_000) return@runCatching null
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }
