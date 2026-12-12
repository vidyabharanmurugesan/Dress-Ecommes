package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.location.openGoogleMapsLocation
import com.example.data.media.decodeImageDataUriBytes
import com.example.data.model.SareeImageKey
import com.example.data.model.SareeItem
import com.example.data.model.SellerProfile
import com.example.data.whatsapp.buildSareeWhatsAppInquiry
import com.example.data.whatsapp.resolveSellerWhatsAppPhone
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BuyerSellerBoutiqueSheet
import com.example.ui.components.SareeArtworkImage
import com.example.ui.components.SareeRatingBadge
import com.example.ui.components.SareeReviewsSection
import com.example.ui.components.WhatsAppSellerBannerCard
import com.example.ui.components.formatInr
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SareeDetailScreen(
    saree: SareeItem,
    isWishlisted: Boolean,
    currentUserId: String = "",
    buyerName: String = "",
    isBusy: Boolean = false,
    onBack: () -> Unit,
    onToggleWishlist: () -> Unit,
    onBuyNow: () -> Unit,
    onObserveSellerProfile: (String) -> Flow<SellerProfile?> = { flowOf(null) },
    onSubmitReview: ((rating: Int, comment: String, isUpdate: Boolean) -> Unit)? = null,
    onDeleteReview: (() -> Unit)? = null
) {
    var showFullResImage by remember { mutableStateOf(false) }
    var showSellerProfileSheet by remember { mutableStateOf(false) }
    val sellerProfileFlow = remember(saree.sellerId) { onObserveSellerProfile(saree.sellerId) }
    val liveSellerProfile by sellerProfileFlow.collectAsStateWithLifecycle(initialValue = null)

    BackHandler(onBack = onBack)

    val discount = saree.discountPercent()
    val savedAmount = (saree.originalPrice - saree.price).coerceAtLeast(0L)
    val inStock = saree.stockCount > 0L

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("saree_detail_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = saree.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${saree.fabric.ifBlank { "Handloom Silk" }} • ${saree.sellerShopName.ifBlank { "Verified Boutique" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to saree list"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleWishlist,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_wishlist_toggle")
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                            tint = if (isWishlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onToggleWishlist,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(0.4f)
                                .heightIn(min = 52.dp)
                                .testTag("detail_save_button")
                        ) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isWishlisted) "Saved" else "Save")
                        }

                        Button(
                            onClick = onBuyNow,
                            enabled = inStock,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(0.6f)
                                .heightIn(min = 52.dp)
                                .testTag("detail_buy_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (inStock) "Order • ${formatInr(saree.price)}" else "Sold Out",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // High-resolution Saree Hero Gallery Image
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clickable { showFullResImage = true }
                        .testTag("detail_high_res_image")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SareeArtworkImage(
                            imageValue = saree.resolvedImageRaw(),
                            contentDescription = "${saree.title} high-resolution photo",
                            showBottomScrim = true,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (discount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "$discount% OFF",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ZoomIn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tap to Expand & Zoom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = saree.resolvedImageLabel(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Live Availability Status Card
                AvailabilityStatusCard(saree = saree)

                // Title, Brand & Price Breakdown Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showSellerProfileSheet = true }
                                .padding(vertical = 4.dp)
                                .testTag("detail_view_seller_profile_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BrandLogoBadge(
                                logoValue = liveSellerProfile?.resolvedBrandLogoRaw()?.ifBlank { saree.resolvedBrandLogoRaw() }
                                    ?: saree.resolvedBrandLogoRaw(),
                                size = 36.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = liveSellerProfile?.businessName?.ifBlank { saree.sellerShopName }
                                        ?: saree.sellerShopName.ifBlank { "Verified Handloom Boutique" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = buildString {
                                        if (saree.weaveOrigin.isNotBlank()) append("Origin: ${saree.weaveOrigin} • ")
                                        append("Tap for Boutique Profile & Contact")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            SareeRatingBadge(
                                averageRating = saree.resolvedAverageRating(),
                                reviewCount = saree.resolvedReviewCount()
                            )
                        }

                        Text(
                            text = saree.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatInr(saree.price),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (discount > 0) {
                                Text(
                                    text = "M.R.P. ${formatInr(saree.originalPrice)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }

                        if (discount > 0 && savedAmount > 0L) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "You save ${formatInr(savedAmount)} ($discount% off MRP)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Trust & Quality Highlights
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailTrustBadge(Icons.Filled.Verified, "Verified Loom", Modifier.weight(1f))
                    DetailTrustBadge(Icons.Filled.LocalShipping, "Live Dispatch", Modifier.weight(1f))
                    DetailTrustBadge(Icons.Filled.ShoppingBag, "Direct Seller", Modifier.weight(1f))
                }

                // Full Saree Specifications Card
                SareeSpecificationsCard(saree = saree)

                // Seller Boutique Google Maps Location
                if (saree.hasSellerMapLocation()) {
                    val context = LocalContext.current
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openGoogleMapsLocation(
                                    context = context,
                                    latitude = saree.sellerLatitude,
                                    longitude = saree.sellerLongitude,
                                    label = saree.sellerMapLocation.ifBlank { "${saree.sellerShopName}, ${saree.weaveOrigin}" }
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Boutique Google Map Location",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = saree.sellerMapLocation.ifBlank {
                                        String.format(
                                            Locale.US,
                                            "GPS: %.4f, %.4f",
                                            saree.sellerLatitude,
                                            saree.sellerLongitude
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = "Open in Google Maps",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Contact Seller on WhatsApp Card
                val detailSellerPhone = resolveSellerWhatsAppPhone(
                    liveSellerProfile?.resolvedWhatsApp().orEmpty(),
                    saree.sellerPhone
                )
                WhatsAppSellerBannerCard(
                    shopName = liveSellerProfile?.businessName?.ifBlank { saree.sellerShopName } ?: saree.sellerShopName,
                    sellerPhone = detailSellerPhone,
                    prefilledMessage = buildSareeWhatsAppInquiry(saree = saree, buyerName = buyerName),
                    testTag = "detail_whatsapp_seller_card"
                )

                // Craftsmanship & Product Description Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Craftsmanship & Drape Notes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = saree.description.ifBlank {
                                "Handcrafted ${saree.fabric.ifBlank { "silk" }} saree in ${saree.colorName.ifBlank { "heritage" }} shade woven in ${saree.weaveOrigin.ifBlank { "traditional artisan clusters" }}."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Buyer Reviews & Star Ratings (stored in Firestore product document)
                SareeReviewsSection(
                    saree = saree,
                    currentUserId = currentUserId,
                    isBusy = isBusy,
                    onSubmitReview = onSubmitReview,
                    onDeleteReview = onDeleteReview
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showFullResImage) {
        FullResolutionSareeImageDialog(
            saree = saree,
            onDismiss = { showFullResImage = false }
        )
    }

    if (showSellerProfileSheet) {
        val displayProfile = liveSellerProfile ?: SellerProfile(
            id = saree.sellerId,
            sellerId = saree.sellerId,
            businessName = saree.sellerShopName,
            specialtyWeaves = saree.fabric,
            contactEmail = saree.sellerEmail,
            phone = saree.sellerPhone,
            whatsappNumber = saree.sellerPhone,
            businessAddress = saree.sellerAddress,
            city = saree.weaveOrigin,
            brandLogoKey = saree.resolvedBrandLogoRaw(),
            latitude = saree.sellerLatitude,
            longitude = saree.sellerLongitude,
            mapLocationLabel = saree.sellerMapLocation
        )
        BuyerSellerBoutiqueSheet(
            sellerProfile = displayProfile,
            buyerName = buyerName,
            isSyncedInFirestore = liveSellerProfile != null,
            onDismiss = { showSellerProfileSheet = false }
        )
    }
}

@Composable
private fun AvailabilityStatusCard(saree: SareeItem) {
    val (bgColor, fgColor, statusIcon, headline, detail) = when {
        saree.stockCount <= 0L -> Quintuple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Filled.ErrorOutline,
            "Out of Stock",
            "Currently unavailable for ordering. Check back for restock."
        )
        saree.stockCount <= 3L -> Quintuple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Filled.Warning,
            "Low Stock • Only ${saree.stockCount} left",
            "Live Firestore inventory updated — order soon before it sells out."
        )
        else -> Quintuple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Filled.CheckCircle,
            "In Stock • ${saree.stockCount} available",
            "Verified available and ready for immediate boutique dispatch."
        )
    }

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail_availability_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = fgColor.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun SareeSpecificationsCard(saree: SareeItem) {
    val specs = buildList {
        add(Triple(Icons.Filled.Category, "Fabric & Material", saree.fabric.ifBlank { "Handloom Silk" }))
        add(Triple(Icons.Filled.LocationOn, "Weave Origin", saree.weaveOrigin.ifBlank { "Artisan Cluster" }))
        add(Triple(Icons.Filled.Palette, "Color & Tone", saree.colorName.ifBlank { "Traditional Shade" }))
        add(
            Triple(
                Icons.Filled.Style,
                "Blouse Piece",
                if (saree.blouseIncluded) "Included (Matching Unstitched)" else "Not Included"
            )
        )
        add(Triple(Icons.Filled.ColorLens, "Design Collection", saree.resolvedImageLabel()))
        add(
            Triple(
                Icons.Filled.Inventory2,
                "Live Availability",
                if (saree.stockCount > 0L) "${saree.stockCount} piece(s) ready" else "Out of stock"
            )
        )
        add(Triple(Icons.Filled.Storefront, "Artisan Boutique", saree.sellerShopName.ifBlank { "Verified Seller" }))
        if (saree.sellerPhone.isNotBlank()) {
            add(Triple(Icons.Filled.Storefront, "WhatsApp Contact", saree.sellerPhone))
        }
        if (saree.sellerAddress.isNotBlank()) {
            add(Triple(Icons.Filled.LocationOn, "Boutique Address", saree.sellerAddress))
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail_specifications_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Saree Specifications",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            specs.forEachIndexed { index, (icon, label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.44f)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(0.56f)
                    )
                }
                if (index < specs.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun DetailTrustBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FullResolutionSareeImageDialog(
    saree: SareeItem,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(rawOffset: Offset, currentScale: Float): Offset {
        if (currentScale <= 1.01f || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = (containerSize.width * (currentScale - 1f)) / 2f
        val maxY = (containerSize.height * (currentScale - 1f)) / 2f
        return Offset(
            x = rawOffset.x.coerceIn(-maxX, maxX),
            y = rawOffset.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .onSizeChanged { containerSize = it }
        ) {
            val context = LocalContext.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = nextScale
                            offset = if (nextScale > 1.01f) {
                                clampOffset(offset + pan, nextScale)
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { tapPos ->
                                if (scale > 1.25f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    val targetScale = 2.5f
                                    val centerX = containerSize.width / 2f
                                    val centerY = containerSize.height / 2f
                                    val focusOffset = Offset(
                                        x = (centerX - tapPos.x) * (targetScale - 1f),
                                        y = (centerY - tapPos.y) * (targetScale - 1f)
                                    )
                                    scale = targetScale
                                    offset = clampOffset(focusOffset, targetScale)
                                }
                            }
                        )
                    }
                    .testTag("zoomable_high_res_canvas"),
                contentAlignment = Alignment.Center
            ) {
                val uploadedBytes = remember(saree.imageKey) {
                    decodeImageDataUriBytes(saree.resolvedImageRaw())
                }
                val presetDrawable = remember(saree.imageKey) {
                    SareeImageKey.entries.firstOrNull { it.wireValue == saree.imageKey }?.drawableRes
                }
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(uploadedBytes ?: presetDrawable)
                        .crossfade(true)
                        .build(),
                    contentDescription = "${saree.title} full resolution zoomable image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }

            // Top overlay bar (instruction + close button)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Pinch or double-tap to inspect weave",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .testTag("close_zoom_viewer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close high-resolution preview",
                        tint = Color.White
                    )
                }
            }

            // Bottom overlay bar (saree title/fabric + zoom controls)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = saree.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${saree.fabric} • ${saree.weaveOrigin} • ${formatInr(saree.price)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val nextScale = (scale - 0.75f).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = clampOffset(offset, nextScale)
                            },
                            enabled = scale > 1.05f,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomOut,
                                contentDescription = "Zoom out",
                                tint = if (scale > 1.05f) Color.White else Color.White.copy(alpha = 0.4f)
                            )
                        }

                        Text(
                            text = String.format(Locale.US, "%.1fx", scale),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        IconButton(
                            onClick = {
                                val nextScale = (scale + 0.75f).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = clampOffset(offset, nextScale)
                            },
                            enabled = scale < 4.95f,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = "Zoom in",
                                tint = if (scale < 4.95f) Color.White else Color.White.copy(alpha = 0.4f)
                            )
                        }

                        if (scale > 1.05f) {
                            IconButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("zoom_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = "Reset zoom",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
