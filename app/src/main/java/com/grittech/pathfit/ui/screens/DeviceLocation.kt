package com.grittech.pathfit.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.grittech.pathfit.domain.PlaceResolver
import com.grittech.pathfit.model.RegionOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

sealed interface PlaceLookup {
    data class Found(val place: RegionOption) : PlaceLookup
    data object NoPermission : PlaceLookup
    data object ServicesOff : PlaceLookup
    data object Unavailable : PlaceLookup
}

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Last known fix first (instant), then one fresh fix with a timeout. Geocoding runs off the main thread. */
@SuppressLint("MissingPermission")
suspend fun lookupDevicePlace(context: Context): PlaceLookup {
    if (!hasLocationPermission(context)) return PlaceLookup.NoPermission
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return PlaceLookup.Unavailable
    if (!LocationManagerCompat.isLocationEnabled(manager)) return PlaceLookup.ServicesOff

    val providers = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    ).filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

    val cached = providers
        .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
    val location = cached ?: withTimeoutOrNull(8_000) {
        val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
            ?: return@withTimeoutOrNull null
        suspendCancellableCoroutine<Location?> { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                signal,
                ContextCompat.getMainExecutor(context),
            ) { fix -> if (cont.isActive) cont.resume(fix) }
        }
    } ?: return PlaceLookup.Unavailable

    val place = withContext(Dispatchers.IO) { reverseGeocode(context, location) }
    return place?.let { PlaceLookup.Found(it) } ?: PlaceLookup.Unavailable
}

private fun reverseGeocode(context: Context, location: Location): RegionOption? {
    if (!Geocoder.isPresent()) return null
    val address = runCatching {
        @Suppress("DEPRECATION")
        Geocoder(context, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)
    }.getOrNull()?.firstOrNull() ?: return null
    val label = listOfNotNull(address.locality ?: address.subAdminArea, address.adminArea, address.countryName)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(", ")
        .ifBlank { address.getAddressLine(0).orEmpty() }
    if (label.isBlank()) return null
    val country = address.countryCode?.takeIf { it.isNotBlank() } ?: return null
    return PlaceResolver.resolve(label, country)
}
