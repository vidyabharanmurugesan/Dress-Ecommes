package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.openGoogleMapsLocation
import com.example.data.model.OrderStatus
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.data.notifications.SellerOrderNotifier
import com.example.data.whatsapp.buildSellerOrderUpdateWhatsAppMessage
import com.example.data.whatsapp.normalizeWhatsAppNumber
import com.example.data.whatsapp.openWhatsAppChat
import com.example.ui.components.AddEditSareeSheet
import com.example.ui.components.MetricTile
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PortalTopBar
import com.example.ui.components.SalesBreakdownTarget
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.SellerMapLocationDialog
import com.example.ui.components.SellerSalesVolumeChartsCard
import com.example.ui.components.WhatsAppCompactButton
import com.example.ui.components.WhatsAppQuickIconButton
import com.example.ui.components.formatInr
import com.example.ui.viewmodel.UiState
import java.util.Locale

enum class SellerDashboardTab(val label: String) {
    STUDIO("Dashboard"),
    INVENTORY("Inventory"),
    ORDERS("Orders"),
    PROFILE("Profile"),
    ADVISOR("Advisor")
}

@Composable
fun SellerDashboardScreen(
    profile: UserProfile,
    sellerProfileState: UiState<SellerProfile?> = UiState.Success(null),
    sareesState: UiState<List<SareeItem>>,
    ordersState: UiState<List<SareeOrder>>,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    unseenNewOrderIds: Set<String> = emptySet(),
    latestIncomingOrders: List<SareeOrder> = emptyList(),
    openOrdersSignal: Int = 0,
    onAcknowledgeNewOrders: (String?) -> Unit = {},
    onOpenAccount: () -> Unit,
    onSaveSellerProfile: (
        ownerName: String,
        businessName: String,
        tagline: String,
        bio: String,
        specialtyWeaves: String,
        yearsInBusiness: Long,
        gstNumber: String,
        contactEmail: String,
        phone: String,
        whatsappNumber: String,
        websiteUrl: String,
        instagramHandle: String,
        businessAddress: String,
        city: String,
        state: String,
        pincode: String,
        businessHours: String,
        brandLogoKey: String,
        latitude: Double,
        longitude: Double,
        mapLocationLabel: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateSellerLocation: (Double, Double, String, () -> Unit) -> Unit,
    onSaveSaree: (
        sareeId: String?,
        sellerShopName: String,
        sellerBrandLogoKey: String,
        sellerEmail: String,
        sellerPhone: String,
        sellerAddress: String,
        title: String,
        fabric: String,
        weaveOrigin: String,
        colorName: String,
        blouseIncluded: Boolean,
        price: Long,
        originalPrice: Long,
        stockCount: Long,
        existingStockCount: Long,
        existingAddedStockCount: Long,
        published: Boolean,
        imageKey: String,
        description: String,
        sellerLatitude: Double,
        sellerLongitude: Double,
        sellerMapLocation: String,
        onComplete: () -> Unit
    ) -> Unit,
    onAdjustStock: (SareeItem, Long) -> Unit,
    onToggleSareePublished: (SareeItem, Boolean) -> Unit,
    onQuickAddHeritageCollection: () -> Unit,
    onDeleteSaree: (String) -> Unit,
    onAdvanceOrderStatus: (SareeOrder, OrderStatus, String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(SellerDashboardTab.STUDIO) }
    var editingSaree by remember { mutableStateOf<SareeItem?>(null) }
    var showSareeSheet by remember { mutableStateOf(false) }
    var showMapLocationDialog by remember { mutableStateOf(false) }
    var orderForNote by remember { mutableStateOf<Pair<SareeOrder, OrderStatus>?>(null) }
    var deleteCandidate by remember { mutableStateOf<SareeItem?>(null) }
    var salesBreakdownTarget by remember { mutableStateOf<SalesBreakdownTarget?>(null) }

    var notificationsEnabled by remember {
        mutableStateOf(SellerOrderNotifier.hasNotificationPermission(context))
    }
    var hasAutoPromptedNotifications by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted
    }

    LaunchedEffect(Unit) {
        SellerOrderNotifier.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsEnabled &&
            !hasAutoPromptedNotifications
        ) {
            hasAutoPromptedNotifications = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openOrdersSignal) {
        if (openOrdersSignal > 0) {
            salesBreakdownTarget = null
            selectedTab = SellerDashboardTab.ORDERS
        }
    }

    val sellerSarees = (sareesState as? UiState.Success)?.data.orEmpty()
    val sellerOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val pendingSellerOrdersCount by remember(sellerOrders) {
        derivedStateOf { sellerOrders.count { !it.resolvedStatus().isTerminal } }
    }
    val hasUnseenOrders = unseenNewOrderIds.isNotEmpty()
    val topAlertCount = if (hasUnseenOrders) unseenNewOrderIds.size else pendingSellerOrdersCount

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                PortalTopBar(
                    profile = profile,
                    onOpenAccount = onOpenAccount,
                    orderAlertCount = topAlertCount,
                    hasNewUnseenOrder = hasUnseenOrders,
                    onOpenOrderAlerts = { selectedTab = SellerDashboardTab.ORDERS }
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        SellerDashboardTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                SellerDashboardTab.STUDIO -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
                                SellerDashboardTab.INVENTORY -> Icons.Outlined.Inventory2
                                SellerDashboardTab.ORDERS -> if (selected) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
                                SellerDashboardTab.PROFILE -> if (selected) Icons.Filled.Storefront else Icons.Outlined.Storefront
                                SellerDashboardTab.ADVISOR -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab == SellerDashboardTab.ORDERS) {
                                                if (hasUnseenOrders) {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.error,
                                                        contentColor = MaterialTheme.colorScheme.onError,
                                                        modifier = Modifier.testTag("seller_orders_new_badge")
                                                    ) {
                                                        Text(
                                                            text = "${unseenNewOrderIds.size} NEW",
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                } else if (pendingSellerOrdersCount > 0) {
                                                    Badge { Text("$pendingSellerOrdersCount") }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("seller_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == SellerDashboardTab.STUDIO || selectedTab == SellerDashboardTab.INVENTORY) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingSaree = null
                            showSareeSheet = true
                        },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Add Saree") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_saree_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SellerDashboardTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                SellerDashboardTab.STUDIO -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
                                SellerDashboardTab.INVENTORY -> Icons.Outlined.Inventory2
                                SellerDashboardTab.ORDERS -> if (selected) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
                                SellerDashboardTab.PROFILE -> if (selected) Icons.Filled.Storefront else Icons.Outlined.Storefront
                                SellerDashboardTab.ADVISOR -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab == SellerDashboardTab.ORDERS) {
                                                if (hasUnseenOrders) {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.error,
                                                        contentColor = MaterialTheme.colorScheme.onError,
                                                        modifier = Modifier.testTag("seller_rail_orders_new_badge")
                                                    ) {
                                                        Text(
                                                            text = "${unseenNewOrderIds.size} NEW",
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                } else if (pendingSellerOrdersCount > 0) {
                                                    Badge { Text("$pendingSellerOrdersCount") }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("seller_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = hasUnseenOrders && selectedTab != SellerDashboardTab.ORDERS,
                        enter = expandVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        NewOrderAlertBanner(
                            unseenCount = unseenNewOrderIds.size,
                            latestOrder = latestIncomingOrders.firstOrNull(),
                            onViewOrders = { selectedTab = SellerDashboardTab.ORDERS },
                            onDismiss = { onAcknowledgeNewOrders(null) },
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                    when (selectedTab) {
                        SellerDashboardTab.STUDIO -> SellerStudioContent(
                            profile = profile,
                            sareesState = sareesState,
                            ordersState = ordersState,
                            unseenNewOrderIds = unseenNewOrderIds,
                            isBusy = isBusy,
                            onEditMapLocation = { showMapLocationDialog = true },
                            onAddSareeClick = {
                                editingSaree = null
                                showSareeSheet = true
                            },
                            onQuickAddHeritageCollection = onQuickAddHeritageCollection,
                            onEditSaree = { saree ->
                                editingSaree = saree
                                showSareeSheet = true
                            },
                            onTogglePublished = onToggleSareePublished,
                            onOpenInventory = { selectedTab = SellerDashboardTab.INVENTORY },
                            onOpenOrders = { selectedTab = SellerDashboardTab.ORDERS },
                            onOpenSellerProfile = { selectedTab = SellerDashboardTab.PROFILE },
                            onOpenBreakdown = { salesBreakdownTarget = it },
                            onAdvanceOrder = { order, nextStatus ->
                                orderForNote = order to nextStatus
                            }
                        )
                        SellerDashboardTab.INVENTORY -> SellerInventoryContent(
                            sareesState = sareesState,
                            ordersState = ordersState,
                            isBusy = isBusy,
                            onAddSareeClick = {
                                editingSaree = null
                                showSareeSheet = true
                            },
                            onQuickAddHeritageCollection = onQuickAddHeritageCollection,
                            onEditSaree = { saree ->
                                editingSaree = saree
                                showSareeSheet = true
                            },
                            onAdjustStock = onAdjustStock,
                            onTogglePublished = onToggleSareePublished,
                            onDeleteRequest = { deleteCandidate = it }
                        )
                        SellerDashboardTab.ORDERS -> SellerIncomingOrdersContent(
                            ordersState = ordersState,
                            unseenNewOrderIds = unseenNewOrderIds,
                            notificationsEnabled = notificationsEnabled,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onAcknowledgeNewOrders = { onAcknowledgeNewOrders(null) },
                            onAdvanceOrder = { order, nextStatus ->
                                orderForNote = order to nextStatus
                            }
                        )
                        SellerDashboardTab.PROFILE -> SellerProfileScreen(
                            userProfile = profile,
                            sellerProfileState = sellerProfileState,
                            isBusy = isBusy,
                            onSaveSellerProfile = onSaveSellerProfile
                        )
                        SellerDashboardTab.ADVISOR -> SareeChatScreen(
                            profile = profile,
                            liveSarees = sellerSarees,
                            onOpenSaree = { saree ->
                                editingSaree = saree
                                showSareeSheet = true
                            }
                        )
                    }
                    }
                }
            }
        }
    }

    if (showSareeSheet) {
        AddEditSareeSheet(
            existingSaree = editingSaree,
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showSareeSheet = false },
            onSave = { sareeId, shopName, brandLogoKey, sellerEmail, sellerPhone, sellerAddress, title, fabric, origin, color, blouse, price, mrp, stock, existingStock, existingAdded, pub, img, desc, lat, lng, mapLoc ->
                onSaveSaree(
                    sareeId, shopName, brandLogoKey, sellerEmail, sellerPhone, sellerAddress, title, fabric, origin, color,
                    blouse, price, mrp, stock, existingStock, existingAdded, pub, img, desc, lat, lng, mapLoc
                ) {
                    showSareeSheet = false
                }
            }
        )
    }

    if (showMapLocationDialog) {
        SellerMapLocationDialog(
            initialLatitude = profile.latitude,
            initialLongitude = profile.longitude,
            initialLabel = profile.mapLocationLabel,
            isBusy = isBusy,
            onSave = { lat, lng, label ->
                onUpdateSellerLocation(lat, lng, label) {
                    showMapLocationDialog = false
                }
            },
            onDismiss = { showMapLocationDialog = false }
        )
    }

    salesBreakdownTarget?.let { target ->
        SellerSalesBreakdownScreen(
            sarees = sellerSarees,
            orders = sellerOrders,
            initialTarget = target,
            isBusy = isBusy,
            onAdvanceOrder = { order, nextStatus ->
                orderForNote = order to nextStatus
            },
            onBack = { salesBreakdownTarget = null }
        )
    }

    orderForNote?.let { (order, nextStatus) ->
        var noteText by remember(order.id, nextStatus) {
            mutableStateOf(
                when (nextStatus) {
                    OrderStatus.CONFIRMED -> "Stock verified & reserved for packing."
                    OrderStatus.DISPATCHED -> "Dispatched in protective zari silk box."
                    OrderStatus.DELIVERED -> "Delivered to buyer."
                    OrderStatus.CANCELLED -> "Order cancelled by seller."
                    OrderStatus.PENDING -> ""
                }
            )
        }
        val hasValidBuyerPhone = normalizeWhatsAppNumber(order.buyerPhone) != null
        var notifyBuyerWhatsApp by remember(order.id, nextStatus) {
            mutableStateOf(hasValidBuyerPhone && nextStatus != OrderStatus.CANCELLED)
        }
        AlertDialog(
            onDismissRequest = { orderForNote = null },
            title = { Text("${nextStatus.displayLabel} Order ${order.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${order.sareeTitle} × ${order.quantity} pcs for ${order.buyerName} (${order.deliveryCity})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(200) },
                        label = { Text("Dispatch / Packing Note") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_order_note_input")
                    )
                    if (hasValidBuyerPhone) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notify Buyer via WhatsApp",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Send ${nextStatus.displayLabel.lowercase()} update to ${order.buyerPhone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notifyBuyerWhatsApp,
                                onCheckedChange = { notifyBuyerWhatsApp = it },
                                modifier = Modifier.testTag("seller_notify_buyer_whatsapp_switch")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdvanceOrderStatus(order, nextStatus, noteText)
                        if (notifyBuyerWhatsApp && hasValidBuyerPhone) {
                            openWhatsAppChat(
                                context = context,
                                rawPhone = order.buyerPhone,
                                message = buildSellerOrderUpdateWhatsAppMessage(
                                    order = order,
                                    status = nextStatus,
                                    customNote = noteText
                                )
                            )
                        }
                        orderForNote = null
                    },
                    modifier = Modifier.testTag("confirm_seller_order_action")
                ) {
                    Text("Confirm ${nextStatus.displayLabel}")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderForNote = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    deleteCandidate?.let { saree ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Saree Listing?") },
            text = { Text("Remove \"${saree.title}\" from your store? Existing buyer orders remain preserved.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSaree(saree.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun SellerStudioContent(
    profile: UserProfile,
    sareesState: UiState<List<SareeItem>>,
    ordersState: UiState<List<SareeOrder>>,
    unseenNewOrderIds: Set<String>,
    isBusy: Boolean,
    onEditMapLocation: () -> Unit,
    onAddSareeClick: () -> Unit,
    onQuickAddHeritageCollection: () -> Unit,
    onEditSaree: (SareeItem) -> Unit,
    onTogglePublished: (SareeItem, Boolean) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenSellerProfile: () -> Unit,
    onOpenBreakdown: (SalesBreakdownTarget) -> Unit,
    onAdvanceOrder: (SareeOrder, OrderStatus) -> Unit
) {
    val context = LocalContext.current
    var showAllActiveListings by rememberSaveable { mutableStateOf(false) }

    if (sareesState is UiState.Loading || ordersState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val sarees = (sareesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val errorMsg = (sareesState as? UiState.Error)?.message ?: (ordersState as? UiState.Error)?.message

    val activeListings by remember(sarees) {
        derivedStateOf { sarees.filter { it.published } }
    }
    val draftListingsCount by remember(sarees) {
        derivedStateOf { sarees.count { !it.published } }
    }
    val activeOrders by remember(orders) {
        derivedStateOf { orders.filter { it.resolvedStatus() != OrderStatus.CANCELLED } }
    }
    val totalRevenue by remember(activeOrders) {
        derivedStateOf { activeOrders.sumOf { it.totalAmount } }
    }
    val incomingQty by remember(orders) {
        derivedStateOf {
            orders.filter {
                val st = it.resolvedStatus()
                st == OrderStatus.PENDING || st == OrderStatus.CONFIRMED || st == OrderStatus.DISPATCHED
            }.sumOf { it.quantity }
        }
    }
    val lowStockCount by remember(sarees) {
        derivedStateOf { sarees.count { it.stockCount <= 3L } }
    }
    val availableStock by remember(sarees) {
        derivedStateOf { sarees.sumOf { it.stockCount } }
    }
    val urgentOrders by remember(orders) {
        derivedStateOf { orders.filter { !it.resolvedStatus().isTerminal }.take(5) }
    }
    val salesBySareeId by remember(activeOrders) {
        derivedStateOf {
            activeOrders.groupBy { it.sareeId }
                .mapValues { (_, list) -> list.sumOf { it.quantity } to list.sumOf { it.totalAmount } }
        }
    }
    val displayedActiveListings = if (showAllActiveListings) {
        activeListings
    } else {
        activeListings.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("seller_central_dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (errorMsg != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Centralized Boutique Command & Quick-Action Bar
        item(key = "dashboard_quick_actions_hero") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Boutique Command Dashboard",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activeListings.size} active listings • $draftListingsCount drafts • $availableStock pcs in stock",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAddSareeClick,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("studio_add_live_saree_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Saree")
                        }
                        OutlinedButton(
                            onClick = onQuickAddHeritageCollection,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("studio_quick_add_heritage_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quick Heritage")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenSellerProfile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("studio_open_seller_profile_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Boutique Business & Contact Profile")
                    }
                }
            }
        }

        // KPI Summary Tiles
        item(key = "dashboard_kpis_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Total Sales",
                    value = formatInr(totalRevenue),
                    subtitle = "${activeOrders.size} active orders",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Active Listings",
                    value = "${activeListings.size} live",
                    subtitle = "$availableStock pcs • $draftListingsCount drafts",
                    icon = Icons.Filled.Storefront,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "dashboard_kpis_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Incoming Orders",
                    value = "$incomingQty pcs",
                    subtitle = "Orders awaiting fulfillment",
                    icon = Icons.Filled.PendingActions,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Low Stock",
                    value = "$lowStockCount",
                    subtitle = "SKUs ≤ 3 pieces",
                    icon = Icons.Filled.WarningAmber,
                    accentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Total Sales Volume Charts (7-Day Bar Chart + Product Type Donut Chart)
        item(key = "dashboard_sales_volume_charts") {
            SellerSalesVolumeChartsCard(
                sarees = sarees,
                orders = orders,
                onOpenBreakdown = onOpenBreakdown
            )
        }

        // Active Product Listings Section directly in Centralized Dashboard
        item(key = "dashboard_active_listings_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Active Product Listings (${activeListings.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Visible to Buyers in real time by Product Type",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onOpenInventory,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Manage All")
                }
            }
        }

        if (activeListings.isEmpty()) {
            item(key = "dashboard_active_listings_empty") {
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
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No active saree listings live yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Add a custom saree listing or quick-add the Heritage Collection to publish live products.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onAddSareeClick,
                            enabled = !isBusy,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Saree Inventory")
                        }
                    }
                }
            }
        } else {
            items(displayedActiveListings, key = { "dash_active_${it.id}" }) { saree ->
                val (soldQty, soldRev) = salesBySareeId[saree.id] ?: (0L to 0L)
                DashboardActiveListingCard(
                    saree = saree,
                    soldQty = soldQty,
                    soldRevenue = soldRev,
                    isBusy = isBusy,
                    onEdit = { onEditSaree(saree) },
                    onPause = { onTogglePublished(saree, false) }
                )
            }
            if (activeListings.size > 4) {
                item(key = "dashboard_active_listings_toggle") {
                    OutlinedButton(
                        onClick = { showAllActiveListings = !showAllActiveListings },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_toggle_all_active_listings")
                    ) {
                        Text(
                            if (showAllActiveListings) {
                                "Show Fewer Active Listings"
                            } else {
                                "Show All ${activeListings.size} Active Listings"
                            }
                        )
                    }
                }
            }
        }

        // Orders Needing Action
        item(key = "dashboard_orders_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Orders Needing Action", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = onOpenOrders,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("View All (${orders.size})")
                }
            }
        }

        if (urgentOrders.isEmpty()) {
            item(key = "dashboard_orders_empty") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("No pending orders", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "When Buyers place orders on your sarees, they auto-sync into Inventory & Orders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(urgentOrders, key = { it.id }) { order ->
                SellerOrderCard(
                    order = order,
                    isNewOrder = order.id in unseenNewOrderIds,
                    onAdvanceOrder = onAdvanceOrder
                )
            }
        }

        // Boutique Google Map Location
        item(key = "dashboard_map_location_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Boutique Google Map Location",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    profile.mapLocationLabel.isNotBlank() -> profile.mapLocationLabel
                                    profile.latitude != 0.0 || profile.longitude != 0.0 -> String.format(
                                        Locale.US,
                                        "GPS Pin: %.5f, %.5f",
                                        profile.latitude,
                                        profile.longitude
                                    )
                                    else -> "Pin your store's Google Map location so Buyers can locate your boutique."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onEditMapLocation,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_open_map_dialog_button")
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (profile.hasMapPin()) "Update Map Pin" else "Add Map Location")
                        }
                        if (profile.hasMapPin()) {
                            OutlinedButton(
                                onClick = {
                                    openGoogleMapsLocation(
                                        context = context,
                                        latitude = profile.latitude,
                                        longitude = profile.longitude,
                                        label = profile.mapLocationLabel.ifBlank { profile.shopName }
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Open Maps")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardActiveListingCard(
    saree: SareeItem,
    soldQty: Long,
    soldRevenue: Long,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onPause: () -> Unit
) {
    val isLowStock = saree.stockCount <= 3L
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_active_listing_${saree.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SareeArtworkImage(
                imageValue = saree.resolvedImageRaw(),
                contentDescription = saree.title,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = saree.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = saree.resolvedProductType(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = if (isLowStock) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${saree.stockCount} pcs left",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLowStock) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (soldQty > 0L) {
                        "${formatInr(saree.price)} • $soldQty sold (${formatInr(soldRevenue)})"
                    } else {
                        "${formatInr(saree.price)} • ${saree.weaveOrigin}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onEdit,
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_edit_saree_${saree.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit ${saree.title}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = onPause,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_pause_saree_${saree.id}")
                ) {
                    Text(
                        text = "Pause",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NewOrderAlertBanner(
    unseenCount: Int,
    latestOrder: SareeOrder?,
    onViewOrders: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("seller_new_order_alert_banner"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.error
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "New order received",
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.error,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (unseenCount > 1) "$unseenCount NEW ORDERS" else "NEW ORDER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = latestOrder?.orderNumber.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Text(
                    text = if (latestOrder != null) {
                        "${latestOrder.buyerName} • ${latestOrder.sareeTitle} (${formatInr(latestOrder.totalAmount)})"
                    } else {
                        "Tap to inspect new incoming buyer orders."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onViewOrders,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("seller_banner_view_orders_button")
            ) {
                Text("View", fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("seller_banner_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss new order alert",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun SellerIncomingOrdersContent(
    ordersState: UiState<List<SareeOrder>>,
    unseenNewOrderIds: Set<String>,
    notificationsEnabled: Boolean,
    onRequestNotifications: () -> Unit,
    onAcknowledgeNewOrders: () -> Unit,
    onAdvanceOrder: (SareeOrder, OrderStatus) -> Unit
) {
    var statusFilter by rememberSaveable { mutableStateOf("All") }

    if (ordersState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val filtered by remember(orders, statusFilter) {
        derivedStateOf {
            orders.filter { order ->
                statusFilter == "All" || order.resolvedStatus().displayLabel == statusFilter
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "seller_orders_live_header") {
            Surface(
                color = if (unseenNewOrderIds.isNotEmpty()) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (unseenNewOrderIds.isNotEmpty()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (unseenNewOrderIds.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (unseenNewOrderIds.isNotEmpty()) {
                                    "${unseenNewOrderIds.size} New Incoming Order(s)"
                                } else {
                                    "Live Order Listener Active"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (notificationsEnabled) {
                                    "Real-time push alerts & badges enabled"
                                } else {
                                    "In-app badges active • Enable push alerts for background notices"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (unseenNewOrderIds.isNotEmpty()) {
                        TextButton(
                            onClick = onAcknowledgeNewOrders,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("seller_mark_orders_seen_button")
                        ) {
                            Text("Mark Seen")
                        }
                    } else if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = onRequestNotifications,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("seller_enable_push_alerts_button")
                        ) {
                            Text("Enable Push")
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Pending", "Confirmed", "Dispatched", "Delivered", "Cancelled")) { label ->
                    FilterChip(
                        selected = statusFilter == label,
                        onClick = { statusFilter = label },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No orders in $statusFilter", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Buyer orders placed on your sarees will stream here in real time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                SellerOrderCard(
                    order = order,
                    isNewOrder = order.id in unseenNewOrderIds,
                    onAdvanceOrder = onAdvanceOrder
                )
            }
        }
    }
}

@Composable
private fun SellerOrderCard(
    order: SareeOrder,
    isNewOrder: Boolean = false,
    onAdvanceOrder: (SareeOrder, OrderStatus) -> Unit
) {
    val status = order.resolvedStatus()
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isNewOrder) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (isNewOrder) 1.5.dp else 1.dp,
            color = if (isNewOrder) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.orderNumber} • Buyer: ${order.buyerName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isNewOrder) {
                        Surface(
                            color = MaterialTheme.colorScheme.error,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "NEW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onError,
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
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(order.sareeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${order.quantity} pcs × ${formatInr(order.unitPrice)} = ${formatInr(order.totalAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Ship to: ${order.deliveryAddress}, ${order.deliveryCity} • ${order.buyerPhone}" +
                            if (order.buyerEmail.isNotBlank()) " • ${order.buyerEmail}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (order.sellerNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Dispatch Note: ${order.sellerNote}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (!status.isTerminal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WhatsAppQuickIconButton(
                        sellerPhone = order.buyerPhone,
                        prefilledMessage = buildSellerOrderUpdateWhatsAppMessage(order),
                        contentDescription = "Message buyer ${order.buyerName} on WhatsApp",
                        testTag = "seller_order_whatsapp_${order.id}"
                    )
                    val nextStatus = when (status) {
                        OrderStatus.PENDING -> OrderStatus.CONFIRMED
                        OrderStatus.CONFIRMED -> OrderStatus.DISPATCHED
                        OrderStatus.DISPATCHED -> OrderStatus.DELIVERED
                        OrderStatus.DELIVERED, OrderStatus.CANCELLED -> null
                    }
                    if (nextStatus != null) {
                        Button(
                            onClick = { onAdvanceOrder(order, nextStatus) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_advance_${order.id}")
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
                    if (status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED) {
                        OutlinedButton(
                            onClick = { onAdvanceOrder(order, OrderStatus.CANCELLED) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                WhatsAppCompactButton(
                    sellerPhone = order.buyerPhone,
                    prefilledMessage = buildSellerOrderUpdateWhatsAppMessage(order),
                    label = "WhatsApp Buyer (${order.buyerName})",
                    testTag = "seller_order_whatsapp_${order.id}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
