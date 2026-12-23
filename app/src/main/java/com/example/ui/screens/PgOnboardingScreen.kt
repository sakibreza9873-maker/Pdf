package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.ui.components.PrivacyProcessingBadge
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private enum class PgSlideVisual {
    CUTOUT_HERO,
    HD_OUTPUT,
    BRUSH_BACKDROPS,
    ON_DEVICE_PRIVACY,
}

@Immutable
private data class PgOnboardingSlide(
    val stepLabel: String,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    val accentBadge: String,
    val icon: ImageVector,
    val visual: PgSlideVisual,
    val highlights: List<String>,
)

@Composable
fun PgOnboardingScreen(
    onFinish: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    hapticEnabled: Boolean = true,
) {
    val slides = remember {
        listOf(
            PgOnboardingSlide(
                stepLabel = "01 / 04",
                titleRes = R.string.pg_onboarding_slide1_title,
                bodyRes = R.string.pg_onboarding_slide1_body,
                accentBadge = "INSTANT CUTOUT",
                icon = Icons.Rounded.AutoFixHigh,
                visual = PgSlideVisual.CUTOUT_HERO,
                highlights = listOf("Smart Edge Detection", "Portraits & Products", "One-Tap Start"),
            ),
            PgOnboardingSlide(
                stepLabel = "02 / 04",
                titleRes = R.string.pg_onboarding_slide2_title,
                bodyRes = R.string.pg_onboarding_slide2_body,
                accentBadge = "STUDIO QUALITY",
                icon = Icons.Rounded.HighQuality,
                visual = PgSlideVisual.HD_OUTPUT,
                highlights = listOf("Transparent PNG", "White Studio JPG", "Zero Watermark"),
            ),
            PgOnboardingSlide(
                stepLabel = "03 / 04",
                titleRes = R.string.pg_onboarding_slide3_title,
                bodyRes = R.string.pg_onboarding_slide3_body,
                accentBadge = "MANUAL & BACKDROPS",
                icon = Icons.Rounded.Brush,
                visual = PgSlideVisual.BRUSH_BACKDROPS,
                highlights = listOf("Erase & Restore", "Finger Offset", "Studio Templates"),
            ),
            PgOnboardingSlide(
                stepLabel = "04 / 04",
                titleRes = R.string.pg_onboarding_slide4_title,
                bodyRes = R.string.pg_onboarding_slide4_body,
                accentBadge = "LOCAL-FIRST PRIVACY",
                icon = Icons.Rounded.VerifiedUser,
                visual = PgSlideVisual.ON_DEVICE_PRIVACY,
                highlights = listOf("Zero Upload", "Works Offline", "Auto Temp Cleanup"),
            ),
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    fun performLightHaptic() {
        if (hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .drop(1)
            .collect { performLightHaptic() }
    }

    val isLastSlide = pagerState.currentPage == slides.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Back, PG REMOVER title + step counter, Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("pg_onboarding_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.pg_onboarding_close_desc),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "UPDATE 5.0",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.pg_onboarding_brand),
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = slides[pagerState.currentPage].stepLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextButton(
                    onClick = {
                        performLightHaptic()
                        onFinish()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pg_onboarding_skip"),
                ) {
                    Text(
                        text = stringResource(R.string.pg_onboarding_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Swipeable 4-slide HorizontalPager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 4.dp),
                pageSpacing = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("pg_onboarding_pager"),
            ) { page ->
                val pageOffset = pagerState.getOffsetDistanceInPages(page).absoluteValue.coerceIn(0f, 1f)
                val scale = lerp(start = 1f, stop = 0.94f, fraction = pageOffset)
                val alpha = lerp(start = 1f, stop = 0.55f, fraction = pageOffset)

                PgOnboardingSlideContent(
                    slide = slides[page],
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        },
                )
            }

            // Bottom Deck: Spring animated page indicators + Next / Get Started CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("pg_onboarding_indicators"),
                ) {
                    slides.indices.forEach { idx ->
                        val selected = idx == pagerState.currentPage
                        val pillWidth by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "indicator_width_$idx",
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            },
                            animationSpec = tween(200),
                            label = "indicator_color_$idx",
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 36.dp, height = 48.dp)
                                .semantics {
                                    contentDescription = "Go to slide ${idx + 1} of ${slides.size}"
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                ) {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .testTag("pg_onboarding_dot_$idx"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(pillWidth)
                                    .clip(CircleShape)
                                    .background(pillColor),
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        performLightHaptic()
                        if (isLastSlide) {
                            onFinish()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("pg_onboarding_next"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    AnimatedContent(
                        targetState = isLastSlide,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "pg_onboarding_cta_label",
                    ) { last ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (last) R.string.pg_onboarding_get_started
                                    else R.string.pg_onboarding_next,
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Icon(
                                imageVector = if (last) {
                                    Icons.Rounded.AutoFixHigh
                                } else {
                                    Icons.AutoMirrored.Rounded.ArrowForward
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PgOnboardingSlideContent(
    slide: PgOnboardingSlide,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PgSlideVisualStage(
            slide = slide,
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Capability pill badge
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = slide.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = slide.accentBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(slide.titleRes),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(slide.bodyRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Compact highlight chips row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slide.highlights.forEach { tag ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PgSlideVisualStage(
    slide: PgOnboardingSlide,
    modifier: Modifier = Modifier,
) {
    val teal = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, outlineColor),
        tonalElevation = 1.dp,
    ) {
        when (slide.visual) {
            PgSlideVisual.CUTOUT_HERO -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_pg_onboarding_cutout_1795492265192),
                        contentDescription = stringResource(R.string.pg_onboarding_slide1_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Subtle studio vignette + corner scan brackets
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xAA0B0F17)),
                                startY = size.height * 0.45f,
                                endY = size.height,
                            ),
                        )
                        val pad = 28f
                        val len = 34f
                        val stroke = 4.5f
                        // Top-left bracket
                        drawLine(teal, Offset(pad, pad), Offset(pad + len, pad), stroke)
                        drawLine(teal, Offset(pad, pad), Offset(pad, pad + len), stroke)
                        // Top-right bracket
                        drawLine(teal, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), stroke)
                        drawLine(teal, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), stroke)
                        // Subtle laser scan line
                        val scanY = size.height * 0.56f
                        drawLine(
                            color = teal.copy(alpha = 0.85f),
                            start = Offset(pad, scanY),
                            end = Offset(size.width - pad, scanY),
                            strokeWidth = 3f,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0B0F17),
                        border = BorderStroke(1.dp, teal.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = teal,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Clean Edge Cutout",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF8FAFC),
                            )
                        }
                    }
                }
            }

            PgSlideVisual.HD_OUTPUT -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Precision transparency checkerboard + teal radial glow
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cell = 28f
                        val cols = (size.width / cell).toInt() + 1
                        val rows = (size.height / cell).toInt() + 1
                        val c1 = surfaceColor
                        val c2 = surfaceVariantColor
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                drawRect(
                                    color = if ((r + c) % 2 == 0) c1 else c2,
                                    topLeft = Offset(c * cell, r * cell),
                                    size = Size(cell, cell),
                                )
                            }
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(teal.copy(alpha = 0.28f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.65f,
                            ),
                            center = center,
                            radius = size.minDimension * 0.65f,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                            border = BorderStroke(1.5.dp, teal.copy(alpha = 0.6f)),
                            modifier = Modifier.size(84.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = stringResource(R.string.pg_onboarding_slide2_title),
                                    tint = teal,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FormatSpecChip(label = "PNG · ALPHA", highlighted = true)
                            FormatSpecChip(label = "HD JPG", highlighted = false)
                            FormatSpecChip(label = "WHITE BG", highlighted = false)
                        }
                    }
                }
            }

            PgSlideVisual.BRUSH_BACKDROPS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(surfaceColor, surfaceVariantColor),
                            ),
                        ),
                ) {
                    // Asymmetric overlapping backdrop cards
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, outlineColor),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = 22.dp, y = (-10).dp)
                            .size(width = 132.dp, height = 166.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bg_studio_minimal_1795492297797),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, teal.copy(alpha = 0.7f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = (-22).dp, y = 12.dp)
                            .size(width = 148.dp, height = 174.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_bg_gradient_mesh_1795492263431),
                                contentDescription = stringResource(R.string.pg_onboarding_slide3_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            // Reticle circle representing finger-offset precision brush
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = teal,
                                    radius = 34f,
                                    center = Offset(size.width * 0.52f, size.height * 0.45f),
                                    style = Stroke(width = 4f),
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 6f,
                                    center = Offset(size.width * 0.52f, size.height * 0.45f),
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, teal.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = teal,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Brush + Studio Backdrops",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }

            PgSlideVisual.ON_DEVICE_PRIVACY -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(teal.copy(alpha = 0.22f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.7f,
                            ),
                        )
                        listOf(0.26f, 0.38f, 0.50f).forEachIndexed { i, factor ->
                            drawCircle(
                                color = teal.copy(alpha = 0.28f - i * 0.07f),
                                radius = size.minDimension * factor,
                                center = center,
                                style = Stroke(width = 2.5f),
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(20.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(teal.copy(alpha = 0.16f))
                                .border(1.5.dp, teal, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = stringResource(R.string.pg_onboarding_slide4_title),
                                tint = teal,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatSpecChip(
    label: String,
    highlighted: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (highlighted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
