package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.openGoogleMapsLocation
import com.example.data.model.SellerProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellerPublicBoutiqueCard(
    sellerProfile: SellerProfile,
    buyerName: String = "",
    modifier: Modifier = Modifier,
    isSyncedInFirestore: Boolean = true
) {
    val context = LocalContext.current
    val resolvedBusiness = sellerProfile.businessName.ifBlank { "Heritage Saree Boutique" }
    val resolvedOwner = sellerProfile.ownerName.ifBlank { "Master Artisan" }
    val fullAddress = sellerProfile.formattedFullAddress()
    val whatsappTarget = sellerProfile.resolvedWhatsApp()

    val specialties = sellerProfile.specialtyWeaves
        .split(",", "•", "|")
        .map { it.trim() }
        .filter { it.isNotBlank() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Boutique Hero Showcase Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("seller_public_boutique_hero")
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BrandLogoBadge(
                                logoValue = sellerProfile.resolvedBrandLogoRaw(),
                                size = 56.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = resolvedBusiness,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isSyncedInFirestore) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified Boutique",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (sellerProfile.tagline.isNotBlank()) {
                                    Text(
                                        text = sellerProfile.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BoutiqueMetaChip(
                                icon = Icons.Filled.Person,
                                label = resolvedOwner
                            )
                            if (sellerProfile.yearsInBusiness > 0L) {
                                BoutiqueMetaChip(
                                    icon = Icons.Filled.WorkHistory,
                                    label = "${sellerProfile.yearsInBusiness}+ yrs heritage"
                                )
                            }
                            if (sellerProfile.city.isNotBlank()) {
                                BoutiqueMetaChip(
                                    icon = Icons.Filled.LocationOn,
                                    label = listOf(sellerProfile.city, sellerProfile.state)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (sellerProfile.bio.isNotBlank()) {
                        Text(
                            text = "Heritage & Craft Story",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = sellerProfile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (specialties.isNotEmpty()) {
                        Text(
                            text = "Specialty Weaves",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            specialties.forEach { weave ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = weave,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Direct WhatsApp Inquiry Card
        if (whatsappTarget.isNotBlank()) {
            val greeting = if (buyerName.isNotBlank()) "Hello, this is $buyerName. " else "Hello! "
            WhatsAppSellerBannerCard(
                shopName = resolvedBusiness,
                sellerPhone = whatsappTarget,
                prefilledMessage = "${greeting}I found $resolvedBusiness on Saree Bazaar and would like to inquire about your handloom saree collection.",
                subtitle = "Direct WhatsApp inquiry for catalog availability & custom orders.",
                testTag = "seller_profile_whatsapp_card"
            )
        }

        // Contact & Business Information Card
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
                Text(
                    text = "Contact & Business Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (sellerProfile.phone.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.Call, "Business Phone", sellerProfile.phone)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (sellerProfile.contactEmail.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.Email, "Contact Email", sellerProfile.contactEmail)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (fullAddress.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.LocationOn, "Store Address", fullAddress)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (sellerProfile.businessHours.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.AccessTime, "Business Hours", sellerProfile.businessHours)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (sellerProfile.gstNumber.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.Verified, "GSTIN / Reg ID", sellerProfile.gstNumber)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (sellerProfile.instagramHandle.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.PhotoCamera, "Instagram", sellerProfile.instagramHandle)
                    if (sellerProfile.websiteUrl.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
                if (sellerProfile.websiteUrl.isNotBlank()) {
                    ProfileDetailRow(Icons.Filled.Language, "Website", sellerProfile.websiteUrl)
                }

                // Quick Interactive Contact Action Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sellerProfile.phone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${sellerProfile.phone.trim()}"))
                                runCatching { context.startActivity(dialIntent) }
                                    .onFailure { Toast.makeText(context, "No phone dialer available.", Toast.LENGTH_SHORT).show() }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_profile_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call", maxLines = 1)
                        }
                    }

                    if (sellerProfile.contactEmail.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val mailIntent = Intent(
                                    Intent.ACTION_SENDTO,
                                    Uri.parse("mailto:${sellerProfile.contactEmail.trim()}")
                                ).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "Saree Inquiry • $resolvedBusiness")
                                }
                                runCatching { context.startActivity(mailIntent) }
                                    .onFailure { Toast.makeText(context, "No email app available.", Toast.LENGTH_SHORT).show() }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_profile_email_button")
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email", maxLines = 1)
                        }
                    }

                    if (sellerProfile.hasMapPin()) {
                        Button(
                            onClick = {
                                openGoogleMapsLocation(
                                    context = context,
                                    latitude = sellerProfile.latitude,
                                    longitude = sellerProfile.longitude,
                                    label = sellerProfile.mapLocationLabel.ifBlank { "$resolvedBusiness, ${sellerProfile.city}" }
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_profile_maps_button")
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Maps", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoutiqueMetaChip(
    icon: ImageVector,
    label: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.36f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.64f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyerSellerBoutiqueSheet(
    sellerProfile: SellerProfile,
    buyerName: String,
    isSyncedInFirestore: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Boutique & Contact Profile",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSyncedInFirestore) {
                            "Verified Firestore Seller Directory"
                        } else {
                            "Listing Contact Summary"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_buyer_seller_profile_sheet")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close boutique profile")
                }
            }

            SellerPublicBoutiqueCard(
                sellerProfile = sellerProfile,
                buyerName = buyerName,
                isSyncedInFirestore = isSyncedInFirestore
            )
        }
    }
}
