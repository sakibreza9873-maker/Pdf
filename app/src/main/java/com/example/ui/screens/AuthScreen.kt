package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.GoogleSignInButton
import com.example.ui.components.EveryToolBrandLogo
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isDark = StudioGlass.isDarkThemeSurface()
    val primaryTeal = if (isDark) LuminousCyan else MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("auth_screen"),
        color = Color.Transparent,
    ) {
    Box(
        modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize())
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryTeal.copy(alpha = if (isDark) 0.22f else 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                )
            }
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = StudioGrid.Space24, vertical = StudioGrid.Space24),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(StudioGrid.Space16))

            // Splash / Brand Hero Block — Exact vertical center axis
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
            ) {
                Surface(
                    shape = StudioGrid.ShapeXl,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.floatingCapsuleBorder(),
                    shadowElevation = if (isDark) 10.dp else 4.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .background(StudioGlass.heroDualAccentBrush())
                            .padding(StudioGrid.Space12),
                        contentAlignment = Alignment.Center,
                    ) {
                        EveryToolBrandLogo(
                            size = 96.dp,
                            cornerRadius = StudioGrid.RadiusLg,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(highlighted = true),
                ) {
                    Text(
                        text = "A MINESAF.IN PRODUCT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTeal,
                        modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space4),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    Text(
                        text = "Fasynq",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = "Everything You Need. One Powerful ToolKit.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(StudioGrid.Space24))

            // Classic + Gen-Z Glassmorphic Capabilities Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = StudioGrid.ShapeLg,
                color = StudioGlass.glassContainerColor(),
                border = StudioGlass.cardBorder(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioGlass.cardBrush())
                        .padding(StudioGrid.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
                ) {
                    AuthFeatureRow(
                        icon = Icons.Rounded.Lock,
                        title = "Privacy-First Local Engine",
                        subtitle = "PDFs & images stay on your device — never uploaded to our servers.",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AuthFeatureRow(
                        icon = Icons.Rounded.OfflineBolt,
                        title = "Complete PDF & PG Remover Suite",
                        subtitle = "170+ PDF tools + precision studio background removal offline.",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AuthFeatureRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Optional Cloud Account & AI PDF",
                        subtitle = "Sync preferences safely & unlock Gemini AI document insights.",
                    )
                }
            }

            Spacer(modifier = Modifier.height(StudioGrid.Space24))

            // Symmetric Auth Actions Block
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = StudioGrid.ShapeSm,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(StudioGrid.Space12),
                        )
                    }
                }

                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        errorMessage = msg
                    },
                )

                OutlinedButton(
                    onClick = onContinueOffline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("continue_offline_button"),
                    shape = StudioGrid.ShapeMd,
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        text = "Continue Offline (Local Tools Only)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Text(
                    text = "Account server stores only your profile ID & settings. Zero documents uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        LuminousGlassIconBadge(
            imageVector = icon,
            contentDescription = null,
            boxSize = StudioGrid.IconBoxMd,
            iconSize = 20.dp,
            shape = StudioGrid.ShapeSm,
            active = true,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
