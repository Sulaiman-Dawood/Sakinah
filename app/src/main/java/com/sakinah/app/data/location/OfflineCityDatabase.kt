package com.sakinah.app.data.location

import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Compact bundled offline world cities database for:
 * 1. Offline reverse geocoding (nearest city to GPS coordinates when there is no internet).
 * 2. Offline manual city search (English & Arabic) when online geocoding APIs are unreachable.
 */
object OfflineCityDatabase {

    data class OfflineCity(
        val nameEn: String,
        val nameAr: String,
        val countryEn: String,
        val countryAr: String,
        val latitude: Double,
        val longitude: Double,
        val zoneId: String
    ) {
        fun localizedName(language: AppLanguage): String =
            if (language == AppLanguage.ARABIC) nameAr else nameEn

        fun localizedCountry(language: AppLanguage): String =
            if (language == AppLanguage.ARABIC) countryAr else countryEn

        fun toPrayerLocation(language: AppLanguage): PrayerLocation = PrayerLocation(
            id = "offline_${nameEn.lowercase().replace(' ', '_')}_${countryEn.lowercase().replace(' ', '_')}",
            name = localizedName(language),
            country = localizedCountry(language),
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId
        )
    }

    /**
     * Finds the nearest bundled city within [maxDistanceKm] of the given coordinates.
     * Returns null if no city in the database is within range.
     */
    fun findNearest(
        latitude: Double,
        longitude: Double,
        language: AppLanguage = AppLanguage.ENGLISH,
        maxDistanceKm: Double = 150.0
    ): Pair<String, String>? {
        var bestCity: OfflineCity? = null
        var bestDistKm = Double.MAX_VALUE
        for (city in cities) {
            val d = haversineKm(latitude, longitude, city.latitude, city.longitude)
            if (d < bestDistKm) {
                bestDistKm = d
                bestCity = city
            }
        }
        val match = bestCity ?: return null
        if (bestDistKm > maxDistanceKm) return null
        return match.localizedName(language) to match.localizedCountry(language)
    }

    /**
     * Searches bundled cities by English or Arabic city/country name for offline manual selection.
     */
    fun search(
        query: String,
        language: AppLanguage = AppLanguage.ENGLISH,
        limit: Int = 15
    ): List<PrayerLocation> {
        val q = normalize(query)
        if (q.length < 2) return emptyList()

        return cities
            .mapNotNull { city ->
                val enName = normalize(city.nameEn)
                val arName = normalize(city.nameAr)
                val enCountry = normalize(city.countryEn)
                val arCountry = normalize(city.countryAr)

                val score = when {
                    enName == q || arName == q -> 0
                    enName.startsWith(q) || arName.startsWith(q) -> 1
                    enName.contains(q) || arName.contains(q) -> 2
                    enCountry.startsWith(q) || arCountry.startsWith(q) -> 3
                    enCountry.contains(q) || arCountry.contains(q) -> 4
                    else -> return@mapNotNull null
                }
                score to city
            }
            .sortedBy { it.first }
            .take(limit)
            .map { it.second.toPrayerLocation(language) }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun normalize(text: String): String = text
        .trim()
        .lowercase()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')

    private val cities: List<OfflineCity> = listOf(
        // Saudi Arabia
        OfflineCity("Makkah", "مكة المكرمة", "Saudi Arabia", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        OfflineCity("Madinah", "المدينة المنورة", "Saudi Arabia", "السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        OfflineCity("Riyadh", "الرياض", "Saudi Arabia", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        OfflineCity("Jeddah", "جدة", "Saudi Arabia", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        OfflineCity("Dammam", "الدمام", "Saudi Arabia", "السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        OfflineCity("Khobar", "الخبر", "Saudi Arabia", "السعودية", 26.2172, 50.1971, "Asia/Riyadh"),
        OfflineCity("Taif", "الطائف", "Saudi Arabia", "السعودية", 21.2703, 40.4158, "Asia/Riyadh"),
        OfflineCity("Abha", "أبها", "Saudi Arabia", "السعودية", 18.2164, 42.5053, "Asia/Riyadh"),
        OfflineCity("Tabuk", "تبوك", "Saudi Arabia", "السعودية", 28.3835, 36.5662, "Asia/Riyadh"),
        OfflineCity("Buraidah", "بريدة", "Saudi Arabia", "السعودية", 26.3260, 43.9750, "Asia/Riyadh"),
        OfflineCity("Hail", "حائل", "Saudi Arabia", "السعودية", 27.5114, 41.7208, "Asia/Riyadh"),
        OfflineCity("Jazan", "جازان", "Saudi Arabia", "السعودية", 16.8892, 42.5511, "Asia/Riyadh"),
        OfflineCity("Najran", "نجران", "Saudi Arabia", "السعودية", 17.4933, 44.1277, "Asia/Riyadh"),
        OfflineCity("Yanbu", "ينبع", "Saudi Arabia", "السعودية", 24.0895, 38.0618, "Asia/Riyadh"),
        OfflineCity("Al-Ahsa", "الأحساء", "Saudi Arabia", "السعودية", 25.3833, 49.5833, "Asia/Riyadh"),

        // UAE, Qatar, Kuwait, Bahrain, Oman, Yemen
        OfflineCity("Dubai", "دبي", "United Arab Emirates", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        OfflineCity("Abu Dhabi", "أبوظبي", "United Arab Emirates", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        OfflineCity("Sharjah", "الشارقة", "United Arab Emirates", "الإمارات", 25.3463, 55.4209, "Asia/Dubai"),
        OfflineCity("Al Ain", "العين", "United Arab Emirates", "الإمارات", 24.1302, 55.8023, "Asia/Dubai"),
        OfflineCity("Doha", "الدوحة", "Qatar", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        OfflineCity("Kuwait City", "الكويت", "Kuwait", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        OfflineCity("Manama", "المنامة", "Bahrain", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        OfflineCity("Muscat", "مسقط", "Oman", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        OfflineCity("Salalah", "صلالة", "Oman", "عُمان", 17.0151, 54.0924, "Asia/Muscat"),
        OfflineCity("Sanaa", "صنعاء", "Yemen", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        OfflineCity("Aden", "عدن", "Yemen", "اليمن", 12.7855, 45.0187, "Asia/Aden"),

        // Levant & Iraq
        OfflineCity("Jerusalem", "القدس", "Palestine", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        OfflineCity("Gaza", "غزة", "Palestine", "فلسطين", 31.5017, 34.4668, "Asia/Gaza"),
        OfflineCity("Ramallah", "رام الله", "Palestine", "فلسطين", 31.9038, 35.2034, "Asia/Hebron"),
        OfflineCity("Nablus", "نابلس", "Palestine", "فلسطين", 32.2211, 35.2544, "Asia/Hebron"),
        OfflineCity("Hebron", "الخليل", "Palestine", "فلسطين", 31.5326, 35.0998, "Asia/Hebron"),
        OfflineCity("Amman", "عمّان", "Jordan", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        OfflineCity("Irbid", "إربد", "Jordan", "الأردن", 32.5568, 35.8469, "Asia/Amman"),
        OfflineCity("Zarqa", "الزرقاء", "Jordan", "الأردن", 32.0728, 36.0880, "Asia/Amman"),
        OfflineCity("Aqaba", "العقبة", "Jordan", "الأردن", 29.5321, 35.0063, "Asia/Amman"),
        OfflineCity("Beirut", "بيروت", "Lebanon", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        OfflineCity("Tripoli", "طرابلس", "Lebanon", "لبنان", 34.4367, 35.8497, "Asia/Beirut"),
        OfflineCity("Damascus", "دمشق", "Syria", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        OfflineCity("Aleppo", "حلب", "Syria", "سوريا", 36.2021, 37.1343, "Asia/Damascus"),
        OfflineCity("Homs", "حمص", "Syria", "سوريا", 34.7324, 36.7137, "Asia/Damascus"),
        OfflineCity("Baghdad", "بغداد", "Iraq", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        OfflineCity("Basra", "البصرة", "Iraq", "العراق", 30.5085, 47.7804, "Asia/Baghdad"),
        OfflineCity("Mosul", "الموصل", "Iraq", "العراق", 36.3350, 43.1189, "Asia/Baghdad"),
        OfflineCity("Erbil", "أربيل", "Iraq", "العراق", 36.1911, 44.0092, "Asia/Baghdad"),

        // Egypt & North Africa
        OfflineCity("Cairo", "القاهرة", "Egypt", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        OfflineCity("Giza", "الجيزة", "Egypt", "مصر", 30.0131, 31.2089, "Africa/Cairo"),
        OfflineCity("Alexandria", "الإسكندرية", "Egypt", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        OfflineCity("Mansoura", "المنصورة", "Egypt", "مصر", 31.0409, 31.3785, "Africa/Cairo"),
        OfflineCity("Tanta", "طنطا", "Egypt", "مصر", 30.7865, 31.0004, "Africa/Cairo"),
        OfflineCity("Zagazig", "الزقازيق", "Egypt", "مصر", 30.5877, 31.5020, "Africa/Cairo"),
        OfflineCity("Port Said", "بورسعيد", "Egypt", "مصر", 31.2653, 32.3019, "Africa/Cairo"),
        OfflineCity("Suez", "السويس", "Egypt", "مصر", 29.9668, 32.5498, "Africa/Cairo"),
        OfflineCity("Ismailia", "الإسماعيلية", "Egypt", "مصر", 30.5965, 32.2715, "Africa/Cairo"),
        OfflineCity("Asyut", "أسيوط", "Egypt", "مصر", 27.1809, 31.1837, "Africa/Cairo"),
        OfflineCity("Luxor", "الأقصر", "Egypt", "مصر", 25.6872, 32.6396, "Africa/Cairo"),
        OfflineCity("Aswan", "أسوان", "Egypt", "مصر", 24.0889, 32.8998, "Africa/Cairo"),
        OfflineCity("Hurghada", "الغردقة", "Egypt", "مصر", 27.2579, 33.8116, "Africa/Cairo"),
        OfflineCity("Sharm El Sheikh", "شرم الشيخ", "Egypt", "مصر", 27.9158, 34.3300, "Africa/Cairo"),
        OfflineCity("Khartoum", "الخرطوم", "Sudan", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        OfflineCity("Tripoli", "طرابلس", "Libya", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        OfflineCity("Benghazi", "بنغازي", "Libya", "ليبيا", 32.1194, 20.0868, "Africa/Tripoli"),
        OfflineCity("Tunis", "تونس", "Tunisia", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        OfflineCity("Sfax", "صفاقس", "Tunisia", "تونس", 34.7406, 10.7603, "Africa/Tunis"),
        OfflineCity("Algiers", "الجزائر", "Algeria", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        OfflineCity("Oran", "وهران", "Algeria", "الجزائر", 35.6969, -0.6331, "Africa/Algiers"),
        OfflineCity("Constantine", "قسنطينة", "Algeria", "الجزائر", 36.3650, 6.6147, "Africa/Algiers"),
        OfflineCity("Casablanca", "الدار البيضاء", "Morocco", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        OfflineCity("Rabat", "الرباط", "Morocco", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        OfflineCity("Marrakesh", "مراكش", "Morocco", "المغرب", 31.6295, -7.9811, "Africa/Casablanca"),
        OfflineCity("Fes", "فاس", "Morocco", "المغرب", 34.0181, -5.0078, "Africa/Casablanca"),
        OfflineCity("Tangier", "طنجة", "Morocco", "المغرب", 35.7595, -5.8340, "Africa/Casablanca"),
        OfflineCity("Nouakchott", "نواكشوط", "Mauritania", "موريتانيا", 18.0735, -15.9582, "Africa/Nouakchott"),

        // Turkey & Central Asia
        OfflineCity("Istanbul", "إسطنبول", "Turkey", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        OfflineCity("Ankara", "أنقرة", "Turkey", "تركيا", 39.9334, 32.8597, "Europe/Istanbul"),
        OfflineCity("Izmir", "إزمير", "Turkey", "تركيا", 38.4237, 27.1428, "Europe/Istanbul"),
        OfflineCity("Bursa", "بورصة", "Turkey", "تركيا", 40.1885, 29.0610, "Europe/Istanbul"),
        OfflineCity("Antalya", "أنطاليا", "Turkey", "تركيا", 36.8969, 30.7133, "Europe/Istanbul"),
        OfflineCity("Konya", "قونية", "Turkey", "تركيا", 37.8746, 32.4932, "Europe/Istanbul"),
        OfflineCity("Gaziantep", "غازي عنتاب", "Turkey", "تركيا", 37.0662, 37.3833, "Europe/Istanbul"),
        OfflineCity("Baku", "باكو", "Azerbaijan", "أذربيجان", 40.4093, 49.8671, "Asia/Baku"),
        OfflineCity("Tashkent", "طشقند", "Uzbekistan", "أوزبكستان", 41.2995, 69.2401, "Asia/Tashkent"),
        OfflineCity("Almaty", "ألماتي", "Kazakhstan", "كازاخستان", 43.2220, 76.8512, "Asia/Almaty"),
        OfflineCity("Tehran", "طهران", "Iran", "إيران", 35.6892, 51.3890, "Asia/Tehran"),
        OfflineCity("Kabul", "كابل", "Afghanistan", "أفغانستان", 34.5553, 69.2075, "Asia/Kabul"),

        // South Asia
        OfflineCity("Karachi", "كراتشي", "Pakistan", "باكستان", 24.8607, 67.0011, "Asia/Karachi"),
        OfflineCity("Lahore", "لاهور", "Pakistan", "باكستان", 31.5204, 74.3587, "Asia/Karachi"),
        OfflineCity("Islamabad", "إسلام آباد", "Pakistan", "باكستان", 33.6844, 73.0479, "Asia/Karachi"),
        OfflineCity("Faisalabad", "فيصل آباد", "Pakistan", "باكستان", 31.4504, 73.1350, "Asia/Karachi"),
        OfflineCity("Peshawar", "بيشاور", "Pakistan", "باكستان", 34.0151, 71.5249, "Asia/Karachi"),
        OfflineCity("Multan", "ملتان", "Pakistan", "باكستان", 30.1575, 71.5249, "Asia/Karachi"),
        OfflineCity("Dhaka", "دكا", "Bangladesh", "بنغلاديش", 23.8103, 90.4125, "Asia/Dhaka"),
        OfflineCity("Chittagong", "شيتاغونغ", "Bangladesh", "بنغلاديش", 22.3569, 91.7832, "Asia/Dhaka"),
        OfflineCity("Delhi", "دلهي", "India", "الهند", 28.6139, 77.2090, "Asia/Kolkata"),
        OfflineCity("Mumbai", "مومباي", "India", "الهند", 19.0760, 72.8777, "Asia/Kolkata"),
        OfflineCity("Hyderabad", "حيدر آباد", "India", "الهند", 17.3850, 78.4867, "Asia/Kolkata"),
        OfflineCity("Bengaluru", "بنغالور", "India", "الهند", 12.9716, 77.5946, "Asia/Kolkata"),
        OfflineCity("Kolkata", "كولكاتا", "India", "الهند", 22.5726, 88.3639, "Asia/Kolkata"),
        OfflineCity("Chennai", "تشيناي", "India", "الهند", 13.0827, 80.2707, "Asia/Kolkata"),
        OfflineCity("Lucknow", "لكناو", "India", "الهند", 26.8467, 80.9462, "Asia/Kolkata"),
        OfflineCity("Colombo", "كولومبو", "Sri Lanka", "سريلانكا", 6.9271, 79.8612, "Asia/Colombo"),

        // Southeast & East Asia
        OfflineCity("Jakarta", "جاكرتا", "Indonesia", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
        OfflineCity("Surabaya", "سورابايا", "Indonesia", "إندونيسيا", -7.2575, 112.7521, "Asia/Jakarta"),
        OfflineCity("Bandung", "باندونغ", "Indonesia", "إندونيسيا", -6.9175, 107.6191, "Asia/Jakarta"),
        OfflineCity("Medan", "ميدان", "Indonesia", "إندونيسيا", 3.5952, 98.6722, "Asia/Jakarta"),
        OfflineCity("Makassar", "ماكاسار", "Indonesia", "إندونيسيا", -5.1477, 119.4327, "Asia/Makassar"),
        OfflineCity("Kuala Lumpur", "كوالالمبور", "Malaysia", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        OfflineCity("Penang", "بينانغ", "Malaysia", "ماليزيا", 5.4164, 100.3327, "Asia/Kuala_Lumpur"),
        OfflineCity("Johor Bahru", "جوهر بهرو", "Malaysia", "ماليزيا", 1.4927, 103.7414, "Asia/Kuala_Lumpur"),
        OfflineCity("Singapore", "سنغافورة", "Singapore", "سنغافورة", 1.3521, 103.8198, "Asia/Singapore"),
        OfflineCity("Bandar Seri Begawan", "بندر سري بكاوان", "Brunei", "بروناي", 4.9031, 114.9398, "Asia/Brunei"),
        OfflineCity("Bangkok", "بانكوك", "Thailand", "تايلاند", 13.7563, 100.5018, "Asia/Bangkok"),
        OfflineCity("Manila", "مانيلا", "Philippines", "الفلبين", 14.5995, 120.9842, "Asia/Manila"),
        OfflineCity("Tokyo", "طوكيو", "Japan", "اليابان", 35.6762, 139.6503, "Asia/Tokyo"),
        OfflineCity("Osaka", "أوساكا", "Japan", "اليابان", 34.6937, 135.5023, "Asia/Tokyo"),
        OfflineCity("Seoul", "سيول", "South Korea", "كوريا الجنوبية", 37.5665, 126.9780, "Asia/Seoul"),
        OfflineCity("Beijing", "بكين", "China", "الصين", 39.9042, 116.4074, "Asia/Shanghai"),
        OfflineCity("Shanghai", "شنغهاي", "China", "الصين", 31.2304, 121.4737, "Asia/Shanghai"),
        OfflineCity("Hong Kong", "هونغ كونغ", "China", "الصين", 22.3193, 114.1694, "Asia/Hong_Kong"),

        // Sub-Saharan Africa
        OfflineCity("Lagos", "لاغوس", "Nigeria", "نيجيريا", 6.5244, 3.3792, "Africa/Lagos"),
        OfflineCity("Kano", "كانو", "Nigeria", "نيجيريا", 12.0022, 8.5920, "Africa/Lagos"),
        OfflineCity("Abuja", "أبوجا", "Nigeria", "نيجيريا", 9.0765, 7.3986, "Africa/Lagos"),
        OfflineCity("Dakar", "داكار", "Senegal", "السنغال", 14.7167, -17.4677, "Africa/Dakar"),
        OfflineCity("Nairobi", "نيروبي", "Kenya", "كينيا", -1.2921, 36.8219, "Africa/Nairobi"),
        OfflineCity("Mombasa", "مومباسا", "Kenya", "كينيا", -4.0435, 39.6682, "Africa/Nairobi"),
        OfflineCity("Addis Ababa", "أديس أبابا", "Ethiopia", "إثيوبيا", 8.9806, 38.7578, "Africa/Addis_Ababa"),
        OfflineCity("Mogadishu", "مقديشو", "Somalia", "الصومال", 2.0469, 45.3182, "Africa/Mogadishu"),
        OfflineCity("Dar es Salaam", "دار السلام", "Tanzania", "تنزانيا", -6.7924, 39.2083, "Africa/Dar_es_Salaam"),
        OfflineCity("Johannesburg", "جوهانسبرغ", "South Africa", "جنوب أفريقيا", -26.2041, 28.0473, "Africa/Johannesburg"),
        OfflineCity("Cape Town", "كيب تاون", "South Africa", "جنوب أفريقيا", -33.9249, 18.4241, "Africa/Johannesburg"),
        OfflineCity("Durban", "ديربان", "South Africa", "جنوب أفريقيا", -29.8587, 31.0218, "Africa/Johannesburg"),

        // Europe
        OfflineCity("London", "لندن", "United Kingdom", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London"),
        OfflineCity("Birmingham", "برمنغهام", "United Kingdom", "المملكة المتحدة", 52.4862, -1.8904, "Europe/London"),
        OfflineCity("Manchester", "مانشستر", "United Kingdom", "المملكة المتحدة", 53.4808, -2.2426, "Europe/London"),
        OfflineCity("Bradford", "برادفورد", "United Kingdom", "المملكة المتحدة", 53.7960, -1.7594, "Europe/London"),
        OfflineCity("Glasgow", "غلاسكو", "United Kingdom", "المملكة المتحدة", 55.8642, -4.2518, "Europe/London"),
        OfflineCity("Edinburgh", "إدنبرة", "United Kingdom", "المملكة المتحدة", 55.9533, -3.1883, "Europe/London"),
        OfflineCity("Dublin", "دبلن", "Ireland", "أيرلندا", 53.3498, -6.2603, "Europe/Dublin"),
        OfflineCity("Paris", "باريس", "France", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        OfflineCity("Marseille", "مرسيليا", "France", "فرنسا", 43.2965, 5.3698, "Europe/Paris"),
        OfflineCity("Lyon", "ليون", "France", "فرنسا", 45.7640, 4.8357, "Europe/Paris"),
        OfflineCity("Berlin", "برلين", "Germany", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        OfflineCity("Munich", "ميونخ", "Germany", "ألمانيا", 48.1351, 11.5820, "Europe/Berlin"),
        OfflineCity("Frankfurt", "فرانكفورت", "Germany", "ألمانيا", 50.1109, 8.6821, "Europe/Berlin"),
        OfflineCity("Hamburg", "هامبورغ", "Germany", "ألمانيا", 53.5511, 9.9937, "Europe/Berlin"),
        OfflineCity("Cologne", "كولونيا", "Germany", "ألمانيا", 50.9375, 6.9603, "Europe/Berlin"),
        OfflineCity("Amsterdam", "أمستردام", "Netherlands", "هولندا", 52.3676, 4.9041, "Europe/Amsterdam"),
        OfflineCity("Rotterdam", "روتردام", "Netherlands", "هولندا", 51.9244, 4.4777, "Europe/Amsterdam"),
        OfflineCity("Brussels", "بروكسل", "Belgium", "بلجيكا", 50.8503, 4.3517, "Europe/Brussels"),
        OfflineCity("Madrid", "مدريد", "Spain", "إسبانيا", 40.4168, -3.7038, "Europe/Madrid"),
        OfflineCity("Barcelona", "برشلونة", "Spain", "إسبانيا", 41.3874, 2.1686, "Europe/Madrid"),
        OfflineCity("Lisbon", "لشبونة", "Portugal", "البرتغال", 38.7223, -9.1393, "Europe/Lisbon"),
        OfflineCity("Rome", "روما", "Italy", "إيطاليا", 41.9028, 12.4964, "Europe/Rome"),
        OfflineCity("Milan", "ميلانو", "Italy", "إيطاليا", 45.4642, 9.1900, "Europe/Rome"),
        OfflineCity("Zurich", "زيورخ", "Switzerland", "سويسرا", 47.3769, 8.5417, "Europe/Zurich"),
        OfflineCity("Geneva", "جنيف", "Switzerland", "سويسرا", 46.2044, 6.1432, "Europe/Zurich"),
        OfflineCity("Vienna", "فيينا", "Austria", "النمسا", 48.2082, 16.3738, "Europe/Vienna"),
        OfflineCity("Stockholm", "ستوكهولم", "Sweden", "السويد", 59.3293, 18.0686, "Europe/Stockholm"),
        OfflineCity("Oslo", "أوسلو", "Norway", "النرويج", 59.9139, 10.7522, "Europe/Oslo"),
        OfflineCity("Copenhagen", "كوبنهاغن", "Denmark", "الدنمارك", 55.6761, 12.5683, "Europe/Copenhagen"),
        OfflineCity("Helsinki", "هلسنكي", "Finland", "فنلندا", 60.1699, 24.9384, "Europe/Helsinki"),
        OfflineCity("Warsaw", "وارسو", "Poland", "بولندا", 52.2297, 21.0122, "Europe/Warsaw"),
        OfflineCity("Athens", "أثينا", "Greece", "اليونان", 37.9838, 23.7275, "Europe/Athens"),
        OfflineCity("Sarajevo", "سراييفو", "Bosnia and Herzegovina", "البوسنة والهرسك", 43.8563, 18.4131, "Europe/Sarajevo"),
        OfflineCity("Moscow", "موسكو", "Russia", "روسيا", 55.7558, 37.6173, "Europe/Moscow"),

        // North America
        OfflineCity("New York", "نيويورك", "United States", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York"),
        OfflineCity("Los Angeles", "لوس أنجلوس", "United States", "الولايات المتحدة", 34.0522, -118.2437, "America/Los_Angeles"),
        OfflineCity("Chicago", "شيكاغو", "United States", "الولايات المتحدة", 41.8781, -87.6298, "America/Chicago"),
        OfflineCity("Houston", "هيوستن", "United States", "الولايات المتحدة", 29.7604, -95.3698, "America/Chicago"),
        OfflineCity("Dallas", "دالاس", "United States", "الولايات المتحدة", 32.7767, -96.7970, "America/Chicago"),
        OfflineCity("Detroit", "ديترويت", "United States", "الولايات المتحدة", 42.3314, -83.0458, "America/Detroit"),
        OfflineCity("Dearborn", "ديربورن", "United States", "الولايات المتحدة", 42.3223, -83.1763, "America/Detroit"),
        OfflineCity("Washington", "واشنطن", "United States", "الولايات المتحدة", 38.9072, -77.0369, "America/New_York"),
        OfflineCity("Boston", "بوسطن", "United States", "الولايات المتحدة", 42.3601, -71.0589, "America/New_York"),
        OfflineCity("Philadelphia", "فيلادلفيا", "United States", "الولايات المتحدة", 39.9526, -75.1652, "America/New_York"),
        OfflineCity("Atlanta", "أتلانتا", "United States", "الولايات المتحدة", 33.7490, -84.3880, "America/New_York"),
        OfflineCity("Miami", "ميامي", "United States", "الولايات المتحدة", 25.7617, -80.1918, "America/New_York"),
        OfflineCity("San Francisco", "سان فرانسيسكو", "United States", "الولايات المتحدة", 37.7749, -122.4194, "America/Los_Angeles"),
        OfflineCity("Seattle", "سياتل", "United States", "الولايات المتحدة", 47.6062, -122.3321, "America/Los_Angeles"),
        OfflineCity("Phoenix", "فينيكس", "United States", "الولايات المتحدة", 33.4484, -112.0740, "America/Phoenix"),
        OfflineCity("Denver", "دنفر", "United States", "الولايات المتحدة", 39.7392, -104.9903, "America/Denver"),
        OfflineCity("Minneapolis", "مينيابوليس", "United States", "الولايات المتحدة", 44.9778, -93.2650, "America/Chicago"),
        OfflineCity("Toronto", "تورونتو", "Canada", "كندا", 43.6532, -79.3832, "America/Toronto"),
        OfflineCity("Montreal", "مونتريال", "Canada", "كندا", 45.5017, -73.5673, "America/Toronto"),
        OfflineCity("Ottawa", "أوتاوا", "Canada", "كندا", 45.4215, -75.6972, "America/Toronto"),
        OfflineCity("Calgary", "كالغاري", "Canada", "كندا", 51.0447, -114.0719, "America/Edmonton"),
        OfflineCity("Edmonton", "إدمونتون", "Canada", "كندا", 53.5461, -113.4938, "America/Edmonton"),
        OfflineCity("Vancouver", "فانكوفر", "Canada", "كندا", 49.2827, -123.1207, "America/Vancouver"),
        OfflineCity("Mexico City", "مكسيكو سيتي", "Mexico", "المكسيك", 19.4326, -99.1332, "America/Mexico_City"),

        // South America & Oceania
        OfflineCity("Sao Paulo", "ساو باولو", "Brazil", "البرازيل", -23.5505, -46.6333, "America/Sao_Paulo"),
        OfflineCity("Buenos Aires", "بوينس آيرس", "Argentina", "الأرجنتين", -34.6037, -58.3816, "America/Argentina/Buenos_Aires"),
        OfflineCity("Bogota", "بوغوتا", "Colombia", "كولومبيا", 4.7110, -74.0721, "America/Bogota"),
        OfflineCity("Sydney", "سيدني", "Australia", "أستراليا", -33.8688, 151.2093, "Australia/Sydney"),
        OfflineCity("Melbourne", "ملبورن", "Australia", "أستراليا", -37.8136, 144.9631, "Australia/Melbourne"),
        OfflineCity("Brisbane", "بريزبن", "Australia", "أستراليا", -27.4705, 153.0260, "Australia/Brisbane"),
        OfflineCity("Perth", "بيرث", "Australia", "أستراليا", -31.9505, 115.8605, "Australia/Perth"),
        OfflineCity("Auckland", "أوكلاند", "New Zealand", "نيوزيلندا", -36.8485, 174.7633, "Pacific/Auckland")
    )
}
