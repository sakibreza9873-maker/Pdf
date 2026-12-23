package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun PrivacyCenterDialog(
    tempCacheSizeText: String,
    onCleanupCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            LuminousGlassIconBadge(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                active = true,
            )
        },
        title = {
            Text("Privacy Policy & Center", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                PrivacyClauseCard(
                    title = "100% Local-First Processing",
                    body = "All PDF conversions, editing, compression, page management, AES encryption, and BG Remover cutouts execute directly on your Android device — never uploaded to Minesaf.in servers.",
                )
                PrivacyClauseCard(
                    title = "What Stays Off Our Server",
                    body = "Zero PDF files, zero images, zero extracted document text, zero temporary scans, and zero private file paths are ever stored on our backend.",
                )
                PrivacyClauseCard(
                    title = "Minimal Account Sync",
                    body = "When signed in with Google or Email/Password, only your Account ID, display name, email, and app preferences (theme, language, defaults) sync securely under owner-only Firestore rules.",
                )
                PrivacyClauseCard(
                    title = "Transparent Online AI Notice",
                    body = "Online AI PDF Tools (powered by Gemini) clearly display an 'Online AI Processing' badge and ask your explicit consent before sending rendered pages for analysis.",
                )
                PrivacyClauseCard(
                    title = "Zero Broad Storage Permissions",
                    body = "Fasynq uses Android Photo Picker and Storage Access Framework (SAF) so you grant access only to the exact files you pick. Camera permission is requested only when scanning.",
                )
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = StudioGlass.cardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(StudioGrid.Space12),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                        ) {
                            Text("Temporary Processing Cache", style = MaterialTheme.typography.labelLarge)
                            Text(tempCacheSizeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(
                            onClick = onCleanupCache,
                            modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
                        ) {
                            LuminousVectorIcon(Icons.Rounded.DeleteSweep, null, size = 18.dp, active = true)
                            Spacer(Modifier.width(StudioGrid.Space4))
                            Text("Clean")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun PrivacyClauseCard(title: String, body: String) {
    Surface(
        shape = StudioGrid.ShapeMd,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                LuminousVectorIcon(Icons.Rounded.Lock, null, size = 16.dp, active = true)
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            LuminousGlassIconBadge(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                active = true,
                useSecondaryAccent = true,
            )
        },
        title = { Text("What's New in Fasynq v${com.example.BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                WhatsNewRow("Flagship Studio Capabilities & Smart Workflows", "Benchmarked across modern PDF, Scanner, BG Cutout & Exam Form suites — featuring 1-tap UPSC/SSC 20–50 KB Photo & 10–20 KB Signature presets, Name & DOP Slate Stamper, ID Front+Back A4 Combiner, and E-Com Product Cutout Studio.")
                WhatsNewRow("Update 5.0 Bento Glass & List Switcher", "Custom Adobe/iLovePDF-inspired vector Before → After blueprints across All Tools plus a 1-tap Bento Grid vs Compact Pro List switcher in the Tools Hub.")
                WhatsNewRow("Plans Checkout, Slots & Recurring Referral Hub", "Ad-Free Subscription Plans with 7d/30d/3m/1y elastic duration selector, instant receipt verification, and a strict 2-Plan Security Slot Tracker (Active + Backup).")
                WhatsNewRow("${com.example.data.model.AppColorTheme.entries.size} Studio Color Themes & Full Preview", "Switch seamlessly between Light, Dark, AMOLED, and System modes and inspect any image or PDF output in full-screen pinch-to-zoom preview.")
                Spacer(Modifier.height(StudioGrid.Space4))
                Text(
                    "Built by Minesaf.in · Update 5.0 · v${com.example.BuildConfig.VERSION_NAME} (Build ${com.example.BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("Done") }
        },
    )
}

@Composable
private fun WhatsNewRow(title: String, detail: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        verticalAlignment = Alignment.Top,
    ) {
        LuminousVectorIcon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            size = 20.dp,
            active = true,
            modifier = Modifier.padding(top = StudioGrid.Space4),
        )
        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AiPrivacyConsentDialog(
    toolName: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            LuminousGlassIconBadge(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                active = true,
                useSecondaryAccent = true,
            )
        },
        title = { Text("Online AI Processing Notice", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                text = "\"$toolName\" uses Gemini AI (Online AI Processing). Your selected document pages will be sent securely to Firebase AI Logic solely to generate your requested output and are never stored on Fasynq's account servers. Do you want to proceed?",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onAccept,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("Proceed with AI") }
        },
        dismissButton = {
            TextButton(
                onClick = onDecline,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("Cancel") }
        },
    )
}

@Composable
fun AboutUsDialog(
    versionName: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            LuminousGlassIconBadge(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                active = true,
            )
        },
        title = { Text("About Fasynq", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                PrivacyClauseCard(
                    title = "A Minesaf.in Product",
                    body = "Fasynq is built by Minesaf.in to bring fast, trustworthy PDF and Image utilities into one distraction-free mobile studio.",
                )
                PrivacyClauseCard(
                    title = "Privacy-First Architecture",
                    body = "Your documents, scans, and photos stay on your Android device. Offline tools work cleanly without internet access or server uploads.",
                )
                PrivacyClauseCard(
                    title = "Release Info",
                    body = "Version $versionName · Package in.minesaf.everytool · Designed for speed, clarity, and everyday productivity.",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("Close") }
        },
    )
}

@Composable
fun ContactUsDialog(
    onOpenSupportTicket: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            LuminousGlassIconBadge(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                active = true,
                useSecondaryAccent = true,
            )
        },
        title = { Text("Contact Us", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                PrivacyClauseCard(
                    title = "Minesaf.in Support",
                    body = "Email: support@minesaf.in\nWebsite: https://minesaf.in\nResponse Window: Within 24–48 business hours.",
                )
                PrivacyClauseCard(
                    title = "In-App Bug & Feature Reports",
                    body = "Submit bug reports, tool requests, or feedback directly from Fasynq. Zero private PDFs or images are ever attached.",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onOpenSupportTicket()
                },
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("Send Message") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("Close") }
        },
    )
}

@Composable
fun TermsAndConditionsDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        icon = {
            LuminousGlassIconBadge(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                boxSize = StudioGrid.IconBoxMd,
                iconSize = 22.dp,
                active = true,
            )
        },
        title = { Text("Terms & Conditions", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                PrivacyClauseCard(
                    title = "1. Ownership of Your Files",
                    body = "You retain full ownership and responsibility for all PDFs, images, and outputs you create or edit with Fasynq. Local tools process files exclusively on your device.",
                )
                PrivacyClauseCard(
                    title = "2. Account & Settings Sync",
                    body = "Firebase Authentication (Google Sign-In and Email/Password) secures your profile and app preferences only. You may delete your synced account data at any time in Settings.",
                )
                PrivacyClauseCard(
                    title = "3. Optional Online AI Features",
                    body = "AI PDF tools are optional, clearly marked, and require your explicit consent before processing document pages. Verify AI-generated summaries or translations before critical use.",
                )
                PrivacyClauseCard(
                    title = "4. Acceptable Use",
                    body = "Fasynq (A Minesaf.in Product) is provided as-is for lawful personal and professional document productivity. Always keep backups of critical original documents.",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioGrid.MinTapTarget),
            ) { Text("I Understand") }
        },
    )
}
