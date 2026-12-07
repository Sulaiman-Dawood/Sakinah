package com.sakinah.app.data.network

import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.SkyCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Fetches ONLY the current sky atmosphere state (clear, cloudy, or rain) to drive Sakinah's
 * realistic Apple Weather-inspired background visuals — never fetching or exposing temperature,
 * humidity, wind, or forecast data.
 *
 * Also provides village/neighborhood/street-scale reverse geocoding, parallel global location
 * search (Nominatim + Photon OSM + Open-Meteo), and exact IANA timezone resolution.
 */
object SkyConditionService {

    suspend fun fetchSkyCondition(latitude: Double, longitude: Double): SkyCondition? =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=weather_code",
                    latitude,
                    longitude
                )
                val body = httpGet(urlStr) ?: return@runCatching null
                val json = JSONObject(body)
                val current = json.optJSONObject("current") ?: return@runCatching null
                val wmoCode = current.optInt("weather_code", -1)
                mapWmoCodeToSkyCondition(wmoCode)
            }.getOrNull()
        }

    /**
     * Resolves the exact real IANA timezone ID (e.g. "Africa/Cairo", "Asia/Riyadh") for any
     * coordinate on Earth so prayer times and DST rules are accurate to the minute.
     */
    suspend fun resolveTimezone(latitude: Double, longitude: Double): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&timezone=auto&forecast_days=1",
                    latitude,
                    longitude
                )
                val body = httpGet(urlStr) ?: return@runCatching null
                val tz = JSONObject(body).optString("timezone", "").trim()
                if (tz.isNotBlank() && runCatching { ZoneId.of(tz) }.isSuccess) tz else null
            }.getOrNull()
        }

    fun mapWmoCodeToSkyCondition(wmoCode: Int): SkyCondition = when (wmoCode) {
        0, 1 -> SkyCondition.CLEAR
        2, 3, 45, 48 -> SkyCondition.PARTLY_CLOUDY
        in 51..67, in 71..77, in 80..86, in 95..99 -> SkyCondition.RAIN
        else -> SkyCondition.CLEAR
    }

    /**
     * Reverse-geocodes exact coordinates down to village / suburb / neighborhood granularity
     * using OpenStreetMap Nominatim (zoom=16, addressdetails=1).
     */
    suspend fun reverseGeocodePrecise(
        latitude: Double,
        longitude: Double,
        language: AppLanguage = AppLanguage.ENGLISH
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val langTag = if (language == AppLanguage.ARABIC) "ar" else "en"
            val urlStr = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.6f&lon=%.6f&zoom=16&addressdetails=1&accept-language=%s",
                latitude,
                longitude,
                langTag
            )
            val body = httpGet(urlStr, acceptLanguage = langTag) ?: return@runCatching null
            val root = JSONObject(body)
            val addr = root.optJSONObject("address") ?: return@runCatching null
            val precisePlace = extractPrecisePlaceName(addr) ?: return@runCatching null
            val country = addr.optString("country", "").trim()
            precisePlace to country
        }.getOrNull()
    }

    internal fun extractPrecisePlaceName(addr: JSONObject): String? {
        val priorityKeys = listOf(
            "neighbourhood",
            "quarter",
            "suburb",
            "village",
            "hamlet",
            "town",
            "city_district",
            "borough",
            "municipality",
            "city",
            "county",
            "state"
        )
        for (key in priorityKeys) {
            val value = addr.optString(key, "").trim()
            if (value.isNotBlank()) return value
        }
        return null
    }

    /**
     * Searches global locations with neighborhood, village, district, and city precision
     * by querying OpenStreetMap Nominatim, Photon (Komoot OSM fuzzy autocomplete), and
     * Open-Meteo Geocoding concurrently. Zero hardcoded location presets.
     */
    suspend fun searchCities(
        query: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ): List<PrayerLocation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val langTag = if (language == AppLanguage.ARABIC) "ar" else "en"

        coroutineScope {
            val nominatimDeferred = async { searchNominatim(trimmed, langTag) }
            val photonDeferred = async { searchPhoton(trimmed, langTag) }
            val openMeteoDeferred = async { searchOpenMeteo(trimmed, langTag) }

            val combined = nominatimDeferred.await() + photonDeferred.await() + openMeteoDeferred.await()
            val deduped = mutableListOf<PrayerLocation>()
            for (loc in combined) {
                val duplicate = deduped.any { existing ->
                    existing.name.equals(loc.name, ignoreCase = true) &&
                        kotlin.math.abs(existing.latitude - loc.latitude) < 0.03 &&
                        kotlin.math.abs(existing.longitude - loc.longitude) < 0.03
                }
                if (!duplicate) deduped.add(loc)
            }
            deduped.take(15)
        }
    }

    private fun searchNominatim(query: String, langTag: String): List<PrayerLocation> =
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlStr =
                "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&addressdetails=1&layer=address&limit=10&accept-language=$langTag"
            val body = httpGet(urlStr, acceptLanguage = langTag) ?: return@runCatching emptyList()
            val array = JSONArray(body)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val lat = item.optString("lat").toDoubleOrNull() ?: continue
                    val lon = item.optString("lon").toDoubleOrNull() ?: continue
                    val addr = item.optJSONObject("address")
                    val placeName = item.optString("name").takeIf { it.isNotBlank() }
                        ?: addr?.let(::extractPrecisePlaceName)
                        ?: continue
                    val district = listOf(
                        addr?.optString("suburb", ""),
                        addr?.optString("city_district", ""),
                        addr?.optString("town", ""),
                        addr?.optString("city", ""),
                        addr?.optString("county", "")
                    ).mapNotNull { it?.trim()?.takeIf { s -> s.isNotBlank() && !s.equals(placeName, ignoreCase = true) } }
                        .firstOrNull().orEmpty()
                    val state = addr?.optString("state", "")?.trim()
                        ?.takeIf { it.isNotBlank() && !it.equals(placeName, ignoreCase = true) && !it.equals(district, ignoreCase = true) }
                        .orEmpty()
                    val country = addr?.optString("country", "")?.trim().orEmpty()
                    val subtitle = listOf(district, state, country)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    add(
                        PrayerLocation(
                            id = "osm_${item.optLong("place_id", "${placeName}_${lat}_${lon}".hashCode().toLong())}",
                            name = placeName,
                            country = subtitle.ifBlank { country },
                            latitude = lat,
                            longitude = lon,
                            zoneId = approximateZoneId(lon)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

    private fun searchPhoton(query: String, langTag: String): List<PrayerLocation> =
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val langParam = if (langTag == "en") "&lang=en" else ""
            val urlStr =
                "https://photon.komoot.io/api/?q=$encoded&limit=10&osm_tag=place&osm_tag=boundary:administrative$langParam"
            val body = httpGet(urlStr, acceptLanguage = langTag) ?: return@runCatching emptyList()
            val features = JSONObject(body).optJSONArray("features") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until features.length()) {
                    val f = features.getJSONObject(i)
                    val props = f.optJSONObject("properties") ?: continue
                    val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                    if (coords.length() < 2) continue
                    val lon = coords.optDouble(0, Double.NaN)
                    val lat = coords.optDouble(1, Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue
                    val name = props.optString("name", "").trim().takeIf { it.isNotBlank() } ?: continue
                    val district = listOf(
                        props.optString("district", ""),
                        props.optString("locality", ""),
                        props.optString("city", ""),
                        props.optString("county", "")
                    ).map { it.trim() }
                        .firstOrNull { it.isNotBlank() && !it.equals(name, ignoreCase = true) }
                        .orEmpty()
                    val state = props.optString("state", "").trim()
                        .takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) && !it.equals(district, ignoreCase = true) }
                        .orEmpty()
                    val country = props.optString("country", "").trim()
                    val subtitle = listOf(district, state, country)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    add(
                        PrayerLocation(
                            id = "ph_${props.optLong("osm_id", "${name}_${lat}_${lon}".hashCode().toLong())}",
                            name = name,
                            country = subtitle.ifBlank { country },
                            latitude = lat,
                            longitude = lon,
                            zoneId = approximateZoneId(lon)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

    private fun searchOpenMeteo(query: String, langTag: String): List<PrayerLocation> =
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlStr =
                "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=$langTag&format=json"
            val body = httpGet(urlStr, acceptLanguage = langTag) ?: return@runCatching emptyList()
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val item = results.getJSONObject(i)
                    val name = item.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val country = item.optString("country", "")
                    val admin2 = item.optString("admin2", "")
                    val admin1 = item.optString("admin1", "")
                    val lat = item.optDouble("latitude", Double.NaN)
                    val lon = item.optDouble("longitude", Double.NaN)
                    val tz = item.optString("timezone", "UTC")
                    if (lat.isNaN() || lon.isNaN()) continue
                    val subtitle = listOf(admin2, admin1, country)
                        .map { it.trim() }
                        .filter { it.isNotBlank() && !it.equals(name, ignoreCase = true) }
                        .distinct()
                        .joinToString(", ")
                    add(
                        PrayerLocation(
                            id = "geo_${item.optLong("id", "${name}_${lat}_${lon}".hashCode().toLong())}",
                            name = name,
                            country = subtitle.ifBlank { country },
                            latitude = lat,
                            longitude = lon,
                            zoneId = tz
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

    private fun approximateZoneId(longitude: Double): String {
        val offsetHours = (longitude / 15.0).roundToInt().coerceIn(-12, 14)
        val sign = if (offsetHours >= 0) "+" else ""
        return runCatching { ZoneId.of("UTC$sign$offsetHours").id }.getOrDefault(ZoneId.systemDefault().id)
    }

    private fun httpGet(urlString: String, acceptLanguage: String? = null): String? {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SakinahAndroid/1.0 (prayer-times)")
            if (!acceptLanguage.isNullOrBlank()) {
                setRequestProperty("Accept-Language", acceptLanguage)
            }
        }
        return try {
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }
}
