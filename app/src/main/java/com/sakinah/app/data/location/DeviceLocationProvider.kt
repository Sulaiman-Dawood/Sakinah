package com.sakinah.app.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.sakinah.app.data.network.SkyConditionService
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume

class DeviceLocationProvider(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(
        language: AppLanguage = AppLanguage.ENGLISH,
        fallbackLocation: PrayerLocation? = null
    ): PrayerLocation? = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

        val nowMs = System.currentTimeMillis()
        var bestCached: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (bestCached == null || loc.accuracy < bestCached.accuracy)) {
                bestCached = loc
            }
        }

        // Request a fresh fine fix if cached location is missing, older than 2 min, or coarse (>150m)
        val cachedIsFreshAndPrecise = bestCached != null &&
            (nowMs - bestCached.time) <= 120_000L &&
            bestCached.accuracy <= 150f

        val fresh = if (cachedIsFreshAndPrecise) {
            bestCached
        } else {
            val fineProvider = providers.firstOrNull {
                it == LocationManager.FUSED_PROVIDER || it == LocationManager.GPS_PROVIDER
            } ?: providers.firstOrNull()
            withTimeoutOrNull(6500L) {
                requestFreshLocation(manager, fineProvider)
            } ?: bestCached
        } ?: return@withContext null

        val (rawPlace, rawCountry) = reverseGeocodePrecise(fresh.latitude, fresh.longitude, language)
        val isGenericFallback = rawPlace.isBlank() ||
            rawPlace.equals("Current Location", ignoreCase = true) ||
            rawPlace.equals("Set Location", ignoreCase = true)
        val hasUsablePrevious = fallbackLocation != null &&
            fallbackLocation.name.isNotBlank() &&
            !fallbackLocation.name.equals("Current Location", ignoreCase = true) &&
            !fallbackLocation.name.equals("Set Location", ignoreCase = true)

        val precisePlace = if (isGenericFallback && hasUsablePrevious) fallbackLocation!!.name else rawPlace
        val countryName = if (isGenericFallback && hasUsablePrevious) fallbackLocation!!.country else rawCountry

        PrayerLocation(
            id = "current_gps",
            name = precisePlace,
            country = countryName,
            latitude = fresh.latitude,
            longitude = fresh.longitude,
            zoneId = ZoneId.systemDefault().id,
            isCurrentGps = true
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocation(
        manager: LocationManager,
        provider: String?
    ): Location? {
        if (provider == null) return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return suspendCancellableCoroutine { cont ->
            val signal = android.os.CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            runCatching {
                manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                    if (cont.isActive) cont.resume(location)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    /**
     * Resolves coordinates to the finest human-readable neighborhood/village/town scale
     * (e.g. "Al Mu'tamadīyah", "Egypt" / "المعتمدية", "مصر"):
     * 1. OpenStreetMap Nominatim (zoom=16, addressdetails=1) for exact village/suburb/neighborhood precision.
     * 2. Android Geocoder fallback prioritizing subLocality -> locality -> subAdminArea -> adminArea.
     */
    private suspend fun reverseGeocodePrecise(
        lat: Double,
        lon: Double,
        language: AppLanguage
    ): Pair<String, String> {
        val nominatim = SkyConditionService.reverseGeocodePrecise(lat, lon, language)
        if (nominatim != null && nominatim.first.isNotBlank()) {
            return nominatim
        }

        if (!Geocoder.isPresent()) return "Current Location" to ""
        val locale = if (language == AppLanguage.ARABIC) Locale("ar") else Locale.ENGLISH
        val geocoder = Geocoder(context, locale)
        return runCatching {
            val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                kotlinx.coroutines.withTimeoutOrNull(5_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            lat,
                            lon,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
            val place = listOf(
                address?.subLocality,
                address?.locality,
                address?.subAdminArea,
                address?.adminArea
            ).firstOrNull { !it.isNullOrBlank() }?.trim() ?: "Current Location"
            val country = address?.countryName?.trim() ?: ""
            place to country
        }.getOrDefault("Current Location" to "")
    }
}
