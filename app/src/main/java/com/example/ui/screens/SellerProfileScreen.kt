package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SareeProductType
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BrandLogoSelector
import com.example.ui.components.SellerMapLocationPickerCard
import com.example.ui.components.SellerPublicBoutiqueCard
import com.example.ui.viewmodel.UiState

private val HOURS_PRESETS = listOf(
    "Mon–Sat, 10 AM – 8 PM",
    "Daily, 10:30 AM – 8:30 PM",
    "Mon–Fri, 9:30 AM – 6:30 PM"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellerProfileScreen(
    userProfile: UserProfile,
    sellerProfileState: UiState<SellerProfile?>,
    isBusy: Boolean,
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
    ) -> Unit
) {
    if (sellerProfileState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val existingProfile = (sellerProfileState as? UiState.Success)?.data
    val stateError = (sellerProfileState as? UiState.Error)?.message
    val syncKey = existingProfile?.updatedAt?.seconds ?: 0L

    var previewMode by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = previewMode) {
        previewMode = false
    }

    var ownerName by remember(existingProfile?.sellerId, syncKey, userProfile.displayName) {
        mutableStateOf(existingProfile?.ownerName?.ifBlank { userProfile.displayName } ?: userProfile.displayName)
    }
    var businessName by remember(existingProfile?.sellerId, syncKey, userProfile.shopName) {
        mutableStateOf(existingProfile?.businessName?.ifBlank { userProfile.shopName } ?: userProfile.shopName)
    }
    var tagline by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.tagline.orEmpty())
    }
    var bio by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.bio.orEmpty())
    }
    var specialtyWeaves by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.specialtyWeaves.orEmpty())
    }
    var yearsText by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(
            if (existingProfile != null && existingProfile.yearsInBusiness > 0L) {
                existingProfile.yearsInBusiness.toString()
            } else {
                ""
            }
        )
    }
    var gstNumber by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.gstNumber.orEmpty())
    }
    var contactEmail by remember(existingProfile?.sellerId, syncKey, userProfile.email) {
        mutableStateOf(existingProfile?.contactEmail?.ifBlank { userProfile.email } ?: userProfile.email)
    }
    var phone by remember(existingProfile?.sellerId, syncKey, userProfile.phone) {
        mutableStateOf(existingProfile?.phone?.ifBlank { userProfile.phone } ?: userProfile.phone)
    }
    var whatsappNumber by remember(existingProfile?.sellerId, syncKey, userProfile.phone) {
        mutableStateOf(existingProfile?.whatsappNumber?.ifBlank { userProfile.phone } ?: userProfile.phone)
    }
    var websiteUrl by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.websiteUrl.orEmpty())
    }
    var instagramHandle by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.instagramHandle.orEmpty())
    }
    var businessAddress by remember(existingProfile?.sellerId, syncKey, userProfile.address) {
        mutableStateOf(existingProfile?.businessAddress?.ifBlank { userProfile.resolvedAddress() } ?: userProfile.resolvedAddress())
    }
    var city by remember(existingProfile?.sellerId, syncKey, userProfile.city) {
        mutableStateOf(existingProfile?.city?.ifBlank { userProfile.city } ?: userProfile.city)
    }
    var stateRegion by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.state.orEmpty())
    }
    var pincode by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.pincode.orEmpty())
    }
    var businessHours by remember(existingProfile?.sellerId, syncKey) {
        mutableStateOf(existingProfile?.businessHours?.ifBlank { HOURS_PRESETS.first() } ?: HOURS_PRESETS.first())
    }
    var brandLogoKey by remember(existingProfile?.sellerId, syncKey, userProfile.brandLogoKey) {
        mutableStateOf(existingProfile?.brandLogoKey?.ifBlank { userProfile.resolvedBrandLogoRaw() } ?: userProfile.resolvedBrandLogoRaw())
    }
    var latitude by remember(existingProfile?.sellerId, syncKey, userProfile.latitude) {
        mutableDoubleStateOf(
            if (existingProfile != null && (existingProfile.latitude != 0.0 || existingProfile.longitude != 0.0)) {
                existingProfile.latitude
            } else {
                userProfile.latitude
            }
        )
    }
    var longitude by remember(existingProfile?.sellerId, syncKey, userProfile.longitude) {
        mutableDoubleStateOf(
            if (existingProfile != null && (existingProfile.latitude != 0.0 || existingProfile.longitude != 0.0)) {
                existingProfile.longitude
            } else {
                userProfile.longitude
            }
        )
    }
    var mapLocationLabel by remember(existingProfile?.sellerId, syncKey, userProfile.mapLocationLabel) {
        mutableStateOf(
            existingProfile?.mapLocationLabel?.ifBlank { userProfile.mapLocationLabel }
                ?: userProfile.mapLocationLabel
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val draftPreviewProfile = SellerProfile(
        id = userProfile.userId,
        sellerId = userProfile.userId,
        ownerName = ownerName.trim(),
        businessName = businessName.trim(),
        tagline = tagline.trim(),
        bio = bio.trim(),
        specialtyWeaves = specialtyWeaves.trim(),
        yearsInBusiness = yearsText.toLongOrNull()?.coerceIn(0L, 200L) ?: 0L,
        gstNumber = gstNumber.trim().uppercase(),
        contactEmail = contactEmail.trim(),
        phone = phone.trim(),
        whatsappNumber = whatsappNumber.trim(),
        websiteUrl = websiteUrl.trim(),
        instagramHandle = instagramHandle.trim(),
        businessAddress = businessAddress.trim(),
        city = city.trim(),
        state = stateRegion.trim(),
        pincode = pincode.trim(),
        businessHours = businessHours.trim(),
        brandLogoKey = brandLogoKey,
        latitude = latitude,
        longitude = longitude,
        mapLocationLabel = mapLocationLabel.trim()
    )

    fun validateAndSave() {
        val parsedYears = if (yearsText.isBlank()) 0L else yearsText.toLongOrNull()
        when {
            businessName.trim().length !in 2..80 ->
                validationError = "Business / Boutique name must be 2–80 characters."
            ownerName.trim().length !in 2..60 ->
                validationError = "Owner / Artisan name must be 2–60 characters."
            parsedYears == null || parsedYears !in 0L..200L ->
                validationError = "Years in business must be between 0 and 200."
            contactEmail.trim().length !in 5..100 || !contactEmail.contains("@") ->
                validationError = "Enter a valid business email ID (5–100 characters)."
            phone.trim().length !in 7..20 ->
                validationError = "Enter a valid primary phone number (7–20 characters)."
            businessAddress.trim().length !in 4..160 ->
                validationError = "Business address must be 4–160 characters."
            city.trim().length !in 2..50 ->
                validationError = "City must be 2–50 characters."
            else -> {
                validationError = null
                onSaveSellerProfile(
                    ownerName,
                    businessName,
                    tagline,
                    bio,
                    specialtyWeaves,
                    parsedYears,
                    gstNumber,
                    contactEmail,
                    phone,
                    whatsappNumber,
                    websiteUrl,
                    instagramHandle,
                    businessAddress,
                    city,
                    stateRegion,
                    pincode,
                    businessHours,
                    brandLogoKey,
                    latitude,
                    longitude,
                    mapLocationLabel
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .testTag("seller_profile_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (stateError != null) {
            item(key = "seller_profile_error") {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stateError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Boutique Identity & Sync Status Banner
        item(key = "seller_profile_header_banner") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BrandLogoBadge(logoValue = brandLogoKey, size = 50.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = businessName.ifBlank { "Your Handloom Boutique" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (existingProfile != null) {
                                    "Published in Firestore • Visible to Buyers"
                                } else {
                                    "Pre-filled from account — save to publish full boutique directory card"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (existingProfile != null) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (existingProfile != null) Icons.Filled.CheckCircle else Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = if (existingProfile != null) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (existingProfile != null) "SYNCED" else "DRAFT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (existingProfile != null) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = !previewMode,
                            onClick = { previewMode = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("seller_profile_edit_mode_tab")
                        ) {
                            Text("Edit Profile")
                        }
                        SegmentedButton(
                            selected = previewMode,
                            onClick = { previewMode = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("seller_profile_preview_mode_tab")
                        ) {
                            Text("Buyer Preview")
                        }
                    }
                }
            }
        }

        if (previewMode) {
            item(key = "seller_profile_public_preview") {
                SellerPublicBoutiqueCard(
                    sellerProfile = draftPreviewProfile,
                    isSyncedInFirestore = existingProfile != null
                )
            }
        } else {
            // Section 1: Business Identity & Heritage
            item(key = "seller_profile_business_section") {
                ProfileSectionCard(
                    icon = Icons.Filled.Business,
                    title = "Business & Heritage Identity",
                    subtitle = "Your storefront name, craft story, and handloom specialties"
                ) {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it.take(80); validationError = null },
                        label = { Text("Business / Boutique Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_business_name_input")
                    )

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it.take(60); validationError = null },
                        label = { Text("Owner / Master Artisan Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_owner_name_input")
                    )

                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { tagline = it.take(120); validationError = null },
                        label = { Text("Boutique Tagline") },
                        placeholder = { Text("e.g., Pure handloom Banarasi silk direct from Varanasi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_tagline_input")
                    )

                    OutlinedTextField(
                        value = specialtyWeaves,
                        onValueChange = { specialtyWeaves = it.take(140); validationError = null },
                        label = { Text("Specialty Weaves & Textiles") },
                        placeholder = { Text("Banarasi Silk, Kanjeevaram, Organza…") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_specialties_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SareeProductType.entries.forEach { weave ->
                            val currentTokens = specialtyWeaves.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            val selected = currentTokens.any { it.equals(weave.displayName, ignoreCase = true) }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) {
                                        currentTokens.filterNot { it.equals(weave.displayName, ignoreCase = true) }
                                    } else {
                                        currentTokens + weave.displayName
                                    }
                                    specialtyWeaves = updated.joinToString(", ").take(140)
                                },
                                label = { Text(weave.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = yearsText,
                            onValueChange = { input ->
                                yearsText = input.filter { it.isDigit() }.take(3)
                                validationError = null
                            },
                            label = { Text("Years Active") },
                            placeholder = { Text("0–200") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.42f)
                                .testTag("seller_profile_years_input")
                        )
                        OutlinedTextField(
                            value = gstNumber,
                            onValueChange = { gstNumber = it.uppercase().take(30); validationError = null },
                            label = { Text("GSTIN / Reg ID") },
                            placeholder = { Text("Optional") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("seller_profile_gst_input")
                        )
                    }

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(500); validationError = null },
                        label = { Text("Heritage Story & Boutique Bio") },
                        placeholder = { Text("Describe your weaving lineage, looms, or bespoke blouse tailoring…") },
                        minLines = 3,
                        maxLines = 5,
                        supportingText = { Text("${bio.length}/500") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_bio_input")
                    )

                    BrandLogoSelector(
                        selectedLogoValue = brandLogoKey,
                        onLogoValueChanged = { brandLogoKey = it; validationError = null }
                    )
                }
            }

            // Section 2: Contact Details & Channels
            item(key = "seller_profile_contact_section") {
                ProfileSectionCard(
                    icon = Icons.Filled.ContactPhone,
                    title = "Contact Details & Channels",
                    subtitle = "How buyers reach you by phone, WhatsApp, email, or web"
                ) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(20); validationError = null },
                        label = { Text("Primary Business Phone *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_phone_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = whatsappNumber,
                            onValueChange = { whatsappNumber = it.take(20); validationError = null },
                            label = { Text("WhatsApp Business Number") },
                            placeholder = { Text("+919876543210") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seller_profile_whatsapp_input")
                        )
                        if (phone.isNotBlank() && whatsappNumber != phone) {
                            TextButton(
                                onClick = { whatsappNumber = phone },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Copy from primary business phone")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { contactEmail = it.take(100); validationError = null },
                        label = { Text("Business Contact Email *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_email_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = instagramHandle,
                            onValueChange = { instagramHandle = it.take(60); validationError = null },
                            label = { Text("Instagram Handle") },
                            placeholder = { Text("@yourboutique") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("seller_profile_instagram_input")
                        )
                        OutlinedTextField(
                            value = websiteUrl,
                            onValueChange = { websiteUrl = it.take(160); validationError = null },
                            label = { Text("Website URL") },
                            placeholder = { Text("https://…") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("seller_profile_website_input")
                        )
                    }
                }
            }

            // Section 3: Storefront Address, Hours & Map Location
            item(key = "seller_profile_location_section") {
                ProfileSectionCard(
                    icon = Icons.Filled.LocationOn,
                    title = "Storefront Address, Hours & Map",
                    subtitle = "Physical studio address, operating hours, and Google Maps pin"
                ) {
                    OutlinedTextField(
                        value = businessAddress,
                        onValueChange = { businessAddress = it.take(160); validationError = null },
                        label = { Text("Storefront / Weaving Studio Address *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_profile_address_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it.take(50); validationError = null },
                            label = { Text("City *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("seller_profile_city_input")
                        )
                        OutlinedTextField(
                            value = stateRegion,
                            onValueChange = { stateRegion = it.take(50); validationError = null },
                            label = { Text("State") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("seller_profile_state_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = pincode,
                            onValueChange = { pincode = it.take(16); validationError = null },
                            label = { Text("PIN Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.4f)
                                .testTag("seller_profile_pincode_input")
                        )
                        OutlinedTextField(
                            value = businessHours,
                            onValueChange = { businessHours = it.take(100); validationError = null },
                            label = { Text("Business Hours") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.6f)
                                .testTag("seller_profile_hours_input")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HOURS_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = businessHours == preset,
                                onClick = { businessHours = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    SellerMapLocationPickerCard(
                        latitude = latitude,
                        longitude = longitude,
                        mapLocationLabel = mapLocationLabel,
                        onLocationChanged = { nextLat, nextLng, nextLabel ->
                            latitude = nextLat
                            longitude = nextLng
                            mapLocationLabel = nextLabel
                        }
                    )
                }
            }

            if (validationError != null) {
                item(key = "seller_profile_validation_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item(key = "seller_profile_save_cta") {
                Button(
                    onClick = { validateAndSave() },
                    enabled = !isBusy,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("save_seller_profile_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving Boutique Profile…")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (existingProfile != null) {
                                "Update Seller Profile"
                            } else {
                                "Save & Publish Seller Profile"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            content()
        }
    }
}
