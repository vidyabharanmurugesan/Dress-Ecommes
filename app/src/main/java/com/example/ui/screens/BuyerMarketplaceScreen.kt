package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalMall
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.whatsapp.buildAutoBuyerOrderWhatsAppMessage
import com.example.data.whatsapp.normalizeWhatsAppNumber
import com.example.data.whatsapp.openWhatsAppChat
import com.example.data.whatsapp.resolveSellerWhatsAppPhone
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BuyerOrderSheet
import com.example.ui.components.OrderPlacedWhatsAppDialog
import com.example.ui.components.PortalTopBar
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.SareeCatalogEmptyCard
import com.example.ui.components.SareeCatalogNoMatchCard
import com.example.ui.components.SareeRatingBadge
import com.example.ui.components.SareeSearchBar
import com.example.ui.components.SareeSortDropdown
import com.example.ui.components.SareeSortOption
import com.example.ui.components.formatInr
import com.example.ui.components.groupedSareeProductCatalogItems
import com.example.ui.components.matchesSearchAndCategory
import com.example.ui.components.sareeProductCatalogItems
import com.example.ui.components.sortedByOption
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private data class OrderWhatsAppDispatchState(
    val orderNumber: String,
    val sareeTitle: String,
    val shopName: String,
    val sellerPhone: String,
    val whatsAppMessage: String,
    val autoLaunchAttempted: Boolean,
    val launchErrorMessage: String?
)

enum class BuyerTab(val label: String) {
    MARKETPLACE("Explore"),
    WISHLIST("Wishlist"),
    ORDERS("History"),
    STYLIST("Concierge")
}

@Composable
fun BuyerMarketplaceScreen(
    profile: UserProfile,
    marketplaceState: UiState<List<SareeItem>>,
    ordersState: UiState<List<SareeOrder>>,
    wishlistState: UiState<List<WishlistItem>>,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    currentUserId: String = "",
    openOrderHistorySignal: Int = 0,
    onOpenAccount: () -> Unit,
    onEditAddress: () -> Unit = onOpenAccount,
    onToggleWishlist: (SareeItem, Boolean) -> Unit,
    onClearWishlist: () -> Unit = {},
    onPlaceOrder: (
        saree: SareeItem,
        buyerName: String,
        buyerEmail: String,
        buyerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        quantity: Long,
        resolvedSellerPhone: String,
        onComplete: (orderNumber: String) -> Unit
    ) -> Unit,
    onCancelOrder: (SareeOrder) -> Unit,
    onObserveSellerProfile: (String) -> Flow<SellerProfile?> = { flowOf(null) },
    onSubmitReview: (sareeId: String, rating: Int, comment: String, isUpdate: Boolean) -> Unit = { _, _, _, _ -> },
    onDeleteReview: (sareeId: String) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(BuyerTab.MARKETPLACE) }
    var globalQuery by rememberSaveable { mutableStateOf("") }
    var fabricFilter by rememberSaveable { mutableStateOf("All") }
    var sortOption by rememberSaveable { mutableStateOf(SareeSortOption.NEWEST_ARRIVALS) }
    var selectedDetailSareeId by rememberSaveable { mutableStateOf<String?>(null) }
    var fallbackDetailSaree by remember { mutableStateOf<SareeItem?>(null) }
    var orderSaree by remember { mutableStateOf<SareeItem?>(null) }
    var completedOrderWhatsApp by remember { mutableStateOf<OrderWhatsAppDispatchState?>(null) }

    LaunchedEffect(openOrderHistorySignal) {
        if (openOrderHistorySignal > 0) {
            globalQuery = ""
            selectedDetailSareeId = null
            fallbackDetailSaree = null
            selectedTab = BuyerTab.ORDERS
        }
    }

    val wishlist = (wishlistState as? UiState.Success)?.data.orEmpty()
    val wishlistIds by remember(wishlist) {
        derivedStateOf { wishlist.map { it.sareeId }.toSet() }
    }
    val allSarees = (marketplaceState as? UiState.Success)?.data.orEmpty()
    val activeDetailSaree = remember(selectedDetailSareeId, allSarees, fallbackDetailSaree) {
        selectedDetailSareeId?.let { id ->
            allSarees.firstOrNull { it.id == id } ?: fallbackDetailSaree
        }
    }
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val activeOrdersCount by remember(orders) {
        derivedStateOf { orders.count { !it.resolvedStatus().isTerminal } }
    }

    val liveProductTypesWithCount by remember(allSarees) {
        derivedStateOf {
            allSarees.groupBy { it.resolvedProductType() }
                .entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<SareeItem>>> { it.value.size }
                        .thenBy { it.key.lowercase() }
                )
                .map { it.key to it.value.size }
        }
    }
    val inStockCount by remember(allSarees) {
        derivedStateOf { allSarees.count { it.stockCount > 0L } }
    }
    LaunchedEffect(liveProductTypesWithCount) {
        if (fabricFilter !in listOf("All", "In Stock") &&
            liveProductTypesWithCount.none { it.first.equals(fabricFilter, ignoreCase = true) }
        ) {
            fabricFilter = "All"
        }
    }

    val globalFilteredSarees by remember(allSarees, globalQuery, fabricFilter, sortOption) {
        derivedStateOf {
            allSarees
                .filter { item ->
                    item.matchesSearchAndCategory(
                        rawQuery = globalQuery,
                        selectedCategory = fabricFilter,
                        exactProductType = fabricFilter !in listOf("All", "In Stock")
                    )
                }
                .sortedByOption(sortOption)
        }
    }

    val showGlobalOverlaySearch = selectedTab != BuyerTab.MARKETPLACE && globalQuery.isNotBlank()
    BackHandler(enabled = showGlobalOverlaySearch) {
        globalQuery = ""
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                PortalTopBar(
                    profile = profile,
                    onOpenAccount = onOpenAccount
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        BuyerTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                BuyerTab.MARKETPLACE -> if (selected) Icons.Filled.LocalMall else Icons.Outlined.LocalMall
                                BuyerTab.WISHLIST -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                                BuyerTab.ORDERS -> if (selected) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
                                BuyerTab.STYLIST -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                            }
                            val badgeCount = when (tab) {
                                BuyerTab.WISHLIST -> wishlist.size
                                BuyerTab.ORDERS -> activeOrdersCount
                                BuyerTab.MARKETPLACE, BuyerTab.STYLIST -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text("$badgeCount") }
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("buyer_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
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
                        BuyerTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                BuyerTab.MARKETPLACE -> if (selected) Icons.Filled.LocalMall else Icons.Outlined.LocalMall
                                BuyerTab.WISHLIST -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                                BuyerTab.ORDERS -> if (selected) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
                                BuyerTab.STYLIST -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                            }
                            val badgeCount = when (tab) {
                                BuyerTab.WISHLIST -> wishlist.size
                                BuyerTab.ORDERS -> activeOrdersCount
                                BuyerTab.MARKETPLACE, BuyerTab.STYLIST -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text("$badgeCount") }
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("buyer_rail_${tab.name.lowercase()}")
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
                    // Persistent Global Search Bar accessible from any Buyer Portal tab
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 760.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SareeSearchBar(
                                    query = globalQuery,
                                    onQueryChange = { globalQuery = it },
                                    placeholderText = "Search all sarees by name or material (Silk, Organza)…",
                                    testTag = "buyer_global_search"
                                )
                                if (globalQuery.isNotBlank()) {
                                    Text(
                                        text = "Global live search • ${globalFilteredSarees.size} match(es) in ${allSarees.size} sarees",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("buyer_global_search_status")
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (showGlobalOverlaySearch) {
                            GlobalBuyerSearchResultsContent(
                                query = globalQuery,
                                totalLiveCount = allSarees.size,
                                inStockCount = inStockCount,
                                liveProductTypesWithCount = liveProductTypesWithCount,
                                fabricFilter = fabricFilter,
                                sortOption = sortOption,
                                filteredSarees = globalFilteredSarees,
                                wishlistIds = wishlistIds,
                                activeTabLabel = selectedTab.label,
                                onFabricFilterChange = { fabricFilter = it },
                                onSortOptionChange = { sortOption = it },
                                onResetFilters = {
                                    globalQuery = ""
                                    fabricFilter = "All"
                                },
                                onCloseGlobalSearch = { globalQuery = "" },
                                onSelectSaree = { saree ->
                                    selectedDetailSareeId = saree.id
                                    fallbackDetailSaree = saree
                                },
                                onBuySaree = { orderSaree = it },
                                onToggleWishlist = onToggleWishlist
                            )
                        } else {
                            when (selectedTab) {
                                BuyerTab.MARKETPLACE -> BuyerExploreContent(
                                    profile = profile,
                                    marketplaceState = marketplaceState,
                                    query = globalQuery,
                                    fabricFilter = fabricFilter,
                                    sortOption = sortOption,
                                    liveProductTypesWithCount = liveProductTypesWithCount,
                                    inStockCount = inStockCount,
                                    filtered = globalFilteredSarees,
                                    wishlistIds = wishlistIds,
                                    onFabricFilterChange = { fabricFilter = it },
                                    onSortOptionChange = { sortOption = it },
                                    onResetSearchAndFilter = {
                                        globalQuery = ""
                                        fabricFilter = "All"
                                    },
                                    onEditAddress = onEditAddress,
                                    onSelectSaree = { saree ->
                                        selectedDetailSareeId = saree.id
                                        fallbackDetailSaree = saree
                                    },
                                    onBuySaree = { orderSaree = it },
                                    onToggleWishlist = onToggleWishlist
                                )
                                BuyerTab.WISHLIST -> BuyerWishlistSection(
                                    wishlistState = wishlistState,
                                    allSarees = allSarees,
                                    isBusy = isBusy,
                                    onOpenSaree = { saree ->
                                        selectedDetailSareeId = saree.id
                                        fallbackDetailSaree = saree
                                    },
                                    onOrderSaree = { orderSaree = it },
                                    onRemoveWishlist = { item ->
                                        val live = allSarees.firstOrNull { it.id == item.sareeId }
                                            ?: SareeItem(
                                                id = item.sareeId,
                                                title = item.title,
                                                sellerShopName = item.sellerShopName,
                                                price = item.price,
                                                imageKey = item.imageKey
                                            )
                                        onToggleWishlist(live, true)
                                    },
                                    onClearWishlist = onClearWishlist,
                                    onExplore = { selectedTab = BuyerTab.MARKETPLACE }
                                )
                                BuyerTab.ORDERS -> OrderHistorySection(
                                    ordersState = ordersState,
                                    allSarees = allSarees,
                                    isBusy = isBusy,
                                    onExploreSarees = { selectedTab = BuyerTab.MARKETPLACE },
                                    onOpenSareeDetail = { saree ->
                                        selectedDetailSareeId = saree.id
                                        fallbackDetailSaree = saree
                                    },
                                    onBuyAgain = { orderSaree = it },
                                    onCancelOrder = onCancelOrder
                                )
                                BuyerTab.STYLIST -> SareeChatScreen(
                                    profile = profile,
                                    liveSarees = allSarees,
                                    wishlistIds = wishlistIds,
                                    onOpenSaree = { saree ->
                                        selectedDetailSareeId = saree.id
                                        fallbackDetailSaree = saree
                                    },
                                    onToggleWishlist = onToggleWishlist
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    activeDetailSaree?.let { saree ->
        val isSaved = saree.id in wishlistIds
        SareeDetailScreen(
            saree = saree,
            isWishlisted = isSaved,
            currentUserId = currentUserId,
            buyerName = profile.displayName,
            isBusy = isBusy,
            onBack = {
                selectedDetailSareeId = null
                fallbackDetailSaree = null
            },
            onToggleWishlist = { onToggleWishlist(saree, isSaved) },
            onBuyNow = { orderSaree = saree },
            onObserveSellerProfile = onObserveSellerProfile,
            onSubmitReview = { rating, comment, isUpdate ->
                onSubmitReview(saree.id, rating, comment, isUpdate)
            },
            onDeleteReview = { onDeleteReview(saree.id) }
        )
    }

    orderSaree?.let { saree ->
        val sellerProfileFlow = remember(saree.sellerId) { onObserveSellerProfile(saree.sellerId) }
        val liveSellerProfile by sellerProfileFlow.collectAsStateWithLifecycle(initialValue = null)
        val resolvedSellerPhone = resolveSellerWhatsAppPhone(
            liveSellerProfile?.resolvedWhatsApp().orEmpty(),
            saree.sellerPhone
        )
        val resolvedShopName = liveSellerProfile?.businessName?.ifBlank { saree.sellerShopName }
            ?: saree.sellerShopName

        BuyerOrderSheet(
            saree = saree.copy(sellerShopName = resolvedShopName),
            profile = profile,
            isBusy = isBusy,
            resolvedSellerPhone = resolvedSellerPhone,
            onDismiss = { orderSaree = null },
            onConfirmOrder = { buyerName, buyerEmail, buyerPhone, deliveryAddress, deliveryCity, qty, autoSendWhatsApp, buyerWhatsAppNote ->
                onPlaceOrder(
                    saree,
                    buyerName,
                    buyerEmail,
                    buyerPhone,
                    deliveryAddress,
                    deliveryCity,
                    qty,
                    resolvedSellerPhone
                ) { orderNumber ->
                    orderSaree = null
                    selectedDetailSareeId = null
                    fallbackDetailSaree = null
                    selectedTab = BuyerTab.ORDERS

                    val whatsAppMessage = buildAutoBuyerOrderWhatsAppMessage(
                        orderNumber = orderNumber,
                        saree = saree.copy(sellerShopName = resolvedShopName),
                        quantity = qty,
                        totalAmount = qty * saree.price,
                        buyerName = buyerName,
                        buyerPhone = buyerPhone,
                        buyerEmail = buyerEmail,
                        deliveryAddress = deliveryAddress,
                        deliveryCity = deliveryCity,
                        buyerNote = buyerWhatsAppNote
                    )
                    val launchError = if (autoSendWhatsApp && normalizeWhatsAppNumber(resolvedSellerPhone) != null) {
                        openWhatsAppChat(
                            context = context,
                            rawPhone = resolvedSellerPhone,
                            message = whatsAppMessage
                        ).exceptionOrNull()?.localizedMessage
                    } else {
                        null
                    }
                    completedOrderWhatsApp = OrderWhatsAppDispatchState(
                        orderNumber = orderNumber,
                        sareeTitle = saree.title,
                        shopName = resolvedShopName,
                        sellerPhone = resolvedSellerPhone,
                        whatsAppMessage = whatsAppMessage,
                        autoLaunchAttempted = autoSendWhatsApp && normalizeWhatsAppNumber(resolvedSellerPhone) != null,
                        launchErrorMessage = launchError
                    )
                }
            }
        )
    }

    completedOrderWhatsApp?.let { dispatch ->
        OrderPlacedWhatsAppDialog(
            orderNumber = dispatch.orderNumber,
            sareeTitle = dispatch.sareeTitle,
            shopName = dispatch.shopName,
            sellerPhone = dispatch.sellerPhone,
            whatsAppMessage = dispatch.whatsAppMessage,
            autoLaunchAttempted = dispatch.autoLaunchAttempted,
            launchErrorMessage = dispatch.launchErrorMessage,
            onViewOrderHistory = {
                completedOrderWhatsApp = null
                selectedTab = BuyerTab.ORDERS
            },
            onDismiss = { completedOrderWhatsApp = null }
        )
    }
}

@Composable
private fun GlobalBuyerSearchResultsContent(
    query: String,
    totalLiveCount: Int,
    inStockCount: Int,
    liveProductTypesWithCount: List<Pair<String, Int>>,
    fabricFilter: String,
    sortOption: SareeSortOption,
    filteredSarees: List<SareeItem>,
    wishlistIds: Set<String>,
    activeTabLabel: String,
    onFabricFilterChange: (String) -> Unit,
    onSortOptionChange: (SareeSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onCloseGlobalSearch: () -> Unit,
    onSelectSaree: (SareeItem) -> Unit,
    onBuySaree: (SareeItem) -> Unit,
    onToggleWishlist: (SareeItem, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("buyer_global_search_results"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "global_search_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Matching Sarees (${filteredSarees.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-time search across $totalLiveCount Firestore sarees",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onCloseGlobalSearch,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("buyer_global_search_back_to_tab")
                    ) {
                        Text("Back to $activeTabLabel")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "global_filter_all") {
                        FilterChip(
                            selected = fabricFilter == "All",
                            onClick = { onFabricFilterChange("All") },
                            label = { Text("All ($totalLiveCount)") }
                        )
                    }
                    item(key = "global_filter_in_stock") {
                        FilterChip(
                            selected = fabricFilter == "In Stock",
                            onClick = { onFabricFilterChange("In Stock") },
                            label = { Text("In Stock ($inStockCount)") }
                        )
                    }
                    items(liveProductTypesWithCount, key = { "global_type_${it.first.lowercase()}" }) { (productType, count) ->
                        FilterChip(
                            selected = fabricFilter.equals(productType, ignoreCase = true),
                            onClick = { onFabricFilterChange(productType) },
                            label = { Text("$productType ($count)") }
                        )
                    }
                }

                SareeSortDropdown(
                    selectedOption = sortOption,
                    onSelectOption = onSortOptionChange
                )
            }
        }

        if (totalLiveCount == 0) {
            item(key = "global_search_empty") {
                SareeCatalogEmptyCard()
            }
        } else if (filteredSarees.isEmpty()) {
            item(key = "global_search_no_match") {
                SareeCatalogNoMatchCard(
                    query = query,
                    selectedCategory = fabricFilter,
                    onResetFilters = onResetFilters
                )
            }
        } else {
            sareeProductCatalogItems(
                sarees = filteredSarees,
                wishlistIds = wishlistIds,
                onSareeClick = onSelectSaree,
                onToggleWishlist = onToggleWishlist,
                onBuySaree = onBuySaree
            )
        }
    }
}

@Composable
private fun BuyerExploreContent(
    profile: UserProfile,
    marketplaceState: UiState<List<SareeItem>>,
    query: String,
    fabricFilter: String,
    sortOption: SareeSortOption,
    liveProductTypesWithCount: List<Pair<String, Int>>,
    inStockCount: Int,
    filtered: List<SareeItem>,
    wishlistIds: Set<String>,
    onFabricFilterChange: (String) -> Unit,
    onSortOptionChange: (SareeSortOption) -> Unit,
    onResetSearchAndFilter: () -> Unit,
    onEditAddress: () -> Unit,
    onSelectSaree: (SareeItem) -> Unit,
    onBuySaree: (SareeItem) -> Unit,
    onToggleWishlist: (SareeItem, Boolean) -> Unit
) {
    if (marketplaceState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val sarees = (marketplaceState as? UiState.Success)?.data.orEmpty()
    val errorMsg = (marketplaceState as? UiState.Error)?.message

    // Buyer New Arrivals Scroll: strictly display the 7 newest products added by Sellers in real time
    val newArrivals by remember(sarees) {
        derivedStateOf {
            sarees.sortedByDescending { item ->
                (item.createdAt ?: item.updatedAt)?.toDate()?.time ?: 0L
            }.take(7)
        }
    }

    val isFiltering = query.isNotBlank() || fabricFilter != "All"

    val groupedByProductType by remember(filtered) {
        derivedStateOf { filtered.groupBy { it.resolvedProductType() } }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("saree_products_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "buyer_search_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "buyer_filter_all") {
                        FilterChip(
                            selected = fabricFilter == "All",
                            onClick = { onFabricFilterChange("All") },
                            label = { Text("All (${sarees.size})") },
                            modifier = Modifier.testTag("buyer_filter_all")
                        )
                    }
                    item(key = "buyer_filter_in_stock") {
                        FilterChip(
                            selected = fabricFilter == "In Stock",
                            onClick = { onFabricFilterChange("In Stock") },
                            label = { Text("In Stock ($inStockCount)") },
                            modifier = Modifier.testTag("buyer_filter_in_stock")
                        )
                    }
                    items(liveProductTypesWithCount, key = { "type_${it.first.lowercase()}" }) { (productType, count) ->
                        FilterChip(
                            selected = fabricFilter.equals(productType, ignoreCase = true),
                            onClick = { onFabricFilterChange(productType) },
                            label = { Text("$productType ($count)") },
                            modifier = Modifier.testTag("buyer_filter_${productType.lowercase().replace(' ', '_')}")
                        )
                    }
                }
                SareeSortDropdown(
                    selectedOption = sortOption,
                    onSelectOption = onSortOptionChange
                )
            }
        }

        if (!isFiltering) {
            item(key = "buyer_delivery_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEditAddress)
                        .testTag("buyer_delivery_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Deliver to ${profile.displayName} • ${profile.resolvedAddress()}, ${profile.city}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item(key = "buyer_hero_banner") {
                val featuredSaree = newArrivals.firstOrNull()
                Card(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clickable(enabled = featuredSaree != null) {
                            featuredSaree?.let(onSelectSaree)
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (featuredSaree != null) {
                            SareeArtworkImage(
                                imageValue = featuredSaree.resolvedImageRaw(),
                                contentDescription = featuredSaree.title,
                                showBottomScrim = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "LIVE MARKETPLACE • ${sarees.size} SAREES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = featuredSaree?.title ?: "Live Handloom Marketplace",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (featuredSaree != null) {
                                    "By ${featuredSaree.sellerShopName} • ${formatInr(featuredSaree.price)} • Tap to inspect"
                                } else {
                                    "Live sarees published by verified Sellers appear here in real time"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (errorMsg != null) {
            item(key = "buyer_error_banner") {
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

        if (!isFiltering && newArrivals.isNotEmpty()) {
            item(key = "buyer_new_arrivals") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                imageVector = Icons.Filled.NewReleases,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "New Arrivals",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${newArrivals.size} / 7 Latest",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("buyer_new_arrivals_scroll")
                    ) {
                        items(newArrivals, key = { "new_${it.id}" }) { saree ->
                            val isSaved = saree.id in wishlistIds
                            NewArrivalScrollCard(
                                saree = saree,
                                isWishlisted = isSaved,
                                onCardClick = { onSelectSaree(saree) },
                                onToggleWishlist = { onToggleWishlist(saree, isSaved) },
                                onBuyClick = { onBuySaree(saree) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "buyer_catalog_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFiltering) {
                        val scopeLabel = if (fabricFilter != "All") "$fabricFilter • " else ""
                        "$scopeLabel${filtered.size} Sarees"
                    } else {
                        "Collections by Product Type (${filtered.size})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (isFiltering) "Live Filter" else "LIVE SYNC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (sarees.isEmpty()) {
            item(key = "buyer_catalog_empty") {
                SareeCatalogEmptyCard()
            }
        } else if (filtered.isEmpty()) {
            item(key = "buyer_catalog_no_match") {
                SareeCatalogNoMatchCard(
                    query = query,
                    selectedCategory = fabricFilter,
                    onResetFilters = onResetSearchAndFilter
                )
            }
        } else if (!isFiltering) {
            groupedSareeProductCatalogItems(
                groupedSarees = groupedByProductType,
                wishlistIds = wishlistIds,
                onFilterProductType = onFabricFilterChange,
                onSareeClick = onSelectSaree,
                onToggleWishlist = onToggleWishlist,
                onBuySaree = onBuySaree
            )
        } else {
            sareeProductCatalogItems(
                sarees = filtered,
                wishlistIds = wishlistIds,
                onSareeClick = onSelectSaree,
                onToggleWishlist = onToggleWishlist,
                onBuySaree = onBuySaree
            )
        }
    }
}

@Composable
private fun NewArrivalScrollCard(
    saree: SareeItem,
    isWishlisted: Boolean,
    onCardClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onBuyClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(216.dp)
            .clickable(onClick = onCardClick)
            .testTag("new_arrival_card_${saree.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                SareeArtworkImage(
                    imageValue = saree.resolvedImageRaw(),
                    contentDescription = saree.title,
                    showBottomScrim = true,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "NEW",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                        tint = if (isWishlisted) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BrandLogoBadge(logoValue = saree.resolvedBrandLogoRaw(), size = 20.dp)
                    Text(
                        text = saree.sellerShopName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = saree.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${saree.fabric} • ${saree.weaveOrigin}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SareeRatingBadge(
                    averageRating = saree.resolvedAverageRating(),
                    reviewCount = saree.resolvedReviewCount()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatInr(saree.price),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = onBuyClick,
                        enabled = saree.stockCount > 0L,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (saree.stockCount > 0L) "Buy" else "Sold")
                    }
                }
            }
        }
    }
}
