package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountRole
import com.example.data.model.isUploadedBrandLogoValue
import com.example.ui.components.BrandLogoSelector
import com.example.ui.components.SellerMapLocationPickerCard

@Composable
fun SignupOnboardingScreen(
    initialRole: AccountRole,
    initialDisplayName: String,
    userEmail: String?,
    isBusy: Boolean,
    feedbackMessage: String?,
    onCreateProfile: (
        displayName: String,
        email: String,
        shopName: String,
        address: String,
        city: String,
        phone: String,
        role: AccountRole,
        brandLogoKey: String,
        latitude: Double,
        longitude: Double,
        mapLocationLabel: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole) }
    var displayName by remember { mutableStateOf(initialDisplayName.take(60)) }
    var email by remember { mutableStateOf(userEmail.orEmpty().take(100)) }
    var shopName by remember { mutableStateOf("") }
    var selectedBrandLogoValue by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var latitude by remember { mutableDoubleStateOf(0.0) }
    var longitude by remember { mutableDoubleStateOf(0.0) }
    var mapLocationLabel by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val isSeller = selectedRole == AccountRole.SELLER

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSeller) "Seller Sign-Up Details" else "Buyer Sign-Up Details",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = "Verified Google ID: $userEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("onboarding_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Switch Account")
                }
            }

            Surface(
                color = if (isSeller) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSeller) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondary
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSeller) Icons.Filled.Storefront else Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = if (isSeller) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${selectedRole.label} Registration",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isSeller) {
                                "Set your User Name, Brand Name, Brand Logo, Email ID, Store Address, Phone & Google Map pin."
                            } else {
                                "Set your User Name, Email ID, Delivery Address, City & Phone Number for real-time orders."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.complete_signup_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(60); validationError = null },
                label = { Text(if (isSeller) "Seller User Name" else "Buyer User Name") },
                placeholder = { Text(if (isSeller) "e.g., Meera Devi" else "e.g., Ananya Sharma") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_name_input")
            )

            if (isSeller) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it.take(80); validationError = null },
                    label = { Text("Brand / Boutique Name") },
                    placeholder = { Text("e.g., Kashi Heritage Looms") },
                    leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_shop_input")
                )

                BrandLogoSelector(
                    selectedLogoValue = selectedBrandLogoValue,
                    onLogoValueChanged = {
                        selectedBrandLogoValue = it
                        validationError = null
                    }
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(100); validationError = null },
                label = { Text("Email ID") },
                placeholder = { Text("you@example.com") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_email_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Authentication is secured with Google Sign-In. Email ID is synced in real time for boutique & order contact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(160); validationError = null },
                label = { Text(if (isSeller) "Boutique Store Address" else "Full Delivery Address") },
                placeholder = {
                    Text(
                        if (isSeller) "e.g., 18 Dashashwamedh Rd, Near Chowk"
                        else "e.g., Flat 402, 42 Indiranagar 100ft Rd"
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_address_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it.take(50); validationError = null },
                    label = { Text("City") },
                    placeholder = { Text(if (isSeller) "Varanasi" else "Bengaluru") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signup_city_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(20); validationError = null },
                    label = { Text(if (isSeller) "WhatsApp & Phone" else "Phone Number") },
                    placeholder = { Text("+919876543210") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("signup_phone_input")
                )
            }

            if (isSeller) {
                SellerMapLocationPickerCard(
                    latitude = latitude,
                    longitude = longitude,
                    mapLocationLabel = mapLocationLabel,
                    onLocationChanged = { lat, lng, label ->
                        latitude = lat
                        longitude = lng
                        mapLocationLabel = label
                    }
                )
            }

            val errToShow = validationError ?: feedbackMessage
            if (!errToShow.isNullOrBlank()) {
                Text(
                    text = errToShow,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val cleanAddr = address.trim()
                    when {
                        displayName.trim().length < 2 -> validationError = "Enter your user name (min 2 characters)."
                        isSeller && shopName.trim().length < 2 -> validationError = "Enter your brand name (min 2 characters)."
                        isSeller && !isUploadedBrandLogoValue(selectedBrandLogoValue) -> validationError = "Please upload your boutique brand logo."
                        email.trim().length < 5 || !email.contains("@") -> validationError = "Enter a valid email ID."
                        cleanAddr.length < 4 -> validationError = if (isSeller) {
                            "Enter your boutique address (min 4 characters)."
                        } else {
                            "Enter your delivery address (min 4 characters)."
                        }
                        city.trim().length < 2 -> validationError = "Enter your city (min 2 characters)."
                        phone.trim().length < 7 -> validationError = "Enter a valid phone number (min 7 digits)."
                        else -> onCreateProfile(
                            displayName,
                            email,
                            if (isSeller) shopName else cleanAddr.take(80),
                            cleanAddr,
                            city,
                            phone,
                            selectedRole,
                            if (isSeller) selectedBrandLogoValue else "",
                            if (isSeller) latitude else 0.0,
                            if (isSeller) longitude else 0.0,
                            if (isSeller) mapLocationLabel else ""
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("signup_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = if (isSeller) "Save Seller Profile & Open Studio" else "Save Buyer Profile & Explore",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = {
                        selectedRole = if (isSeller) AccountRole.BUYER else AccountRole.SELLER
                        validationError = null
                    },
                    modifier = Modifier.testTag("onboarding_switch_role_link")
                ) {
                    Text(
                        if (isSeller) "Register as a Buyer instead?" else "Register as a Seller instead?"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
