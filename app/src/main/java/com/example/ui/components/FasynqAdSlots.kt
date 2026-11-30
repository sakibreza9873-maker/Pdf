package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.FasynqAdManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Adaptive Banner Ad slot synced live with Admin Panel toggles & unit IDs.
 * Automatically collapses with zero empty height when user is Ad-Free, Banner ads are disabled,
 * unit ID is unset, or AdMob returns no-fill/network error.
 */
@Composable
fun FasynqAdaptiveBannerSlot(
    placementTag: String,
    modifier: Modifier = Modifier,
) {
    val adState by FasynqAdManager.state.collectAsStateWithLifecycle()
    if (!adState.canDisplayBanner()) return

    val unitId = adState.bannerAdUnitId
    val context = LocalContext.current
    var loadFailed by remember(unitId) { mutableStateOf(false) }
    var adLoaded by remember(unitId) { mutableStateOf(false) }

    if (loadFailed) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("banner_ad_slot_$placementTag"),
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val adSize = remember(adWidthDp) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
        }
        val adView = remember(unitId, adWidthDp) {
            AdView(context).apply {
                setAdSize(adSize)
                adUnitId = unitId
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                        loadFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                        loadFailed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }

        DisposableEffect(adView) {
            onDispose {
                runCatching { adView.destroy() }
            }
        }

        Surface(
            shape = StudioGrid.ShapeMd,
            color = StudioGlass.glassContainerColor(),
            border = StudioGlass.cardBorder(highlighted = false),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (adLoaded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Sponsored",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (adState.subscriptionEnabled) "Go Ad-Free in Account" else "Ad Supported · Free Access",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Inline Native-style sponsored feed slot (Medium Rectangle / Inline Adaptive) controlled live
 * by Admin Panel `nativeAdsEnabled`, `adDensityMode`, and `admobNativeId` (falling back cleanly to
 * `admobBannerId` when configured).
 */
@Composable
fun FasynqInlineNativeSlot(
    placementTag: String,
    highDensityOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val adState by FasynqAdManager.state.collectAsStateWithLifecycle()
    if (!adState.canDisplayInlineNative(highDensityOnly = highDensityOnly)) return

    val unitId = adState.effectiveInlineUnitId()
    val context = LocalContext.current
    var loadFailed by remember(unitId) { mutableStateOf(false) }
    var adLoaded by remember(unitId) { mutableStateOf(false) }

    if (loadFailed) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_native_ad_slot_$placementTag"),
    ) {
        val adWidthDp = (maxWidth.value.toInt() - 16).coerceIn(300, 420)
        val inlineSize = remember(adWidthDp) {
            AdSize.getInlineAdaptiveBannerAdSize(adWidthDp, 140)
        }
        val adView = remember(unitId, adWidthDp) {
            AdView(context).apply {
                setAdSize(inlineSize)
                adUnitId = unitId
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                        loadFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                        loadFailed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }

        DisposableEffect(adView) {
            onDispose {
                runCatching { adView.destroy() }
            }
        }

        Surface(
            shape = StudioGrid.ShapeLg,
            color = StudioGlass.glassContainerColor(),
            border = StudioGlass.cardBorder(highlighted = false),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                if (adLoaded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Sponsored · Partner Pick",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Ad",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
