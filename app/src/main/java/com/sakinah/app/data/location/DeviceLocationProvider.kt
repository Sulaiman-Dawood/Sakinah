package com.sakinah.app.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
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

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.distinct().filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

        val nowMs = System.currentTimeMillis()
        var bestCached: Location? = null
        for (provider in candidateProviders) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (bestCached == null || isBetterLocation(loc, bestCached, nowMs)) {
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
            // Listen to GPS_PROVIDER (works 100% offline via satellites) alongside FUSED/NETWORK
            // so online locks stay instant (<1-2s) while offline cold GPS has enough time to acquire.
            val activeProviders = candidateProviders.filter { it != LocationManager.PASSIVE_PROVIDER }
            val timeoutMs = if (bestCached == null) 20_000L else 12_000L
            withTimeoutOrNull(timeoutMs) {
                requestFreshLocationMultiProvider(manager, activeProviders)
            } ?: bestCached
        } ?: return@withContext null

        val (rawPlace, rawCountry, fromOnline) = reverseGeocodePrecise(fresh.latitude, fresh.longitude, language)
        val isGenericFallback = rawPlace.isBlank() ||
            rawPlace.equals("Current Location", ignoreCase = true) ||
            rawPlace.equals("Set Location", ignoreCase = true) ||
            rawPlace == "الموقع الحالي"
        val hasUsablePrevious = fallbackLocation != null &&
            fallbackLocation.name.isNotBlank() &&
            !fallbackLocation.name.equals("Current Location", ignoreCase = true) &&
            !fallbackLocation.name.equals("Set Location", ignoreCase = true) &&
            fallbackLocation.name != "الموقع الحالي"
        val previousIsNearby = hasUsablePrevious &&
            OfflineCityDatabase.haversineKm(
                fresh.latitude,
                fresh.longitude,
                fallbackLocation!!.latitude,
                fallbackLocation.longitude
            ) <= 25.0

        // When offline, keep the previously resolved neighborhood/city name if we're still within 25 km
        // and it matches the current language script; otherwise use the offline city database result.
        val keepPreviousName = hasUsablePrevious && (
            isGenericFallback ||
                (!fromOnline && previousIsNearby && matchesLanguageScript(fallbackLocation!!.name, language))
            )

        val precisePlace = if (keepPreviousName) fallbackLocation!!.name else rawPlace
        val countryName = if (keepPreviousName) fallbackLocation!!.country else rawCountry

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

    private fun isBetterLocation(candidate: Location, currentBest: Location, nowMs: Long): Boolean {
        val candidateAge = nowMs - candidate.time
        val bestAge = nowMs - currentBest.time
        val candidateRecent = candidateAge <= 15 * 60_000L
        val bestRecent = bestAge <= 15 * 60_000L
        if (candidateRecent != bestRecent) return candidateRecent
        return candidate.accuracy < currentBest.accuracy
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocationMultiProvider(
        manager: LocationManager,
        providers: List<String>
    ): Location? {
        if (providers.isEmpty()) return null
        return suspendCancellableCoroutine { cont ->
            val listeners = mutableListOf<LocationListener>()
            var resolved = false

            fun cleanup() {
                listeners.forEach { listener ->
                    runCatching { manager.removeUpdates(listener) }
                }
                listeners.clear()
            }

            cont.invokeOnCancellation { cleanup() }

            var registeredAny = false
            for (provider in providers) {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (!resolved && cont.isActive) {
                            resolved = true
                            cleanup()
                            cont.resume(location)
                        }
                    }

                    @Deprecated("Deprecated in API 29")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                val ok = runCatching {
                    manager.requestLocationUpdates(
                        provider,
                        0L,
                        0f,
                        listener,
                        Looper.getMainLooper()
                    )
                    listeners.add(listener)
                }.isSuccess
                if (ok) registeredAny = true
            }

            if (!registeredAny && cont.isActive) {
                cont.resume(null)
            }
        }
    }

    /**
     * Re-resolves a saved/current location's display name & country in the requested app language.
     * Falls back to the offline cities database or original location if offline.
     */
    suspend fun localizeLocationName(
        location: PrayerLocation,
        language: AppLanguage
    ): PrayerLocation = withContext(Dispatchers.IO) {
        if (location.latitude == 0.0 && location.longitude == 0.0) return@withContext location
        val (rawPlace, rawCountry, _) = reverseGeocodePrecise(location.latitude, location.longitude, language)
        val isGeneric = rawPlace.isBlank() ||
            rawPlace.equals("Current Location", ignoreCase = true) ||
            rawPlace.equals("Set Location", ignoreCase = true) ||
            rawPlace == "الموقع الحالي"
        if (isGeneric) return@withContext location
        location.copy(
            name = rawPlace,
            country = rawCountry.ifBlank { location.country }
        )
    }

    fun matchesLanguageScript(text: String, language: AppLanguage): Boolean {
        if (text.isBlank()) return false
        val hasArabic = text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' || it in '\u08A0'..'\u08FF' }
        val hasLatin = text.any { it in 'A'..'Z' || it in 'a'..'z' }
        return when (language) {
            AppLanguage.ARABIC -> hasArabic
            AppLanguage.ENGLISH -> hasLatin && !hasArabic
        }
    }

    private data class GeocodeResult(
        val place: String,
        val country: String,
        val fromOnline: Boolean
    )

    /**
     * Resolves coordinates to a clean human-readable place name in the app's exact language:
     * 1. Android's built-in Geocoder (using Locale("ar") or Locale.ENGLISH) for cleaner city/district names.
     * 2. OpenStreetMap Nominatim fallback (also used if Geocoder returns a different script than the app language).
     * 3. Bundled OfflineCityDatabase nearest-city fallback when offline.
     */
    private suspend fun reverseGeocodePrecise(
        lat: Double,
        lon: Double,
        language: AppLanguage
    ): GeocodeResult {
        val geocoderResult = reverseGeocodeWithAndroidGeocoder(lat, lon, language)
        if (geocoderResult != null &&
            geocoderResult.first.isNotBlank() &&
            matchesLanguageScript(geocoderResult.first, language)
        ) {
            return GeocodeResult(geocoderResult.first, geocoderResult.second, fromOnline = true)
        }

        val nominatim = SkyConditionService.reverseGeocodePrecise(lat, lon, language)
        if (nominatim != null && nominatim.first.isNotBlank()) {
            if (matchesLanguageScript(nominatim.first, language) || geocoderResult == null) {
                return GeocodeResult(nominatim.first, nominatim.second, fromOnline = true)
            }
        }

        if (geocoderResult != null && geocoderResult.first.isNotBlank()) {
            return GeocodeResult(geocoderResult.first, geocoderResult.second, fromOnline = true)
        }

        val offlineNearest = OfflineCityDatabase.findNearest(lat, lon, language)
        if (offlineNearest != null) {
            return GeocodeResult(offlineNearest.first, offlineNearest.second, fromOnline = false)
        }

        val fallbackLabel = if (language == AppLanguage.ARABIC) "الموقع الحالي" else "Current Location"
        return GeocodeResult(fallbackLabel, "", fromOnline = false)
    }

    private suspend fun reverseGeocodeWithAndroidGeocoder(
        lat: Double,
        lon: Double,
        language: AppLanguage
    ): Pair<String, String>? {
        if (!Geocoder.isPresent()) return null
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
            ).firstOrNull { !it.isNullOrBlank() }?.trim() ?: return@runCatching null
            val country = address?.countryName?.trim() ?: ""
            place to country
        }.getOrNull()
    }
}
