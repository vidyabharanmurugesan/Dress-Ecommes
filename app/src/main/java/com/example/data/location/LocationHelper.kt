package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class CapturedLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String
)

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentStoreLocation(context: Context): Result<CapturedLocation> {
    if (!hasLocationPermission(context)) {
        return Result.failure(IllegalStateException("Location permission is required to capture GPS coordinates."))
    }
    return try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        var location: Location? = null
        try {
            location = client.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.token
            ).await()
        } catch (_: Exception) {
            location = null
        }
        if (location == null) {
            location = client.lastLocation.await()
        }
        if (location == null) {
            return Result.failure(
                IllegalStateException("Unable to read GPS fix right now. Enable device Location or enter your map address manually.")
            )
        }
        val lat = location.latitude.coerceIn(-90.0, 90.0)
        val lng = location.longitude.coerceIn(-180.0, 180.0)
        val label = resolveAddressLabel(context, lat, lng)
        Result.success(CapturedLocation(latitude = lat, longitude = lng, label = label))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private suspend fun resolveAddressLabel(
    context: Context,
    latitude: Double,
    longitude: Double
): String {
    val fallback = String.format(Locale.US, "Pin (%.4f, %.4f)", latitude, longitude)
    if (!Geocoder.isPresent()) return fallback

    val geocoder = Geocoder(context, Locale.getDefault())
    val addresses: List<Address> = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(latitude, longitude, 1) { list ->
                    if (cont.isActive) cont.resume(list)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            withContext(Dispatchers.IO) {
                geocoder.getFromLocation(latitude, longitude, 1).orEmpty()
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    val first = addresses.firstOrNull() ?: return fallback
    val parts = listOfNotNull(
        first.featureName?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) },
        first.subLocality?.takeIf { it.isNotBlank() },
        first.locality?.takeIf { it.isNotBlank() },
        first.adminArea?.takeIf { it.isNotBlank() }
    ).distinct()

    val joined = parts.joinToString(", ").take(140)
    return joined.ifBlank { fallback }
}

fun openGoogleMapsLocation(
    context: Context,
    latitude: Double,
    longitude: Double,
    label: String
) {
    val hasCoords = latitude != 0.0 || longitude != 0.0
    val encodedLabel = Uri.encode(label.ifBlank { "Seller Saree Boutique" })
    val geoUri = if (hasCoords) {
        "geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)".toUri()
    } else {
        "geo:0,0?q=$encodedLabel".toUri()
    }
    val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: ActivityNotFoundException) {
        val webUri = if (hasCoords) {
            "https://maps.google.com/?q=$latitude,$longitude".toUri()
        } else {
            "https://maps.google.com/?q=$encodedLabel".toUri()
        }
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}
