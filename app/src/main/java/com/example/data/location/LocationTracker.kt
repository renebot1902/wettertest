package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.SavedLocation
import com.example.data.remote.OpenMeteoNetwork
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

class LocationTracker(private val context: Context) {

    fun hasLocationPermission(): Boolean = hasFineLocationPermission() || hasCoarseLocationPermission()

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    private fun hasCoarseLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): SavedLocation? {
        if (!hasLocationPermission()) return null

        val androidLocation = getFusedLocation() ?: getLastKnownManagerLocation() ?: return null
        val (title, streetDetail) = reverseGeocode(
            lat = androidLocation.latitude,
            lon = androidLocation.longitude,
            accuracyMeters = if (androidLocation.hasAccuracy()) androidLocation.accuracy.roundToInt() else null
        )
        return SavedLocation(
            name = title,
            region = streetDetail,
            latitude = androidLocation.latitude,
            longitude = androidLocation.longitude,
            isGps = true
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLocation(): Location? {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val current = withTimeoutOrNull(5000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val cancellation = CancellationTokenSource()
                cont.invokeOnCancellation { cancellation.cancel() }
                try {
                    fusedClient.getCurrentLocation(
                        priority,
                        cancellation.token
                    ).addOnSuccessListener { location ->
                        if (cont.isActive) cont.resume(location)
                    }.addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (current != null) return current

        // Fast indoor Wi-Fi / cell fallback if high-accuracy satellite fix timed out
        if (priority == Priority.PRIORITY_HIGH_ACCURACY) {
            val balanced = withTimeoutOrNull(3500L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val cancellation = CancellationTokenSource()
                    cont.invokeOnCancellation { cancellation.cancel() }
                    try {
                        fusedClient.getCurrentLocation(
                            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                            cancellation.token
                        ).addOnSuccessListener { location ->
                            if (cont.isActive) cont.resume(location)
                        }.addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (balanced != null) return balanced
        }

        return withTimeoutOrNull(2500L) {
            suspendCancellableCoroutine<Location?> { cont ->
                try {
                    fusedClient.lastLocation
                        .addOnSuccessListener { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownManagerLocation(): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
        accuracyMeters: Int?
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val fallbackCoords = String.format(Locale.GERMAN, "%.4f° N, %.4f° O", lat, lon)
        val accuracySuffix = accuracyMeters?.takeIf { it > 0 }?.let { "GPS ±$it m" }

        // 1. Try OpenStreetMap Nominatim (zoom=18) for exact street + house number + city district
        val nominatimResult = runCatching {
            withTimeoutOrNull(4500L) {
                OpenMeteoNetwork.nominatimApi.reverseGeocode(latitude = lat, longitude = lon)
            }
        }.getOrNull()?.address

        if (nominatimResult != null) {
            val city = nominatimResult.city
                ?: nominatimResult.town
                ?: nominatimResult.village
                ?: nominatimResult.municipality
                ?: nominatimResult.state
            val district = nominatimResult.suburb
                ?: nominatimResult.cityDistrict
                ?: nominatimResult.quarter
                ?: nominatimResult.borough
                ?: nominatimResult.neighbourhood
            val road = nominatimResult.road
                ?: nominatimResult.pedestrian
                ?: nominatimResult.footway
                ?: nominatimResult.path
            val streetLine = listOfNotNull(road, nominatimResult.houseNumber)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { null }

            val title = buildLocationTitle(city, district, fallbackCoords)
            val detailParts = buildList {
                if (streetLine != null) add(streetLine)
                if (!nominatimResult.postcode.isNullOrBlank() && !city.isNullOrBlank()) {
                    add("${nominatimResult.postcode} $city")
                } else if (!district.isNullOrBlank() && district != title && streetLine == null) {
                    add(district)
                }
                if (accuracySuffix != null) add(accuracySuffix)
            }
            if (city != null || district != null || streetLine != null) {
                return@withContext title to detailParts.joinToString(" · ")
            }
        }

        // 2. Fallback to Android system Geocoder with full street & subLocality extraction
        if (!Geocoder.isPresent()) {
            return@withContext fallbackCoords to (accuracySuffix ?: "")
        }

        val geocoder = Geocoder(context, Locale.GERMAN)
        val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(3000L) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(lat, lon, 1) { addresses ->
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
        }

        if (address == null) {
            return@withContext fallbackCoords to (accuracySuffix ?: "")
        }

        val city = address.locality ?: address.subAdminArea ?: address.adminArea
        val district = address.subLocality
        val streetLine = listOfNotNull(address.thoroughfare, address.subThoroughfare)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { null }

        val title = buildLocationTitle(city, district, fallbackCoords)
        val detailParts = buildList {
            if (streetLine != null) add(streetLine)
            if (!address.postalCode.isNullOrBlank() && !city.isNullOrBlank()) {
                add("${address.postalCode} $city")
            } else if (!address.adminArea.isNullOrBlank() && address.adminArea != city) {
                add(address.adminArea)
            }
            if (accuracySuffix != null) add(accuracySuffix)
        }
        title to detailParts.joinToString(" · ")
    }

    private fun buildLocationTitle(city: String?, district: String?, fallback: String): String {
        val cleanCity = city?.trim().orEmpty()
        val cleanDistrict = district?.trim().orEmpty()
        return when {
            cleanCity.isNotEmpty() && cleanDistrict.isNotEmpty() && !cleanCity.equals(cleanDistrict, ignoreCase = true) ->
                "$cleanCity · $cleanDistrict"
            cleanDistrict.isNotEmpty() -> cleanDistrict
            cleanCity.isNotEmpty() -> cleanCity
            else -> fallback
        }
    }
}
