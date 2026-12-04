package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderStatus
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import com.example.data.whatsapp.buildOrderWhatsAppInquiry
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.MetricTile
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.SareeSearchBar
import com.example.ui.components.ShippingProgressStepper
import com.example.ui.components.WhatsAppQuickIconButton
import com.example.ui.components.WhatsAppSellerBannerCard
import com.example.ui.components.formatInr
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class OrderHistoryFilter(val label: String) {
    ALL("All"),
    ACTIVE("In Progress"),
    PROCESSING("Processing"),
    SHIPPED("Shipped"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled")
}

@Composable
fun OrderHistorySection(
    ordersState: UiState<List<SareeOrder>>,
    allSarees: List<SareeItem>,
    isBusy: Boolean,
    onExploreSarees: () -> Unit,
    onOpenSareeDetail: (SareeItem) -> Unit,
    onBuyAgain: (SareeItem) -> Unit,
    onCancelOrder: (SareeOrder) -> Unit
) {
    when (ordersState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.widthIn(max = 520.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Unable to load Order History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = ordersState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            return
        }
        is UiState.Success -> Unit
    }

    val orders = ordersState.data
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(OrderHistoryFilter.ALL) }
    var receiptOrder by remember { mutableStateOf<SareeOrder?>(null) }

    val activeCount by remember(orders) {
        derivedStateOf { orders.count { !it.resolvedStatus().isTerminal } }
    }
    val processingCount by remember(orders) {
        derivedStateOf { orders.count { it.resolvedStatus() == OrderStatus.CONFIRMED } }
    }
    val shippedCount by remember(orders) {
        derivedStateOf { orders.count { it.resolvedStatus() == OrderStatus.DISPATCHED } }
    }
    val deliveredCount by remember(orders) {
        derivedStateOf { orders.count { it.resolvedStatus() == OrderStatus.DELIVERED } }
    }
    val cancelledCount by remember(orders) {
        derivedStateOf { orders.count { it.resolvedStatus() == OrderStatus.CANCELLED } }
    }
    val totalSpent by remember(orders) {
        derivedStateOf {
            orders.filter { it.resolvedStatus() != OrderStatus.CANCELLED }.sumOf { it.totalAmount }
        }
    }

    val filteredOrders by remember(orders, searchQuery, selectedFilter) {
        derivedStateOf {
            val cleanQuery = searchQuery.trim()
            orders.filter { order ->
                val status = order.resolvedStatus()
                val matchesFilter = when (selectedFilter) {
                    OrderHistoryFilter.ALL -> true
                    OrderHistoryFilter.ACTIVE -> !status.isTerminal
                    OrderHistoryFilter.PROCESSING -> status == OrderStatus.CONFIRMED
                    OrderHistoryFilter.SHIPPED -> status == OrderStatus.DISPATCHED
                    OrderHistoryFilter.DELIVERED -> status == OrderStatus.DELIVERED
                    OrderHistoryFilter.CANCELLED -> status == OrderStatus.CANCELLED
                }
                val matchesQuery = cleanQuery.isEmpty() ||
                    order.orderNumber.contains(cleanQuery, ignoreCase = true) ||
                    order.sareeTitle.contains(cleanQuery, ignoreCase = true) ||
                    order.sellerShopName.contains(cleanQuery, ignoreCase = true) ||
                    order.deliveryCity.contains(cleanQuery, ignoreCase = true)
                matchesFilter && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("order_history_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "order_history_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order History",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Past purchases synced to your account",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "UID Synced",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (orders.isNotEmpty()) {
            item(key = "order_history_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        title = "Purchases",
                        value = "${orders.size}",
                        subtitle = "$activeCount active",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Delivered",
                        value = "$deliveredCount",
                        subtitle = "Completed",
                        icon = Icons.Filled.CheckCircle,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Total Spent",
                        value = formatInr(totalSpent),
                        subtitle = "Excl. cancelled",
                        icon = Icons.Filled.ShoppingBag,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "order_history_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SareeSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholderText = "Search by order #, saree, boutique or city…",
                        testTag = "order_history_search"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OrderHistoryFilter.entries) { filter ->
                            val count = when (filter) {
                                OrderHistoryFilter.ALL -> orders.size
                                OrderHistoryFilter.ACTIVE -> activeCount
                                OrderHistoryFilter.PROCESSING -> processingCount
                                OrderHistoryFilter.SHIPPED -> shippedCount
                                OrderHistoryFilter.DELIVERED -> deliveredCount
                                OrderHistoryFilter.CANCELLED -> cancelledCount
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text("${filter.label} ($count)") },
                                modifier = Modifier.testTag("order_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        if (orders.isEmpty()) {
            item(key = "order_history_empty") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text("No past purchases yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Every saree order you place is saved to your authenticated Firestore account and tracked here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onExploreSarees,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("order_history_explore_button")
                        ) {
                            Text("Explore Sarees")
                        }
                    }
                }
            }
        } else if (filteredOrders.isEmpty()) {
            item(key = "order_history_no_match") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No matching orders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "No purchases matched your search or status filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                selectedFilter = OrderHistoryFilter.ALL
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Show All Orders")
                        }
                    }
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                val liveSaree = allSarees.firstOrNull { it.id == order.sareeId }
                OrderHistoryCard(
                    order = order,
                    liveSaree = liveSaree,
                    isBusy = isBusy,
                    onViewReceipt = { receiptOrder = order },
                    onOpenSaree = { liveSaree?.let(onOpenSareeDetail) },
                    onBuyAgain = { liveSaree?.let(onBuyAgain) },
                    onCancelOrder = { onCancelOrder(order) }
                )
            }
        }
    }

    receiptOrder?.let { selectedOrder ->
        val liveSaree = allSarees.firstOrNull { it.id == selectedOrder.sareeId }
        OrderReceiptDialog(
            order = selectedOrder,
            liveSaree = liveSaree,
            onDismiss = { receiptOrder = null },
            onViewSaree = {
                receiptOrder = null
                liveSaree?.let(onOpenSareeDetail)
            },
            onBuyAgain = {
                receiptOrder = null
                liveSaree?.let(onBuyAgain)
            }
        )
    }
}

@Composable
private fun OrderHistoryCard(
    order: SareeOrder,
    liveSaree: SareeItem?,
    isBusy: Boolean,
    onViewReceipt: () -> Unit,
    onOpenSaree: () -> Unit,
    onBuyAgain: () -> Unit,
    onCancelOrder: () -> Unit
) {
    val status = order.resolvedStatus()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewReceipt)
            .testTag("order_history_card_${order.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    BrandLogoBadge(logoValue = order.resolvedBrandLogoRaw(), size = 26.dp)
                    Column {
                        Text(
                            text = "${order.orderNumber} • ${order.sellerShopName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Purchased ${formatOrderTimestamp(order.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OrderStatusPill(status = status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SareeArtworkImage(
                    imageValue = order.resolvedImageRaw(),
                    contentDescription = order.sareeTitle,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = liveSaree != null, onClick = onOpenSaree)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = order.sareeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${order.quantity} pc${if (order.quantity > 1) "s" else ""} × ${formatInr(order.unitPrice)} • Total ${formatInr(order.totalAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Ship to ${order.deliveryAddress}, ${order.deliveryCity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            ShippingProgressStepper(
                status = status,
                deliveryCity = order.deliveryCity,
                updatedAt = order.updatedAt ?: order.createdAt
            )

            if (order.sellerNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Boutique Note: ${order.sellerNote}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val resolvedSellerPhone = order.sellerPhone.ifBlank { liveSaree?.sellerPhone.orEmpty() }
                WhatsAppQuickIconButton(
                    sellerPhone = resolvedSellerPhone,
                    prefilledMessage = buildOrderWhatsAppInquiry(order),
                    contentDescription = "Message ${order.sellerShopName} on WhatsApp",
                    testTag = "order_whatsapp_${order.id}"
                )

                OutlinedButton(
                    onClick = onViewReceipt,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("order_receipt_button_${order.id}")
                ) {
                    Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Receipt")
                }

                if (status == OrderStatus.PENDING) {
                    OutlinedButton(
                        onClick = onCancelOrder,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("buyer_cancel_order_${order.id}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Cancel Order")
                    }
                } else if (status.isTerminal && liveSaree != null && liveSaree.stockCount > 0L) {
                    Button(
                        onClick = onBuyAgain,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("buyer_reorder_${order.id}")
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buy Again")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderReceiptDialog(
    order: SareeOrder,
    liveSaree: SareeItem?,
    onDismiss: () -> Unit,
    onViewSaree: () -> Unit,
    onBuyAgain: () -> Unit
) {
    val status = order.resolvedStatus()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order ${order.orderNumber}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = order.sellerShopName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusPill(status = status)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SareeArtworkImage(
                        imageValue = order.resolvedImageRaw(),
                        contentDescription = order.sareeTitle,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(order.sareeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${order.quantity} × ${formatInr(order.unitPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                ShippingProgressStepper(
                    status = status,
                    deliveryCity = order.deliveryCity,
                    updatedAt = order.updatedAt ?: order.createdAt,
                    detailed = true
                )

                HorizontalDivider()

                ReceiptDetailRow("Purchased On", formatOrderTimestamp(order.createdAt))
                ReceiptDetailRow("Last Updated", formatOrderTimestamp(order.updatedAt ?: order.createdAt))
                ReceiptDetailRow("Total Amount", formatInr(order.totalAmount), highlight = true)

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Delivery Details", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                ReceiptDetailRow("Recipient", order.buyerName)
                ReceiptDetailRow("Phone", order.buyerPhone)
                ReceiptDetailRow("Email", order.buyerEmail)
                ReceiptDetailRow("Address", "${order.deliveryAddress}, ${order.deliveryCity}")

                if (order.sellerNote.isNotBlank()) {
                    HorizontalDivider()
                    Text(
                        text = "Seller Note: ${order.sellerNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (liveSaree != null) {
                    OutlinedButton(
                        onClick = onViewSaree,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("View Saree Details")
                    }
                }

                val dialogSellerPhone = order.sellerPhone.ifBlank { liveSaree?.sellerPhone.orEmpty() }
                WhatsAppSellerBannerCard(
                    shopName = order.sellerShopName,
                    sellerPhone = dialogSellerPhone,
                    prefilledMessage = buildOrderWhatsAppInquiry(order),
                    subtitle = "Ask about order ${order.orderNumber} tracking, courier, or delivery.",
                    testTag = "receipt_whatsapp_seller"
                )
            }
        },
        confirmButton = {
            if (status.isTerminal && liveSaree != null && liveSaree.stockCount > 0L) {
                Button(onClick = onBuyAgain) {
                    Text("Buy Again")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            if (status.isTerminal && liveSaree != null && liveSaree.stockCount > 0L) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.6f)
        )
    }
}

private fun formatOrderTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date)
}
