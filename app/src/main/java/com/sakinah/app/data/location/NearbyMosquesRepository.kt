package com.sakinah.app.data.location

import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class NearbyMosque(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC && nameAr.isNotBlank()) nameAr
        else nameEn.ifBlank { nameAr }
}

/**
 * Queries OpenStreetMap Overpass API across multiple mirrors (with Nominatim fallback)
 * for nearby mosques around the user's selected PrayerLocation, sorts by Haversine distance,
 * and returns clean results on Dispatchers.IO.
 */
object NearbyMosquesRepository {

    private val OVERPASS_MIRRORS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    private var cachedKey: String? = null
    private var cachedResults: List<NearbyMosque> = emptyList()

    suspend fun fetchNearbyMosques(
        location: PrayerLocation,
        forceRefresh: Boolean = false
    ): Result<List<NearbyMosque>> = withContext(Dispatchers.IO) {
        val key = String.format(Locale.US, "%.3f,%.3f", location.latitude, location.longitude)
        if (!forceRefresh && cachedKey == key && cachedResults.isNotEmpty()) {
            return@withContext Result.success(cachedResults)
        }
        runCatching {
            val latStr = String.format(Locale.US, "%.6f", location.latitude)
            val lonStr = String.format(Locale.US, "%.6f", location.longitude)

            val overpassList = queryOverpassMirrors(location, latStr, lonStr)
            val results = if (overpassList != null && overpassList.isNotEmpty()) {
                overpassList
            } else {
                queryNominatimFallback(location)
            }

            val sorted = results
                .distinctBy {
                    it.nameEn.lowercase(Locale.US) to String.format(Locale.US, "%.3f", it.latitude)
                }
                .sortedBy { it.distanceKm }
                .take(25)

            cachedKey = key
            cachedResults = sorted
            sorted
        }
    }

    private fun queryOverpassMirrors(
        location: PrayerLocation,
        latStr: String,
        lonStr: String
    ): List<NearbyMosque>? {
        val query = """
            [out:json][timeout:15];
            (
              nwr["amenity"="place_of_worship"]["religion"="muslim"](around:4500,$latStr,$lonStr);
              nwr["building"="mosque"](around:4500,$latStr,$lonStr);
            );
            out center 40;
        """.trimIndent()

        for (mirror in OVERPASS_MIRRORS) {
            val parsed = runCatching {
                val url = URL(mirror)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 9_000
                    readTimeout = 15_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Sakinah-Android/0.0.2 (https://github.com/Sulaiman-Dawood/Sakinah)")
                }
                val raw = try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write("data=" + URLEncoder.encode(query, "UTF-8"))
                    }
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("Overpass HTTP ${conn.responseCode}")
                    }
                    conn.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                parseOverpassJson(raw, location)
            }.getOrNull()

            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseOverpassJson(raw: String, location: PrayerLocation): List<NearbyMosque> {
        val json = JSONObject(raw)
        val elements = json.optJSONArray("elements") ?: return emptyList()
        val parsed = mutableListOf<NearbyMosque>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val lat = if (el.has("lat")) el.optDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
            val lon = if (el.has("lon")) el.optDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
            if (lat.isNaN() || lon.isNaN()) continue

            val baseName = tags.optString("name").trim()
            val nameEn = tags.optString("name:en").trim().ifBlank { baseName }
            val nameAr = tags.optString("name:ar").trim().ifBlank { baseName }
            if (nameEn.isBlank() && nameAr.isBlank()) continue

            val street = tags.optString("addr:street").trim()
            val suburb = tags.optString("addr:suburb").trim()
                .ifBlank { tags.optString("addr:neighbourhood").trim() }
            val city = tags.optString("addr:city").trim().ifBlank { location.name }
            val address = listOf(street, suburb, city)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")

            val dist = haversineKm(location.latitude, location.longitude, lat, lon)
            parsed += NearbyMosque(
                id = "${el.optString("type")}_${el.optLong("id")}",
                nameEn = nameEn,
                nameAr = nameAr,
                address = address,
                latitude = lat,
                longitude = lon,
                distanceKm = dist
            )
        }
        return parsed
    }

    private fun queryNominatimFallback(location: PrayerLocation): List<NearbyMosque> {
        val deltaLat = 0.045 // ~5 km
        val deltaLon = 0.055
        val left = String.format(Locale.US, "%.5f", location.longitude - deltaLon)
        val right = String.format(Locale.US, "%.5f", location.longitude + deltaLon)
        val top = String.format(Locale.US, "%.5f", location.latitude + deltaLat)
        val bottom = String.format(Locale.US, "%.5f", location.latitude - deltaLat)

        val endpoint = "https://nominatim.openstreetmap.org/search" +
            "?format=jsonv2&q=mosque&bounded=1&viewbox=$left,$top,$right,$bottom&limit=25&addressdetails=1"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Sakinah-Android/0.0.2 (https://github.com/Sulaiman-Dawood/Sakinah)")
        }
        val raw = try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Nominatim HTTP ${conn.responseCode}")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val arr = JSONArray(raw)
        val parsed = mutableListOf<NearbyMosque>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val lat = item.optString("lat").toDoubleOrNull() ?: continue
            val lon = item.optString("lon").toDoubleOrNull() ?: continue
            val name = item.optString("name").trim()
                .ifBlank { item.optString("display_name").substringBefore(",").trim() }
            if (name.isBlank()) continue
            val displayAddr = item.optString("display_name").substringAfter(",", "").trim()
            val dist = haversineKm(location.latitude, location.longitude, lat, lon)
            if (dist > 15.0) continue
            parsed += NearbyMosque(
                id = "nom_${item.optLong("place_id", i.toLong())}",
                nameEn = name,
                nameAr = name,
                address = displayAddr.ifBlank { location.name },
                latitude = lat,
                longitude = lon,
                distanceKm = dist
            )
        }
        return parsed
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
