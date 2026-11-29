package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.ui.components.EveryToolBrandLogo
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Clean, trustworthy Branded Splash Screen for Fasynq (A Minesaf.in Product).
 * Eliminates startup black screens by rendering immediately over the matching studio surface,
 * verifies existing/returning Firebase auth status within a strict bounded timeout, and hands off
 * smoothly to either the Home Dashboard (logged in) or Authentication screen (logged out).
 */
@Composable
fun BrandedSplashScreen(
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val logoScale = remember { Animatable(0.92f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            )
        }

        val startMs = System.currentTimeMillis()
        if (Firebase.auth.currentUser == null) {
            val authProbeDone = CompletableDeferred<Unit>()
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { authProbeDone.complete(Unit) },
                onUnauthenticated = { authProbeDone.complete(Unit) },
                scope = this,
            )
            withTimeoutOrNull(750L) { authProbeDone.await() }
        }

        // Fast, crisp branded splash handoff without artificial startup lag
        val elapsed = System.currentTimeMillis() - startMs
        val minDisplayMs = 420L
        if (elapsed < minDisplayMs) {
            delay(minDisplayMs - elapsed)
        }
        onReady()
    }

    val isDark = StudioGlass.isDarkThemeSurface()
    val primaryTeal = if (isDark) LuminousCyan else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("branded_splash_screen"),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width * 0.5f, size.height * 0.40f)
                    val radius = (size.width * 0.85f).coerceAtLeast(1f)
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            primaryTeal.copy(alpha = if (isDark) 0.24f else 0.14f),
                            StudioBlue.copy(alpha = if (isDark) 0.12f else 0.06f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = haloBrush,
                            radius = radius,
                            center = center,
                        )
                    }
                }
                .safeDrawingPadding()
                .padding(horizontal = StudioGrid.Space24, vertical = StudioGrid.Space32),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .alpha(contentAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.height(StudioGrid.Space24))

                // Center Brand Identity Stack framed in a subtle luminous frosted glass halo
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
                ) {
                    Surface(
                        shape = StudioGrid.ShapeXl,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.floatingCapsuleBorder(),
                        shadowElevation = if (isDark) 12.dp else 4.dp,
                        modifier = Modifier.scale(logoScale.value),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(StudioGlass.heroDualAccentBrush())
                                .padding(StudioGrid.Space12),
                            contentAlignment = Alignment.Center,
                        ) {
                            EveryToolBrandLogo(
                                size = 104.dp,
                                cornerRadius = StudioGrid.RadiusLg,
                                modifier = Modifier.testTag("splash_brand_logo"),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = true),
                    ) {
                        Text(
                            text = stringResource(R.string.brand_attribution).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTeal,
                            modifier = Modifier.padding(
                                horizontal = StudioGrid.Space12,
                                vertical = StudioGrid.Space4,
                            ),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("splash_app_name"),
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Bottom Privacy Assurance + Luminous Cyan Loading Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                    ) {
                        Row(
                            modifier = Modifier
                                .background(StudioGlass.cardBrush())
                                .padding(
                                    horizontal = StudioGrid.Space16,
                                    vertical = StudioGrid.Space8,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            LuminousVectorIcon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                size = 16.dp,
                                active = true,
                            )
                            Text(
                                text = stringResource(R.string.splash_privacy_note),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .width(156.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .testTag("splash_loading_indicator"),
                            color = primaryTeal,
                            trackColor = StudioGlass.glassContainerColor(),
                        )
                        Text(
                            text = stringResource(R.string.splash_loading_account),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
