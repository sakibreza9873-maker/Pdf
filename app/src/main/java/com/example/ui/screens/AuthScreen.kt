package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.GoogleSignInButton
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioGlass

/**
 * Update 5.0 Unified Auth Screen:
 * personal Fasynq emblem, Update 5.0 pill, optional pre-login Referral Code field
 * persisted for automatic claim on sign-in, 1-click Google Sign-In, and Offline entry.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueOffline: () -> Unit,
    pendingReferralCode: String = "",
    onSavePendingReferralCode: (String) -> Unit = {},
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var referralInput by rememberSaveable(pendingReferralCode) { mutableStateOf(pendingReferralCode) }
    var referralStatus by remember {
        mutableStateOf<String?>(
            if (pendingReferralCode.isNotBlank()) "Referral code $pendingReferralCode saved — will auto-apply after sign-in." else null,
        )
    }

    val palette = SplashAuthColors.current

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("auth_screen"),
        color = palette.surface,
    ) {
        BoxWithConstraints(
            modifier = StudioGlass.ambientBackdropModifier(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ),
            contentAlignment = Alignment.Center,
        ) {
            val minViewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 448.dp)
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minViewportHeight)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                // Header: 80dp Personal Logo Frame + Attribution Pill + Bitter Title + Tagline
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(80.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        shadowElevation = 2.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fasynq_logo),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .testTag("everytool_brand_logo"),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.secondaryContainer,
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.testTag("auth_update_50_badge"),
                        ) {
                            Text(
                                text = "UPDATE 5.0",
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                        ) {
                            Text(
                                text = stringResource(R.string.brand_attribution).uppercase(),
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                letterSpacing = 0.1.sp,
                            ),
                            color = palette.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Core Capabilities Elevated Card with Hairline Dividers
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    shadowElevation = 2.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        WelcomeCapabilityRow(
                            icon = Icons.Rounded.Lock,
                            iconBoxColor = palette.secondaryContainer,
                            iconTint = palette.onSecondaryContainer,
                            title = "Privacy-First Local Engine",
                            subtitle = "PDFs & images stay on your device — never uploaded to our servers.",
                            titleColor = palette.onSurface,
                            subtitleColor = palette.onSurfaceVariant,
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        WelcomeCapabilityRow(
                            icon = Icons.Rounded.Bolt,
                            iconBoxColor = palette.secondaryContainer,
                            iconTint = palette.onSecondaryContainer,
                            title = "Complete PDF & BG Remover Suite",
                            subtitle = "All Tools PDF & precision studio background removal offline.",
                            titleColor = palette.onSurface,
                            subtitleColor = palette.onSurfaceVariant,
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        WelcomeCapabilityRow(
                            icon = Icons.Rounded.AutoAwesome,
                            iconBoxColor = palette.tertiaryContainer,
                            iconTint = palette.onTertiaryContainer,
                            title = "Optional Cloud Account & AI PDF",
                            subtitle = "Sync preferences safely & unlock Gemini AI document insights.",
                            titleColor = palette.onSurface,
                            subtitleColor = palette.onSurfaceVariant,
                        )
                    }
                }

                // Optional Pre-Login Referral Code Card (persisted & auto-applied on sign-in)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Have a Referral Code? (Optional)",
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                ),
                                color = palette.onSurface,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = referralInput,
                                onValueChange = { next ->
                                    referralInput = next.uppercase().take(24)
                                },
                                placeholder = {
                                    Text(
                                        text = "Enter invite code",
                                        style = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.sp),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                trailingIcon = if (referralInput.isNotBlank()) {
                                    {
                                        IconButton(
                                            onClick = {
                                                referralInput = ""
                                                referralStatus = null
                                                onSavePendingReferralCode("")
                                            },
                                            modifier = Modifier.testTag("auth_referral_clear_btn"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear referral code",
                                                tint = palette.onSurfaceVariant,
                                            )
                                        }
                                    }
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_referral_input"),
                            )
                            Button(
                                onClick = {
                                    val clean = referralInput.trim().uppercase()
                                    if (clean.length >= 4) {
                                        referralInput = clean
                                        onSavePendingReferralCode(clean)
                                        referralStatus = "Referral code $clean saved — will auto-apply after Google Sign-In."
                                    } else {
                                        referralStatus = "Enter a valid referral code (at least 4 characters)."
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 50.dp)
                                    .testTag("auth_referral_apply_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.secondaryContainer,
                                    contentColor = palette.onSecondaryContainer,
                                ),
                            ) {
                                Text(
                                    text = if (pendingReferralCode.isNotBlank() && pendingReferralCode == referralInput.trim()) "Saved" else "Apply",
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        if (!referralStatus.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("auth_referral_status"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = referralStatus!!,
                                    style = TextStyle(
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                    ),
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                }

                // Bottom Sign-In Actions & Account Privacy Note
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.errorContainer,
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = palette.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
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
                        label = stringResource(R.string.sign_in_google),
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.1.sp,
                        ),
                    )

                    OutlinedButton(
                        onClick = onContinueOffline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("continue_offline_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.cardSurface,
                            contentColor = palette.onSurface,
                        ),
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.continue_offline),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                letterSpacing = 0.1.sp,
                            ),
                            color = palette.onSurface,
                            maxLines = 1,
                        )
                    }

                    Text(
                        text = "Account server stores only your profile ID & settings. Zero documents uploaded.",
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            letterSpacing = 0.15.sp,
                        ),
                        color = palette.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeCapabilityRow(
    icon: ImageVector,
    iconBoxColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color,
    subtitleColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(14.dp),
            color = iconBoxColor,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                ),
                color = titleColor,
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                ),
                color = subtitleColor,
            )
        }
    }
}
