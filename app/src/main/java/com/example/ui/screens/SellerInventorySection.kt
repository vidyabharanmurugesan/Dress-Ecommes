package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderStatus
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.SareeRatingBadge
import com.example.ui.components.formatInr
import com.example.ui.viewmodel.UiState

enum class InventoryViewType(val label: String) {
    AUTO_LEDGER("Type 1: Auto Ledger"),
    MOVEMENT_FLOW("Type 2: Coming & Selling")
}

private data class SareeStockAnalytics(
    val saree: SareeItem,
    val addedQty: Long,
    val availableQty: Long,
    val incomingOrderQty: Long,
    val pendingOrderQty: Long,
    val soldQty: Long,
    val soldRevenue: Long
)

private data class InventoryMovementEvent(
    val id: String,
    val timestampMs: Long,
    val title: String,
    val subtitle: String,
    val qtyDeltaLabel: String,
    val isInboundStock: Boolean
)

@Composable
fun SellerInventoryContent(
    sareesState: UiState<List<SareeItem>>,
    ordersState: UiState<List<SareeOrder>>,
    isBusy: Boolean,
    onAddSareeClick: () -> Unit,
    onQuickAddHeritageCollection: () -> Unit,
    onEditSaree: (SareeItem) -> Unit,
    onAdjustStock: (SareeItem, Long) -> Unit,
    onTogglePublished: (SareeItem, Boolean) -> Unit,
    onDeleteRequest: (SareeItem) -> Unit
) {
    var inventoryType by rememberSaveable { mutableStateOf(InventoryViewType.AUTO_LEDGER) }
    var query by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf("All") }
    var selectedProductType by rememberSaveable { mutableStateOf("All Types") }

    if (sareesState is UiState.Loading || ordersState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val sarees = (sareesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()

    val analyticsList by remember(sarees, orders) {
        derivedStateOf {
            sarees.map { saree ->
                val matchingOrders = orders.filter { it.sareeId == saree.id }
                val incomingQty = matchingOrders
                    .filter {
                        val s = it.resolvedStatus()
                        s == OrderStatus.PENDING || s == OrderStatus.CONFIRMED || s == OrderStatus.DISPATCHED
                    }
                    .sumOf { it.quantity }
                val pendingQty = matchingOrders
                    .filter { it.resolvedStatus() == OrderStatus.PENDING }
                    .sumOf { it.quantity }
                val soldOrders = matchingOrders.filter {
                    val s = it.resolvedStatus()
                    s == OrderStatus.CONFIRMED || s == OrderStatus.DISPATCHED || s == OrderStatus.DELIVERED
                }
                val soldQty = soldOrders.sumOf { it.quantity }
                val soldRevenue = soldOrders.sumOf { it.totalAmount }
                val addedQty = maxOf(saree.resolvedAddedStock(), saree.stockCount + soldQty)
                SareeStockAnalytics(
                    saree = saree,
                    addedQty = addedQty,
                    availableQty = saree.stockCount,
                    incomingOrderQty = incomingQty,
                    pendingOrderQty = pendingQty,
                    soldQty = soldQty,
                    soldRevenue = soldRevenue
                )
            }
        }
    }

    val totalAdded by remember(analyticsList) { derivedStateOf { analyticsList.sumOf { it.addedQty } } }
    val totalAvailable by remember(analyticsList) { derivedStateOf { analyticsList.sumOf { it.availableQty } } }
    val totalIncoming by remember(analyticsList) { derivedStateOf { analyticsList.sumOf { it.incomingOrderQty } } }
    val totalSold by remember(analyticsList) { derivedStateOf { analyticsList.sumOf { it.soldQty } } }

    val productTypesWithCount by remember(sarees) {
        derivedStateOf {
            sarees.groupBy { it.resolvedProductType() }
                .entries
                .sortedBy { it.key }
                .map { it.key to it.value.size }
        }
    }

    val filtered by remember(analyticsList, query, filterMode, selectedProductType) {
        derivedStateOf {
            analyticsList.filter { row ->
                val item = row.saree
                val matchesQuery = query.isBlank() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.fabric.contains(query, ignoreCase = true) ||
                    item.weaveOrigin.contains(query, ignoreCase = true)
                val matchesFilter = when (filterMode) {
                    "Live" -> item.published
                    "Drafts" -> !item.published
                    "Low Stock" -> item.stockCount <= 3L
                    "Incoming" -> row.incomingOrderQty > 0L
                    else -> true
                }
                val matchesProductType = selectedProductType == "All Types" ||
                    item.resolvedProductType().equals(selectedProductType, ignoreCase = true)
                matchesQuery && matchesFilter && matchesProductType
            }
        }
    }

    val movementFeed by remember(sarees, orders) {
        derivedStateOf {
            val productEvents = sarees.map { saree ->
                val ts = (saree.createdAt ?: saree.updatedAt)?.toDate()?.time ?: 0L
                InventoryMovementEvent(
                    id = "add_${saree.id}",
                    timestampMs = ts,
                    title = "Added: ${saree.title}",
                    subtitle = "${saree.fabric} • Opening/Restocked catalog SKU",
                    qtyDeltaLabel = "+${saree.resolvedAddedStock()} pcs",
                    isInboundStock = true
                )
            }
            val orderEvents = orders.filter { it.resolvedStatus() != OrderStatus.CANCELLED }.map { order ->
                val ts = (order.updatedAt ?: order.createdAt)?.toDate()?.time ?: 0L
                val st = order.resolvedStatus()
                val label = when (st) {
                    OrderStatus.PENDING -> "Incoming Order ${order.orderNumber}"
                    OrderStatus.CONFIRMED -> "Confirmed Sale ${order.orderNumber}"
                    OrderStatus.DISPATCHED -> "Dispatched ${order.orderNumber}"
                    OrderStatus.DELIVERED -> "Delivered ${order.orderNumber}"
                    OrderStatus.CANCELLED -> "Cancelled ${order.orderNumber}"
                }
                InventoryMovementEvent(
                    id = "ord_${order.id}",
                    timestampMs = ts,
                    title = "$label • ${order.sareeTitle}",
                    subtitle = "Buyer: ${order.buyerName} (${order.deliveryCity}) • ${formatInr(order.totalAmount)}",
                    qtyDeltaLabel = "-${order.quantity} pcs",
                    isInboundStock = false
                )
            }
            (productEvents + orderEvents).sortedByDescending { it.timestampMs }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Auto-Loaded Inventory Ledger",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "LIVE SYNC",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InventoryMiniStat("Added", "$totalAdded", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        InventoryMiniStat("Available", "$totalAvailable", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                        InventoryMiniStat("Incoming", "$totalIncoming", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        InventoryMiniStat("Sold", "$totalSold", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onQuickAddHeritageCollection,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("inventory_quick_add_heritage_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quick-Add Heritage")
                        }
                        Button(
                            onClick = onAddSareeClick,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("inventory_toolbar_add_saree_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Custom Saree")
                        }
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                InventoryViewType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = InventoryViewType.entries.size
                        ),
                        selected = inventoryType == type,
                        onClick = { inventoryType = type },
                        modifier = Modifier.testTag("inventory_type_${type.name.lowercase()}")
                    ) {
                        Text(type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (sarees.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Your live saree inventory is empty", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Quick-add the 4 iconic Heritage Collection weaves or add a custom saree with your own photo and Product Type.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onQuickAddHeritageCollection,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_empty_quick_add_heritage")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quick-Add Heritage")
                            }
                            OutlinedButton(
                                onClick = onAddSareeClick,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_add_live_saree_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Live Saree")
                            }
                        }
                    }
                }
            }
            return@LazyColumn
        }

        when (inventoryType) {
            InventoryViewType.AUTO_LEDGER -> {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search sarees, product type, or city…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_inventory_search")
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("All", "Live", "Incoming", "Low Stock", "Drafts")) { chip ->
                                FilterChip(
                                    selected = filterMode == chip,
                                    onClick = { filterMode = chip },
                                    label = { Text(chip) }
                                )
                            }
                        }
                        if (productTypesWithCount.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedProductType == "All Types",
                                        onClick = { selectedProductType = "All Types" },
                                        label = { Text("All Types (${sarees.size})") }
                                    )
                                }
                                items(productTypesWithCount, key = { it.first }) { (typeName, count) ->
                                    FilterChip(
                                        selected = selectedProductType.equals(typeName, ignoreCase = true),
                                        onClick = { selectedProductType = typeName },
                                        label = { Text("$typeName ($count)") }
                                    )
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "No sarees match \"$query\" in $filterMode ($selectedProductType).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(filtered, key = { it.saree.id }) { row ->
                        SellerInventoryCard(
                            analytics = row,
                            isBusy = isBusy,
                            onEdit = { onEditSaree(row.saree) },
                            onTogglePublished = { nextPub -> onTogglePublished(row.saree, nextPub) },
                            onAdjustStock = { delta ->
                                val next = (row.saree.stockCount + delta).coerceIn(0L, 10_000L)
                                if (next != row.saree.stockCount) onAdjustStock(row.saree, next)
                            },
                            onDelete = { onDeleteRequest(row.saree) }
                        )
                    }
                }
            }

            InventoryViewType.MOVEMENT_FLOW -> {
                item {
                    Text(
                        text = "Product Adding vs Incoming & Selling Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(analyticsList, key = { "flow_${it.saree.id}" }) { row ->
                    val denominator = maxOf(row.addedQty, 1L).toFloat()
                    val sellProgress = (row.soldQty.toFloat() / denominator).coerceIn(0f, 1f)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = row.saree.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatInr(row.soldRevenue),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InventoryMiniStat("Added", "${row.addedQty}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                InventoryMiniStat("Coming", "${row.incomingOrderQty}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                InventoryMiniStat("Sold", "${row.soldQty}", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                                InventoryMiniStat("Left", "${row.availableQty}", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                            LinearProgressIndicator(
                                progress = { sellProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "${(sellProgress * 100).toInt()}% sell-through • ${row.pendingOrderQty} pending awaiting confirmation",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Live Stock & Order Movement Feed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (movementFeed.isEmpty()) {
                    item {
                        Text(
                            text = "Movements appear automatically as sarees are added and orders arrive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(movementFeed.take(25), key = { it.id }) { event ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.isInboundStock) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (event.isInboundStock) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = event.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = if (event.isInboundStock) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = event.qtyDeltaLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryMiniStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SellerInventoryCard(
    analytics: SareeStockAnalytics,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onTogglePublished: (Boolean) -> Unit,
    onAdjustStock: (Long) -> Unit,
    onDelete: () -> Unit
) {
    val saree = analytics.saree
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SareeArtworkImage(
                    imageValue = saree.resolvedImageRaw(),
                    contentDescription = saree.title,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (saree.published) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(6.dp),
                                onClick = { if (!isBusy) onTogglePublished(!saree.published) }
                            ) {
                                Text(
                                    text = if (saree.published) "LIVE • Tap to Pause" else "DRAFT • Tap to Go Live",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (saree.published) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            SareeRatingBadge(
                                averageRating = saree.resolvedAverageRating(),
                                reviewCount = saree.resolvedReviewCount()
                            )
                        }
                        Row {
                            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit saree")
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete saree", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Text(
                        text = saree.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = saree.resolvedProductType(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${saree.weaveOrigin} • ${formatInr(saree.price)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InventoryMiniStat("Added", "${analytics.addedQty}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                InventoryMiniStat("Coming", "${analytics.incomingOrderQty}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                InventoryMiniStat("Sold", "${analytics.soldQty}", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                InventoryMiniStat("Stock", "${analytics.availableQty}", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onAdjustStock(5L) },
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restock +5")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onAdjustStock(-1L) },
                        enabled = !isBusy && saree.stockCount > 0L,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease stock")
                    }
                    Surface(
                        color = if (saree.stockCount <= 3L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${saree.stockCount} pcs",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (saree.stockCount <= 3L) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = { onAdjustStock(1L) },
                        enabled = !isBusy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase stock")
                    }
                }
            }
        }
    }
}
