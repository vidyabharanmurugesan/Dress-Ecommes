package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.media.decodeBrandLogoBitmap
import com.example.data.media.decodeImageDataUriBytes
import com.example.data.media.encodeBrandLogoFromUri
import com.example.data.model.AccountRole
import com.example.data.model.BrandLogoKey
import com.example.data.model.OrderStatus
import com.example.data.model.SareeImageKey
import com.example.data.model.SareeItem
import com.example.data.model.UserProfile
import com.example.data.model.isUploadedBrandLogoValue
import com.example.data.whatsapp.normalizeWhatsAppNumber
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
    return "₹${formatter.format(amount)}"
}

@Composable
fun SareeArtworkImage(
    imageKey: SareeImageKey,
    contentDescription: String,
    modifier: Modifier = Modifier,
    showBottomScrim: Boolean = false
) {
    SareeArtworkImage(
        imageValue = imageKey.wireValue,
        contentDescription = contentDescription,
        modifier = modifier,
        showBottomScrim = showBottomScrim
    )
}

@Composable
fun SareeArtworkImage(
    imageValue: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    showBottomScrim: Boolean = false
) {
    val context = LocalContext.current
    val uploadedBytes = remember(imageValue) { decodeImageDataUriBytes(imageValue) }
    val presetDrawable = remember(imageValue) {
        SareeImageKey.entries.firstOrNull { it.wireValue == imageValue }?.drawableRes
    }
    val dataModel: Any? = uploadedBytes ?: presetDrawable
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (dataModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(dataModel)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            if (showBottomScrim) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.58f)
                                )
                            )
                        )
                )
            }
        } else {
            Icon(
                imageVector = Icons.Filled.AddPhotoAlternate,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun OrderStatusPill(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (status) {
        OrderStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        OrderStatus.CONFIRMED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        OrderStatus.DISPATCHED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.onSecondary
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.displayLabel,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun brandLogoVisuals(logoKey: BrandLogoKey): Triple<ImageVector, Color, Color> = when (logoKey) {
    BrandLogoKey.LOTUS_LOOM -> Triple(
        Icons.Filled.LocalFlorist,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.onPrimaryContainer
    )
    BrandLogoKey.ROYAL_PEACOCK -> Triple(
        Icons.Filled.AutoAwesome,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.onSecondaryContainer
    )
    BrandLogoKey.ZARI_CROWN -> Triple(
        Icons.Filled.WorkspacePremium,
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.onTertiaryContainer
    )
    BrandLogoKey.TEMPLE_ARCH -> Triple(
        Icons.Filled.TempleHindu,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        MaterialTheme.colorScheme.primary
    )
    BrandLogoKey.ROSE_MANDALA -> Triple(
        Icons.Filled.Brightness7,
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
        MaterialTheme.colorScheme.secondary
    )
    BrandLogoKey.HERITAGE_DIAMOND -> Triple(
        Icons.Filled.Diamond,
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
        MaterialTheme.colorScheme.tertiary
    )
}

@Composable
fun BrandLogoBadge(
    logoValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val uploadedBitmap = remember(logoValue) {
        if (isUploadedBrandLogoValue(logoValue)) decodeBrandLogoBitmap(logoValue) else null
    }
    if (uploadedBitmap != null) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(size * 0.28f),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Image(
                bitmap = uploadedBitmap.asImageBitmap(),
                contentDescription = "Seller uploaded brand logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (BrandLogoKey.entries.any { it.wireValue == logoValue }) {
        BrandLogoBadge(
            logoKey = BrandLogoKey.fromRaw(logoValue),
            modifier = modifier,
            size = size
        )
    } else {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(size * 0.28f),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Storefront,
                    contentDescription = "Seller boutique badge",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

@Composable
fun BrandLogoBadge(
    logoKey: BrandLogoKey,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val (icon, bgColor, tintColor) = brandLogoVisuals(logoKey)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = bgColor,
        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = "${logoKey.label} brand logo",
                tint = tintColor,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

@Composable
fun BrandLogoSelector(
    selectedLogoValue: String,
    onLogoValueChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessingLogo by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    val hasUploadedImage = isUploadedBrandLogoValue(selectedLogoValue)

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingLogo = true
            uploadError = null
            scope.launch {
                val encoded = encodeBrandLogoFromUri(context, uri)
                isProcessingLogo = false
                if (encoded != null) {
                    onLogoValueChanged(encoded)
                } else {
                    uploadError = "Could not process selected image. Try another logo photo."
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Boutique Brand Logo (Seller Only)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (hasUploadedImage) 1.5.dp else 1.dp,
                color = if (hasUploadedImage) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedLogoValue.isNotBlank()) {
                    BrandLogoBadge(logoValue = selectedLogoValue, size = 56.dp)
                } else {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Upload brand logo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when {
                            isProcessingLogo -> "Optimizing logo…"
                            hasUploadedImage -> "Custom brand logo uploaded"
                            else -> "Upload your boutique logo"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Only Seller accounts upload a live brand logo shown on saree cards & receipts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uploadError != null) {
                        Text(
                            text = uploadError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            logoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingLogo,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("upload_brand_logo_button")
                    ) {
                        if (isProcessingLogo) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasUploadedImage) "Change" else "Upload")
                        }
                    }
                    if (hasUploadedImage) {
                        TextButton(
                            onClick = { onLogoValueChanged("") },
                            modifier = Modifier.testTag("remove_uploaded_brand_logo_button")
                        ) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PortalTopBar(
    profile: UserProfile,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
    orderAlertCount: Int = 0,
    hasNewUnseenOrder: Boolean = false,
    onOpenOrderAlerts: (() -> Unit)? = null
) {
    val role = profile.resolvedRole()
    val isSeller = role == AccountRole.SELLER

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSeller) {
                    BrandLogoBadge(
                        logoValue = profile.resolvedBrandLogoRaw(),
                        size = 42.dp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = if (isSeller) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isSeller) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isSeller) "SELLER ACCOUNT" else "BUYER ACCOUNT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSeller) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = if (isSeller) "${profile.displayName} • ${profile.city}" else profile.city,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isSeller) profile.shopName else "Saree Bazaar • ${profile.displayName}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isSeller && onOpenOrderAlerts != null) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            hasNewUnseenOrder -> MaterialTheme.colorScheme.errorContainer
                            orderAlertCount > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else -> Color.Transparent
                        }
                    ) {
                        IconButton(
                            onClick = onOpenOrderAlerts,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("seller_top_order_alert_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (orderAlertCount > 0 || hasNewUnseenOrder) {
                                        Badge(
                                            containerColor = if (hasNewUnseenOrder) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            contentColor = if (hasNewUnseenOrder) {
                                                MaterialTheme.colorScheme.onError
                                            } else {
                                                MaterialTheme.colorScheme.onPrimary
                                            }
                                        ) {
                                            Text(
                                                text = if (orderAlertCount > 99) "99+" else "$orderAlertCount",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = when {
                                        hasNewUnseenOrder -> Icons.Filled.NotificationsActive
                                        orderAlertCount > 0 -> Icons.Filled.Notifications
                                        else -> Icons.Outlined.Notifications
                                    },
                                    contentDescription = if (hasNewUnseenOrder) {
                                        "$orderAlertCount new orders waiting"
                                    } else {
                                        "Incoming order alerts"
                                    },
                                    tint = when {
                                        hasNewUnseenOrder -> MaterialTheme.colorScheme.error
                                        orderAlertCount > 0 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onOpenAccount,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("account_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = "Account profile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyerOrderSheet(
    saree: SareeItem,
    profile: UserProfile,
    isBusy: Boolean,
    resolvedSellerPhone: String = saree.sellerPhone,
    onDismiss: () -> Unit,
    onConfirmOrder: (
        buyerName: String,
        buyerEmail: String,
        buyerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        quantity: Long,
        autoSendWhatsApp: Boolean,
        buyerWhatsAppNote: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var buyerName by remember { mutableStateOf(profile.displayName) }
    var buyerEmail by remember { mutableStateOf(profile.email) }
    var buyerPhone by remember { mutableStateOf(profile.phone) }
    var deliveryAddress by remember { mutableStateOf(profile.resolvedAddress()) }
    var deliveryCity by remember { mutableStateOf(profile.city) }
    var quantity by remember { mutableLongStateOf(1L) }
    var buyerWhatsAppNote by remember { mutableStateOf("") }
    val hasValidSellerPhone = normalizeWhatsAppNumber(resolvedSellerPhone) != null
    var autoSendWhatsApp by remember(saree.id) { mutableStateOf(hasValidSellerPhone) }
    LaunchedEffect(hasValidSellerPhone) {
        if (hasValidSellerPhone) {
            autoSendWhatsApp = true
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val maxOrderable = saree.stockCount.coerceIn(1L, 100L)
    val totalAmount = quantity * saree.price

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Complete Saree Order", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${saree.title} • ${saree.sellerShopName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Unit Price", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(saree.price), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (quantity > 1L) quantity-- },
                            enabled = quantity > 1L,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = "$quantity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { if (quantity < maxOrderable) quantity++ },
                            enabled = quantity < maxOrderable,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = buyerName,
                onValueChange = { buyerName = it.take(60); validationError = null },
                label = { Text("Recipient Full Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_buyer_name_input")
            )

            OutlinedTextField(
                value = buyerEmail,
                onValueChange = { buyerEmail = it.take(100); validationError = null },
                label = { Text("Buyer Email ID") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_buyer_email_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = buyerPhone,
                    onValueChange = { buyerPhone = it.take(20); validationError = null },
                    label = { Text("Contact Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_buyer_phone_input")
                )
                OutlinedTextField(
                    value = deliveryCity,
                    onValueChange = { deliveryCity = it.take(50); validationError = null },
                    label = { Text("Delivery City") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_city_input")
                )
            }

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(160); validationError = null },
                label = { Text("Full Delivery Address") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_address_input")
            )

            OutlinedTextField(
                value = buyerWhatsAppNote,
                onValueChange = { buyerWhatsAppNote = it.take(160) },
                label = { Text("Note for Seller on WhatsApp (Optional)") },
                placeholder = { Text("e.g., Blouse fall/pico stitching or gift wrap request") },
                minLines = 1,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_whatsapp_note_input")
            )

            AutoWhatsAppSellerToggleCard(
                shopName = saree.sellerShopName,
                sellerPhone = resolvedSellerPhone,
                checked = autoSendWhatsApp,
                onCheckedChange = { autoSendWhatsApp = it },
                testTag = "checkout_auto_whatsapp_card"
            )

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Order Total ($quantity pc${if (quantity > 1) "s" else ""})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = formatInr(totalAmount),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    when {
                        buyerName.trim().length < 2 -> validationError = "Enter recipient name (min 2 chars)."
                        buyerEmail.trim().length < 5 || !buyerEmail.contains("@") -> validationError = "Enter a valid email ID."
                        buyerPhone.trim().length < 7 -> validationError = "Enter a valid phone number."
                        deliveryCity.trim().length < 2 -> validationError = "Enter delivery city."
                        deliveryAddress.trim().length < 4 -> validationError = "Enter full delivery address (min 4 chars)."
                        quantity > saree.stockCount -> validationError = "Only ${saree.stockCount} piece(s) left in stock."
                        else -> onConfirmOrder(
                            buyerName,
                            buyerEmail,
                            buyerPhone,
                            deliveryAddress,
                            deliveryCity,
                            quantity,
                            autoSendWhatsApp && hasValidSellerPhone,
                            buyerWhatsAppNote.trim()
                        )
                    }
                },
                enabled = !isBusy && saree.stockCount > 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("confirm_place_order_button")
            ) {
                Text(
                    if (autoSendWhatsApp && hasValidSellerPhone) {
                        "Place Order & Notify Seller • ${formatInr(totalAmount)}"
                    } else {
                        "Place Order • ${formatInr(totalAmount)}"
                    }
                )
            }
        }
    }
}

@Composable
fun ProfileAccountDialog(
    profile: UserProfile,
    userEmail: String?,
    isBusy: Boolean = false,
    startInEditMode: Boolean = false,
    onUpdateProfile: (
        displayName: String,
        email: String,
        shopName: String,
        address: String,
        city: String,
        phone: String,
        brandLogoKey: String,
        onComplete: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, onComplete -> onComplete() },
    onOpenOrderHistory: (() -> Unit)? = null,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val role = profile.resolvedRole()
    val isSeller = role == AccountRole.SELLER
    val resolvedEmail = profile.email.ifBlank { userEmail.orEmpty() }
    val resolvedAddr = profile.resolvedAddress()

    var isEditing by remember(profile.id, startInEditMode) { mutableStateOf(startInEditMode) }
    var editName by remember(profile) { mutableStateOf(profile.displayName) }
    var editEmail by remember(profile) { mutableStateOf(resolvedEmail) }
    var editShop by remember(profile) { mutableStateOf(profile.shopName) }
    var editAddress by remember(profile) { mutableStateOf(resolvedAddr) }
    var editCity by remember(profile) { mutableStateOf(profile.city) }
    var editPhone by remember(profile) { mutableStateOf(profile.phone) }
    var editLogoValue by remember(profile) { mutableStateOf(profile.resolvedBrandLogoRaw()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSeller) {
                        BrandLogoBadge(
                            logoValue = if (isEditing) editLogoValue else profile.resolvedBrandLogoRaw(),
                            size = 40.dp
                        )
                    }
                    Column {
                        Text(
                            text = if (isEditing) "Edit Account Details"
                            else if (isSeller) profile.shopName
                            else profile.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSeller && !isEditing) {
                            Text(
                                text = if (isUploadedBrandLogoValue(profile.brandLogoKey)) {
                                    "Brand Logo: Custom Uploaded"
                                } else {
                                    "Brand Logo: ${profile.resolvedBrandLogo().label}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (!isEditing) {
                    IconButton(
                        onClick = { isEditing = true; validationError = null },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                    }
                }
            }
        },
        text = {
            if (isEditing) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(60); validationError = null },
                        label = { Text("User Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                    )
                    if (isSeller) {
                        OutlinedTextField(
                            value = editShop,
                            onValueChange = { editShop = it.take(80); validationError = null },
                            label = { Text("Brand / Boutique Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_profile_shop")
                        )
                        BrandLogoSelector(
                            selectedLogoValue = editLogoValue,
                            onLogoValueChanged = { editLogoValue = it; validationError = null }
                        )
                    }
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it.take(100); validationError = null },
                        label = { Text("Email ID") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_email")
                    )
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it.take(160); validationError = null },
                        label = { Text(if (isSeller) "Boutique Address" else "Delivery Address") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_address")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editCity,
                            onValueChange = { editCity = it.take(50); validationError = null },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("edit_profile_city")
                        )
                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = { editPhone = it.take(20); validationError = null },
                            label = { Text(if (isSeller) "WhatsApp Phone" else "Phone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("edit_profile_phone")
                        )
                    }
                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (isSeller) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isSeller) "Registered Seller Side Account (Locked)"
                                else "Registered Buyer Side Account (Locked)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "User Name: ${profile.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (resolvedEmail.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = resolvedEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "$resolvedAddr, ${profile.city}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (isSeller) "WhatsApp / Phone: ${profile.phone}" else "Phone: ${profile.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isSeller && onOpenOrderHistory != null) {
                        OutlinedButton(
                            onClick = onOpenOrderHistory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("account_order_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Order History")
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = if (isSeller) {
                            "Seller accounts are strictly bound to the Seller Side portal. Sign out to log into a separate Buyer account."
                        } else {
                            "Buyer accounts are strictly bound to the Buyer Side marketplace. Sign out to log into a separate Seller account."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (isEditing) {
                Button(
                    onClick = {
                        val cleanAddr = editAddress.trim()
                        when {
                            editName.trim().length < 2 -> validationError = "Enter user name (min 2 chars)."
                            isSeller && editShop.trim().length < 2 -> validationError = "Enter brand name (min 2 chars)."
                            isSeller && editLogoValue.isBlank() -> validationError = "Please upload your boutique brand logo."
                            editEmail.trim().length < 5 || !editEmail.contains("@") -> validationError = "Enter a valid email ID."
                            cleanAddr.length < 4 -> validationError = "Enter address (min 4 chars)."
                            editCity.trim().length < 2 -> validationError = "Enter city (min 2 chars)."
                            editPhone.trim().length < 7 -> validationError = "Enter valid phone number."
                            else -> onUpdateProfile(
                                editName,
                                editEmail,
                                if (isSeller) editShop else cleanAddr.take(80),
                                cleanAddr,
                                editCity,
                                editPhone,
                                if (isSeller) editLogoValue else ""
                            ) {
                                isEditing = false
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("save_profile_changes_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Save Live")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            if (isEditing) {
                TextButton(
                    onClick = {
                        if (startInEditMode) onDismiss() else isEditing = false
                    },
                    enabled = !isBusy
                ) {
                    Text("Cancel")
                }
            } else {
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}
