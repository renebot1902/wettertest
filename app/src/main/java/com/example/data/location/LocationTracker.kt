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
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

class LocationTracker(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): SavedLocation? {
        if (!hasLocationPermission()) return null

        val androidLocation = getFusedLocation() ?: getLastKnownManagerLocation() ?: return null
        val (city, region) = reverseGeocode(androidLocation.latitude, androidLocation.longitude)
        return SavedLocation(
            name = city,
            region = region,
            latitude = androidLocation.latitude,
            longitude = androidLocation.longitude,
            isGps = true
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLocation(): Location? {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)

        // First try active current location with balanced power (works with COARSE permission)
        val current = withTimeoutOrNull(6500L) {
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
        if (current != null) return current

        // Fallback to cached lastLocation from FusedLocationProviderClient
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
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val fallbackCity = String.format(Locale.GERMAN, "%.2f° N, %.2f° O", lat, lon)
            if (!Geocoder.isPresent()) return@withContext fallbackCity to ""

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

            if (address == null) return@withContext fallbackCity to ""
            val city = address.locality
                ?: address.subAdminArea
                ?: address.adminArea
                ?: fallbackCity
            val region = listOfNotNull(
                address.adminArea?.takeIf { it != city },
                address.countryName
            ).joinToString(", ")
            city to region
        }
}
