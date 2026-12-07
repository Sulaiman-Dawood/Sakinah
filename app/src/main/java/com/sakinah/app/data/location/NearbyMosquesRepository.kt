package com.sakinah.app.data.location

import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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
 * Queries OpenStreetMap Overpass API for nearby mosques around the user's selected PrayerLocation,
 * sorts by Haversine distance, and returns clean results on Dispatchers.IO.
 */
object NearbyMosquesRepository {

    private var cachedKey: String? = null
    private var cachedResults: List<NearbyMosque> = emptyList()

    suspend fun fetchNearbyMosques(
        location: PrayerLocation,
        forceRefresh: Boolean = false
    ): Result<List<NearbyMosque>> = withContext(Dispatchers.IO) {
        val key = "${"%.3f".format(location.latitude)},${"%.3f".format(location.longitude)}"
        if (!forceRefresh && cachedKey == key && cachedResults.isNotEmpty()) {
            return@withContext Result.success(cachedResults)
        }
        runCatching {
            val query = """
                [out:json][timeout:12];
                (
                  node["amenity"="place_of_worship"]["religion"="muslim"](around:5000,${location.latitude},${location.longitude});
                  way["amenity"="place_of_worship"]["religion"="muslim"](around:5000,${location.latitude},${location.longitude});
                );
                out center 35;
            """.trimIndent()

            val url = URL("https://overpass-api.de/api/interpreter")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 12000
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("User-Agent", "SakinahAndroidApp/1.0")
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
            val json = JSONObject(raw)
            val elements = json.optJSONArray("elements")
            val parsed = mutableListOf<NearbyMosque>()

            if (elements != null) {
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
            }

            val sorted = parsed
                .distinctBy { it.nameEn.lowercase() to "%.3f".format(it.latitude) }
                .sortedBy { it.distanceKm }
                .take(25)

            cachedKey = key
            cachedResults = sorted
            sorted
        }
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
