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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.model.SareeItem
import com.example.data.model.SareeReview
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WarmGoldStar = Color(0xFFD49217)

@Composable
fun SareeRatingBadge(
    averageRating: Double,
    reviewCount: Int,
    modifier: Modifier = Modifier,
    darkBackdrop: Boolean = false
) {
    if (reviewCount <= 0) return

    Surface(
        color = if (darkBackdrop) {
            Color.Black.copy(alpha = 0.62f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        },
        shape = RoundedCornerShape(999.dp),
        border = if (darkBackdrop) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Average rating",
                tint = WarmGoldStar,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = String.format(Locale.US, "%.1f (%d)", averageRating, reviewCount),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (darkBackdrop) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StarRatingRow(
    rating: Double,
    starSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 1..5) {
            val icon = when {
                rating >= i - 0.15 -> Icons.Filled.Star
                rating >= i - 0.65 -> Icons.AutoMirrored.Filled.StarHalf
                else -> Icons.Filled.StarBorder
            }
            val tint = if (icon == Icons.Filled.StarBorder) {
                MaterialTheme.colorScheme.outline
            } else {
                WarmGoldStar
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun SareeReviewsSection(
    saree: SareeItem,
    currentUserId: String,
    isBusy: Boolean,
    onSubmitReview: ((rating: Int, comment: String, isUpdate: Boolean) -> Unit)? = null,
    onDeleteReview: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sortedReviews = remember(saree.reviews) { saree.sortedReviews() }
    val reviewCount = saree.resolvedReviewCount()
    val avgRating = saree.resolvedAverageRating()
    val starCounts = remember(saree.reviews) { saree.starCounts() }
    val ownReview = remember(saree.reviews, currentUserId) {
        if (currentUserId.isNotBlank()) saree.reviews[currentUserId] else null
    }

    var isEditingOwnReview by rememberSaveable(saree.id) { mutableStateOf(false) }
    var draftRating by rememberSaveable(saree.id) {
        mutableIntStateOf(ownReview?.rating?.toInt()?.coerceIn(1, 5) ?: 5)
    }
    var draftComment by rememberSaveable(saree.id) {
        mutableStateOf(ownReview?.comment.orEmpty())
    }

    LaunchedEffect(ownReview?.updatedAtMillis, ownReview?.rating, ownReview?.comment) {
        if (ownReview != null && !isEditingOwnReview) {
            draftRating = ownReview.rating.toInt().coerceIn(1, 5)
            draftComment = ownReview.comment
        } else if (ownReview == null) {
            isEditingOwnReview = false
        }
    }

    val showComposer = onSubmitReview != null && (ownReview == null || isEditingOwnReview)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("saree_reviews_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section Title + Count Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RateReview,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Buyer Reviews & Ratings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (reviewCount == 1) "1 review" else "$reviewCount reviews",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Summary Score + 5★..1★ Distribution Bars
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (reviewCount > 0) {
                                String.format(Locale.US, "%.1f", avgRating)
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("reviews_average_score")
                        )
                        StarRatingRow(rating = if (reviewCount > 0) avgRating else 0.0, starSize = 15.dp)
                        Text(
                            text = if (reviewCount > 0) "out of 5" else "No ratings",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (star in 5 downTo 1) {
                            val count = starCounts[star] ?: 0
                            val fraction = if (reviewCount > 0) {
                                (count.toFloat() / reviewCount.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$star★",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(24.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = WarmGoldStar,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Buyer Review Composer or Existing Own-Review Actions
            if (onSubmitReview != null) {
                if (ownReview != null && !isEditingOwnReview) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Your Verified Review",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                StarRatingRow(rating = ownReview.rating.toDouble(), starSize = 15.dp)
                            }
                            Text(
                                text = ownReview.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        draftRating = ownReview.rating.toInt().coerceIn(1, 5)
                                        draftComment = ownReview.comment
                                        isEditingOwnReview = true
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("edit_own_review_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Review")
                                }
                                if (onDeleteReview != null) {
                                    OutlinedButton(
                                        onClick = onDeleteReview,
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("delete_review_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete your review",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                } else if (showComposer) {
                    val trimmedComment = draftComment.trim()
                    val canSubmit = !isBusy && draftRating in 1..5 && trimmedComment.length in 3..300
                    val ratingDescriptor = when (draftRating) {
                        5 -> "5/5 • Heritage Masterpiece"
                        4 -> "4/5 • Lovely Weave & Finish"
                        3 -> "3/5 • Good Quality"
                        2 -> "2/5 • Fair"
                        else -> "1/5 • Needs Improvement"
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_composer_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (ownReview != null) "Update Your Review" else "Write a Review",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    for (star in 1..5) {
                                        val selected = star <= draftRating
                                        IconButton(
                                            onClick = { draftRating = star },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("review_star_$star")
                                        ) {
                                            Icon(
                                                imageVector = if (selected) Icons.Filled.Star else Icons.Filled.StarBorder,
                                                contentDescription = "Rate $star out of 5 stars",
                                                tint = if (selected) WarmGoldStar else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = ratingDescriptor,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )

                            OutlinedTextField(
                                value = draftComment,
                                onValueChange = { next ->
                                    if (next.length <= 300) {
                                        draftComment = next
                                    }
                                },
                                label = { Text("Share fabric, zari & drape feedback") },
                                placeholder = { Text("How was the weave quality, color, and blouse piece?") },
                                minLines = 2,
                                maxLines = 4,
                                supportingText = {
                                    val countText = "${trimmedComment.length}/300"
                                    val hintText = if (trimmedComment.isNotEmpty() && trimmedComment.length < 3) {
                                        "Enter at least 3 characters ($countText)"
                                    } else {
                                        "$countText characters"
                                    }
                                    Text(hintText)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_comment_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ownReview != null) {
                                    TextButton(
                                        onClick = { isEditingOwnReview = false },
                                        enabled = !isBusy,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                                Button(
                                    onClick = {
                                        val isUpdate = ownReview != null
                                        onSubmitReview(draftRating, trimmedComment, isUpdate)
                                        isEditingOwnReview = false
                                    },
                                    enabled = canSubmit,
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("submit_review_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (ownReview != null) "Update Review" else "Publish Review",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // All Buyer Reviews List
            if (sortedReviews.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No buyer reviews yet. Ratings and weave feedback submitted here appear live in Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sortedReviews.forEach { review ->
                        SareeReviewCard(
                            review = review,
                            isOwnReview = review.buyerId == currentUserId
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SareeReviewCard(
    review: SareeReview,
    isOwnReview: Boolean
) {
    val formattedDate = remember(review.updatedAtMillis) {
        if (review.updatedAtMillis > 0L) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(review.updatedAtMillis))
        } else {
            "Just now"
        }
    }
    val initial = review.buyerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "B"

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOwnReview) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review_card_${review.buyerId}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = review.buyerName.ifBlank { "Verified Buyer" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isOwnReview) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "You",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                StarRatingRow(rating = review.rating.toDouble(), starSize = 14.dp)
            }

            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
