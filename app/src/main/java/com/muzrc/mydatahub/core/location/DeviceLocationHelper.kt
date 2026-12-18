package com.muzrc.mydatahub.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.util.Consumer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface LocationDetectResult {
    data class Success(
        val location: DistrictLocation,
        val lat: Double,
        val lon: Double,
        val distanceKm: Double
    ) : LocationDetectResult

    data object PermissionDenied : LocationDetectResult
    data object LocationDisabled : LocationDetectResult
    data class OutsideMalaysia(
        val nearest: DistrictLocation,
        val distanceKm: Double
    ) : LocationDetectResult

    data object Unavailable : LocationDetectResult
}

/**
 * Pure AndroidX LocationManagerCompat helper (zero Google Play Services bloat).
 * Coordinates are matched strictly offline against MalaysiaLocations via Rust Haversine.
 */
object DeviceLocationHelper {

    private const val FRESH_FIX_TIMEOUT_MS = 6500L
    private const val RECENT_CACHE_MAX_AGE_MS = 10L * 60L * 1000L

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

    private fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun detectCurrentDistrict(
        context: Context,
        preferFastCache: Boolean = false
    ): LocationDetectResult = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) {
            return@withContext LocationDetectResult.PermissionDenied
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext LocationDetectResult.Unavailable

        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            return@withContext LocationDetectResult.LocationDisabled
        }

        val lastKnown = getBestLastKnownLocation(context, locationManager)
        val nowMs = System.currentTimeMillis()
        if (preferFastCache && lastKnown != null) {
            val ageMs = nowMs - lastKnown.time
            if (ageMs in 0L..RECENT_CACHE_MAX_AGE_MS) {
                return@withContext mapLocationToResult(lastKnown)
            }
        }

        val providers = buildOrderedProviders(context, locationManager)
        var resolvedLocation: Location? = null

        for (provider in providers) {
            val fresh = requestCurrentLocationForProvider(
                context = context,
                locationManager = locationManager,
                provider = provider,
                timeoutMs = FRESH_FIX_TIMEOUT_MS
            )
            if (fresh != null) {
                resolvedLocation = fresh
                break
            }
        }

        val finalLocation = resolvedLocation ?: lastKnown
            ?: return@withContext LocationDetectResult.Unavailable

        mapLocationToResult(finalLocation)
    }

    private fun mapLocationToResult(location: Location): LocationDetectResult {
        val match = MalaysiaLocations.findNearest(location.latitude, location.longitude)
        return if (match.isWithinMalaysiaBounds) {
            LocationDetectResult.Success(
                location = match.location,
                lat = location.latitude,
                lon = location.longitude,
                distanceKm = match.distanceKm
            )
        } else {
            LocationDetectResult.OutsideMalaysia(
                nearest = match.location,
                distanceKm = match.distanceKm
            )
        }
    }

    private fun buildOrderedProviders(
        context: Context,
        locationManager: LocationManager
    ): List<String> {
        val list = mutableListOf<String>()
        val allProviders = runCatching { locationManager.allProviders }.getOrDefault(emptyList())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            allProviders.contains(LocationManager.FUSED_PROVIDER) &&
            runCatching { locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
        ) {
            list.add(LocationManager.FUSED_PROVIDER)
        }

        if (allProviders.contains(LocationManager.NETWORK_PROVIDER) &&
            runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
        ) {
            list.add(LocationManager.NETWORK_PROVIDER)
        }

        if (hasFineLocationPermission(context) &&
            allProviders.contains(LocationManager.GPS_PROVIDER) &&
            runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        ) {
            list.add(LocationManager.GPS_PROVIDER)
        }

        return list
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(
        context: Context,
        locationManager: LocationManager
    ): Location? {
        if (!hasLocationPermission(context)) return null
        val candidates = mutableListOf<Location>()
        val providers = runCatching { locationManager.getProviders(true) }.getOrDefault(emptyList())
        for (provider in providers) {
            val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null) candidates.add(loc)
        }
        return candidates.maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocationForProvider(
        context: Context,
        locationManager: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? {
        if (!hasLocationPermission(context)) return null
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val cancellationSignal = CancellationSignal()
                cont.invokeOnCancellation {
                    runCatching { cancellationSignal.cancel() }
                }

                val consumer = Consumer<Location> { loc ->
                    if (cont.isActive) {
                        cont.resume(loc)
                    }
                }

                try {
                    LocationManagerCompat.getCurrentLocation(
                        locationManager,
                        provider,
                        cancellationSignal,
                        ContextCompat.getMainExecutor(context),
                        consumer
                    )
                } catch (_: SecurityException) {
                    if (cont.isActive) cont.resume(null)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }
}
