package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.location.fetchCurrentStoreLocation
import com.example.data.location.hasLocationPermission
import com.example.data.location.openGoogleMapsLocation
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SellerMapLocationPickerCard(
    latitude: Double,
    longitude: Double,
    mapLocationLabel: String,
    onLocationChanged: (Double, Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isFetching by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }

    fun captureLocation() {
        scope.launch {
            isFetching = true
            locationError = null
            fetchCurrentStoreLocation(context)
                .onSuccess { captured ->
                    onLocationChanged(captured.latitude, captured.longitude, captured.label)
                }
                .onFailure { err ->
                    locationError = err.localizedMessage ?: "Unable to capture GPS location."
                }
            isFetching = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            captureLocation()
        } else {
            locationError = "Location permission denied. You can type your boutique address below."
        }
    }

    val hasCoords = latitude != 0.0 || longitude != 0.0

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        text = "Buyers can view your pinned store on Google Maps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = mapLocationLabel,
                onValueChange = { onLocationChanged(latitude, longitude, it.take(140)) },
                label = { Text("Store Map Address / Landmark") },
                placeholder = { Text("e.g., Chowk Silk Market, Varanasi") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seller_map_address_input")
            )

            if (hasCoords) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Pinned GPS: %.5f, %.5f",
                            latitude,
                            longitude
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (locationError != null) {
                Text(
                    text = locationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (hasLocationPermission(context)) {
                            captureLocation()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isFetching,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("capture_google_map_location_button")
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Getting GPS…")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Get Map Location")
                    }
                }

                if (hasCoords || mapLocationLabel.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            openGoogleMapsLocation(
                                context = context,
                                latitude = latitude,
                                longitude = longitude,
                                label = mapLocationLabel
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("preview_google_maps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Maps")
                    }
                }
            }
        }
    }
}

@Composable
fun SellerMapLocationDialog(
    initialLatitude: Double,
    initialLongitude: Double,
    initialLabel: String,
    isBusy: Boolean,
    onSave: (Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var lat by remember(initialLatitude) { mutableDoubleStateOf(initialLatitude) }
    var lng by remember(initialLongitude) { mutableDoubleStateOf(initialLongitude) }
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Boutique Google Map Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SellerMapLocationPickerCard(
                    latitude = lat,
                    longitude = lng,
                    mapLocationLabel = label,
                    onLocationChanged = { nextLat, nextLng, nextLabel ->
                        lat = nextLat
                        lng = nextLng
                        label = nextLabel
                        errorMsg = null
                    }
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (lat == 0.0 && lng == 0.0 && label.isBlank()) {
                        errorMsg = "Capture GPS location or enter a store map address."
                    } else {
                        onSave(lat, lng, label)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_seller_map_location_button")
            ) {
                Text("Save Location")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
