package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.SareeAiHelper
import com.example.data.media.decodeImageDataUriBytes
import com.example.data.media.encodeSareeImageFromUri
import com.example.data.model.HERITAGE_COLLECTION_PRESETS
import com.example.data.model.SareeImageKey
import com.example.data.model.SareeItem
import com.example.data.model.SareeProductType
import com.example.data.model.UserProfile
import com.example.data.model.isUploadedImageValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSareeSheet(
    existingSaree: SareeItem?,
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
        sellerMapLocation: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existingSaree) { mutableStateOf(existingSaree?.title ?: "") }
    var fabric by remember(existingSaree) { mutableStateOf(existingSaree?.fabric ?: "") }
    var weaveOrigin by remember(existingSaree) { mutableStateOf(existingSaree?.weaveOrigin ?: "") }
    var colorName by remember(existingSaree) { mutableStateOf(existingSaree?.colorName ?: "") }
    var priceText by remember(existingSaree) { mutableStateOf(existingSaree?.price?.toString() ?: "") }
    var mrpText by remember(existingSaree) { mutableStateOf(existingSaree?.originalPrice?.toString() ?: "") }
    var stockText by remember(existingSaree) { mutableStateOf(existingSaree?.stockCount?.toString() ?: "") }
    var description by remember(existingSaree) { mutableStateOf(existingSaree?.description ?: "") }
    var blouseIncluded by remember(existingSaree) { mutableStateOf(existingSaree?.blouseIncluded ?: true) }
    var published by remember(existingSaree) { mutableStateOf(existingSaree?.published ?: true) }
    var selectedImageValue by remember(existingSaree) {
        mutableStateOf(existingSaree?.imageKey.orEmpty())
    }
    var selectedPresetLabel by remember(existingSaree) { mutableStateOf<String?>(null) }
    var isEncodingProductImage by remember { mutableStateOf(false) }
    var isGeneratingAiDraft by remember { mutableStateOf(false) }
    var productImageStatus by remember { mutableStateOf<String?>(null) }
    var aiDraftStatus by remember { mutableStateOf<String?>(null) }
    var sellerLat by remember(existingSaree, profile.latitude) {
        mutableDoubleStateOf(existingSaree?.sellerLatitude ?: profile.latitude)
    }
    var sellerLng by remember(existingSaree, profile.longitude) {
        mutableDoubleStateOf(existingSaree?.sellerLongitude ?: profile.longitude)
    }
    var sellerMapLoc by remember(existingSaree, profile.mapLocationLabel) {
        mutableStateOf(
            existingSaree?.sellerMapLocation?.takeIf { it.isNotBlank() }
                ?: profile.mapLocationLabel
        )
    }
    var sellerPhone by remember(existingSaree, profile.phone) {
        mutableStateOf(
            existingSaree?.sellerPhone?.takeIf { it.isNotBlank() }
                ?: profile.phone
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val productPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingProductImage = true
            productImageStatus = null
            validationError = null
            scope.launch {
                val encoded = encodeSareeImageFromUri(context, uri)
                isEncodingProductImage = false
                if (encoded != null) {
                    selectedImageValue = encoded
                    productImageStatus = "Product photo uploaded and ready to publish"
                } else {
                    productImageStatus = "Could not process image — try a smaller JPEG/PNG photo"
                }
            }
        }
    }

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
                Text(
                    text = if (existingSaree == null) "Add Saree Listing" else "Update Saree & Product Type",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (existingSaree == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick-Fill Heritage Preset",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HERITAGE_COLLECTION_PRESETS, key = { it.shortLabel }) { preset ->
                            FilterChip(
                                selected = selectedPresetLabel == preset.shortLabel,
                                onClick = {
                                    selectedPresetLabel = preset.shortLabel
                                    title = preset.title
                                    fabric = preset.productType.displayName
                                    weaveOrigin = preset.weaveOrigin
                                    colorName = preset.colorName
                                    blouseIncluded = preset.blouseIncluded
                                    priceText = preset.price.toString()
                                    mrpText = preset.originalPrice.toString()
                                    if (stockText.isBlank()) {
                                        stockText = preset.stockCount.toString()
                                    }
                                    description = preset.description
                                    if (!isUploadedImageValue(selectedImageValue)) {
                                        selectedImageValue = preset.imageKey.wireValue
                                        productImageStatus = "Heritage weave image selected (or upload your own photo)"
                                    }
                                    validationError = null
                                },
                                label = { Text(preset.shortLabel) },
                                modifier = Modifier.testTag("heritage_preset_${preset.productType.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Text(
                text = "Product Photo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val hasCustomProductPhoto = isUploadedImageValue(selectedImageValue)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasCustomProductPhoto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SareeArtworkImage(
                            imageValue = selectedImageValue,
                            contentDescription = "Selected saree product image",
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = when {
                                    hasCustomProductPhoto -> "Uploaded Product Photo"
                                    selectedImageValue.isNotBlank() -> SareeImageKey.fromRaw(selectedImageValue).label
                                    else -> "No Product Photo Yet"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = productImageStatus ?: if (hasCustomProductPhoto) {
                                    "Custom saree photo attached to this listing"
                                } else {
                                    "Upload your saree photo from gallery or pick a heritage weave image below"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    productPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isEncodingProductImage && !isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("upload_saree_image_button")
                            ) {
                                if (isEncodingProductImage) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (selectedImageValue.isNotBlank()) "Change" else "Upload")
                            }
                            if (selectedImageValue.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        selectedImageValue = ""
                                        productImageStatus = "Photo cleared — upload a photo or pick a heritage image"
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("remove_saree_image_button")
                                ) {
                                    Text("Remove Photo")
                                }
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SareeImageKey.entries, key = { it.wireValue }) { heritageImage ->
                            val isSelected = selectedImageValue == heritageImage.wireValue
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedImageValue = heritageImage.wireValue
                                        productImageStatus = "Using ${heritageImage.label} heritage artwork"
                                        validationError = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SareeArtworkImage(
                                        imageKey = heritageImage,
                                        contentDescription = heritageImage.label,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Text(
                                        text = heritageImage.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Product Type Selector (updates live Buyer side Product Type grouping)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Product Type (Live Buyer Category)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val matchedType = SareeProductType.fromFabric(fabric)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SareeProductType.entries, key = { it.name }) { type ->
                        val isSelected = matchedType == type
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val previousDefaultOrigin = matchedType?.defaultOrigin
                                fabric = type.displayName
                                if (weaveOrigin.isBlank() || weaveOrigin == previousDefaultOrigin) {
                                    weaveOrigin = type.defaultOrigin
                                }
                                if (selectedImageValue.isBlank()) {
                                    selectedImageValue = type.defaultImageKey.wireValue
                                    productImageStatus = "Matched ${type.displayName} heritage artwork"
                                }
                                validationError = null
                            },
                            label = { Text(type.displayName) },
                            modifier = Modifier.testTag("product_type_chip_${type.name.lowercase()}")
                        )
                    }
                }
            }

            // Gemini AI Auto-Draft Listing Button
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gemini AI Listing Assistant",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = aiDraftStatus ?: "Generate title, INR pricing & weave notes from your photo or Product Type.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (!isGeneratingAiDraft) {
                                isGeneratingAiDraft = true
                                aiDraftStatus = "Asking Gemini AI…"
                                validationError = null
                                scope.launch {
                                    val bitmap = withContext(Dispatchers.IO) {
                                        decodeImageDataUriBytes(selectedImageValue)?.let { bytes ->
                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        }
                                    }
                                    val result = SareeAiHelper.generateSareeListingDraft(
                                        productTypeHint = fabric,
                                        titleHint = title,
                                        shopName = profile.shopName,
                                        city = profile.city,
                                        photoBitmap = bitmap
                                    )
                                    isGeneratingAiDraft = false
                                    result.onSuccess { draft ->
                                        title = draft.title
                                        fabric = draft.productType
                                        weaveOrigin = draft.weaveOrigin
                                        colorName = draft.colorName
                                        priceText = draft.suggestedPrice.toString()
                                        mrpText = draft.suggestedMrp.toString()
                                        if (stockText.isBlank()) stockText = "6"
                                        description = draft.description
                                        aiDraftStatus = "Gemini AI drafted ${draft.productType} details — review & publish!"
                                    }.onFailure { err ->
                                        aiDraftStatus = err.localizedMessage ?: "Gemini AI draft failed."
                                    }
                                }
                            }
                        },
                        enabled = !isGeneratingAiDraft && !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_autofill_saree_button")
                    ) {
                        if (isGeneratingAiDraft) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Draft AI")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80); validationError = null },
                label = { Text("Saree Title") },
                placeholder = { Text("Enter saree name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saree_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fabric,
                    onValueChange = { fabric = it.take(40); validationError = null },
                    label = { Text("Product Type / Fabric") },
                    placeholder = { Text("e.g., Banarasi Silk") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("saree_fabric_input")
                )
                OutlinedTextField(
                    value = weaveOrigin,
                    onValueChange = { weaveOrigin = it.take(40); validationError = null },
                    label = { Text("Origin City") },
                    placeholder = { Text("City / cluster") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("saree_origin_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = colorName,
                    onValueChange = { colorName = it.take(40); validationError = null },
                    label = { Text("Color Shade") },
                    placeholder = { Text("Primary color") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("saree_color_input")
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter(Char::isDigit).take(5); validationError = null },
                    label = { Text("Stock (Pcs)") },
                    placeholder = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("saree_stock_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit).take(6); validationError = null },
                    label = { Text("Selling Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("saree_price_input")
                )
                OutlinedTextField(
                    value = mrpText,
                    onValueChange = { mrpText = it.filter(Char::isDigit).take(6); validationError = null },
                    label = { Text("Original MRP (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("saree_mrp_input")
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(300); validationError = null },
                label = { Text("Zari & Craftsmanship Details") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saree_description_input")
            )

            OutlinedTextField(
                value = sellerPhone,
                onValueChange = { sellerPhone = it.take(20); validationError = null },
                label = { Text("WhatsApp Contact Number") },
                placeholder = { Text("+919876543210") },
                supportingText = { Text("Buyers tap WhatsApp on this saree to message you directly") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saree_whatsapp_phone_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Unstitched Blouse Piece Included", style = MaterialTheme.typography.bodyLarge)
                    Text("0.8m matching border blouse", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = blouseIncluded,
                    onCheckedChange = { blouseIncluded = it },
                    modifier = Modifier.testTag("saree_blouse_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live in Buyer Marketplace", style = MaterialTheme.typography.bodyLarge)
                    Text("Visible under its Product Type in real time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = published,
                    onCheckedChange = { published = it },
                    modifier = Modifier.testTag("saree_published_switch")
                )
            }

            SellerMapLocationPickerCard(
                latitude = sellerLat,
                longitude = sellerLng,
                mapLocationLabel = sellerMapLoc,
                onLocationChanged = { lat, lng, label ->
                    sellerLat = lat
                    sellerLng = lng
                    sellerMapLoc = label
                }
            )

            val err = validationError
            if (err != null) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val price = priceText.toLongOrNull()
                    val mrp = mrpText.toLongOrNull() ?: price
                    val stock = stockText.toLongOrNull()
                    when {
                        selectedImageValue.isBlank() -> validationError = "Please upload a saree product photo or choose a heritage weave image."
                        title.trim().length < 3 -> validationError = "Enter a saree title (min 3 characters)."
                        fabric.trim().length < 2 -> validationError = "Select or enter a Product Type (min 2 characters)."
                        weaveOrigin.trim().length < 2 -> validationError = "Enter the weave origin."
                        colorName.trim().length < 2 -> validationError = "Enter a color shade."
                        price == null || price !in 100L..600_000L -> validationError = "Selling price must be ₹100 – ₹6,00,000."
                        mrp == null || mrp < price || mrp > 700_000L -> validationError = "Original MRP must be at least selling price."
                        stock == null || stock !in 0L..10_000L -> validationError = "Stock must be 0 – 10,000 pcs."
                        sellerPhone.isNotBlank() && sellerPhone.filter(Char::isDigit).length < 7 ->
                            validationError = "Enter a valid WhatsApp phone number (or leave blank)."
                        else -> onSave(
                            existingSaree?.id,
                            profile.shopName,
                            profile.resolvedBrandLogoRaw(),
                            profile.email,
                            sellerPhone.trim(),
                            profile.resolvedAddress(),
                            title,
                            fabric,
                            weaveOrigin,
                            colorName,
                            blouseIncluded,
                            price,
                            mrp,
                            stock,
                            existingSaree?.stockCount ?: 0L,
                            existingSaree?.resolvedAddedStock() ?: 0L,
                            published,
                            selectedImageValue,
                            description,
                            sellerLat,
                            sellerLng,
                            sellerMapLoc
                        )
                    }
                },
                enabled = !isBusy && !isEncodingProductImage && !isGeneratingAiDraft,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_saree_button")
            ) {
                Text(if (existingSaree == null) "Publish Saree Listing" else "Save Listing Changes")
            }
        }
    }
}
