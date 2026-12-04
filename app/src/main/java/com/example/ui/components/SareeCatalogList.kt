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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.openGoogleMapsLocation
import com.example.data.model.SareeItem
import com.example.data.whatsapp.buildSareeWhatsAppInquiry
import com.example.ui.viewmodel.UiState

fun SareeItem.matchesSearchAndCategory(
    rawQuery: String,
    selectedCategory: String = "All",
    exactProductType: Boolean = false
): Boolean {
    val tokens = rawQuery.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    val resolvedType = resolvedProductType()
    val imageLabel = resolvedImage().label
    val matchesQuery = tokens.isEmpty() || tokens.all { token ->
        title.contains(token, ignoreCase = true) ||
            fabric.contains(token, ignoreCase = true) ||
            resolvedType.contains(token, ignoreCase = true) ||
            weaveOrigin.contains(token, ignoreCase = true) ||
            imageLabel.contains(token, ignoreCase = true) ||
            colorName.contains(token, ignoreCase = true) ||
            sellerShopName.contains(token, ignoreCase = true)
    }

    val matchesCategory = when {
        selectedCategory == "All" -> true
        selectedCategory == "In Stock" -> stockCount > 0L
        exactProductType -> resolvedType.equals(selectedCategory, ignoreCase = true)
        else -> resolvedType.equals(selectedCategory, ignoreCase = true) ||
            fabric.contains(selectedCategory, ignoreCase = true) ||
            weaveOrigin.contains(selectedCategory, ignoreCase = true) ||
            imageLabel.contains(selectedCategory, ignoreCase = true)
    }
    return matchesQuery && matchesCategory
}

enum class SareeSortOption(val label: String) {
    NEWEST_ARRIVALS("Newest Arrivals"),
    TOP_RATED("Top Rated"),
    PRICE_LOW_TO_HIGH("Price: Low to High"),
    PRICE_HIGH_TO_LOW("Price: High to Low")
}

fun List<SareeItem>.sortedByOption(option: SareeSortOption): List<SareeItem> = when (option) {
    SareeSortOption.NEWEST_ARRIVALS -> sortedByDescending {
        (it.createdAt ?: it.updatedAt)?.toDate()?.time ?: 0L
    }
    SareeSortOption.TOP_RATED -> sortedWith(
        compareByDescending<SareeItem> { it.resolvedAverageRating() }
            .thenByDescending { it.resolvedReviewCount() }
            .thenByDescending { (it.createdAt ?: it.updatedAt)?.toDate()?.time ?: 0L }
    )
    SareeSortOption.PRICE_LOW_TO_HIGH -> sortedBy { it.price }
    SareeSortOption.PRICE_HIGH_TO_LOW -> sortedByDescending { it.price }
}

@Composable
fun SareeSortDropdown(
    selectedOption: SareeSortOption,
    onSelectOption: (SareeSortOption) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "saree_sort_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Sort by:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedOption.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Open sort options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("${testTag}_menu")
        ) {
            SareeSortOption.entries.forEach { option ->
                val isSelected = option == selectedOption
                val leadingIcon = when (option) {
                    SareeSortOption.NEWEST_ARRIVALS -> Icons.Filled.NewReleases
                    SareeSortOption.TOP_RATED -> Icons.Filled.Star
                    SareeSortOption.PRICE_LOW_TO_HIGH -> Icons.Filled.ArrowUpward
                    SareeSortOption.PRICE_HIGH_TO_LOW -> Icons.Filled.ArrowDownward
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onSelectOption(option)
                        expanded = false
                    },
                    modifier = Modifier.testTag("saree_sort_option_${option.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun SareeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholderText: String = "Search sarees by name or category…",
    testTag: String = "buyer_marketplace_search"
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholderText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search sarees",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTag}_clear")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear search"
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

/**
 * Standalone LazyColumn UI for displaying saree products fetched from Firestore
 * with a top real-time search bar, product image, saree name, and formatted price details.
 */
@Composable
fun SareeProductLazyColumn(
    sareesState: UiState<List<SareeItem>>,
    wishlistIds: Set<String> = emptySet(),
    onSareeClick: (SareeItem) -> Unit,
    onToggleWishlist: (SareeItem, Boolean) -> Unit,
    onBuySaree: (SareeItem) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var selectedSort by rememberSaveable { mutableStateOf(SareeSortOption.NEWEST_ARRIVALS) }

    val sarees = (sareesState as? UiState.Success)?.data.orEmpty()
    val filteredSarees by remember(sarees, searchQuery, selectedCategory, selectedSort) {
        derivedStateOf {
            sarees
                .filter { it.matchesSearchAndCategory(searchQuery, selectedCategory) }
                .sortedByOption(selectedSort)
        }
    }

    LazyColumn(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("saree_products_lazy_column"),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "catalog_search_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SareeSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    testTag = "saree_catalog_search"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Banarasi", "Kanjeevaram", "Organza", "Tissue", "In Stock")) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
                SareeSortDropdown(
                    selectedOption = selectedSort,
                    onSelectOption = { selectedSort = it }
                )
            }
        }

        when (sareesState) {
            is UiState.Loading -> {
                item(key = "catalog_loading") {
                    SareeCatalogLoadingCard()
                }
            }

            is UiState.Error -> {
                item(key = "catalog_error") {
                    SareeCatalogErrorCard(message = sareesState.message)
                }
            }

            is UiState.Success -> {
                if (sarees.isEmpty()) {
                    item(key = "catalog_empty") {
                        SareeCatalogEmptyCard()
                    }
                } else if (filteredSarees.isEmpty()) {
                    item(key = "catalog_no_match") {
                        SareeCatalogNoMatchCard(
                            query = searchQuery,
                            selectedCategory = selectedCategory,
                            onResetFilters = {
                                searchQuery = ""
                                selectedCategory = "All"
                            }
                        )
                    }
                } else {
                    sareeProductCatalogItems(
                        sarees = filteredSarees,
                        wishlistIds = wishlistIds,
                        onSareeClick = onSareeClick,
                        onToggleWishlist = onToggleWishlist,
                        onBuySaree = onBuySaree
                    )
                }
            }
        }
    }
}

fun LazyListScope.sareeProductCatalogItems(
    sarees: List<SareeItem>,
    wishlistIds: Set<String>,
    onSareeClick: (SareeItem) -> Unit,
    onToggleWishlist: (SareeItem, Boolean) -> Unit,
    onBuySaree: (SareeItem) -> Unit
) {
    items(
        items = sarees,
        key = { it.id },
        contentType = { "saree_product_card" }
    ) { saree ->
        val isSaved = saree.id in wishlistIds
        SareeProductListCard(
            saree = saree,
            isWishlisted = isSaved,
            onCardClick = { onSareeClick(saree) },
            onToggleWishlist = { onToggleWishlist(saree, isSaved) },
            onBuyClick = { onBuySaree(saree) }
        )
    }
}

fun LazyListScope.groupedSareeProductCatalogItems(
    groupedSarees: Map<String, List<SareeItem>>,
    wishlistIds: Set<String>,
    onFilterProductType: (String) -> Unit,
    onSareeClick: (SareeItem) -> Unit,
    onToggleWishlist: (SareeItem, Boolean) -> Unit,
    onBuySaree: (SareeItem) -> Unit
) {
    groupedSarees.forEach { (productType, groupItems) ->
        if (groupItems.isNotEmpty()) {
            val startingPrice = groupItems.minOfOrNull { it.price } ?: 0L
            item(
                key = "product_type_header_${productType.lowercase()}",
                contentType = "product_type_header"
            ) {
                ProductTypeSectionHeader(
                    productType = productType,
                    itemCount = groupItems.size,
                    startingPrice = startingPrice,
                    onFilterType = { onFilterProductType(productType) }
                )
            }
            sareeProductCatalogItems(
                sarees = groupItems,
                wishlistIds = wishlistIds,
                onSareeClick = onSareeClick,
                onToggleWishlist = onToggleWishlist,
                onBuySaree = onBuySaree
            )
        }
    }
}

@Composable
fun ProductTypeSectionHeader(
    productType: String,
    itemCount: Int,
    startingPrice: Long,
    onFilterType: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("product_type_section_${productType.lowercase().replace(' ', '_')}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = productType,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$itemCount live",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (startingPrice > 0L) {
                    Text(
                        text = "Starting from ${formatInr(startingPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onFilterType,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("filter_product_type_${productType.lowercase().replace(' ', '_')}")
            ) {
                Text(
                    text = "View Only",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SareeProductListCard(
    saree: SareeItem,
    isWishlisted: Boolean,
    onCardClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onBuyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discount = saree.discountPercent()
    val savingsAmount = (saree.originalPrice - saree.price).coerceAtLeast(0L)
    val inStock = saree.stockCount > 0L

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("saree_product_card_${saree.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Framed saree portrait with weave tag and discount ribbon
                Box(
                    modifier = Modifier
                        .width(114.dp)
                        .height(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                        )
                ) {
                    SareeArtworkImage(
                        imageValue = saree.resolvedImageRaw(),
                        contentDescription = saree.title,
                        showBottomScrim = true,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (discount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(7.dp)
                        ) {
                            Text(
                                text = "-$discount%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (saree.fabric.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(7.dp)
                        ) {
                            Text(
                                text = saree.fabric,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Product name, artisan shop, weave metadata, and availability
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BrandLogoBadge(logoValue = saree.resolvedBrandLogoRaw(), size = 22.dp)
                            Text(
                                text = saree.sellerShopName.ifBlank { "Verified Boutique" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isWishlisted) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                Color.Transparent
                            }
                        ) {
                            IconButton(
                                onClick = onToggleWishlist,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("wishlist_toggle_${saree.id}")
                            ) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                                    tint = if (isWishlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = saree.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metadataText = listOf(saree.weaveOrigin, saree.colorName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (metadataText.isNotBlank()) {
                        Text(
                            text = metadataText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (saree.hasSellerMapLocation()) {
                        val context = LocalContext.current
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .heightIn(min = 24.dp)
                                .clickable {
                                    openGoogleMapsLocation(
                                        context = context,
                                        latitude = saree.sellerLatitude,
                                        longitude = saree.sellerLongitude,
                                        label = saree.sellerMapLocation.ifBlank { saree.sellerShopName }
                                    )
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Boutique Google Map location",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = saree.sellerMapLocation.ifBlank { "View Boutique on Maps" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val stockBg = when {
                            !inStock -> MaterialTheme.colorScheme.errorContainer
                            saree.stockCount <= 3L -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                        val stockFg = when {
                            !inStock -> MaterialTheme.colorScheme.onErrorContainer
                            saree.stockCount <= 3L -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        val stockLabel = when {
                            !inStock -> "Sold out"
                            saree.stockCount <= 3L -> "Only ${saree.stockCount} left"
                            else -> "${saree.stockCount} available"
                        }
                        Surface(
                            color = stockBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = stockLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = stockFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (saree.blouseIncluded) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "+ Blouse",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        SareeRatingBadge(
                            averageRating = saree.resolvedAverageRating(),
                            reviewCount = saree.resolvedReviewCount()
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Price details row + Buy Now action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatInr(saree.price),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (discount > 0) {
                            Text(
                                text = formatInr(saree.originalPrice),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                    if (discount > 0 && savingsAmount > 0L) {
                        Text(
                            text = "Save ${formatInr(savingsAmount)} ($discount% off MRP)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Text(
                            text = "Inclusive of handloom packaging",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WhatsAppQuickIconButton(
                        sellerPhone = saree.sellerPhone,
                        prefilledMessage = buildSareeWhatsAppInquiry(saree = saree),
                        contentDescription = "Chat with ${saree.sellerShopName} on WhatsApp",
                        testTag = "whatsapp_seller_${saree.id}"
                    )

                    Button(
                        onClick = onBuyClick,
                        enabled = inStock,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("buy_saree_button_${saree.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (inStock) "Buy Now" else "Sold Out",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SareeCatalogEmptyCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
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
                imageVector = Icons.Filled.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No sarees listed yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Sellers have not published listings yet. New sarees from Firestore appear here automatically in real time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SareeCatalogNoMatchCard(
    query: String,
    selectedCategory: String,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLabel = buildList {
        if (query.isNotBlank()) add("\"${query.trim()}\"")
        if (selectedCategory != "All") add(selectedCategory)
    }.joinToString(" • ")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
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
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "No matching sarees found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (activeLabel.isNotBlank()) {
                    "No sarees matched $activeLabel. Try another saree name or weave category."
                } else {
                    "Try another saree name or weave category."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onResetFilters,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Show All Sarees")
            }
        }
    }
}

@Composable
private fun SareeCatalogLoadingCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Loading saree collection…",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Fetching live listings and prices from Firestore",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SareeCatalogErrorCard(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
