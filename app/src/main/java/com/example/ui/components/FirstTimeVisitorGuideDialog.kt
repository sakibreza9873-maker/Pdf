package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.rememberReducedMotion

private data class VisitorGuideStep(
    val title: String,
    val body: String,
    val highlightChip: String,
    val icon: ImageVector,
)

/**
 * Interactive 4-step onboarding & walkthrough card shown automatically on first visit
 * (greeting new visitors / Jay Gurjar cleanly) and replayable anytime from Help & Account.
 */
@Composable
fun FirstTimeVisitorGuideDialog(
    displayName: String,
    isHindi: Boolean = false,
    onDismiss: () -> Unit,
    onTryBgRemover: (() -> Unit)? = null,
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    val resolvedVisitorName = remember(displayName) {
        val trimmed = displayName.trim()
        if (trimmed.isBlank() || trimmed.equals("Creator", ignoreCase = true) || trimmed.equals("Guest", ignoreCase = true)) {
            "Jay Gurjar"
        } else {
            trimmed
        }
    }

    val badgeLabel = stringResource(R.string.visitor_guide_badge)
    val greetingTitle = if (resolvedVisitorName.equals("Jay Gurjar", ignoreCase = true)) {
        if (isHindi) "स्वागत है, Jay Gurjar!" else stringResource(R.string.visitor_guide_title_jay)
    } else {
        if (isHindi) "स्वागत है, $resolvedVisitorName!" else stringResource(R.string.visitor_guide_title_named, resolvedVisitorName)
    }
    val subtitleText = if (isHindi) {
        "Fasynq PDF & Image Studio को आसानी से इस्तेमाल करने के लिए 4 आसान कदम।"
    } else {
        stringResource(R.string.visitor_guide_subtitle)
    }

    val steps = if (isHindi) {
        listOf(
            VisitorGuideStep(
                title = "1. कोई भी टूल तुरंत खोजें",
                body = "होम या टूल्स टैब में सर्च बार, वॉइस माइक या फ़िल्टर चिप्स से सभी PDF, इमेज, डेव, ऑडियो और AI टूल्स खोलें।",
                highlightChip = "Home · Tools · Search",
                icon = Icons.Rounded.Search,
            ),
            VisitorGuideStep(
                title = "2. साफ़ BG Remover और टेम्पलेट्स",
                body = "सटीक कटआउट के बाद Erase/Restore ब्रश से एडजस्ट करें, और Blur, Solid, Gradient या Studio टेम्पलेट बैकग्राउंड जोड़ें।",
                highlightChip = "BG Remover · Blur & Templates",
                icon = Icons.Rounded.AutoAwesome,
            ),
            VisitorGuideStep(
                title = "3. Store, ऑडियो रीडर व Full Preview",
                body = "Store में Shopping, E-books (Read & Listen) और Courses देखें, या किसी भी टूल पर Full Preview से ज़ूम करें।",
                highlightChip = "Store · Full Preview",
                icon = Icons.Rounded.Fullscreen,
            ),
            VisitorGuideStep(
                title = "4. प्लान्स, अकाउंट और सहायता",
                body = "Plans में सब्सक्रिप्शन व रेफ़रल देखें। इस गाइड को आप कभी भी Home या Account → Help & Legal से फिर खोल सकते हैं।",
                highlightChip = "Help & Account में उपलब्ध",
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
            ),
        )
    } else {
        listOf(
            VisitorGuideStep(
                title = stringResource(R.string.visitor_guide_step1_title),
                body = stringResource(R.string.visitor_guide_step1_body),
                highlightChip = "Home · Tools · Search",
                icon = Icons.Rounded.Search,
            ),
            VisitorGuideStep(
                title = stringResource(R.string.visitor_guide_step2_title),
                body = stringResource(R.string.visitor_guide_step2_body),
                highlightChip = "BG Remover · Blur & Templates",
                icon = Icons.Rounded.AutoAwesome,
            ),
            VisitorGuideStep(
                title = stringResource(R.string.visitor_guide_step3_title),
                body = stringResource(R.string.visitor_guide_step3_body),
                highlightChip = "Full Preview Button",
                icon = Icons.Rounded.Fullscreen,
            ),
            VisitorGuideStep(
                title = stringResource(R.string.visitor_guide_step4_title),
                body = stringResource(R.string.visitor_guide_step4_body),
                highlightChip = "Account → Help & Legal",
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
            ),
        )
    }

    val skipLabel = if (isHindi) "छोड़ें" else stringResource(R.string.visitor_guide_skip)
    val backLabel = if (isHindi) "पीछे" else stringResource(R.string.visitor_guide_back)
    val nextLabel = if (isHindi) "आगे" else stringResource(R.string.visitor_guide_next)
    val finishLabel = if (isHindi) "Fasynq शुरू करें" else stringResource(R.string.visitor_guide_finish)

    val reducedMotion = rememberReducedMotion()
    val dialogPop = remember { Animatable(if (reducedMotion) 1f else 0.92f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            dialogPop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else {
            dialogPop.snapTo(1f)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BackHandler(enabled = true) {
            if (currentStep > 0) {
                currentStep -= 1
            } else {
                onDismiss()
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space16)
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    scaleX = dialogPop.value
                    scaleY = dialogPop.value
                    alpha = dialogPop.value.coerceIn(0f, 1f)
                }
                .testTag("first_visit_guide_dialog"),
            shape = StudioGrid.ShapeBentoHero,
            color = StudioGlass.modalContainerColor(),
            tonalElevation = 6.dp,
            border = StudioGlass.cardBorder(highlighted = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(StudioGrid.Space16),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                // Header banner with editorial accent gradient (zero double borders inside dialog)
                Surface(
                    shape = StudioGrid.ShapeMd,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                                    ),
                                ),
                            )
                            .padding(StudioGrid.Space16),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("visitor_guide_close_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = skipLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = greetingTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Step progress bar + interactive step selector pills
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { (currentStep + 1f) / steps.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        steps.forEachIndexed { idx, _ ->
                            val isSelected = idx == currentStep
                            val isDone = idx < currentStep
                            Surface(
                                shape = StudioGrid.ShapeSm,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isDone -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(StudioGrid.ShapeSm)
                                    .clickable { currentStep = idx }
                                    .testTag("visitor_guide_step_tab_$idx"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isDone -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated step content card
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "visitor_guide_step_anim",
                ) { stepIdx ->
                    val step = steps[stepIdx.coerceIn(0, steps.lastIndex)]
                    Surface(
                        shape = StudioGrid.ShapeLg,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(StudioGrid.Space16),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = step.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = step.highlightChip,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Text(
                                text = step.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (stepIdx == 1 && onTryBgRemover != null) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onTryBgRemover()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = StudioGrid.TouchTarget)
                                        .testTag("visitor_guide_try_bg_remover_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text(if (isHindi) "अभी BG Remover आज़माएँ" else "Try BG Remover Now")
                                }
                            }
                        }
                    }
                }

                // Bottom navigation controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = { currentStep -= 1 },
                            modifier = Modifier
                                .heightIn(min = StudioGrid.TouchTarget)
                                .testTag("visitor_guide_back_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(backLabel)
                        }
                    } else {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = StudioGrid.TouchTarget)
                                .testTag("visitor_guide_skip_btn"),
                        ) {
                            Text(skipLabel)
                        }
                    }

                    if (currentStep < steps.lastIndex) {
                        Button(
                            onClick = { currentStep += 1 },
                            modifier = Modifier
                                .heightIn(min = StudioGrid.TouchTarget)
                                .testTag("visitor_guide_next_btn"),
                        ) {
                            Text(nextLabel)
                            Spacer(Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = StudioGrid.TouchTarget)
                                .testTag("visitor_guide_finish_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(finishLabel)
                        }
                    }
                }
            }
        }
    }
}
