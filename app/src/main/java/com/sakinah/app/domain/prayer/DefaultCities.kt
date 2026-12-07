package com.sakinah.app.domain.prayer

import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.PrayerLocation

object DefaultCities {

    /**
     * Minimal astronomical coordinate fallback used only before GPS or manual search
     * has provided the user's real location. Never shown as a hardcoded preset or saved city.
     */
    val fallbackLocation = PrayerLocation(
        id = "fallback_unassigned",
        name = "Set Location",
        country = "",
        latitude = 21.4225,
        longitude = 39.8262,
        zoneId = java.time.ZoneId.systemDefault().id
    )

    // Kept for backwards compatibility with existing unit tests verifying astronomical math.
    val mecca = PrayerLocation(
        id = "mecca",
        name = "Makkah",
        country = "Saudi Arabia",
        latitude = 21.4225,
        longitude = 39.8262,
        zoneId = "Asia/Riyadh"
    )

    val london = PrayerLocation(
        id = "london",
        name = "London",
        country = "United Kingdom",
        latitude = 51.5072,
        longitude = -0.1276,
        zoneId = "Europe/London"
    )

    val initialSaved: List<PrayerLocation> = emptyList()

    fun recommendedMethodFor(location: PrayerLocation): CalculationMethod {
        val c = location.country.lowercase()
        return when {
            "saudi" in c || "السعودية" in c -> CalculationMethod.UMM_AL_QURA
            "united states" in c || "canada" in c || "الولايات المتحدة" in c || "كندا" in c -> CalculationMethod.ISNA
            "egypt" in c || "مصر" in c -> CalculationMethod.EGYPTIAN
            "emirates" in c || "qatar" in c || "kuwait" in c || "الإمارات" in c || "قطر" in c || "الكويت" in c -> CalculationMethod.DUBAI
            "pakistan" in c || "india" in c || "bangladesh" in c || "باكستان" in c || "الهند" in c || "بنغلاديش" in c -> CalculationMethod.KARACHI
            "turkey" in c || "türkiye" in c || "تركيا" in c -> CalculationMethod.TURKEY
            "singapore" in c || "malaysia" in c || "indonesia" in c || "سنغافورة" in c || "ماليزيا" in c || "إندونيسيا" in c -> CalculationMethod.SINGAPORE
            else -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        }
    }
}
