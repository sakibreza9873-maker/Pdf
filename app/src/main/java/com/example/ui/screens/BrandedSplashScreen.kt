package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.rememberReducedMotion
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private data class BentoSplashTileSpec(
    val label: String,
    val icon: ImageVector,
    val restOffsetX: Float,
    val restOffsetY: Float,
    val startOffsetX: Float,
    val startOffsetY: Float,
)

private val BentoSplashTiles = listOf(
    BentoSplashTileSpec("PDF", Icons.Rounded.PictureAsPdf, -96f, -52f, -158f, -108f),
    BentoSplashTileSpec("Image", Icons.Rounded.Image, 96f, -52f, 158f, -108f),
    BentoSplashTileSpec("AI", Icons.Rounded.AutoAwesome, -108f, 38f, -168f, 94f),
    BentoSplashTileSpec("Scan", Icons.Rounded.DocumentScanner, 108f, 38f, 168f, 94f),
    BentoSplashTileSpec("Code", Icons.Rounded.Code, 0f, -92f, 0f, -164f),
)

/**
 * Part 2 — Splash Screen (1.2s–1.8s Kinetic Bento Assembly & Bloom):
 * 5 mini frosted Bento tiles (PDF, Image, AI, Scan, Code) spring-assemble around
 * the personal Fasynq emblem (`R.drawable.ic_fasynq_logo`) with gentle glow ripples,
 * while non-blocking Firebase CredentialManager session verification runs concurrently.
 */
@Composable
fun BrandedSplashScreen(
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val reducedMotion = rememberReducedMotion()

    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.86f) }
    val tileProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val contentAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    val rippleTransition = rememberInfiniteTransition(label = "splash_bloom_ripples")
    val ripplePhase by rippleTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "splash_ripple_phase",
    )

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            launch {
                contentAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
            launch {
                tileProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = 220f,
                    ),
                )
            }
        } else {
            logoScale.snapTo(1f)
            tileProgress.snapTo(1f)
            contentAlpha.snapTo(1f)
        }

        val startMs = System.currentTimeMillis()
        val auth = com.example.core.safeFirebaseAuthOrNull(context)
        if (auth != null && auth.currentUser == null && credentialManager != null) {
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

        val elapsed = System.currentTimeMillis() - startMs
        val minDisplayMs = if (reducedMotion) 80L else 1250L
        if (elapsed < minDisplayMs) {
            delay(minDisplayMs - elapsed)
        }
        onReady()
    }

    val palette = SplashAuthColors.current

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("branded_splash_screen"),
        color = palette.surface,
    ) {
        Box(
            modifier = StudioGlass.ambientBackdropModifier(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 448.dp)
                    .graphicsLayer { alpha = contentAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Center Hero Section with Kinetic Bento Assembly & Bloom
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Soft bloom concentric ripples
                        if (!reducedMotion) {
                            Canvas(modifier = Modifier.size(204.dp)) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val r1 = size.minDimension * (0.30f + 0.19f * ripplePhase)
                                val r2 = size.minDimension * (0.24f + 0.16f * ((ripplePhase + 0.5f) % 1f))
                                drawCircle(
                                    color = palette.primary.copy(alpha = (1f - ripplePhase) * 0.22f),
                                    radius = r1,
                                    center = center,
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                                drawCircle(
                                    color = palette.secondary.copy(alpha = (1f - ((ripplePhase + 0.5f) % 1f)) * 0.16f),
                                    radius = r2,
                                    center = center,
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }

                        // 5 Mini Frosted Bento Cards spring-assembling around center emblem
                        val t = tileProgress.value
                        BentoSplashTiles.forEach { spec ->
                            val offsetX = spec.startOffsetX + (spec.restOffsetX - spec.startOffsetX) * t
                            val offsetY = spec.startOffsetY + (spec.restOffsetY - spec.startOffsetY) * t
                            Surface(
                                modifier = Modifier.graphicsLayer {
                                    translationX = offsetX.dp.toPx()
                                    translationY = offsetY.dp.toPx()
                                    scaleX = 0.72f + 0.28f * t
                                    scaleY = 0.72f + 0.28f * t
                                    alpha = t.coerceIn(0f, 1f)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                shadowElevation = 2.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = spec.label,
                                        style = TextStyle(
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                        ),
                                        color = palette.onSurface,
                                    )
                                }
                            }
                        }

                        // Personal Fasynq Emblem Card
                        Surface(
                            modifier = Modifier
                                .size(100.dp)
                                .graphicsLayer {
                                    scaleX = logoScale.value
                                    scaleY = logoScale.value
                                }
                                .testTag("splash_brand_logo"),
                            shape = RoundedCornerShape(20.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.42f)),
                            shadowElevation = 6.dp,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_fasynq_logo),
                                    contentDescription = stringResource(R.string.app_name),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                        .testTag("everytool_brand_logo"),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Text(
                            text = "${stringResource(R.string.app_name).uppercase()} • UPDATE 5.0",
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                letterSpacing = 0.8.sp,
                            ),
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = TextStyle(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                                lineHeight = 38.sp,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = palette.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("splash_app_name"),
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                            ),
                            color = palette.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 320.dp),
                        )
                    }
                }

                // Bottom Privacy Card + 160dp Progress Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        shadowElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.secondaryContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = palette.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.splash_privacy_note),
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    letterSpacing = 0.1.sp,
                                ),
                                color = palette.onSurface,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .width(160.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .testTag("splash_loading_indicator"),
                            color = palette.primary,
                            trackColor = palette.progressTrack,
                        )
                        Text(
                            text = stringResource(R.string.splash_loading_account),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                letterSpacing = 0.15.sp,
                            ),
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

internal data class SplashAuthPalette(
    val surface: Color,
    val surfaceContainerLow: Color,
    val surfaceContainerHigh: Color,
    val cardSurface: Color,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val iconAccent: Color,
    val supportingText: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outlineVariant: Color,
    val progressTrack: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
)

internal val LocalSplashAuthPalette = androidx.compose.runtime.staticCompositionLocalOf {
    SplashAuthColors.Light
}

internal object SplashAuthColors {
    val current: SplashAuthPalette
        @Composable
        @androidx.compose.runtime.ReadOnlyComposable
        get() = LocalSplashAuthPalette.current

    val Light = SplashAuthPalette(
        surface = Color(0xFFF6FAF8),
        surfaceContainerLow = Color(0xFFEDF6F3),
        surfaceContainerHigh = Color(0xFFE4FAF4),
        cardSurface = Color(0xFFFFFFFF),
        primary = Color(0xFF005F55),
        primaryContainer = Color(0xFF0B7A6E),
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF0B7A6E),
        secondaryContainer = Color(0xFFE4FAF4),
        onSecondaryContainer = Color(0xFF005F55),
        iconAccent = Color(0xFF005F55),
        supportingText = Color(0xFF475854),
        tertiary = Color(0xFF0B7A6E),
        tertiaryContainer = Color(0xFFD6F5EC),
        onTertiaryContainer = Color(0xFF005F55),
        onSurface = Color(0xFF181C1B),
        onSurfaceVariant = Color(0xFF475854),
        outlineVariant = Color(0x24005F55),
        progressTrack = Color(0xFFDCEEE9),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF991B1B),
    )

    val Dark = SplashAuthPalette(
        surface = Color(0xFF0B0F17),
        surfaceContainerLow = Color(0xFF121824),
        surfaceContainerHigh = Color(0xFF182132),
        cardSurface = Color(0xFF121824),
        primary = Color(0xFF14B8A6),
        primaryContainer = Color(0xFF0D9488),
        onPrimary = Color(0xFF04221F),
        secondary = Color(0xFF3B82F6),
        secondaryContainer = Color(0xFF102A2E),
        onSecondaryContainer = Color(0xFFB2DBD4),
        iconAccent = Color(0xFFB2DBD4),
        supportingText = Color(0xFF8ABCD1),
        tertiary = Color(0xFF3B82F6),
        tertiaryContainer = Color(0xFF152542),
        onTertiaryContainer = Color(0xFFDBEAFE),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF8ABCD1),
        outlineVariant = Color(0x29B2DBD4),
        progressTrack = Color(0xFF1E293B),
        errorContainer = Color(0xFF3E1418),
        onErrorContainer = Color(0xFFFCA5A5),
    )

    val Amoled = SplashAuthPalette(
        surface = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF080B10),
        surfaceContainerHigh = Color(0xFF101620),
        cardSurface = Color(0xFF080B10),
        primary = Color(0xFF14B8A6),
        primaryContainer = Color(0xFF0D9488),
        onPrimary = Color(0xFF031F1C),
        secondary = Color(0xFF3B82F6),
        secondaryContainer = Color(0xFF0D2327),
        onSecondaryContainer = Color(0xFFB2DBD4),
        iconAccent = Color(0xFFB2DBD4),
        supportingText = Color(0xFF8ABCD1),
        tertiary = Color(0xFF3B82F6),
        tertiaryContainer = Color(0xFF101D34),
        onTertiaryContainer = Color(0xFFDBEAFE),
        onSurface = Color(0xFFF8FAFC),
        onSurfaceVariant = Color(0xFF8ABCD1),
        outlineVariant = Color(0xFF1B2432),
        progressTrack = Color(0xFF141B26),
        errorContainer = Color(0xFF350E12),
        onErrorContainer = Color(0xFFFCA5A5),
    )
}
