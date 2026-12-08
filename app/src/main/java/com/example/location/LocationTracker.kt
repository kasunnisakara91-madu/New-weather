package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.remote.NominatimService
import com.example.domain.model.WeatherLocation
import com.example.domain.model.WeatherMappers
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

sealed class GpsLocationResult {
    data class Success(val location: WeatherLocation) : GpsLocationResult()
    data object PermissionDenied : GpsLocationResult()
    data object GpsDisabled : GpsLocationResult()
    data class Error(val message: String) : GpsLocationResult()
}

class LocationTracker(
    private val context: Context,
    private val nominatimService: NominatimService,
) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): GpsLocationResult {
        if (!hasLocationPermission()) {
            return GpsLocationResult.PermissionDenied
        }
        if (!isLocationEnabled()) {
            return GpsLocationResult.GpsDisabled
        }

        val androidLocation = fetchFusedLocation()
            ?: return GpsLocationResult.Error("Unable to acquire GPS fix")

        val (city, country, admin1) = resolveCityName(
            androidLocation.latitude,
            androidLocation.longitude,
        )

        val key = WeatherMappers.locationKey(androidLocation.latitude, androidLocation.longitude)
        return GpsLocationResult.Success(
            WeatherLocation(
                locationKey = key,
                name = city,
                country = country,
                admin1 = admin1,
                latitude = androidLocation.latitude,
                longitude = androidLocation.longitude,
                timezone = "auto",
                isCurrentGps = true,
                lastUpdatedMillis = System.currentTimeMillis(),
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cts.token,
            ).addOnSuccessListener { location ->
                if (location != null) {
                    if (cont.isActive) cont.resume(location)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            if (cont.isActive) cont.resume(last)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }.addOnFailureListener {
                fusedClient.lastLocation
                    .addOnSuccessListener { last ->
                        if (cont.isActive) cont.resume(last)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }

    private suspend fun resolveCityName(
        lat: Double,
        lon: Double,
    ): Triple<String, String, String> = withContext(Dispatchers.IO) {
        // Try Android Geocoder first
        val geocoded = runCatching {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<Address?> { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
                if (address != null) {
                    val city = address.locality
                        ?: address.subAdminArea
                        ?: address.adminArea
                    val country = address.countryName.orEmpty()
                    val admin1 = address.adminArea.orEmpty()
                    if (!city.isNullOrBlank()) {
                        return@runCatching Triple(city, country, admin1)
                    }
                }
            }
            null
        }.getOrNull()

        if (geocoded != null) return@withContext geocoded

        // Fallback to Nominatim reverse geocoding
        val nominatim = runCatching {
            val res = nominatimService.reverseGeocode(lat, lon)
            val addr = res.address
            val city = addr?.city ?: addr?.town ?: addr?.village ?: addr?.suburb ?: addr?.state
            val country = addr?.country.orEmpty()
            val admin1 = addr?.state.orEmpty()
            if (!city.isNullOrBlank()) Triple(city, country, admin1) else null
        }.getOrNull()

        nominatim ?: Triple(
            String.format(Locale.US, "%.2f, %.2f", lat, lon),
            "",
            "",
        )
    }
}
