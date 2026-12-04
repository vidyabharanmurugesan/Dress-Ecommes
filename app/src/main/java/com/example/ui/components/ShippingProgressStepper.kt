package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderStatus
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private data class ShippingStepSpec(
    val shortLabel: String,
    val title: String,
    val detail: String,
    val icon: ImageVector
)

private val SHIPPING_STEPS = listOf(
    ShippingStepSpec(
        shortLabel = "Placed",
        title = "Order Placed",
        detail = "Order submitted & waiting for boutique confirmation",
        icon = Icons.Filled.Receipt
    ),
    ShippingStepSpec(
        shortLabel = "Processing",
        title = "Processing",
        detail = "Stock verified & saree packed for dispatch",
        icon = Icons.Filled.Inventory2
    ),
    ShippingStepSpec(
        shortLabel = "Shipped",
        title = "Shipped",
        detail = "Dispatched and in transit to delivery address",
        icon = Icons.Filled.LocalShipping
    ),
    ShippingStepSpec(
        shortLabel = "Delivered",
        title = "Delivered",
        detail = "Delivered to recipient",
        icon = Icons.Filled.Home
    )
)

fun OrderStatus.shippingStageTitle(): String = when (this) {
    OrderStatus.PENDING -> "Order Placed"
    OrderStatus.CONFIRMED -> "Processing"
    OrderStatus.DISPATCHED -> "Shipped"
    OrderStatus.DELIVERED -> "Delivered"
    OrderStatus.CANCELLED -> "Cancelled"
}

private fun OrderStatus.stepIndex(): Int = when (this) {
    OrderStatus.PENDING -> 0
    OrderStatus.CONFIRMED -> 1
    OrderStatus.DISPATCHED -> 2
    OrderStatus.DELIVERED -> 3
    OrderStatus.CANCELLED -> -1
}

@Composable
fun ShippingProgressStepper(
    status: OrderStatus,
    deliveryCity: String,
    updatedAt: Timestamp?,
    modifier: Modifier = Modifier,
    detailed: Boolean = false
) {
    val activeStep = status.stepIndex()
    val updatedLabel = formatStepperTimestamp(updatedAt)

    if (status == OrderStatus.CANCELLED) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("shipping_stepper_cancelled")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = "Order cancelled",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shipping Cancelled",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "Updated $updatedLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }
        return
    }

    val isLiveInTransit = status != OrderStatus.DELIVERED
    val pulseAlpha = if (isLiveInTransit) {
        val transition = rememberInfiniteTransition(label = "shipping_live_pulse")
        val alpha by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shipping_pulse_alpha"
        )
        alpha
    } else {
        1f
    }

    val activeAccent = if (status == OrderStatus.DELIVERED) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shipping_progress_stepper")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live shipping status header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(activeAccent.copy(alpha = pulseAlpha))
                    )
                    Text(
                        text = when (status) {
                            OrderStatus.PENDING -> "Order Placed • Awaiting Processing"
                            OrderStatus.CONFIRMED -> "Processing • Boutique Packing"
                            OrderStatus.DISPATCHED -> if (deliveryCity.isNotBlank()) {
                                "Shipped • En route to $deliveryCity"
                            } else {
                                "Shipped • In Transit"
                            }
                            OrderStatus.DELIVERED -> "Delivered"
                            OrderStatus.CANCELLED -> "Cancelled"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = activeAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = updatedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!detailed) {
                // Horizontal 4-stage progress stepper
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SHIPPING_STEPS.forEachIndexed { index, spec ->
                            val isCompleted = index < activeStep || (index == activeStep && status == OrderStatus.DELIVERED)
                            val isCurrent = index == activeStep && status != OrderStatus.DELIVERED
                            val reached = index <= activeStep

                            val nodeBg by animateColorAsState(
                                targetValue = when {
                                    isCompleted -> activeAccent
                                    isCurrent -> activeAccent.copy(alpha = 0.18f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                label = "step_node_bg_$index"
                            )
                            val nodeBorder by animateColorAsState(
                                targetValue = if (reached) activeAccent else MaterialTheme.colorScheme.outlineVariant,
                                label = "step_node_border_$index"
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(nodeBg)
                                    .border(
                                        width = if (isCurrent) 2.dp else 1.dp,
                                        color = nodeBorder,
                                        shape = CircleShape
                                    )
                                    .testTag("shipping_step_node_${spec.shortLabel.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Filled.Check else spec.icon,
                                    contentDescription = spec.title,
                                    tint = when {
                                        isCompleted -> if (status == OrderStatus.DELIVERED) {
                                            MaterialTheme.colorScheme.onSecondary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimary
                                        }
                                        isCurrent -> activeAccent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            if (index < SHIPPING_STEPS.lastIndex) {
                                val segmentFilled = index < activeStep
                                val segmentProgress by animateFloatAsState(
                                    targetValue = if (segmentFilled) 1f else if (index == activeStep && status != OrderStatus.DELIVERED) 0.35f else 0f,
                                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                                    label = "step_connector_$index"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                ) {
                                    if (segmentProgress > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(segmentProgress)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (segmentFilled) activeAccent
                                                    else activeAccent.copy(alpha = 0.45f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Step labels aligned beneath nodes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SHIPPING_STEPS.forEachIndexed { index, spec ->
                            val reached = index <= activeStep
                            val isCurrent = index == activeStep
                            Text(
                                text = spec.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isCurrent) FontWeight.Bold else if (reached) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    isCurrent -> activeAccent
                                    reached -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                },
                                textAlign = when (index) {
                                    0 -> TextAlign.Start
                                    SHIPPING_STEPS.lastIndex -> TextAlign.End
                                    else -> TextAlign.Center
                                },
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                // Detailed Vertical Timeline Stepper (used in Order Receipt / Tracking dialog)
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    SHIPPING_STEPS.forEachIndexed { index, spec ->
                        val isCompleted = index < activeStep || (index == activeStep && status == OrderStatus.DELIVERED)
                        val isCurrent = index == activeStep && status != OrderStatus.DELIVERED
                        val reached = index <= activeStep
                        val stepDetail = if (index == 2 && deliveryCity.isNotBlank()) {
                            "Dispatched and in transit to $deliveryCity"
                        } else {
                            spec.detail
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(28.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCompleted -> activeAccent
                                                isCurrent -> activeAccent.copy(alpha = 0.18f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        )
                                        .border(
                                            width = if (isCurrent) 2.dp else 1.dp,
                                            color = if (reached) activeAccent else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isCompleted) Icons.Filled.Check else spec.icon,
                                        contentDescription = spec.title,
                                        tint = when {
                                            isCompleted -> if (status == OrderStatus.DELIVERED) {
                                                MaterialTheme.colorScheme.onSecondary
                                            } else {
                                                MaterialTheme.colorScheme.onPrimary
                                            }
                                            isCurrent -> activeAccent
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                if (index < SHIPPING_STEPS.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .weight(1f)
                                            .padding(vertical = 2.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (index < activeStep) activeAccent
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            )
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = if (index < SHIPPING_STEPS.lastIndex) 12.dp else 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = spec.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) activeAccent else if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isCurrent) {
                                        Surface(
                                            color = activeAccent.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "Current",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = activeAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (isCompleted) {
                                        Text(
                                            text = "Done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = activeAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = stepDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (reached) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatStepperTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Live"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
}
