package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.store.StoreComment
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Product Comments section for Shopping products ONLY (Neo-Mint Editorial styling).
 * Supports real-time posting, pinned comments sorted first, author self-delete,
 * and automatic enforcement when the user is blocked from commenting.
 */
@Composable
fun ShoppingCommentsSectionCard(
    itemId: String,
    currentUserId: String,
    isCommentBlocked: Boolean,
    comments: List<StoreComment>,
    isSubmitting: Boolean,
    onSubmitComment: (comment: String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteOwnComment: (StoreComment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    var commentDraft by remember(itemId) { mutableStateOf("") }
    var localError by remember(itemId) { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("shopping_comments_section_$itemId"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Product Comments",
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                )
                Text(
                    text = "${comments.size} ${if (comments.size == 1) "COMMENT" else "COMMENTS"}",
                    style = AccountType.LabelSm,
                    color = palette.primary,
                )
            }

            // Composer or Comment-Blocked Notice
            if (isCommentBlocked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.errorContainer,
                    border = BorderStroke(1.dp, palette.onErrorContainer.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_comment_blocked_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = palette.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Commenting is currently restricted for your account on Shopping products.",
                            style = AccountType.BodySm,
                            color = palette.onErrorContainer,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = {
                            if (it.length <= 600) {
                                commentDraft = it
                                localError = null
                            }
                        },
                        placeholder = {
                            Text(
                                "Ask a question or share your thoughts on this deal...",
                                style = AccountType.BodyMd,
                                color = palette.onSurfaceVariant,
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = AccountType.BodyMd.copy(color = palette.onSurface),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.surfaceContainerLow,
                            unfocusedContainerColor = palette.surfaceContainerLow,
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.outlineVariant,
                            cursorColor = palette.primary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shopping_comment_input"),
                    )
                    if (!localError.isNullOrBlank()) {
                        Text(
                            text = localError.orEmpty(),
                            style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                            color = palette.onErrorContainer,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${commentDraft.length}/600",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                val trimmed = commentDraft.trim()
                                if (trimmed.length < 2) {
                                    localError = "Please write at least 2 characters."
                                } else {
                                    localError = null
                                    onSubmitComment(trimmed) { ok ->
                                        if (ok) commentDraft = ""
                                    }
                                }
                            },
                            enabled = !isSubmitting && commentDraft.trim().length >= 2,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("shopping_comment_submit_btn"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = palette.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Posting...", style = AccountType.LabelMd)
                            } else {
                                Text(
                                    "Post Comment",
                                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }
            }

            // Comments List (Pinned first)
            if (comments.isEmpty()) {
                Text(
                    text = "No comments yet. Start the discussion about this product!",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    comments.forEachIndexed { idx, comment ->
                        HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.7f))
                        ShoppingCommentRow(
                            comment = comment,
                            palette = palette,
                            isOwnComment = currentUserId.isNotBlank() && comment.userId == currentUserId,
                            onDelete = { onDeleteOwnComment(comment) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingCommentRow(
    comment: StoreComment,
    palette: SplashAuthPalette,
    isOwnComment: Boolean,
    onDelete: () -> Unit,
) {
    val dateText = remember(comment.createdAtMs) {
        if (comment.createdAtMs > 0L) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(comment.createdAtMs))
        } else {
            "Just now"
        }
    }
    val initial = remember(comment.userName) {
        comment.userName.trim().firstOrNull()?.uppercase() ?: "U"
    }

    val containerModifier = if (comment.isPinned) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.secondaryContainer.copy(alpha = 0.45f))
            .padding(12.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    }

    Row(
        modifier = containerModifier.testTag("shopping_comment_item_${comment.commentId}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (comment.isPinned) palette.primary else palette.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = AccountType.LabelSm,
                color = if (comment.isPinned) palette.onPrimary else palette.onSecondaryContainer,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = comment.userName.ifBlank { "Fasynq Shopper" },
                    style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dateText,
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )
                if (comment.isPinned) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.primary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = palette.onPrimary,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = "Pinned",
                                style = AccountType.LabelSm,
                                color = palette.onPrimary,
                            )
                        }
                    }
                }
            }
            Text(
                text = comment.comment,
                style = AccountType.BodyMd,
                color = palette.onSurfaceVariant,
            )
        }

        if (isOwnComment) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shopping_comment_delete_${comment.commentId}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete comment",
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
