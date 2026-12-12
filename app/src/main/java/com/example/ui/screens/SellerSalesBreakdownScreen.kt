package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.ui.components.MetricTile
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.ProductTypeVolumeSlice
import com.example.ui.components.SalesBreakdownSection
import com.example.ui.components.SalesBreakdownTarget
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.SareeSearchBar
import com.example.ui.components.buildLastSevenDaysVolume
import com.example.ui.components.buildProductTypeSlices
import com.example.ui.components.compactInr
import com.example.ui.components.formatInr
import com.example.ui.components.resolveOrderDayKey
import com.example.ui.components.sellerChartPalette
import java.text.SimpleDateFormat
import java.util.Locale

private const val FILTER_ALL_TIME = "ALL_TIME"
private const val FILTER_LAST_7_DAYS = "LAST_7_DAYS"

private data class CategoryTopSareeStat(
    val sareeTitle: String,
    val imageValue: String,
    val unitsSold: Long,
    val revenue: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerSalesBreakdownScreen(
    sarees: List<SareeItem>,
    orders: List<SareeOrder>,
    initialTarget: SalesBreakdownTarget,
    isBusy: Boolean = false,
    onAdvanceOrder: ((SareeOrder, OrderStatus) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var activeSection by rememberSaveable(initialTarget.section) {
        mutableStateOf(initialTarget.section)
    }
    var selectedDayFilter by rememberSaveable(initialTarget.dayKey) {
        mutableStateOf(initialTarget.dayKey ?: FILTER_ALL_TIME)
    }
    var selectedCategory by rememberSaveable(initialTarget.category) {
        mutableStateOf(initialTarget.category)
    }
    var statusFilter by rememberSaveable { mutableStateOf("Active") }
    var txQuery by rememberSaveable { mutableStateOf("") }

    val sareeById = remember(sarees) { sarees.associateBy { it.id } }
    val activeOrders = remember(orders) {
        orders.filter { it.resolvedStatus() != OrderStatus.CANCELLED }
    }
    val dailyPoints = remember(activeOrders) { buildLastSevenDaysVolume(activeOrders) }
    val sevenDayKeys = remember(dailyPoints) { dailyPoints.map { it.dayKey }.toSet() }
    val todayKey = remember(dailyPoints) { dailyPoints.lastOrNull()?.dayKey.orEmpty() }

    val palette = sellerChartPalette()
    val categorySlices = remember(sarees, activeOrders, palette) {
        buildProductTypeSlices(sarees, activeOrders, palette)
    }

    val filteredTransactions by remember(
        orders,
        sareeById,
        selectedDayFilter,
        selectedCategory,
        statusFilter,
        txQuery,
        sevenDayKeys,
        todayKey
    ) {
        derivedStateOf {
            val tokens = txQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            orders.filter { order ->
                val status = order.resolvedStatus()
                val statusMatches = when (statusFilter) {
                    "Active" -> status != OrderStatus.CANCELLED
                    "All" -> true
                    else -> status.displayLabel == statusFilter
                }
                val orderDay = resolveOrderDayKey(order, todayKey)
                val dayMatches = when (selectedDayFilter) {
                    FILTER_ALL_TIME -> true
                    FILTER_LAST_7_DAYS -> orderDay in sevenDayKeys
                    else -> orderDay == selectedDayFilter
                }
                val orderCategory = sareeById[order.sareeId]?.resolvedProductType() ?: "Direct Saree"
                val categoryMatches = selectedCategory == null ||
                    orderCategory.equals(selectedCategory, ignoreCase = true)

                val queryMatches = if (tokens.isEmpty()) {
                    true
                } else {
                    val searchable = buildString {
                        append(order.orderNumber).append(' ')
                        append(order.sareeTitle).append(' ')
                        append(order.buyerName).append(' ')
                        append(order.deliveryCity).append(' ')
                        append(orderCategory).append(' ')
                        append(order.buyerPhone)
                    }.lowercase()
                    tokens.all { searchable.contains(it) }
                }

                statusMatches && dayMatches && categoryMatches && queryMatches
            }
        }
    }

    val filteredActiveTransactions = remember(filteredTransactions) {
        filteredTransactions.filter { it.resolvedStatus() != OrderStatus.CANCELLED }
    }
    val filteredRevenue = remember(filteredActiveTransactions) {
        filteredActiveTransactions.sumOf { it.totalAmount }
    }
    val filteredUnits = remember(filteredActiveTransactions) {
        filteredActiveTransactions.sumOf { it.quantity }
    }
    val filteredAvgOrder = remember(filteredActiveTransactions, filteredRevenue) {
        if (filteredActiveTransactions.isEmpty()) 0L else filteredRevenue / filteredActiveTransactions.size
    }

    val totalActiveRevenue = remember(activeOrders) { activeOrders.sumOf { it.totalAmount } }
    val totalActiveUnits = remember(activeOrders) { activeOrders.sumOf { it.quantity } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sales Breakdown",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (activeSection == SalesBreakdownSection.TRANSACTIONS) {
                                "Specific transaction logs • Live Firestore"
                            } else {
                                "Top-performing saree categories • Live Firestore"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("breakdown_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to seller dashboard"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("seller_sales_breakdown_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "breakdown_section_switch") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("breakdown_section_toggle")
                    ) {
                        SalesBreakdownSection.entries.forEachIndexed { index, section ->
                            SegmentedButton(
                                selected = activeSection == section,
                                onClick = { activeSection = section },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = SalesBreakdownSection.entries.size
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (section == SalesBreakdownSection.TRANSACTIONS) {
                                            Icons.AutoMirrored.Filled.ReceiptLong
                                        } else {
                                            Icons.Filled.Category
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = section.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("breakdown_tab_${section.name.lowercase()}")
                            )
                        }
                    }
                }

                when (activeSection) {
                    SalesBreakdownSection.TRANSACTIONS -> {
                        item(key = "tx_summary_kpis") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MetricTile(
                                    title = "Filtered Sales",
                                    value = formatInr(filteredRevenue),
                                    subtitle = "${filteredActiveTransactions.size} revenue order(s)",
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    title = "Units & Avg Ticket",
                                    value = "$filteredUnits pcs",
                                    subtitle = "Avg ${formatInr(filteredAvgOrder)}",
                                    icon = Icons.Filled.Inventory2,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item(key = "tx_search_and_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SareeSearchBar(
                                    query = txQuery,
                                    onQueryChange = { txQuery = it },
                                    placeholderText = "Search order #, buyer, saree name, city…",
                                    testTag = "breakdown_tx_search"
                                )

                                Text(
                                    text = "Date Bucket",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "day_all_time") {
                                        FilterChip(
                                            selected = selectedDayFilter == FILTER_ALL_TIME,
                                            onClick = { selectedDayFilter = FILTER_ALL_TIME },
                                            label = { Text("All Time (${activeOrders.size})") },
                                            modifier = Modifier.testTag("tx_day_filter_all")
                                        )
                                    }
                                    item(key = "day_last_7") {
                                        val last7Count = activeOrders.count {
                                            resolveOrderDayKey(it, todayKey) in sevenDayKeys
                                        }
                                        FilterChip(
                                            selected = selectedDayFilter == FILTER_LAST_7_DAYS,
                                            onClick = { selectedDayFilter = FILTER_LAST_7_DAYS },
                                            label = { Text("Last 7 Days ($last7Count)") },
                                            modifier = Modifier.testTag("tx_day_filter_7d")
                                        )
                                    }
                                    items(dailyPoints.reversed(), key = { "day_${it.dayKey}" }) { point ->
                                        FilterChip(
                                            selected = selectedDayFilter == point.dayKey,
                                            onClick = { selectedDayFilter = point.dayKey },
                                            label = {
                                                Text("${point.dayLabel} (${point.orderCount})")
                                            },
                                            modifier = Modifier.testTag("tx_day_filter_${point.dayKey}")
                                        )
                                    }
                                }

                                if (categorySlices.isNotEmpty()) {
                                    Text(
                                        text = "Product Type",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item(key = "cat_all") {
                                            FilterChip(
                                                selected = selectedCategory == null,
                                                onClick = { selectedCategory = null },
                                                label = { Text("All Types") }
                                            )
                                        }
                                        items(categorySlices, key = { "cat_${it.productType}" }) { slice ->
                                            FilterChip(
                                                selected = selectedCategory.equals(slice.productType, ignoreCase = true),
                                                onClick = {
                                                    selectedCategory = if (selectedCategory.equals(slice.productType, ignoreCase = true)) {
                                                        null
                                                    } else {
                                                        slice.productType
                                                    }
                                                },
                                                label = { Text("${slice.productType} (${slice.orderCount})") }
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Order Status",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        listOf("Active", "All", "Pending", "Confirmed", "Dispatched", "Delivered", "Cancelled")
                                    ) { label ->
                                        FilterChip(
                                            selected = statusFilter == label,
                                            onClick = { statusFilter = label },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "tx_results_header") {
                            val selectedDayLabel = when (selectedDayFilter) {
                                FILTER_ALL_TIME -> "All Time"
                                FILTER_LAST_7_DAYS -> "Last 7 Days"
                                else -> dailyPoints.firstOrNull { it.dayKey == selectedDayFilter }?.fullDateLabel
                                    ?: selectedDayFilter
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Transaction Logs (${filteredTransactions.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = buildString {
                                            append(selectedDayLabel)
                                            if (selectedCategory != null) append(" • $selectedCategory")
                                            append(" • $statusFilter")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val hasCustomFilter = selectedDayFilter != FILTER_ALL_TIME ||
                                    selectedCategory != null ||
                                    statusFilter != "Active" ||
                                    txQuery.isNotBlank()
                                if (hasCustomFilter) {
                                    TextButton(
                                        onClick = {
                                            selectedDayFilter = FILTER_ALL_TIME
                                            selectedCategory = null
                                            statusFilter = "Active"
                                            txQuery = ""
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FilterAltOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reset")
                                    }
                                }
                            }
                        }

                        if (filteredTransactions.isEmpty()) {
                            item(key = "tx_empty_state") {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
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
                                            imageVector = Icons.Filled.LocalShipping,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Text(
                                            text = "No matching transaction logs",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Try selecting All Time or clearing active date and category filters.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                selectedDayFilter = FILTER_ALL_TIME
                                                selectedCategory = null
                                                statusFilter = "All"
                                                txQuery = ""
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Show All Transactions")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredTransactions, key = { "tx_${it.id}" }) { order ->
                                val productType = sareeById[order.sareeId]?.resolvedProductType() ?: "Direct Saree"
                                TransactionLogCard(
                                    order = order,
                                    productType = productType,
                                    isBusy = isBusy,
                                    onAdvanceOrder = onAdvanceOrder
                                )
                            }
                        }
                    }

                    SalesBreakdownSection.CATEGORIES -> {
                        item(key = "cat_summary_kpis") {
                            val topSlice = categorySlices.firstOrNull()
                            val topSharePct = if (totalActiveRevenue > 0L && topSlice != null) {
                                ((topSlice.revenue * 100.0) / totalActiveRevenue.toDouble()).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MetricTile(
                                    title = "Top Category",
                                    value = topSlice?.productType ?: "None",
                                    subtitle = if (topSlice != null && totalActiveRevenue > 0L) {
                                        "${formatInr(topSlice.revenue)} ($topSharePct% share)"
                                    } else {
                                        "${categorySlices.size} active categories"
                                    },
                                    icon = Icons.Filled.EmojiEvents,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    title = "Total Sales Mix",
                                    value = formatInr(totalActiveRevenue),
                                    subtitle = "$totalActiveUnits pcs • ${categorySlices.size} types",
                                    icon = Icons.Filled.Category,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (categorySlices.isEmpty()) {
                            item(key = "categories_empty") {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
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
                                            imageVector = Icons.Filled.Category,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Text(
                                            text = "No category performance data yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Publish sarees or receive buyer orders to rank top-performing saree categories.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            // If a slice was tapped from the Donut Chart, surface a clear focus banner
                            if (selectedCategory != null) {
                                item(key = "category_focus_banner") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        shape = MaterialTheme.shapes.medium,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Inspecting category: $selectedCategory",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = { selectedCategory = null },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Clear Focus")
                                            }
                                        }
                                    }
                                }
                            }

                            items(
                                items = categorySlices.mapIndexed { idx, slice -> idx to slice },
                                key = { (_, slice) -> "cat_rank_${slice.productType}" }
                            ) { (rankIndex, slice) ->
                                val isExpanded = selectedCategory.equals(slice.productType, ignoreCase = true)
                                val categoryOrders = remember(activeOrders, sareeById, slice.productType) {
                                    activeOrders.filter { order ->
                                        (sareeById[order.sareeId]?.resolvedProductType() ?: "Direct Saree")
                                            .equals(slice.productType, ignoreCase = true)
                                    }
                                }
                                val topSareesInCategory = remember(categoryOrders) {
                                    categoryOrders.groupBy { it.sareeId.ifBlank { it.sareeTitle } }
                                        .values
                                        .map { group ->
                                            val first = group.first()
                                            CategoryTopSareeStat(
                                                sareeTitle = first.sareeTitle,
                                                imageValue = first.resolvedImageRaw(),
                                                unitsSold = group.sumOf { it.quantity },
                                                revenue = group.sumOf { it.totalAmount }
                                            )
                                        }
                                        .sortedWith(
                                            compareByDescending<CategoryTopSareeStat> { it.revenue }
                                                .thenByDescending { it.unitsSold }
                                        )
                                }

                                TopCategoryBreakdownCard(
                                    rank = rankIndex + 1,
                                    slice = slice,
                                    totalRevenue = totalActiveRevenue,
                                    isExpanded = isExpanded,
                                    topSarees = topSareesInCategory,
                                    recentOrders = categoryOrders.take(3),
                                    onToggleExpand = {
                                        selectedCategory = if (isExpanded) null else slice.productType
                                    },
                                    onViewCategoryTransactions = {
                                        selectedCategory = slice.productType
                                        selectedDayFilter = FILTER_ALL_TIME
                                        statusFilter = "Active"
                                        activeSection = SalesBreakdownSection.TRANSACTIONS
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionLogCard(
    order: SareeOrder,
    productType: String,
    isBusy: Boolean,
    onAdvanceOrder: ((SareeOrder, OrderStatus) -> Unit)?
) {
    val status = order.resolvedStatus()
    val timestampText = remember(order.createdAt, order.updatedAt) {
        val date = (order.createdAt ?: order.updatedAt)?.toDate()
        if (date != null) {
            SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US).format(date)
        } else {
            "Just now"
        }
    }
    val isCancelled = status == OrderStatus.CANCELLED

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCancelled) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("breakdown_tx_card_${order.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.orderNumber.ifBlank { "#${order.id.take(6).uppercase(Locale.US)}" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timestampText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCancelled) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Not in sales",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    OrderStatusPill(status = status)
                }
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
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = order.sareeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = productType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${order.quantity} × ${formatInr(order.unitPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = formatInr(order.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCancelled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buildString {
                            append(order.buyerName)
                            if (order.deliveryCity.isNotBlank()) append(" • ${order.deliveryCity}")
                            if (order.buyerPhone.isNotBlank()) append(" • ${order.buyerPhone}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (order.sellerNote.isNotBlank()) {
                Text(
                    text = "Note: ${order.sellerNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onAdvanceOrder != null && !status.isTerminal) {
                val nextStatus = when (status) {
                    OrderStatus.PENDING -> OrderStatus.CONFIRMED
                    OrderStatus.CONFIRMED -> OrderStatus.DISPATCHED
                    OrderStatus.DISPATCHED -> OrderStatus.DELIVERED
                    OrderStatus.DELIVERED, OrderStatus.CANCELLED -> null
                }
                if (nextStatus != null) {
                    Button(
                        onClick = { onAdvanceOrder(order, nextStatus) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("breakdown_advance_${order.id}")
                    ) {
                        Text(
                            when (nextStatus) {
                                OrderStatus.CONFIRMED -> "Confirm & Deduct Stock"
                                OrderStatus.DISPATCHED -> "Mark Dispatched"
                                OrderStatus.DELIVERED -> "Mark Delivered"
                                else -> nextStatus.displayLabel
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCategoryBreakdownCard(
    rank: Int,
    slice: ProductTypeVolumeSlice,
    totalRevenue: Long,
    isExpanded: Boolean,
    topSarees: List<CategoryTopSareeStat>,
    recentOrders: List<SareeOrder>,
    onToggleExpand: () -> Unit,
    onViewCategoryTransactions: () -> Unit
) {
    val shareFraction = if (totalRevenue > 0L) {
        (slice.revenue.toFloat() / totalRevenue.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val sharePercent = (shareFraction * 100f).toInt().coerceIn(0, 100)
    val avgPerOrder = if (slice.orderCount > 0) slice.revenue / slice.orderCount else 0L

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggleExpand)
            .testTag("breakdown_category_card_${slice.productType.lowercase().replace(' ', '_')}")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (rank == 1) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (rank == 1) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(slice.color)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slice.productType,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${slice.activeListings} live SKUs • ${slice.totalStockRemaining} pcs in stock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(slice.revenue),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$sharePercent% of sales",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse category" else "Expand category",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            LinearProgressIndicator(
                progress = { shareFraction },
                color = slice.color,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${slice.unitsSold} pcs sold",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${slice.orderCount} orders",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Avg ${compactInr(avgPerOrder)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (topSarees.isNotEmpty()) {
                        Text(
                            text = "Top Selling Sarees in ${slice.productType}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        topSarees.take(3).forEach { topSaree ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SareeArtworkImage(
                                        imageValue = topSaree.imageValue,
                                        contentDescription = topSaree.sareeTitle,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = topSaree.sareeTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${topSaree.unitsSold} pcs sold",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatInr(topSaree.revenue),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (recentOrders.isNotEmpty()) {
                        Text(
                            text = "Latest ${slice.productType} Transactions",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        recentOrders.forEach { order ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${order.orderNumber} • ${order.buyerName} (${order.quantity} pcs)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatInr(order.totalAmount),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No completed or pending orders recorded for ${slice.productType} yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onViewCategoryTransactions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("breakdown_view_category_logs_${slice.productType.lowercase().replace(' ', '_')}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View ${slice.productType} Transaction Logs (${slice.orderCount})")
                    }
                }
            }
        }
    }
}
