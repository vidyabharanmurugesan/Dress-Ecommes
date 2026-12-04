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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SareeItem
import com.example.data.model.WishlistItem
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.formatInr
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

private enum class WishlistSortOption(val label: String) {
    RECENTLY_SAVED("Recently Saved"),
    PRICE_LOW_HIGH("Price: Low-High"),
    PRICE_HIGH_LOW("Price: High-Low")
}

@Composable
fun BuyerWishlistSection(
    wishlistState: UiState<List<WishlistItem>>,
    allSarees: List<SareeItem>,
    isBusy: Boolean,
    onOpenSaree: (SareeItem) -> Unit,
    onOrderSaree: (SareeItem) -> Unit,
    onRemoveWishlist: (WishlistItem) -> Unit,
    onClearWishlist: () -> Unit,
    onExplore: () -> Unit
) {
    if (wishlistState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val errorMsg = (wishlistState as? UiState.Error)?.message
    val wishlist = (wishlistState as? UiState.Success)?.data.orEmpty()
    val liveById = remember(allSarees) { allSarees.associateBy { it.id } }

    var activeFilter by rememberSaveable { mutableStateOf("All") }
    var sortOption by rememberSaveable { mutableStateOf(WishlistSortOption.RECENTLY_SAVED) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val availableMaterials by remember(wishlist, liveById) {
        derivedStateOf {
            wishlist.mapNotNull { liveById[it.sareeId]?.resolvedProductType() }
                .distinct()
                .sorted()
        }
    }
    LaunchedEffect(availableMaterials) {
        if (activeFilter !in listOf("All", "In Stock") &&
            availableMaterials.none { it.equals(activeFilter, ignoreCase = true) }
        ) {
            activeFilter = "All"
        }
    }

    val inStockCount by remember(wishlist, liveById) {
        derivedStateOf {
            wishlist.count { item -> (liveById[item.sareeId]?.stockCount ?: 0L) > 0L }
        }
    }

    val totalSavedValue by remember(wishlist, liveById) {
        derivedStateOf {
            wishlist.sumOf { item -> liveById[item.sareeId]?.price ?: item.price }
        }
    }

    val filteredWishlist by remember(wishlist, liveById, activeFilter, sortOption) {
        derivedStateOf {
            val filtered = wishlist.filter { item ->
                val live = liveById[item.sareeId]
                when (activeFilter) {
                    "All" -> true
                    "In Stock" -> live != null && live.stockCount > 0L
                    else -> live?.resolvedProductType()?.equals(activeFilter, ignoreCase = true) == true
                }
            }
            when (sortOption) {
                WishlistSortOption.RECENTLY_SAVED -> filtered
                WishlistSortOption.PRICE_LOW_HIGH -> filtered.sortedBy {
                    liveById[it.sareeId]?.price ?: it.price
                }
                WishlistSortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending {
                    liveById[it.sareeId]?.price ?: it.price
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("buyer_wishlist_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMsg != null) {
            item(key = "wishlist_error_banner") {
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

        item(key = "wishlist_summary_header") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Saved Sarees (${wishlist.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (wishlist.isEmpty()) {
                                "Synced to your account across devices via Firestore"
                            } else {
                                "$inStockCount in stock • Total ${formatInr(totalSavedValue)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (wishlist.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearConfirm = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wishlist_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear All", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        if (wishlist.isNotEmpty()) {
            item(key = "wishlist_filters_and_sort") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "wl_filter_all") {
                            FilterChip(
                                selected = activeFilter == "All",
                                onClick = { activeFilter = "All" },
                                label = { Text("All (${wishlist.size})") },
                                modifier = Modifier.testTag("wishlist_filter_all")
                            )
                        }
                        item(key = "wl_filter_in_stock") {
                            FilterChip(
                                selected = activeFilter == "In Stock",
                                onClick = { activeFilter = "In Stock" },
                                label = { Text("In Stock ($inStockCount)") },
                                modifier = Modifier.testTag("wishlist_filter_in_stock")
                            )
                        }
                        items(availableMaterials, key = { "wl_mat_$it" }) { material ->
                            FilterChip(
                                selected = activeFilter.equals(material, ignoreCase = true),
                                onClick = {
                                    activeFilter = if (activeFilter.equals(material, ignoreCase = true)) {
                                        "All"
                                    } else {
                                        material
                                    }
                                },
                                label = { Text(material) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WishlistSortOption.entries, key = { "wl_sort_${it.name}" }) { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { sortOption = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }
        }

        if (wishlist.isEmpty()) {
            item(key = "wishlist_empty_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Your wishlist is empty",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the heart icon on any saree in Explore, Search, or Detail view to save favorites to Firestore and revisit them anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onExplore,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wishlist_explore_button")
                        ) {
                            Text("Explore Sarees")
                        }
                    }
                }
            }
        } else if (filteredWishlist.isEmpty()) {
            item(key = "wishlist_no_filter_match") {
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
                        Text(
                            text = "No saved sarees match \"$activeFilter\"",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { activeFilter = "All" },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Show All Saved (${wishlist.size})")
                        }
                    }
                }
            }
        } else {
            items(filteredWishlist, key = { it.sareeId }) { item ->
                val liveSaree = liveById[item.sareeId]
                SavedSareeWishlistCard(
                    item = item,
                    liveSaree = liveSaree,
                    isBusy = isBusy,
                    onInspect = { liveSaree?.let(onOpenSaree) },
                    onOrder = { liveSaree?.let(onOrderSaree) },
                    onRemove = { onRemoveWishlist(item) }
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Saved Wishlist?") },
            text = {
                Text("Remove all ${wishlist.size} saved saree(s) from your wishlist? You can always save them again later.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearWishlist()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_wishlist_button")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun SavedSareeWishlistCard(
    item: WishlistItem,
    liveSaree: SareeItem?,
    isBusy: Boolean,
    onInspect: () -> Unit,
    onOrder: () -> Unit,
    onRemove: () -> Unit
) {
    val displayTitle = liveSaree?.title ?: item.title
    val displayShop = liveSaree?.sellerShopName ?: item.sellerShopName
    val displayPrice = liveSaree?.price ?: item.price
    val discount = liveSaree?.discountPercent() ?: 0
    val inStock = (liveSaree?.stockCount ?: 0L) > 0L
    val savedDateLabel = remember(item.createdAt) {
        val date = item.createdAt?.toDate()
        if (date != null) {
            "Saved ${SimpleDateFormat("dd MMM", Locale.US).format(date)}"
        } else {
            "Saved just now"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = liveSaree != null, onClick = onInspect)
            .testTag("wishlist_card_${item.sareeId}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                SareeArtworkImage(
                    imageValue = liveSaree?.resolvedImageRaw() ?: item.resolvedImageRaw(),
                    contentDescription = displayTitle,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (liveSaree != null) {
                            BrandLogoBadge(
                                logoValue = liveSaree.resolvedBrandLogoRaw(),
                                size = 18.dp
                            )
                        }
                        Text(
                            text = displayShop,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (liveSaree != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = liveSaree.resolvedProductType(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                color = when {
                                    !inStock -> MaterialTheme.colorScheme.errorContainer
                                    liveSaree.stockCount <= 3L -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = when {
                                        !inStock -> "Out of Stock"
                                        liveSaree.stockCount <= 3L -> "Only ${liveSaree.stockCount} left"
                                        else -> "${liveSaree.stockCount} in stock"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        !inStock -> MaterialTheme.colorScheme.onErrorContainer
                                        liveSaree.stockCount <= 3L -> MaterialTheme.colorScheme.onTertiaryContainer
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Unavailable / Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatInr(displayPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (liveSaree != null && discount > 0) {
                            Text(
                                text = formatInr(liveSaree.originalPrice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                text = "$discount% OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemove,
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("wishlist_remove_${item.sareeId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Remove $displayTitle from wishlist",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = savedDateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (liveSaree != null) {
                        OutlinedButton(
                            onClick = onInspect,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wishlist_inspect_${item.sareeId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Inspect")
                        }
                        Button(
                            onClick = onOrder,
                            enabled = inStock && !isBusy,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wishlist_buy_${item.sareeId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (inStock) "Buy Now" else "Sold Out")
                        }
                    }
                }
            }
        }
    }
}
