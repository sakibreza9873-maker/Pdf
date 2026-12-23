package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StarHalf
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.store.StoreItemType
import com.example.data.store.StoreRatingSummary
import com.example.data.store.StoreReview
import com.example.ui.screens.AccountType
import com.example.ui.screens.SplashAuthPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StarGold = Color(0xFFF59E0B)

/**
 * Compact or expanded Market Rating badge for Shopping products.
 */
@Composable
fun MarketRatingBadge(
    rating: Double,
    compact: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (rating <= 0.0) return
    val palette = storeEditorialPalette()
    val clamped = rating.coerceIn(0.5, 5.0)
    val formatted = String.format(Locale.US, "%.1f", clamped)

    if (compact) {
        Text(
            text = "$formatted ★",
            style = AccountType.LabelSm,
            color = palette.primary,
            modifier = modifier,
        )
    } else {
        Surface(
            shape = CircleShape,
            color = palette.secondaryContainer,
            modifier = modifier,
        ) {
            Text(
                text = "$formatted ★ Market Rating",
                style = AccountType.LabelSm,
                color = palette.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Live average rating row for E-books and Courses computed dynamically from user reviews.
 */
@Composable
fun DigitalRatingBadge(
    summary: StoreRatingSummary,
    modifier: Modifier = Modifier,
) {
    if (summary.reviewCount <= 0) return
    val palette = storeEditorialPalette()
    val formatted = String.format(Locale.US, "%.1f", summary.averageRating)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = "Average rating $formatted",
            tint = palette.primary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = "$formatted ★ (${summary.reviewCount})",
            style = AccountType.LabelSm,
            color = palette.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RatingStarsRow(
    rating: Double,
    starSize: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val palette = storeEditorialPalette()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 1..5) {
            val icon = when {
                rating >= i - 0.15 -> Icons.Rounded.Star
                rating >= i - 0.65 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarBorder
            }
            val tint = if (icon == Icons.Rounded.StarBorder) {
                palette.outlineVariant
            } else {
                StarGold
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(starSize),
            )
        }
    }
}

/**
 * Verified Purchaser Reviews & Star Ratings section for E-books and Courses ONLY (Neo-Mint Editorial).
 * - Dynamically calculates & displays average rating and 5-to-1 breakdown.
 * - Shows interactive rating/review form for unlocked owners without a review yet.
 * - Shows an Edit button ONLY on the review author's own review to update rating/comment cleanly.
 * - Shows a Helpful/Like button with live count on every review so other users can view & like reviews.
 * - Never displays any edited badges or mentions of moderation anywhere.
 */
@Composable
fun StoreReviewsSectionCard(
    itemId: String,
    itemType: StoreItemType,
    isUnlocked: Boolean,
    currentUserId: String,
    reviews: List<StoreReview>,
    ratingSummary: StoreRatingSummary,
    isSubmitting: Boolean,
    likingReviewIds: Set<String> = emptySet(),
    onSubmitReview: (rating: Int, comment: String) -> Unit,
    onToggleLikeReview: (StoreReview) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (itemType != StoreItemType.EBOOK && itemType != StoreItemType.COURSE) return
    val palette = storeEditorialPalette()

    val myExistingReview = remember(reviews, currentUserId) {
        reviews.firstOrNull { it.userId == currentUserId && currentUserId.isNotBlank() }
    }
    var isEditingOwnReview by remember(itemId) { mutableStateOf(false) }
    var selectedStars by remember(itemId) { mutableIntStateOf(myExistingReview?.rating ?: 5) }
    var commentText by remember(itemId) { mutableStateOf(myExistingReview?.comment.orEmpty()) }
    var feedbackError by remember(itemId) { mutableStateOf<String?>(null) }

    LaunchedEffect(myExistingReview?.reviewId, myExistingReview?.rating, myExistingReview?.comment) {
        if (myExistingReview != null && !isEditingOwnReview) {
            selectedStars = myExistingReview.rating.coerceIn(1, 5)
            commentText = myExistingReview.comment
        }
    }

    val itemNoun = if (itemType == StoreItemType.COURSE) "course" else "e-book"
    val ratingWord = when (selectedStars) {
        5 -> "Excellent"
        4 -> "Very Good"
        3 -> "Good"
        2 -> "Fair"
        else -> "Poor"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("store_reviews_section_$itemId"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ratings & Reviews",
                    style = AccountType.TitleMd,
                    color = palette.onSurface,
                )
                if (ratingSummary.reviewCount > 0) {
                    Text(
                        text = String.format(Locale.US, "%.1f ★ (%d)", ratingSummary.averageRating, ratingSummary.reviewCount),
                        style = AccountType.LabelSm,
                        color = palette.primary,
                    )
                }
            }

            // Average Score + 5-to-1 Star Breakdown Card (when >1 review or breakdown useful)
            if (ratingSummary.reviewCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.width(82.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", ratingSummary.averageRating),
                                style = AccountType.HeadlineMd,
                                color = palette.primary,
                            )
                            RatingStarsRow(rating = ratingSummary.averageRating, starSize = 14.dp)
                            Text(
                                text = "${ratingSummary.reviewCount} rating${if (ratingSummary.reviewCount == 1) "" else "s"}",
                                style = AccountType.BodySm,
                                color = palette.onSurfaceVariant,
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (star in 5 downTo 1) {
                                val count = ratingSummary.starCounts[star] ?: 0
                                val fraction = if (ratingSummary.reviewCount > 0) {
                                    count.toFloat() / ratingSummary.reviewCount.toFloat()
                                } else {
                                    0f
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "$star★",
                                        style = AccountType.LabelSm,
                                        color = palette.onSurfaceVariant,
                                        modifier = Modifier.width(22.dp),
                                    )
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        color = palette.primary,
                                        trackColor = palette.progressTrack,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(CircleShape),
                                    )
                                    Text(
                                        text = "$count",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                        modifier = Modifier.width(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Review Composer: Shown when unlocked and (no review yet OR user tapped Edit on own review)
            if (isUnlocked && (myExistingReview == null || isEditingOwnReview)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (myExistingReview != null) {
                                "Update Your Review"
                            } else {
                                "Rate & Review this ${if (itemType == StoreItemType.COURSE) "Course" else "E-book"}"
                            },
                            style = AccountType.LabelLg,
                            color = palette.onSurface,
                        )

                        // Interactive 5-Star Picker (48dp touch targets)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (star in 1..5) {
                                val filled = star <= selectedStars
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { selectedStars = star }
                                        .testTag("review_star_btn_$star"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Select $star stars",
                                        tint = if (filled) StarGold else palette.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$selectedStars★ · $ratingWord",
                                style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primary,
                            )
                        }

                        OutlinedTextField(
                            value = commentText,
                            onValueChange = {
                                if (it.length <= 1000) {
                                    commentText = it
                                    feedbackError = null
                                }
                            },
                            label = { Text("Write your review", style = AccountType.BodySm) },
                            placeholder = {
                                Text(
                                    "Share what you liked about this $itemNoun...",
                                    style = AccountType.BodyMd,
                                    color = palette.onSurfaceVariant,
                                )
                            },
                            minLines = 2,
                            maxLines = 5,
                            textStyle = AccountType.BodyMd.copy(color = palette.onSurface),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = palette.cardSurface,
                                unfocusedContainerColor = palette.cardSurface,
                                focusedBorderColor = palette.primary,
                                unfocusedBorderColor = palette.outlineVariant,
                                cursorColor = palette.primary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_comment_input"),
                        )

                        if (!feedbackError.isNullOrBlank()) {
                            Text(
                                text = feedbackError.orEmpty(),
                                style = AccountType.BodySm.copy(fontWeight = FontWeight.Medium),
                                color = palette.onErrorContainer,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (myExistingReview != null) {
                                OutlinedButton(
                                    onClick = {
                                        selectedStars = myExistingReview.rating.coerceIn(1, 5)
                                        commentText = myExistingReview.comment
                                        feedbackError = null
                                        isEditingOwnReview = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier
                                        .weight(0.7f)
                                        .heightIn(min = 46.dp)
                                        .testTag("review_cancel_edit_btn"),
                                ) {
                                    Text("Cancel", style = AccountType.LabelMd, color = palette.onSurface)
                                }
                            }
                            Button(
                                onClick = {
                                    val trimmed = commentText.trim()
                                    if (trimmed.length < 2) {
                                        feedbackError = "Please write a short review comment (at least 2 characters)."
                                    } else {
                                        feedbackError = null
                                        onSubmitReview(selectedStars, trimmed)
                                        isEditingOwnReview = false
                                    }
                                },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 46.dp)
                                    .testTag("review_submit_btn"),
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = palette.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Publishing...", style = AccountType.LabelMd)
                                } else {
                                    Text(
                                        text = if (myExistingReview != null) "Save Changes" else "Submit Review",
                                        style = AccountType.LabelMd.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (!isUnlocked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Only verified purchasers who own this $itemNoun can submit a star rating and review.",
                            style = AccountType.BodySm,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }

            // Submitted Reviews Feed (Author gets Edit button; all users can view & Like)
            if (reviews.isEmpty()) {
                Text(
                    text = "No reviews yet. Be the first verified reader to share feedback!",
                    style = AccountType.BodySm,
                    color = palette.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    reviews.forEachIndexed { idx, rev ->
                        HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.7f))
                        val isOwn = currentUserId.isNotBlank() && rev.userId == currentUserId
                        val isLikedByMe = currentUserId.isNotBlank() && currentUserId in rev.likedByUids
                        StoreReviewRowItem(
                            review = rev,
                            palette = palette,
                            isOwnReview = isOwn && isUnlocked,
                            isLikedByMe = isLikedByMe,
                            isLiking = rev.reviewId in likingReviewIds,
                            onEditOwn = {
                                selectedStars = rev.rating.coerceIn(1, 5)
                                commentText = rev.comment
                                feedbackError = null
                                isEditingOwnReview = true
                            },
                            onToggleLike = { onToggleLikeReview(rev) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreReviewRowItem(
    review: StoreReview,
    palette: SplashAuthPalette,
    isOwnReview: Boolean,
    isLikedByMe: Boolean,
    isLiking: Boolean,
    onEditOwn: () -> Unit,
    onToggleLike: () -> Unit,
) {
    val dateText = remember(review.createdAtMs) {
        if (review.createdAtMs > 0L) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(review.createdAtMs))
        } else {
            "Recently"
        }
    }
    val initial = remember(review.userName) {
        val parts = review.userName.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercase()}${parts[1].first().uppercase()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "U"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("store_review_item_${review.reviewId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initial,
                        style = AccountType.LabelSm,
                        color = palette.onSecondaryContainer,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = review.userName.ifBlank { "Verified Buyer" },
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
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.secondaryContainer,
                ) {
                    Text(
                        text = "${review.rating} ★",
                        style = AccountType.LabelSm,
                        color = palette.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (isOwnReview) {
                    IconButton(
                        onClick = onEditOwn,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("review_edit_own_btn_${review.reviewId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit your review",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = review.comment,
            style = AccountType.BodyMd,
            color = palette.onSurfaceVariant,
        )

        Surface(
            onClick = { if (!isLiking) onToggleLike() },
            shape = CircleShape,
            color = if (isLikedByMe) palette.secondaryContainer else palette.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                if (isLikedByMe) palette.primary else palette.outlineVariant,
            ),
            modifier = Modifier
                .heightIn(min = 36.dp)
                .testTag("review_like_btn_${review.reviewId}"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (isLikedByMe) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = if (isLikedByMe) "Unlike review" else "Like review",
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (review.likeCount > 0) "Helpful (${review.likeCount})" else "Helpful",
                    style = AccountType.LabelSm,
                    color = if (isLikedByMe) palette.onSecondaryContainer else palette.onSurface,
                )
            }
        }
    }
}
